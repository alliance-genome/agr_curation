import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { fieldRow, selectInField } from '../../../tools/jest/detailFieldTestUtils';

const { getAGM, saveAGM, saveAGMDetail } = vi.hoisted(() => ({
	getAGM: vi.fn(),
	saveAGM: vi.fn(),
	saveAGMDetail: vi.fn(),
}));

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/AffectedGenomicModelService', () => ({
	AffectedGenomicModelService: class {
		getAGM = getAGM;
		saveAGM = saveAGM;
		saveAGMDetail = saveAGMDetail;
		deleteAGM = vi.fn();
	},
}));

vi.mock('../../../service/AgmSubResourceService', async () =>
	(await import('./agmServiceMocks')).mockAgmSubResourceService()
);
vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
		find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));

const AffectedGenomicModelDetailPage = (await import('../AffectedGenomicModelDetailPage')).default;

// Each wait follows a stubbed call through a full render of the form, which can outlast the default under load.
const FORM_LOAD_WAIT = { timeout: 5000 };

const IDENTIFIER = 'ZFIN:ZDB-FISH-150901-1';

const storedAgm = {
	id: 3,
	curie: 'AGRKB:104000000000001',
	primaryExternalId: IDENTIFIER,
	agmFullName: { displayText: 'AB', formatText: 'AB' },
	internal: false,
	obsolete: false,
};

const saveButton = () => screen.getByRole('button', { name: 'Save' });

const renderPage = () =>
	renderWithClient(
		<MemoryRouter initialEntries={[`/agm/${IDENTIFIER}`]}>
			<Routes>
				<Route path="/agm/:identifier" element={<AffectedGenomicModelDetailPage />} />
			</Routes>
		</MemoryRouter>
	);

const renderLoadedPage = async () => {
	renderPage();
	await waitFor(() => expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('AGM: AB'), FORM_LOAD_WAIT);
};

describe('<AffectedGenomicModelDetailPage /> editing', () => {
	beforeEach(() => {
		[getAGM, saveAGM, saveAGMDetail].forEach((stub) => stub.mockReset());
		getAGM.mockResolvedValue({ data: { entity: storedAgm } });
		saveAGMDetail.mockImplementation((agm) => Promise.resolve({ data: { entity: agm } }));
	});

	it('loads with nothing pending and Save inactive', async () => {
		await renderLoadedPage();

		expect(getAGM).toHaveBeenCalledWith(IDENTIFIER);
		expect(saveButton()).toBeDisabled();
		expect(screen.queryByText('Pending Edits!')).not.toBeInTheDocument();
	});

	it('marks an edited field as pending until it is set back', async () => {
		await renderLoadedPage();

		selectInField('Internal', 'true');

		expect(within(fieldRow('Internal')).getByText('Pending Edits!')).toBeInTheDocument();
		expect(saveButton()).toBeEnabled();

		selectInField('Internal', 'false');

		expect(screen.queryByText('Pending Edits!')).not.toBeInTheDocument();
		expect(saveButton()).toBeDisabled();
	});

	it('saves through the detail update and clears the pending marks', async () => {
		const user = userEvent.setup();
		await renderLoadedPage();

		selectInField('Obsolete', 'true');
		await user.click(saveButton());

		await waitFor(() => expect(saveAGMDetail).toHaveBeenCalledTimes(1), FORM_LOAD_WAIT);
		expect(saveAGMDetail).toHaveBeenCalledWith(expect.objectContaining({ id: storedAgm.id, obsolete: true }));
		expect(saveAGM).not.toHaveBeenCalled();
		expect(await screen.findByText('AGM Saved')).toBeInTheDocument();
		expect(screen.queryByText('Pending Edits!')).not.toBeInTheDocument();
		expect(saveButton()).toBeDisabled();
	});

	it('keeps a refused save pending and reports it', async () => {
		const user = userEvent.setup();
		saveAGMDetail.mockRejectedValue({
			response: { data: { errorMessage: 'Could not update AGM', errorMessages: {} } },
		});
		await renderLoadedPage();

		selectInField('Internal', 'true');
		await user.click(saveButton());

		expect(await screen.findByText('Could not update AGM')).toBeInTheDocument();
		expect(within(fieldRow('Internal')).getByText('Pending Edits!')).toBeInTheDocument();
		expect(saveButton()).toBeEnabled();
	});

	it('deprecates the AGM as last saved, keeping the form’s other edits pending', async () => {
		const user = userEvent.setup();
		await renderLoadedPage();

		selectInField('Internal', 'true');
		await user.click(screen.getByRole('button', { name: 'Delete' }));
		await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Deprecate' }));

		await waitFor(() => expect(screen.getByText('AGM Deprecated')).toBeInTheDocument(), FORM_LOAD_WAIT);
		expect(saveAGMDetail).toHaveBeenCalledWith(
			expect.objectContaining({ id: storedAgm.id, obsolete: true, internal: false })
		);
		expect(within(fieldRow('Obsolete')).queryByText('Pending Edits!')).not.toBeInTheDocument();
		expect(within(fieldRow('Internal')).getByText('Pending Edits!')).toBeInTheDocument();
	});

	it('shows not found for an identifier no AGM has', async () => {
		getAGM.mockResolvedValue({ data: {} });
		renderPage();

		expect(await screen.findByRole('heading', { name: 'AGM not found' }, FORM_LOAD_WAIT)).toBeInTheDocument();
		expect(screen.getByRole('link', { name: 'Back to the agm table' })).toHaveAttribute('href', '/agms');
	});
});
