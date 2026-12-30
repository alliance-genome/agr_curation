import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { fieldInput, fieldRow, pickSuggestionInField } from '../../../tools/jest/detailFieldTestUtils';
import { IDENTIFIER, PAGE_LOAD_WAIT, renderAtStrRoute, storedStr } from './strDetailTestUtils';

const { getSequenceTargetingReagent, saveSequenceTargetingReagentDetail, getRows, replaceRows, search } = vi.hoisted(
	() => ({
		getSequenceTargetingReagent: vi.fn(),
		saveSequenceTargetingReagentDetail: vi.fn(),
		getRows: vi.fn(),
		replaceRows: vi.fn(),
		search: vi.fn(),
	})
);

vi.mock('../../../service/SequenceTargetingReagentService', async () =>
	(await import('./strDetailTestUtils')).mockStrService({
		getSequenceTargetingReagent,
		saveSequenceTargetingReagentDetail,
	})
);
vi.mock('../../../service/SequenceTargetingReagentSubResourceService', async () =>
	(await import('./strDetailTestUtils')).mockStrSubResourceService({ getRows, replaceRows })
);
vi.mock('../../../service/SearchService', async () =>
	(await import('../../allelesPage/__tests__/alleleServiceMocks')).mockSearchService({ search })
);
vi.mock('../../../service/ResourceDescriptorService', async () =>
	(await import('../../genesPage/__tests__/geneServiceMocks')).mockResourceDescriptorService()
);
vi.mock('../../../service/useControlledVocabularyService');
vi.mock('../../../service/useVocabularyTermSetService');

const SequenceTargetingReagentDetailPage = (await import('../SequenceTargetingReagentDetailPage')).default;

const saveButton = () => screen.getByRole('button', { name: 'Save' });
const nameInput = () => fieldInput('Name');

const renderLoaded = async () => {
	renderAtStrRoute(<SequenceTargetingReagentDetailPage />);
	await waitFor(() => expect(nameInput()).toHaveValue('MO1-pax6a'), PAGE_LOAD_WAIT);
};

