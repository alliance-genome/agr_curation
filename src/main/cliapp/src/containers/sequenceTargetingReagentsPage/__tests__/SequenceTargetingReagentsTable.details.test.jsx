import { MemoryRouter } from 'react-router-dom';
import { screen, waitFor } from '@testing-library/react';
import { renderWithClient } from '../../../tools/jest/utils';
import { setupSaveSettingsHandler, setupSettingsHandler } from '../../../tools/jest/commonMswhandlers';
import { data } from '../mockData/mockData.js';

vi.mock('../../../service/SearchService', async () =>
	(await import('../../allelesPage/__tests__/alleleServiceMocks')).mockSearchService({
		search: vi.fn(() => Promise.resolve(data)),
	})
);

const { SequenceTargetingReagentsTable } = await import('../SequenceTargetingReagentsTable');

describe('<SequenceTargetingReagentsTable /> details', () => {
	beforeEach(() => {
		setupSettingsHandler();
		setupSaveSettingsHandler();
	});

	it('links each STR to its detail page by its curie', async () => {
		renderWithClient(
			<MemoryRouter>
				<SequenceTargetingReagentsTable />
			</MemoryRouter>
		);

		await waitFor(() => expect(screen.getAllByRole('link').length).toBeGreaterThan(0), { timeout: 5000 });
		const detailLinks = screen
			.getAllByRole('link')
			.map((link) => link.getAttribute('href'))
			.filter((href) => href.startsWith('/sequencetargetingreagent/'));
		expect(detailLinks).toEqual(['/sequencetargetingreagent/AGRKB:107000000000001']);
	});
});
