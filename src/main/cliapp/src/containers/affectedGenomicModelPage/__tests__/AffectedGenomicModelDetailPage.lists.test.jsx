import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { fieldRow, selectInField } from '../../../tools/jest/detailFieldTestUtils';

const { getAGM, saveAGMDetail, getRows, replaceRows } = vi.hoisted(() => ({
	getAGM: vi.fn(),
	saveAGMDetail: vi.fn(),
	getRows: vi.fn(),
	replaceRows: vi.fn(),
}));

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/AffectedGenomicModelService', () => ({
	AffectedGenomicModelService: class {
		getAGM = getAGM;
		saveAGM = vi.fn();
		saveAGMDetail = saveAGMDetail;
		deleteAGM = vi.fn();
	},
}));
vi.mock('../../../service/AgmSubResourceService', async () =>
	(await import('./agmServiceMocks')).mockAgmSubResourceService({ getRows, replaceRows })
);
vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
		find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));

const AffectedGenomicModelDetailPage = (await import('../AffectedGenomicModelDetailPage')).default;

// Each wait follows a stubbed call through a full render of the page, which can outlast the default under load.
const PAGE_LOAD_WAIT = { timeout: 5000 };

const IDENTIFIER = 'ZFIN:ZDB-FISH-150901-1';

const storedAgm = {
	id: 3,
	curie: 'AGRKB:104000000000001',
	primaryExternalId: IDENTIFIER,
	agmFullName: { displayText: 'AB', formatText: 'AB' },
	internal: false,
	obsolete: false,
};

const STORED_LISTS = {
	synonyms: [{ id: 21, displayText: 'AB-syn', formatText: 'AB-syn', nameType: { name: 'systematic_name' } }],
	secondaryids: [
		{ id: 31, secondaryId: 'ZFIN:ZDB-FISH-1' },
		{ id: 32, secondaryId: 'ZFIN:ZDB-FISH-2' },
	],
};

const saveButton = () => screen.getByRole('button', { name: 'Save' });
const section = (name) => screen.getByRole('heading', { name }).closest('.grid').parentElement;
const rowsOf = (name) => within(section(name)).getAllByRole('row').slice(1);
const deleteFirstRowOf = async (user, name) => user.click(rowsOf(name)[0].querySelector('.pi-trash').closest('button'));

const renderLoaded = async () => {
	renderWithClient(
		<MemoryRouter initialEntries={[`/agm/${IDENTIFIER}`]}>
			<Routes>
				<Route path="/agm/:identifier" element={<AffectedGenomicModelDetailPage />} />
			</Routes>
		</MemoryRouter>
	);
	await waitFor(() => expect(rowsOf('Secondary IDs')).toHaveLength(2), PAGE_LOAD_WAIT);
	// Lets the rows' editors settle before they are clicked.
	await act(async () => {
		await new Promise((resolve) => setTimeout(resolve, 0));
	});
};

describe('<AffectedGenomicModelDetailPage /> synonyms and secondary IDs', () => {
	beforeEach(() => {
		[getAGM, saveAGMDetail, getRows, replaceRows].forEach((stub) => stub.mockReset());
		getAGM.mockResolvedValue({ data: { entity: storedAgm } });
		saveAGMDetail.mockImplementation((agm) => Promise.resolve({ data: { entity: agm } }));
		getRows.mockImplementation((path) => Promise.resolve({ data: { entities: STORED_LISTS[path] ?? [] } }));
		replaceRows.mockImplementation((path, agmId, rows) => Promise.resolve({ data: { entities: rows } }));
	});

	it('reads each list by the AGM id, with nothing pending', async () => {
		await renderLoaded();

		expect(getRows).toHaveBeenCalledWith('synonyms', storedAgm.id);
		expect(getRows).toHaveBeenCalledWith('secondaryids', storedAgm.id);
		expect(rowsOf('Synonyms')).toHaveLength(1);
		expect(saveButton()).toBeDisabled();
		expect(screen.getByRole('button', { name: 'Save Synonyms' })).toBeDisabled();
		expect(screen.getByRole('button', { name: 'Save Secondary IDs' })).toBeDisabled();
		expect(screen.queryByText('Pending Edits!')).not.toBeInTheDocument();
	});

	it("saves one list alone with its section's own Save, leaving the other edits pending", async () => {
		const user = userEvent.setup();
		await renderLoaded();

		selectInField('Obsolete', 'true');
		await deleteFirstRowOf(user, 'Secondary IDs');
		expect(within(section('Secondary IDs')).getByText('Pending Edits!')).toBeInTheDocument();
		await user.click(screen.getByRole('button', { name: 'Save Secondary IDs' }));

		await waitFor(() =>
			expect(replaceRows).toHaveBeenCalledWith('secondaryids', storedAgm.id, [
				expect.objectContaining({ id: 32, secondaryId: 'ZFIN:ZDB-FISH-2' }),
			])
		);
		expect(saveAGMDetail).not.toHaveBeenCalled();
		await waitFor(() => expect(within(section('Secondary IDs')).queryByText('Pending Edits!')).not.toBeInTheDocument());
		expect(within(fieldRow('Obsolete')).getByText('Pending Edits!')).toBeInTheDocument();
		expect(saveButton()).toBeEnabled();
	});

	it('writes the AGM through the detail endpoint and then each edited list, showing the progress of each', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		selectInField('Internal', 'true');
		await deleteFirstRowOf(user, 'Secondary IDs');
		fireEvent.click(saveButton());
		const progress = screen.getByRole('status', { name: 'Save progress' });

		expect(
			within(progress)
				.getAllByRole('listitem')
				.map((item) => item.textContent.split(':')[0])
		).toEqual(['AGM', 'Secondary IDs']);
		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(1));
		expect(saveAGMDetail).toHaveBeenCalledWith(expect.objectContaining({ id: storedAgm.id, internal: true }));
		expect(await screen.findByText('AGM Saved')).toBeInTheDocument();
		await waitFor(() => expect(saveButton()).toBeDisabled());
	});

	it('keeps a list that fails pending and reports it, while the others save', async () => {
		const user = userEvent.setup();
		replaceRows.mockImplementation((path, agmId, rows) =>
			path === 'secondaryids'
				? Promise.reject({ response: { data: { errorMessage: 'Could not update Secondary IDs' } } })
				: Promise.resolve({ data: { entities: rows } })
		);
		await renderLoaded();

		await deleteFirstRowOf(user, 'Synonyms');
		await deleteFirstRowOf(user, 'Secondary IDs');
		await user.click(saveButton());

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(2), PAGE_LOAD_WAIT);
		expect(await screen.findByText(/Could not update Secondary IDs/)).toBeInTheDocument();
		expect(screen.getByText('Secondary IDs not saved:')).toBeInTheDocument();
		await waitFor(() => expect(within(section('Synonyms')).queryByText('Pending Edits!')).not.toBeInTheDocument());
		expect(within(section('Secondary IDs')).getByText('Pending Edits!')).toBeInTheDocument();
		expect(saveButton()).toBeEnabled();
	});
});
