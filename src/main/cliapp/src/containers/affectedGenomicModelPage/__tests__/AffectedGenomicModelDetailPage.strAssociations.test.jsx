import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { getCellByHeader, selectInColumn, typeInColumn } from '../../allelesPage/__tests__/alleleFormTestUtils';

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
vi.mock('../../../service/useVocabularyTermSetService', () => ({
	useVocabularyTermSetService: () => [{ id: 1, name: 'contains' }],
}));

const AffectedGenomicModelDetailPage = (await import('../AffectedGenomicModelDetailPage')).default;

// Each wait follows a stubbed call through a full render of the page, which can outlast the default under load.
const PAGE_LOAD_WAIT = { timeout: 5000 };

const IDENTIFIER = 'ZFIN:ZDB-FISH-150901-1';
const STR_FIELD = 'agmSequenceTargetingReagentAssociationObject';

const storedAgm = {
	id: 3,
	curie: 'AGRKB:104000000000001',
	primaryExternalId: IDENTIFIER,
	agmFullName: { displayText: 'AB', formatText: 'AB' },
	internal: false,
	obsolete: false,
};

const storedAssociations = [
	{
		id: 11,
		relation: { id: 1, name: 'contains' },
		[STR_FIELD]: { id: 21, name: 'MO1-bmpr1ab', primaryExternalId: 'ZFIN:ZDB-MRPHLNO-1' },
		internal: false,
		obsolete: false,
		createdBy: { uniqueId: 'ZFIN:CURATOR' },
		dateCreated: '2015-08-31T22:00:00Z',
	},
	{
		id: 12,
		relation: { id: 1, name: 'contains' },
		[STR_FIELD]: { id: 22, name: 'MO2-bmpr1aa', primaryExternalId: 'ZFIN:ZDB-MRPHLNO-2' },
		internal: false,
		obsolete: false,
	},
];

const saveButton = () => screen.getByRole('button', { name: 'Save' });
const sectionSaveButton = () => screen.getByRole('button', { name: 'Save STR Associations' });
const section = () => screen.getByRole('heading', { name: 'AGM STR Associations' }).closest('.grid').parentElement;
const bodyRows = () => section().querySelectorAll('tbody tr');
const strInputValue = (rowIndex) => getCellByHeader(section(), 'STR', rowIndex).querySelector('input').value;

const renderLoaded = async () => {
	renderWithClient(
		<MemoryRouter initialEntries={[`/agm/${IDENTIFIER}`]}>
			<Routes>
				<Route path="/agm/:identifier" element={<AffectedGenomicModelDetailPage />} />
			</Routes>
		</MemoryRouter>
	);
	await waitFor(() => expect(bodyRows()).toHaveLength(2), PAGE_LOAD_WAIT);
	// Lets the rows' editors settle before they are clicked.
	await act(async () => {
		await new Promise((resolve) => setTimeout(resolve, 0));
	});
};

