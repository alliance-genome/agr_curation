import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';

const { deleteAllele } = vi.hoisted(() => ({ deleteAllele: vi.fn() }));

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/SearchService', async () => {
	const { data: searchResults } = await import('../mockData/mockData.js');
	return {
		SearchService: class {
			search = vi.fn(() => Promise.resolve(structuredClone(searchResults)));
			find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
		},
	};
});

vi.mock('../../../service/AlleleService', () => ({
	AlleleService: class {
		saveAllele = vi.fn();
		deleteAllele = deleteAllele;
	},
}));

vi.mock('../../../service/useVocabularyTermSetService');
vi.mock('../../../service/useControlledVocabularyService');

const { AllelesTable } = await import('../AllelesTable');

const renderTable = () =>
	renderWithClient(
		<BrowserRouter>
			<AllelesTable />
		</BrowserRouter>
	);

describe('<AllelesTable /> delete column', { timeout: 30000 }, () => {
	beforeEach(() => {
		window.localStorage.clear();
		deleteAllele.mockReset();
		deleteAllele.mockResolvedValue({ isError: false, message: null });
	});

	it("deletes the row's allele through its red Delete row button", async () => {
		const user = userEvent.setup();
		renderTable();

		const [firstDeleteButton] = await screen.findAllByRole('button', { name: 'Delete row' }, { timeout: 5000 });
		expect(firstDeleteButton).toHaveClass('p-button-danger');
		await user.click(firstDeleteButton);

		const dialog = await screen.findByRole('dialog');
		await user.click(within(dialog).getByRole('checkbox'));
		await user.click(within(dialog).getByRole('button', { name: 'Delete' }));

		await waitFor(() => expect(deleteAllele).toHaveBeenCalledTimes(1));
		expect(deleteAllele.mock.calls[0][0]).toMatchObject({ primaryExternalId: 'FB:FBal0196303' });
	});
});
