import { MemoryRouter } from 'react-router-dom';
import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import {
	getCellByHeader,
	pickSuggestionInColumn,
	selectInColumn,
	typeInColumn,
} from '../../allelesPage/__tests__/alleleFormTestUtils';

const { getAGM, createAGM, saveAGMDetail, navigate, getRows, replaceRows } = vi.hoisted(() => ({
	getAGM: vi.fn(),
	createAGM: vi.fn(),
	saveAGMDetail: vi.fn(),
	navigate: vi.fn(),
	getRows: vi.fn(),
	replaceRows: vi.fn(),
}));

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/AffectedGenomicModelService', () => ({
	AffectedGenomicModelService: class {
		getAGM = getAGM;
		createAGM = createAGM;
		saveAGMDetail = saveAGMDetail;
	},
}));
vi.mock('../../../service/AgmSubResourceService', async () =>
	(await import('./agmServiceMocks')).mockAgmSubResourceService({ getRows, replaceRows })
);
// The STR autosuggest finds one STR for any query.
vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = vi.fn(() =>
			Promise.resolve({
				results: [{ id: 21, name: 'MO1-bmpr1ab', primaryExternalId: 'ZFIN:ZDB-MRPHLNO-1' }],
				totalResults: 1,
			})
		);
		find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));
vi.mock('../../../service/useVocabularyTermSetService', () => ({
	useVocabularyTermSetService: () => [{ id: 1, name: 'contains' }],
}));
vi.mock('react-router-dom', async (importOriginal) => ({
	...(await importOriginal()),
	useNavigate: () => navigate,
}));

const AffectedGenomicModelCreatePage = (await import('../AffectedGenomicModelCreatePage')).default;

// Each wait follows a stubbed call through a full render of the page, which can outlast the default under load.
const PAGE_LOAD_WAIT = { timeout: 5000 };

const createdAgm = {
	id: 4343,
	curie: 'AGRKB:108000000000002',
	type: 'AffectedGenomicModel',
	taxon: { id: 9, curie: 'NCBITaxon:6239' },
	subtype: { id: 3, name: 'strain' },
	internal: false,
	obsolete: false,
};

const sourceAgm = { ...createdAgm, id: 4242, curie: 'AGRKB:108000000000001' };

const renderPage = (path = '/agm/create') =>
	renderWithClient(
		<MemoryRouter initialEntries={[path]}>
			<AffectedGenomicModelCreatePage />
		</MemoryRouter>
	);

const button = (name) => screen.getByRole('button', { name });
const section = (name) => screen.getByRole('heading', { name }).closest('.grid').parentElement;
const rowsOf = (name) => within(section(name)).queryAllByRole('row').slice(1);

const STR_FIELD = 'agmSequenceTargetingReagentAssociationObject';
const strSection = () => section('AGM STR Associations');
const strRows = () => strSection().querySelectorAll('tbody tr');

const addSecondaryId = async (user, secondaryId) => {
	await user.click(button('Add Secondary ID'));
	await waitFor(() => expect(rowsOf('Secondary IDs')).toHaveLength(1));
	fireEvent.change(rowsOf('Secondary IDs')[0].querySelector('input'), { target: { value: secondaryId } });
	// Lets the edit reach the list before it is saved.
	await act(async () => {
		await new Promise((resolve) => setTimeout(resolve, 0));
	});
};

