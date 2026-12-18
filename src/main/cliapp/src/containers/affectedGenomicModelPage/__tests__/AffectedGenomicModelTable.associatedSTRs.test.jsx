import { BrowserRouter } from 'react-router-dom';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';

const { saveAGM } = vi.hoisted(() => ({ saveAGM: vi.fn() }));

const association = {
	id: 11,
	relation: { id: 1, name: 'contains' },
	agmSequenceTargetingReagentAssociationObject: {
		id: 21,
		name: 'morpholino-1',
		primaryExternalId: 'ZFIN:ZDB-MRPHLNO-1',
	},
	internal: false,
	obsolete: false,
};

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/SearchService', async () => {
	const { data } = await import('../mockData/mockData.js');
	const [firstAgm, ...otherAgms] = data.results;
	const searchResults = {
		...data,
		results: [{ ...firstAgm, agmSequenceTargetingReagentAssociations: [association] }, ...otherAgms],
	};
	return {
		SearchService: class {
			search = vi.fn(() => Promise.resolve(structuredClone(searchResults)));
			find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
		},
	};
});

vi.mock('../../../service/AffectedGenomicModelService', () => ({
	AffectedGenomicModelService: class {
		saveAGM = saveAGM;
		deleteAGM = vi.fn();
	},
}));

// The pop-up validates what it hands back on Keep Edits.
vi.mock('../../../service/ValidationService', () => ({
	ValidationService: class {
		validate = vi.fn(() => Promise.resolve({ isSuccess: true, isError: false, data: {} }));
	},
}));

vi.mock('../../../service/useVocabularyTermSetService');
vi.mock('../../../service/useControlledVocabularyService');

const { AffectedGenomicModelTable } = await import('../AffectedGenomicModelTable');

const CELL_TEXT = 'contains morpholino-1 (ZFIN:ZDB-MRPHLNO-1)';

const renderTable = () =>
	renderWithClient(
		<BrowserRouter>
			<AffectedGenomicModelTable />
		</BrowserRouter>
	);

const openedDialog = async () => {
	const dialog = (await screen.findByRole('heading', { name: 'Associated STRs' })).closest('.p-dialog');
	// The pop-up copies the row's values in onShow, which runs as the open transition ends.
	await waitFor(() => expect(dialog).toHaveClass('p-dialog-enter-done'));
	return dialog;
};

describe('<AffectedGenomicModelTable /> Associated STRs', { timeout: 30000 }, () => {
	beforeEach(() => {
		window.localStorage.clear();
		saveAGM.mockReset();
		saveAGM.mockResolvedValue({ data: {} });
	});

	it('lists each association in the cell and opens the read-only pop-up outside row edit mode', async () => {
		const user = userEvent.setup();
		renderTable();

		await user.click(await screen.findByText(CELL_TEXT, {}, { timeout: 5000 }));
		const dialog = await openedDialog();

		expect(within(dialog).getByText('morpholino-1 (ZFIN:ZDB-MRPHLNO-1)')).toBeInTheDocument();
		expect(within(dialog).queryByRole('button', { name: 'Keep Edits' })).not.toBeInTheDocument();
	});

	it('edits the associations in row edit mode, marking the cell pending, and saves them with the row', async () => {
		const user = userEvent.setup();
		renderTable();
		await screen.findByText(CELL_TEXT, {}, { timeout: 5000 });

		await user.click(screen.getAllByRole('button', { name: 'Edit row' })[0]);
		const trigger = await screen.findByRole('button', { name: 'Associated STRs(1)' });
		const cell = trigger.closest('td');
		await user.click(trigger);
		const dialog = await openedDialog();

		await user.click(dialog.querySelector('tbody tr td:first-child button'));
		await user.click(within(dialog).getByRole('button', { name: 'Keep Edits' }));

		await waitFor(() => expect(dialog).not.toBeInTheDocument());
		await waitFor(() => expect(cell.textContent).toContain('Pending Edits!'));

		await user.click(within(cell.closest('tr')).getByRole('button', { name: 'Save row' }));

		await waitFor(() => expect(saveAGM).toHaveBeenCalled());
		const savedAgm = saveAGM.mock.calls[0][0];
		expect(savedAgm.primaryExternalId).toBe('WB:WBStrain00051221');
		expect(savedAgm.agmSequenceTargetingReagentAssociations).toEqual([]);
	});
});