describe('<SequenceTargetingReagentDetailPage />', { timeout: 30000 }, () => {
	beforeEach(() => {
		window.localStorage.removeItem('SequenceTargetingReagentDetailFormSettings');
		[getSequenceTargetingReagent, saveSequenceTargetingReagentDetail, getRows, replaceRows].forEach((stub) =>
			stub.mockReset()
		);
		search.mockReset();
		search.mockResolvedValue({ results: [], totalResults: 0 });
		getSequenceTargetingReagent.mockResolvedValue({ data: { entity: storedStr } });
		saveSequenceTargetingReagentDetail.mockImplementation((str) => Promise.resolve({ data: { entity: str } }));
		getRows.mockResolvedValue({ data: { entities: [] } });
		replaceRows.mockImplementation((path, strId, rows) => Promise.resolve({ data: { entities: rows } }));
	});

	afterEach(() => {
		vi.restoreAllMocks();
	});

	it('reads the STR by the identifier in its route and shows its fields, with nothing pending', async () => {
		await renderLoaded();

		expect(getSequenceTargetingReagent).toHaveBeenCalledWith(IDENTIFIER);
		expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(`Sequence Targeting Reagent: MO1-pax6a`);
		expect(fieldRow('Curie')).toHaveTextContent('AGRKB:105000000000007');
		expect(fieldInput('STR Type')).toHaveValue('SO:0000034');
		expect(fieldRow('STR Type')).toHaveTextContent('morpholino_oligo (SO:0000034)');
		expect(fieldRow('Data Provider')).toHaveTextContent('ZFIN');
		expect(fieldRow('Created By')).toHaveTextContent('ZFIN:CURATOR');
		expect(saveButton()).toBeDisabled();
		expect(screen.queryByText('Pending Edits!')).not.toBeInTheDocument();
	});

	it('marks an edited name as pending, and unmarks it when the name goes back', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.type(nameInput(), 'x');
		expect(within(fieldRow('Name')).getByText('Pending Edits!')).toBeInTheDocument();
		expect(saveButton()).toBeEnabled();

		await user.type(nameInput(), '{Backspace}');
		expect(within(fieldRow('Name')).queryByText('Pending Edits!')).not.toBeInTheDocument();
		expect(saveButton()).toBeDisabled();
	});

	it('saves the STR through the detail endpoint, writing no list, and says so', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.type(nameInput(), 'b');
		await user.click(saveButton());

		await waitFor(() => expect(saveSequenceTargetingReagentDetail).toHaveBeenCalledTimes(1));
		expect(saveSequenceTargetingReagentDetail.mock.calls[0][0]).toEqual(
			expect.objectContaining({ id: storedStr.id, name: 'MO1-pax6ab', taxon: storedStr.taxon })
		);
		expect(replaceRows).not.toHaveBeenCalled();
		expect(await screen.findByText('STR Saved')).toBeInTheDocument();
		await waitFor(() => expect(saveButton()).toBeDisabled());
	});

	it('shows why a rejected save failed beside the field, keeping the edit', async () => {
		const user = userEvent.setup();
		saveSequenceTargetingReagentDetail.mockRejectedValue({
			response: {
				status: 400,
				data: {
					errorMessage: `Could not update SequenceTargetingReagent: [${IDENTIFIER}]`,
					errorMessages: { name: 'Required field is empty' },
				},
			},
		});
		await renderLoaded();

		await user.clear(nameInput());
		await user.click(saveButton());

		expect(await screen.findByText(/Could not update SequenceTargetingReagent/)).toBeInTheDocument();
		expect(within(fieldRow('Name')).getByText('Required field is empty')).toBeInTheDocument();
		expect(nameInput()).toHaveValue('');
		expect(saveButton()).toBeEnabled();
	});

	it('sends a cleared taxon as unset and shows the API reporting it required', async () => {
		const user = userEvent.setup();
		saveSequenceTargetingReagentDetail.mockRejectedValue({
			response: {
				status: 400,
				data: {
					errorMessage: `Could not update SequenceTargetingReagent: [${IDENTIFIER}]`,
					errorMessages: { taxon: 'Required field is empty' },
				},
			},
		});
		await renderLoaded();

		await user.clear(fieldInput('Taxon'));
		await user.click(saveButton());

		await waitFor(() => expect(saveSequenceTargetingReagentDetail).toHaveBeenCalledTimes(1));
		const sent = saveSequenceTargetingReagentDetail.mock.calls[0][0];
		expect(sent.taxon).toBeUndefined();
		expect(sent.name).toEqual('MO1-pax6a');
		expect(await within(fieldRow('Taxon')).findByText('Required field is empty')).toBeInTheDocument();
		expect(saveButton()).toBeEnabled();
	});

	it('saves an STR type picked from the suggestions', async () => {
		const user = userEvent.setup();
		const talen = { curie: 'SO:0000059', name: 'nuclease_binding_site' };
		search.mockResolvedValue({ results: [talen], totalResults: 1 });
		await renderLoaded();

		await pickSuggestionInField('STR Type', 'nuclease', /nuclease_binding_site/);
		expect(within(fieldRow('STR Type')).getByText('Pending Edits!')).toBeInTheDocument();
		await user.click(saveButton());

		await waitFor(() => expect(saveSequenceTargetingReagentDetail).toHaveBeenCalledTimes(1));
		expect(saveSequenceTargetingReagentDetail.mock.calls[0][0].strType).toEqual(talen);
		expect(await screen.findByText('STR Saved')).toBeInTheDocument();
		await waitFor(() => expect(saveButton()).toBeDisabled());
	});

	it('sends a cleared STR type as null, and leaves nothing pending once saved', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.clear(fieldInput('STR Type'));
		await user.click(saveButton());

		await waitFor(() => expect(saveSequenceTargetingReagentDetail).toHaveBeenCalledTimes(1));
		expect(saveSequenceTargetingReagentDetail.mock.calls[0][0].strType).toBeNull();
		expect(await screen.findByText('STR Saved')).toBeInTheDocument();
		await waitFor(() => expect(saveButton()).toBeDisabled());
	});

	it('shows why an STR type was rejected beside the field, keeping the text', async () => {
		const user = userEvent.setup();
		saveSequenceTargetingReagentDetail.mockRejectedValue({
			response: {
				status: 400,
				data: {
					errorMessage: `Could not update SequenceTargetingReagent: [${IDENTIFIER}]`,
					errorMessages: { strType: 'Not a valid entry' },
				},
			},
		});
		await renderLoaded();

		await user.clear(fieldInput('STR Type'));
		await user.type(fieldInput('STR Type'), 'SO:1');
		await user.click(saveButton());

		expect(await within(fieldRow('STR Type')).findByText('Not a valid entry')).toBeInTheDocument();
		expect(saveSequenceTargetingReagentDetail.mock.calls[0][0].strType).toEqual({ curie: 'SO:1' });
		expect(fieldInput('STR Type')).toHaveValue('SO:1');
		expect(saveButton()).toBeEnabled();
	});

	it('opens the create page in a new tab from the New STR button', async () => {
		const user = userEvent.setup();
		const open = vi.spyOn(window, 'open').mockImplementation(() => null);
		await renderLoaded();

		await user.click(screen.getByRole('button', { name: 'New STR' }));

		expect(open).toHaveBeenCalledWith('/sequencetargetingreagent/create', '_blank');
	});

	it('opens the create page for a copy of the STR, by its curie, from the Clone button', async () => {
		const user = userEvent.setup();
		const open = vi.spyOn(window, 'open').mockImplementation(() => null);
		await renderLoaded();

		await user.click(screen.getByRole('button', { name: 'Clone' }));

		expect(open).toHaveBeenCalledWith(
			`/sequencetargetingreagent/create?from=${encodeURIComponent(storedStr.curie)}`,
			'_blank'
		);
	});

	it('says no STR has an identifier the API does not know', async () => {
		getSequenceTargetingReagent.mockResolvedValue({ data: {} });
		renderAtStrRoute(<SequenceTargetingReagentDetailPage />);

		await waitFor(
			() => expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('not found'),
			PAGE_LOAD_WAIT
		);
		expect(screen.getByRole('link', { name: /Back to the/ })).toHaveAttribute('href', '/sequenceTargetingReagents');
		expect(screen.queryByRole('button', { name: 'Save' })).not.toBeInTheDocument();
	});
});