describe('<AffectedGenomicModelCreatePage /> lists', { timeout: 30000 }, () => {
	beforeEach(() => {
		[getAGM, createAGM, saveAGMDetail, navigate, getRows, replaceRows].forEach((stub) => stub.mockReset());
		createAGM.mockResolvedValue({ data: { entity: createdAgm } });
		saveAGMDetail.mockResolvedValue({ data: { entity: createdAgm } });
		getRows.mockResolvedValue({ data: { entities: [] } });
		replaceRows.mockImplementation((path, agmId, rows) => Promise.resolve({ data: { entities: rows } }));
		window.localStorage.removeItem('AGMCreateFormSettings');
	});

	it('creates the AGM without its lists, then writes each edited list to it', async () => {
		const user = userEvent.setup();
		renderPage();

		await addSecondaryId(user, 'ZFIN:ZDB-FISH-9');
		await user.click(button('Save & Close'));

		await waitFor(() =>
			expect(replaceRows).toHaveBeenCalledWith('secondaryids', createdAgm.id, [
				expect.objectContaining({ secondaryId: 'ZFIN:ZDB-FISH-9' }),
			])
		);
		expect(createAGM.mock.calls[0][0]).not.toHaveProperty('agmSecondaryIds');
		await waitFor(() => expect(navigate).toHaveBeenCalledWith('/agm/AGRKB:108000000000002'), PAGE_LOAD_WAIT);
	});

	it('keeps a created AGM whose list fails, and updates it rather than creating another on the next save', async () => {
		const user = userEvent.setup();
		replaceRows.mockRejectedValueOnce({ response: { data: { errorMessage: 'Could not update Secondary IDs' } } });
		renderPage();

		await addSecondaryId(user, 'ZFIN:ZDB-FISH-9');
		await user.click(button('Save & Close'));

		expect(await screen.findByText(/AGM AGRKB:108000000000002 was created/, {}, PAGE_LOAD_WAIT)).toBeInTheDocument();
		expect(navigate).not.toHaveBeenCalled();

		await user.click(button('Save & Close'));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2), PAGE_LOAD_WAIT);
		expect(createAGM).toHaveBeenCalledTimes(1);
		expect(saveAGMDetail).toHaveBeenCalledWith(expect.objectContaining({ id: createdAgm.id }));
		await waitFor(() => expect(navigate).toHaveBeenCalled(), PAGE_LOAD_WAIT);
	});

	it('starts the next AGM with copies of the saved synonyms, but no secondary IDs, on Save & Add Another', async () => {
		const user = userEvent.setup();
		replaceRows.mockImplementation((path, agmId, rows) =>
			Promise.resolve({ data: { entities: rows.map((row, index) => ({ ...row, id: 100 + index })) } })
		);
		renderPage();

		await user.click(button('Add Synonym'));
		await waitFor(() => expect(rowsOf('Synonyms')).toHaveLength(1));
		await addSecondaryId(user, 'ZFIN:ZDB-FISH-9');
		await user.click(button('Save & Add Another'));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2), PAGE_LOAD_WAIT);
		await waitFor(() => expect(rowsOf('Secondary IDs')).toHaveLength(0), PAGE_LOAD_WAIT);
		expect(rowsOf('Synonyms')).toHaveLength(1);

		replaceRows.mockClear();
		await user.click(button('Save & Add Another'));

		await waitFor(
			() => expect(replaceRows).toHaveBeenCalledWith('synonyms', createdAgm.id, expect.any(Array)),
			PAGE_LOAD_WAIT
		);
		const [copied] = replaceRows.mock.calls.find(([path]) => path === 'synonyms')[2];
		expect(copied).not.toHaveProperty('id');
		expect(replaceRows).not.toHaveBeenCalledWith('secondaryids', expect.anything(), expect.anything());
	});

	it('saves an STR association added on create once the AGM exists', async () => {
		const user = userEvent.setup();
		renderPage();

		await user.click(button('Add STR Association'));
		await waitFor(() => expect(strRows()).toHaveLength(1));
		selectInColumn(strSection(), 'Relation', 'contains', 0);
		await pickSuggestionInColumn(strSection(), 'STR', 'MO1', 'MO1-bmpr1ab (ZFIN:ZDB-MRPHLNO-1)', 0);
		await user.click(button('Save & Close'));

		await waitFor(() =>
			expect(replaceRows).toHaveBeenCalledWith('strassociations', createdAgm.id, [
				{
					relation: { id: 1, name: 'contains' },
					[STR_FIELD]: expect.objectContaining({ id: 21 }),
					internal: false,
					obsolete: false,
				},
			])
		);
	});

	it('flags an STR only typed, keeping the created AGM', async () => {
		const user = userEvent.setup();
		renderPage();

		await user.click(button('Add STR Association'));
		await waitFor(() => expect(strRows()).toHaveLength(1));
		typeInColumn(strSection(), 'STR', 'typed-str', 0);
		await user.click(button('Save & Close'));

		await waitFor(
			() => expect(getCellByHeader(strSection(), 'STR', 0).textContent).toContain('Select from the autosuggest'),
			PAGE_LOAD_WAIT
		);
		expect(createAGM).toHaveBeenCalledTimes(1);
		expect(replaceRows).not.toHaveBeenCalledWith('strassociations', expect.anything(), expect.anything());
		expect(navigate).not.toHaveBeenCalled();
	});

	it("copies the cloned AGM's STR associations as new rows", async () => {
		getAGM.mockResolvedValue({ data: { entity: sourceAgm } });
		getRows.mockImplementation((path) =>
			Promise.resolve({
				data: {
					entities:
						path === 'strassociations'
							? [
									{
										id: 11,
										relation: { id: 1, name: 'contains' },
										[STR_FIELD]: { id: 21, name: 'MO1-bmpr1ab', primaryExternalId: 'ZFIN:ZDB-MRPHLNO-1' },
										internal: false,
										obsolete: false,
										createdBy: { uniqueId: 'ZFIN:CURATOR' },
										dateCreated: '2015-08-31T22:00:00Z',
									},
								]
							: [],
				},
			})
		);
		renderPage(`/agm/create?from=${encodeURIComponent(sourceAgm.curie)}`);

		await waitFor(() => expect(strRows()).toHaveLength(1), PAGE_LOAD_WAIT);
		expect(getRows).toHaveBeenCalledWith('strassociations', sourceAgm.id);

		await userEvent.setup().click(button('Save & Close'));

		await waitFor(() =>
			expect(replaceRows).toHaveBeenCalledWith('strassociations', createdAgm.id, [
				{
					relation: { id: 1, name: 'contains' },
					[STR_FIELD]: expect.objectContaining({ id: 21 }),
					internal: false,
					obsolete: false,
				},
			])
		);
	});

	it("copies the cloned AGM's synonyms as new rows, but not its secondary IDs", async () => {
		getAGM.mockResolvedValue({ data: { entity: sourceAgm } });
		getRows.mockImplementation((path) =>
			Promise.resolve({
				data: {
					entities:
						path === 'synonyms'
							? [{ id: 21, displayText: 'AB-syn', formatText: 'AB-syn', nameType: { name: 'systematic_name' } }]
							: [{ id: 31, secondaryId: 'ZFIN:ZDB-FISH-1' }],
				},
			})
		);
		renderPage(`/agm/create?from=${encodeURIComponent(sourceAgm.curie)}`);

		await waitFor(() => expect(rowsOf('Synonyms')).toHaveLength(1), PAGE_LOAD_WAIT);
		expect(getRows).toHaveBeenCalledWith('synonyms', sourceAgm.id);
		expect(getRows).not.toHaveBeenCalledWith('secondaryids', sourceAgm.id);
		expect(rowsOf('Secondary IDs')).toHaveLength(0);

		await userEvent.setup().click(button('Save & Close'));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledWith('synonyms', createdAgm.id, expect.any(Array)));
		const [copied] = replaceRows.mock.calls.find(([path]) => path === 'synonyms')[2];
		expect(copied).not.toHaveProperty('id');
		expect(copied.displayText).toBe('AB-syn');
	});
});
