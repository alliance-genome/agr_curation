import { MemoryRouter } from 'react-router-dom';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { setLocalStorage } from '../../../tools/jest/setupTests';
import { fieldInput, fieldRow, pickSuggestionInField } from '../../../tools/jest/detailFieldTestUtils';
import { SUCCESS_HOLD_MS } from '../../../hooks/useSaveProgress';
import { pickSuggestionInColumn, selectInColumn } from '../../allelesPage/__tests__/alleleFormTestUtils';
import { STR_SUB_RESOURCES } from '../constants';
import { PAGE_LOAD_WAIT, section } from './strDetailTestUtils';

const { createSequenceTargetingReagent, saveSequenceTargetingReagentDetail, replaceRows, search, navigate } =
	vi.hoisted(() => ({
		createSequenceTargetingReagent: vi.fn(),
		saveSequenceTargetingReagentDetail: vi.fn(),
		replaceRows: vi.fn(),
		search: vi.fn(),
		navigate: vi.fn(),
	}));

vi.mock('../../../service/SequenceTargetingReagentService', async () =>
	(await import('./strDetailTestUtils')).mockStrService({
		createSequenceTargetingReagent,
		saveSequenceTargetingReagentDetail,
	})
);
vi.mock('../../../service/SequenceTargetingReagentSubResourceService', async () =>
	(await import('./strDetailTestUtils')).mockStrSubResourceService({ replaceRows })
);
vi.mock('../../../service/SearchService', async () =>
	(await import('../../allelesPage/__tests__/alleleServiceMocks')).mockSearchService({ search })
);
vi.mock('../../../service/ResourceDescriptorService', async () =>
	(await import('../../genesPage/__tests__/geneServiceMocks')).mockResourceDescriptorService()
);
vi.mock('../../../service/useControlledVocabularyService');
vi.mock('../../../service/useVocabularyTermSetService');
vi.mock('react-router-dom', async (importOriginal) => ({
	...(await importOriginal()),
	useNavigate: () => navigate,
}));

const { termSetTermsFor } = await import('../../../service/__mocks__/useVocabularyTermSetService');
const SequenceTargetingReagentCreatePage = (await import('../SequenceTargetingReagentCreatePage')).default;

// A save that succeeds holds its progress on screen before the page moves on.
const NAVIGATION_WAIT = { timeout: SUCCESS_HOLD_MS + 2000 };

const GENE_FIELD = 'sequenceTargetingReagentGeneAssociationObject';
const [TARGETS] = termSetTermsFor('str_gene_relation');
const ZEBRAFISH = { id: 9, curie: 'NCBITaxon:7955', name: 'Danio rerio' };
const MORPHOLINO = { id: 10, curie: 'SO:0000034', name: 'morpholino_oligo' };
const PAX6B = {
	type: 'Gene',
	id: 32,
	primaryExternalId: 'ZFIN:ZDB-GENE-2',
	geneSymbol: { displayText: 'pax6b', formatText: 'pax6b' },
};
const SUGGESTIONS = { ncbitaxonterm: [ZEBRAFISH], soterm: [MORPHOLINO], gene: [PAX6B] };

const CREATED_IDS = {
	id: 4242,
	curie: 'AGRKB:112000000000042',
	dataProvider: { abbreviation: 'ZFIN' },
	createdBy: { uniqueId: 'ZFIN:CURATOR' },
};
const DETAIL_PATH = '/sequencetargetingreagent/AGRKB:112000000000042';

const renderPage = () =>
	renderWithClient(
		<MemoryRouter>
			<SequenceTargetingReagentCreatePage />
		</MemoryRouter>
	);

const saveOverlay = () => screen.queryByRole('status', { name: 'Save progress' });
const heading = (name) => screen.queryByRole('heading', { name });
const button = (name) => screen.getByRole('button', { name });

