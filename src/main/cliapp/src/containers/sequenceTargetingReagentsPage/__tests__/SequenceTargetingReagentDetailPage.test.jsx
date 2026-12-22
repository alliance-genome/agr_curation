import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { fieldInput, fieldRow } from '../../../tools/jest/detailFieldTestUtils';
import { IDENTIFIER, PAGE_LOAD_WAIT, renderAtStrRoute, storedStr } from './strDetailTestUtils';

const { getSequenceTargetingReagent, saveSequenceTargetingReagentDetail, getRows, replaceRows } = vi.hoisted(() => ({
	getSequenceTargetingReagent: vi.fn(),
	saveSequenceTargetingReagentDetail: vi.fn(),
	getRows: vi.fn(),
	replaceRows: vi.fn(),
}));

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
	(await import('../../allelesPage/__tests__/alleleServiceMocks')).mockSearchService()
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
		getSequenceTargetingReagent.mockResolvedValue({ data: { entity: storedStr } });
		saveSequenceTargetingReagentDetail.mockImplementation((str) => Promise.resolve({ data: { entity: str } }));
		getRows.mockResolvedValue({ data: { entities: [] } });
		replaceRows.mockImplementation((path, strId, rows) => Promise.resolve({ data: { entities: rows } }));
	});

	it('reads the STR by the identifier in its route and shows its fields, with nothing pending', async () => {
		await renderLoaded();

		expect(getSequenceTargetingReagent).toHaveBeenCalledWith(IDENTIFIER);
		expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(`Sequence Targeting Reagent: MO1-pax6a`);
		expect(fieldRow('Curie')).toHaveTextContent('AGRKB:105000000000007');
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
