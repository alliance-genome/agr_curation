import { MemoryRouter } from 'react-router-dom';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { setLocalStorage } from '../../../tools/jest/setupTests';
import { fieldInput } from '../../../tools/jest/detailFieldTestUtils';
import { PAGE_LOAD_WAIT, section, storedStr } from './strDetailTestUtils';

const { getSequenceTargetingReagent, createSequenceTargetingReagent, getRows, replaceRows, search, getUserSettings } =
	vi.hoisted(() => ({
		getSequenceTargetingReagent: vi.fn(),
		createSequenceTargetingReagent: vi.fn(),
		getRows: vi.fn(),
		replaceRows: vi.fn(),
		search: vi.fn(),
		getUserSettings: vi.fn(),
	}));

vi.mock('../../../service/SequenceTargetingReagentService', async () =>
	(await import('./strDetailTestUtils')).mockStrService({ getSequenceTargetingReagent, createSequenceTargetingReagent })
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
vi.mock('../../../service/PersonSettingsService', () => ({
	PersonSettingsService: class {
		getUserSettings = getUserSettings;
	},
}));
vi.mock('../../../service/useControlledVocabularyService');
vi.mock('../../../service/useVocabularyTermSetService');

const { termSetTermsFor } = await import('../../../service/__mocks__/useVocabularyTermSetService');
const SequenceTargetingReagentCreatePage = (await import('../SequenceTargetingReagentCreatePage')).default;

const NEW_ID = 4242;
const [TARGETS] = termSetTermsFor('str_gene_relation');
const [NOTE_TYPE] = termSetTermsFor('str_note_type');
const PAX6A = {
	type: 'Gene',
	id: 32,
	primaryExternalId: 'ZFIN:ZDB-GENE-1',
	geneSymbol: { displayText: 'pax6a', formatText: 'pax6a' },
};
const AUDIT = { dateCreated: '2026-10-23T00:00:00Z', createdBy: { uniqueId: 'ZFIN:CURATOR' } };

// The source STR's lists, as the API returns them, by path.
const SOURCE_LISTS = {
	synonyms: ['pax6a-MO1'],
	secondaryids: ['ZFIN:ZDB-MRPHLNO-OLD'],
	crossreferences: [
		{
			...AUDIT,
			id: 61,
			referencedCurie: 'ZFIN:ZDB-MRPHLNO-041217-5',
			displayName: 'MO1-pax6a',
			resourceDescriptorPage: { id: 5, name: 'default', resourceDescriptor: { id: 4, prefix: 'ZFIN' } },
			internal: false,
			obsolete: false,
		},
	],
	geneassociations: [
		{
			...AUDIT,
			id: 71,
			relation: TARGETS,
			sequenceTargetingReagentGeneAssociationObject: PAX6A,
			evidence: [],
			internal: false,
			obsolete: false,
		},
	],
	relatednotes: [
		{
			...AUDIT,
			id: 81,
			noteType: NOTE_TYPE,
			freeText: 'Injected at 2 ng',
			references: [],
			internal: false,
			obsolete: false,
		},
	],
	references: [{ id: 91, curie: 'AGRKB:101000000000091' }],
};

const renderCopyOf = (identifier) =>
	renderWithClient(
		<MemoryRouter initialEntries={[`/sequencetargetingreagent/create?from=${encodeURIComponent(identifier)}`]}>
			<SequenceTargetingReagentCreatePage />
		</MemoryRouter>
	);

const renderFilledIn = async () => {
	renderCopyOf(storedStr.curie);
	await waitFor(() => expect(fieldInput('Name')).toHaveValue('MO1-pax6a'), PAGE_LOAD_WAIT);
	await waitFor(() => expect(screen.queryByText('Loading STR to clone...')).not.toBeInTheDocument(), PAGE_LOAD_WAIT);
};

const saveAndAddAnother = async (user) => {
	await user.click(screen.getByRole('button', { name: 'Save & Add Another' }));
	await waitFor(() => expect(createSequenceTargetingReagent).toHaveBeenCalledTimes(1));
};

describe('<SequenceTargetingReagentCreatePage /> copying an STR', { timeout: 60000 }, () => {
	beforeEach(() => {
		window.localStorage.removeItem('SequenceTargetingReagentCreateFormSettings');
		[
			getSequenceTargetingReagent,
			createSequenceTargetingReagent,
			getRows,
			replaceRows,
			search,
			getUserSettings,
		].forEach((stub) => stub.mockReset());
		getSequenceTargetingReagent.mockResolvedValue({
			data: { entity: { ...storedStr, internal: true, obsolete: true } },
		});
		createSequenceTargetingReagent.mockImplementation((str) =>
			Promise.resolve({ data: { entity: { ...str, id: NEW_ID, curie: 'AGRKB:112000000000042' } } })
		);
		getRows.mockImplementation((path) => Promise.resolve({ data: { entities: structuredClone(SOURCE_LISTS[path]) } }));
		replaceRows.mockImplementation((path, strId, rows) => Promise.resolve({ data: { entities: rows } }));
		search.mockResolvedValue({ results: [], totalResults: 0 });
		getUserSettings.mockResolvedValue({ entity: null });
	});

	it('creates a new STR with every field of the source, but not its ids, data provider or obsolete flag', async () => {
		const user = userEvent.setup();
		await renderFilledIn();

		expect(getSequenceTargetingReagent).toHaveBeenCalledWith(storedStr.curie);
		await saveAndAddAnother(user);

		expect(createSequenceTargetingReagent.mock.calls[0]).toEqual([
			{
				type: 'SequenceTargetingReagent',
				name: storedStr.name,
				strType: storedStr.strType,
				taxon: storedStr.taxon,
				internal: true,
				obsolete: false,
			},
		]);
	});

	it("writes copies of every list to the new STR, leaving the source's own rows alone", async () => {
		const user = userEvent.setup();
		await renderFilledIn();

		expect(within(section('Targeted Genes')).getByRole('table')).toBeInTheDocument();
		await saveAndAddAnother(user);
		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(Object.keys(SOURCE_LISTS).length), PAGE_LOAD_WAIT);

		expect(replaceRows.mock.calls.every(([, strId]) => strId === NEW_ID)).toBe(true);
		const written = Object.fromEntries(replaceRows.mock.calls.map(([path, , rows]) => [path, rows]));
		expect(written.synonyms).toEqual(SOURCE_LISTS.synonyms);
		expect(written.secondaryids).toEqual(SOURCE_LISTS.secondaryids);
		expect(written.references).toEqual([expect.objectContaining({ curie: 'AGRKB:101000000000091' })]);
		expect(written.crossreferences).toEqual([
			expect.objectContaining({ referencedCurie: 'ZFIN:ZDB-MRPHLNO-041217-5', displayName: 'MO1-pax6a' }),
		]);
		expect(written.geneassociations).toEqual([
			expect.objectContaining({
				relation: TARGETS,
				sequenceTargetingReagentGeneAssociationObject: expect.objectContaining({ id: PAX6A.id }),
			}),
		]);
		expect(written.relatednotes).toEqual([
			expect.objectContaining({ noteType: NOTE_TYPE, freeText: 'Injected at 2 ng' }),
		]);
		[written.crossreferences, written.geneassociations, written.relatednotes].forEach(([row]) => {
			expect(row).not.toHaveProperty('id');
			expect(row).not.toHaveProperty('dateCreated');
		});
	});

	it('leaves hidden fields and lists empty', async () => {
		const toggleable = ['STR Type', 'Synonyms', 'Secondary IDs', 'Internal'];
		setLocalStorage('SequenceTargetingReagentCreateFormSettings', {
			selectedFormFields: ['Secondary IDs', 'Internal'],
			orderedFormFields: toggleable,
			formSettingsKeyName: 'SequenceTargetingReagentCreateFormSettings',
		});
		const user = userEvent.setup();
		await renderFilledIn();
		await saveAndAddAnother(user);

		await waitFor(() => expect(replaceRows).toHaveBeenCalledWith('secondaryids', NEW_ID, SOURCE_LISTS.secondaryids));
		expect(createSequenceTargetingReagent.mock.calls[0][0].strType).toBeNull();
		expect(getRows.mock.calls.map(([path]) => path)).not.toContain('synonyms');
		expect(replaceRows.mock.calls.map(([path]) => path)).not.toContain('synonyms');
	});

	it('copies nothing into a section the saved settings hide, even when they arrive after the STR', async () => {
		let answerSettings;
		getUserSettings.mockReturnValue(new Promise((resolve) => (answerSettings = resolve)));
		const user = userEvent.setup();
		renderCopyOf(storedStr.curie);
		await waitFor(() => expect(getSequenceTargetingReagent).toHaveBeenCalled());
		expect(await screen.findByText('Loading STR to clone...')).toBeInTheDocument();
		expect(getRows).not.toHaveBeenCalled();

		answerSettings({
			entity: {
				settingsMap: {
					selectedFormFields: ['Secondary IDs'],
					orderedFormFields: ['Synonyms', 'Secondary IDs'],
				},
			},
		});
		await waitFor(() => expect(fieldInput('Name')).toHaveValue('MO1-pax6a'), PAGE_LOAD_WAIT);
		await waitFor(() => expect(screen.queryByText('Loading STR to clone...')).not.toBeInTheDocument());
		await saveAndAddAnother(user);

		await waitFor(() => expect(replaceRows).toHaveBeenCalledWith('secondaryids', NEW_ID, SOURCE_LISTS.secondaryids));
		expect(getRows.mock.calls.map(([path]) => path)).not.toContain('synonyms');
		expect(replaceRows.mock.calls.map(([path]) => path)).not.toContain('synonyms');
	});

	it('copies the STR when the saved settings cannot be loaded', async () => {
		getUserSettings.mockRejectedValue({ response: { status: 500, data: {} } });
		await renderFilledIn();

		expect(within(section('Synonyms')).getByRole('table')).toBeInTheDocument();
	});

	it('reports a list that cannot be loaded, and copies the rest', async () => {
		getRows.mockImplementation((path) =>
			path === 'synonyms'
				? Promise.reject({ response: { status: 500, data: { errorMessage: 'Synonyms unavailable' } } })
				: Promise.resolve({ data: { entities: structuredClone(SOURCE_LISTS[path]) } })
		);
		await renderFilledIn();

		expect(await screen.findByText('Synonyms not copied:')).toBeInTheDocument();
		expect(screen.getByText('Synonyms unavailable')).toBeInTheDocument();
		expect(within(section('Synonyms')).queryByRole('table')).not.toBeInTheDocument();
		expect(within(section('Secondary IDs')).getByRole('table')).toBeInTheDocument();
	});

	it('reports an identifier no STR has, and leaves the form empty', async () => {
		getSequenceTargetingReagent.mockResolvedValue({ data: { entity: null } });
		renderCopyOf('ZFIN:NONE');

		expect(await screen.findByText('STR ZFIN:NONE not copied:')).toBeInTheDocument();
		expect(fieldInput('Name')).toHaveValue('');
		expect(getRows).not.toHaveBeenCalled();
	});

	it('starts blank after Clear, without copying the source again', async () => {
		const user = userEvent.setup();
		await renderFilledIn();

		// The lists' column filters have Clear buttons too; the page's own is beside Cancel.
		const pageButtons = within(screen.getByRole('button', { name: 'Cancel' }).parentElement);
		await user.click(pageButtons.getByRole('button', { name: 'Clear' }));

		await waitFor(() => expect(fieldInput('Name')).toHaveValue(''));
		expect(within(section('Synonyms')).queryByRole('table')).not.toBeInTheDocument();
		expect(getSequenceTargetingReagent).toHaveBeenCalledTimes(1);
	});
});