const fillRequiredFields = async (user) => {
	await user.type(fieldInput('Name'), 'MO9-pax6b');
	await pickSuggestionInField('Taxon', 'Danio', /Danio rerio/);
};

const addSynonym = async (user, synonym) => {
	await user.click(button('Add Synonym'));
	await user.type(within(section('Synonyms')).getAllByRole('textbox')[0], synonym);
};

describe('<SequenceTargetingReagentCreatePage />', { timeout: 60000 }, () => {
	beforeEach(() => {
		window.localStorage.removeItem('SequenceTargetingReagentCreateFormSettings');
		[createSequenceTargetingReagent, saveSequenceTargetingReagentDetail, replaceRows, search, navigate].forEach(
			(stub) => stub.mockReset()
		);
		createSequenceTargetingReagent.mockImplementation((str) =>
			Promise.resolve({ data: { entity: { ...str, ...CREATED_IDS } } })
		);
		saveSequenceTargetingReagentDetail.mockImplementation((str) => Promise.resolve({ data: { entity: str } }));
		replaceRows.mockImplementation((path, strId, rows) => Promise.resolve({ data: { entities: rows } }));
		search.mockImplementation((endpoint) =>
			Promise.resolve({ results: SUGGESTIONS[endpoint] ?? [], totalResults: SUGGESTIONS[endpoint]?.length ?? 0 })
		);
	});

	afterEach(() => {
		vi.restoreAllMocks();
	});

	it('shows the fields a curator fills in, without those the server assigns', () => {
		renderPage();

		expect(heading('Add STR')).toBeInTheDocument();
		[
			'Name',
			'STR Type',
			'Synonyms',
			'Secondary IDs',
			'Cross References',
			'Taxon',
			'Targeted Genes',
			'Related Notes',
			'References',
			'Internal',
		].forEach((name) => expect(heading(name)).toBeInTheDocument());
		[
			'Curie',
			'Primary External ID',
			'MOD Internal ID',
			'Data Provider',
			'Updated By',
			'Date Updated',
			'Created By',
			'Date Created',
			'Obsolete',
		].forEach((name) => expect(heading(name)).not.toBeInTheDocument());
		['Clear', 'Cancel', 'Save & Close', 'Save & Add Another', 'Show all fields'].forEach((name) =>
			expect(button(name)).toBeInTheDocument()
		);
		expect(screen.queryByRole('button', { name: 'Save Synonyms' })).not.toBeInTheDocument();
	});

	it('creates the STR from its fields and opens its detail page', async () => {
		const user = userEvent.setup();
		renderPage();

		await fillRequiredFields(user);
		await pickSuggestionInField('STR Type', 'morpholino', /morpholino_oligo/);
		await user.click(button('Save & Close'));

		expect(await screen.findByText('STR AGRKB:112000000000042 created')).toBeInTheDocument();
		expect(createSequenceTargetingReagent.mock.calls).toEqual([
			[
				{
					type: 'SequenceTargetingReagent',
					name: 'MO9-pax6b',
					strType: MORPHOLINO,
					taxon: ZEBRAFISH,
					internal: false,
					obsolete: false,
				},
			],
		]);
		expect(replaceRows).not.toHaveBeenCalled();
		await waitFor(() => expect(navigate).toHaveBeenCalledWith(DETAIL_PATH), NAVIGATION_WAIT);
	});

	it('returns to the table when the created STR has no identifier to open it by', async () => {
		const user = userEvent.setup();
		createSequenceTargetingReagent.mockImplementation((str) =>
			Promise.resolve({ data: { entity: { ...str, id: CREATED_IDS.id } } })
		);
		renderPage();

		await fillRequiredFields(user);
		await user.click(button('Save & Close'));

		expect(await screen.findByText('STR MO9-pax6b created')).toBeInTheDocument();
		await waitFor(() => expect(navigate).toHaveBeenCalledWith('/sequenceTargetingReagents'), NAVIGATION_WAIT);
	});

	it('shows the missing fields the API reports, and writes no list', async () => {
		const user = userEvent.setup();
		createSequenceTargetingReagent.mockRejectedValue({
			response: {
				status: 400,
				data: {
					errorMessage: 'Could not create SequenceTargetingReagent',
					errorMessages: { name: 'Required field is empty', taxon: 'Required field is empty' },
				},
			},
		});
		renderPage();

		await addSynonym(user, 'pax6b-MO9');
		await user.click(button('Save & Close'));

		expect(await screen.findByText('Could not create SequenceTargetingReagent')).toBeInTheDocument();
		['Name', 'Taxon'].forEach((name) =>
			expect(within(fieldRow(name)).getByText('Required field is empty')).toBeInTheDocument()
		);
		expect(createSequenceTargetingReagent.mock.calls[0][0].taxon).toBeUndefined();
		expect(replaceRows).not.toHaveBeenCalled();
		expect(navigate).not.toHaveBeenCalled();
	});

	it("writes each list filled in to the new STR's id", async () => {
		const user = userEvent.setup();
		renderPage();

		await fillRequiredFields(user);
		await addSynonym(user, 'pax6b-MO9');
		await user.click(button('Add Targeted Gene'));
		selectInColumn(section('Targeted Genes'), 'Relation', TARGETS.name, 0);
		await pickSuggestionInColumn(section('Targeted Genes'), 'Targeted Gene', 'pax6b', /pax6b/, 0);
		await user.click(button('Save & Close'));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2), PAGE_LOAD_WAIT);
		expect(replaceRows).toHaveBeenCalledWith('synonyms', CREATED_IDS.id, ['pax6b-MO9']);
		expect(replaceRows).toHaveBeenCalledWith('geneassociations', CREATED_IDS.id, [
			expect.objectContaining({ relation: TARGETS, [GENE_FIELD]: expect.objectContaining({ id: PAX6B.id }) }),
		]);
		await waitFor(() => expect(navigate).toHaveBeenCalledWith(DETAIL_PATH), NAVIGATION_WAIT);
	});

	it('stays on the page when a list fails, and saving again updates the STR rather than creating another', async () => {
		const user = userEvent.setup();
		replaceRows.mockRejectedValueOnce({
			response: { status: 400, data: { errorMessage: 'Could not update synonyms' } },
		});
		renderPage();

		await fillRequiredFields(user);
		await addSynonym(user, 'pax6b-MO9');
		await user.click(button('Save & Close'));

		expect(await screen.findByText(/STR AGRKB:112000000000042 was created/)).toBeInTheDocument();
		expect(navigate).not.toHaveBeenCalled();

		await waitFor(() => expect(button('Save & Close')).toBeEnabled());
		await user.click(button('Save & Close'));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2));
		expect(saveSequenceTargetingReagentDetail).toHaveBeenCalledTimes(1);
		expect(saveSequenceTargetingReagentDetail.mock.calls[0][0].id).toBe(CREATED_IDS.id);
		expect(createSequenceTargetingReagent).toHaveBeenCalledTimes(1);
		await waitFor(() => expect(navigate).toHaveBeenCalledWith(DETAIL_PATH), NAVIGATION_WAIT);
	});

	it('starts the next STR from the saved values and rows, without its ids, on Save & Add Another', async () => {
		const user = userEvent.setup();
		renderPage();

		await fillRequiredFields(user);
		await addSynonym(user, 'pax6b-MO9');
		await user.click(button('Save & Add Another'));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(1));
		await waitFor(() => expect(button('Save & Add Another')).toBeEnabled());
		expect(navigate).not.toHaveBeenCalled();

		await user.type(fieldInput('Name'), '2');
		await user.click(button('Save & Add Another'));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2));
		expect(createSequenceTargetingReagent.mock.calls[1]).toEqual([
			{
				type: 'SequenceTargetingReagent',
				name: 'MO9-pax6b2',
				strType: null,
				taxon: ZEBRAFISH,
				internal: false,
				obsolete: false,
			},
		]);
		expect(replaceRows.mock.calls[1]).toEqual(['synonyms', CREATED_IDS.id, ['pax6b-MO9']]);
		expect(saveSequenceTargetingReagentDetail).not.toHaveBeenCalled();
	});

	it('closes the save overlay and empties the lists when they cannot be copied for the next STR', async () => {
		vi.spyOn(STR_SUB_RESOURCES.synonyms, 'buildCopies').mockRejectedValue(new Error('Copy failed'));
		const user = userEvent.setup();
		renderPage();

		await fillRequiredFields(user);
		await addSynonym(user, 'pax6b-MO9');
		await user.click(button('Save & Add Another'));

		expect(await screen.findByText('Copy failed')).toBeInTheDocument();
		expect(saveOverlay()).toBeInTheDocument();
		await waitFor(() => expect(saveOverlay()).not.toBeInTheDocument(), NAVIGATION_WAIT);
		expect(within(section('Synonyms')).queryByRole('table')).not.toBeInTheDocument();
		expect(fieldInput('Name')).toHaveValue('MO9-pax6b');
	});

	it('closes the save overlay and says so when the reply to a create holds no STR', async () => {
		createSequenceTargetingReagent.mockResolvedValue({ data: {} });
		const user = userEvent.setup();
		renderPage();

		await fillRequiredFields(user);
		await user.click(button('Save & Close'));

		expect(await screen.findByText(/The server did not return the STR/)).toBeInTheDocument();
		expect(saveOverlay()).toBeInTheDocument();
		await waitFor(() => expect(saveOverlay()).not.toBeInTheDocument(), NAVIGATION_WAIT);
		expect(navigate).not.toHaveBeenCalled();
	});

	it('leaves the value of a hidden field behind on Save & Add Another', async () => {
		const toggleable = ['STR Type', 'Synonyms', 'Secondary IDs', 'Internal'];
		setLocalStorage('SequenceTargetingReagentCreateFormSettings', {
			selectedFormFields: toggleable.filter((field) => field !== 'STR Type'),
			orderedFormFields: toggleable,
			formSettingsKeyName: 'SequenceTargetingReagentCreateFormSettings',
		});
		createSequenceTargetingReagent.mockImplementation((str) =>
			Promise.resolve({ data: { entity: { ...str, ...CREATED_IDS, strType: MORPHOLINO } } })
		);
		const user = userEvent.setup();
		renderPage();

		await waitFor(() => expect(heading('STR Type')).not.toBeInTheDocument());
		expect(heading('Name')).toBeInTheDocument();
		await fillRequiredFields(user);
		await user.click(button('Save & Add Another'));
		await waitFor(() => expect(createSequenceTargetingReagent).toHaveBeenCalledTimes(1));
		await waitFor(() => expect(button('Save & Add Another')).toBeEnabled());
		await user.click(button('Save & Add Another'));

		await waitFor(() => expect(createSequenceTargetingReagent).toHaveBeenCalledTimes(2));
		expect(createSequenceTargetingReagent.mock.calls[1][0].strType).toBeNull();
	});

	it('empties the fields and lists on Clear', async () => {
		const user = userEvent.setup();
		renderPage();

		await fillRequiredFields(user);
		await addSynonym(user, 'pax6b-MO9');
		await user.click(button('Clear'));

		await waitFor(() => expect(fieldInput('Name')).toHaveValue(''));
		expect(fieldInput('Taxon')).toHaveValue('');
		expect(within(section('Synonyms')).queryByRole('table')).not.toBeInTheDocument();
	});

	it('returns to the STR table on Cancel', async () => {
		const user = userEvent.setup();
		renderPage();

		await user.click(button('Cancel'));

		expect(navigate).toHaveBeenCalledWith('/sequenceTargetingReagents');
		expect(createSequenceTargetingReagent).not.toHaveBeenCalled();
	});
});