describe('<AffectedGenomicModelDetailPage /> AGM STR Associations', () => {
	beforeEach(() => {
		[getAGM, saveAGMDetail, getRows, replaceRows].forEach((stub) => stub.mockReset());
		getAGM.mockResolvedValue({ data: { entity: storedAgm } });
		saveAGMDetail.mockImplementation((agm) => Promise.resolve({ data: { entity: agm } }));
		getRows.mockImplementation((path) =>
			Promise.resolve({ data: { entities: path === 'strassociations' ? storedAssociations : [] } })
		);
		replaceRows.mockImplementation((path, agmId, rows) => Promise.resolve({ data: { entities: rows } }));
	});

	it('shows every association editable, with its audit fields, and nothing pending', async () => {
		await renderLoaded();

		expect(getRows).toHaveBeenCalledWith('strassociations', storedAgm.id);
		expect(strInputValue(0)).toBe('MO1-bmpr1ab (ZFIN:ZDB-MRPHLNO-1)');
		expect(getCellByHeader(section(), 'Created By', 0).textContent).toBe('ZFIN:CURATOR');
		expect(sectionSaveButton()).toBeDisabled();
		expect(saveButton()).toBeDisabled();
		expect(within(section()).queryByText('Pending Edits!')).not.toBeInTheDocument();
	});

	it('saves a deletion alone with the section Save, sending the rows without the fields the table keeps', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.click(bodyRows()[0].querySelector('.pi-trash').closest('button'));
		expect(within(section()).getByText('Pending Edits!')).toBeInTheDocument();
		await user.click(sectionSaveButton());

		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(1));
		const [path, agmId, rows] = replaceRows.mock.calls[0];
		expect([path, agmId]).toEqual(['strassociations', storedAgm.id]);
		expect(rows).toEqual([storedAssociations[1]]);
		expect(saveAGMDetail).not.toHaveBeenCalled();
		await waitFor(() => expect(within(section()).queryByText('Pending Edits!')).not.toBeInTheDocument());
	});

	it('includes an edited row in the global Save, after the AGM', async () => {
		await renderLoaded();

		selectInColumn(section(), 'Obsolete', 'true', 1);
		expect(saveButton()).toBeEnabled();
		fireEvent.click(saveButton());

		const progress = screen.getByRole('status', { name: 'Save progress' });
		expect(
			within(progress)
				.getAllByRole('listitem')
				.map((item) => item.textContent.split(':')[0])
		).toEqual(['AGM', 'STR associations']);
		await waitFor(() => expect(replaceRows).toHaveBeenCalledTimes(1));
		expect(replaceRows.mock.calls[0][2][1]).toEqual({ ...storedAssociations[1], obsolete: true });
	});

	it("shows the API's row errors on the row and field they name", async () => {
		const user = userEvent.setup();
		replaceRows.mockRejectedValue({
			response: {
				data: {
					errorMessage: 'Could not update STR Associations',
					errorMessages: { agmSequenceTargetingReagentAssociations: 'Duplicate entries found' },
					supplementalData: {
						errorMap: { agmSequenceTargetingReagentAssociations: { 1: { [STR_FIELD]: 'Duplicate entries found' } } },
					},
				},
			},
		});
		await renderLoaded();

		selectInColumn(section(), 'Obsolete', 'true', 1);
		await user.click(sectionSaveButton());

		await waitFor(() => expect(getCellByHeader(section(), 'STR', 1).textContent).toContain('Duplicate entries found'));
		expect(getCellByHeader(section(), 'STR', 0).textContent).not.toContain('Duplicate entries found');
		expect(within(section()).getByText('Pending Edits!')).toBeInTheDocument();
	});

	it('refuses to save a new row whose STR is only typed, marking it', async () => {
		const user = userEvent.setup();
		await renderLoaded();

		await user.click(screen.getByRole('button', { name: 'Add STR Association' }));
		await waitFor(() => expect(bodyRows()).toHaveLength(3));
		// The new row goes below the stored ones, so the API's duplicate error would fall on it.
		expect(strInputValue(0)).toBe('MO1-bmpr1ab (ZFIN:ZDB-MRPHLNO-1)');
		expect(strInputValue(2)).toBe('');
		typeInColumn(section(), 'STR', 'typed-str', 2);
		await user.click(sectionSaveButton());

		await waitFor(() =>
			expect(getCellByHeader(section(), 'STR', 2).textContent).toContain('Select from the autosuggest')
		);
		expect(replaceRows).not.toHaveBeenCalled();
	});

	it('shows a row added on an AGM with a full page of associations, clearing the filters', async () => {
		const user = userEvent.setup();
		const manyAssociations = Array.from({ length: 6 }, (_, index) => ({
			...storedAssociations[0],
			id: 100 + index,
			[STR_FIELD]: { id: 200 + index, name: `MO${index}-many`, primaryExternalId: `ZFIN:ZDB-MRPHLNO-10${index}` },
		}));
		getRows.mockImplementation((path) =>
			Promise.resolve({ data: { entities: path === 'strassociations' ? manyAssociations : [] } })
		);
		renderWithClient(
			<MemoryRouter initialEntries={[`/agm/${IDENTIFIER}`]}>
				<Routes>
					<Route path="/agm/:identifier" element={<AffectedGenomicModelDetailPage />} />
				</Routes>
			</MemoryRouter>
		);
		await waitFor(() => expect(bodyRows()).toHaveLength(5), PAGE_LOAD_WAIT);
		const strFilter = section().querySelectorAll('thead tr')[1].querySelectorAll('th')[2].querySelector('input');
		fireEvent.input(strFilter, { target: { value: 'MO0' } });
		await waitFor(() => expect(bodyRows()).toHaveLength(1));

		await user.click(screen.getByRole('button', { name: 'Add STR Association' }));

		await waitFor(() => expect(bodyRows()).toHaveLength(2));
		expect(strInputValue(1)).toBe('');
	});

	it('shows a row added while a column is sorted, clearing the sort', async () => {
		const user = userEvent.setup();
		// The first three are obsolete, so sorting Obsolete ascending puts the new row's false before them.
		const manyAssociations = Array.from({ length: 6 }, (_, index) => ({
			...storedAssociations[0],
			id: 100 + index,
			obsolete: index < 3,
			[STR_FIELD]: { id: 200 + index, name: `MO${index}-many`, primaryExternalId: `ZFIN:ZDB-MRPHLNO-10${index}` },
		}));
		getRows.mockImplementation((path) =>
			Promise.resolve({ data: { entities: path === 'strassociations' ? manyAssociations : [] } })
		);
		renderWithClient(
			<MemoryRouter initialEntries={[`/agm/${IDENTIFIER}`]}>
				<Routes>
					<Route path="/agm/:identifier" element={<AffectedGenomicModelDetailPage />} />
				</Routes>
			</MemoryRouter>
		);
		await waitFor(() => expect(bodyRows()).toHaveLength(5), PAGE_LOAD_WAIT);
		const obsoleteHeader = within(section()).getByRole('columnheader', { name: /^Obsolete/ });
		await user.click(obsoleteHeader);
		expect(obsoleteHeader).toHaveAttribute('aria-sort', 'ascending');

		await user.click(screen.getByRole('button', { name: 'Add STR Association' }));

		await waitFor(() => expect(bodyRows()).toHaveLength(2));
		expect(strInputValue(1)).toBe('');
		expect(obsoleteHeader).toHaveAttribute('aria-sort', 'none');
	});

	it('filters the rows by STR', async () => {
		await renderLoaded();

		const strFilter = section().querySelectorAll('thead tr')[1].querySelectorAll('th')[2].querySelector('input');
		fireEvent.input(strFilter, { target: { value: 'MO2' } });

		await waitFor(() => expect(bodyRows()).toHaveLength(1));
		expect(strInputValue(0)).toBe('MO2-bmpr1aa (ZFIN:ZDB-MRPHLNO-2)');
	});
});
