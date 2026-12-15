import { BrowserRouter } from 'react-router-dom';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';

const { saveAGM } = vi.hoisted(() => ({ saveAGM: vi.fn() }));

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/SearchService', async () => {
	const { data } = await import('../mockData/mockData.js');
	const [firstAgm, ...otherAgms] = data.results;
	const association = {
		id: 11,
		relation: { id: 1, name: 'contains' },
		agmSequenceTargetingReagentAssociationObject: {
			id: 21,
			name: 'morpholino-1',
			primaryExternalId: 'ZFIN:ZDB-MRPHLNO-1',
		},
	};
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

vi.mock('../../../service/useControlledVocabularyService');

const { AffectedGenomicModelTable } = await import('../AffectedGenomicModelTable');

describe('<AffectedGenomicModelTable /> row save', { timeout: 30000 }, () => {
	beforeEach(() => {
		window.localStorage.clear();
		saveAGM.mockReset();
		saveAGM.mockResolvedValue({ data: {} });
	});

	it('saves the row without its STR associations', async () => {
		const user = userEvent.setup();
		renderWithClient(
			<BrowserRouter>
				<AffectedGenomicModelTable />
			</BrowserRouter>
		);
		await screen.findAllByText('VC4532', {}, { timeout: 5000 });

		await user.click(document.querySelector('.p-row-editor-init'));
		const saveButton = await waitFor(() => {
			const button = document.querySelector('.p-row-editor-save');
			expect(button).not.toBeNull();
			return button;
		});
		await user.click(saveButton);

		await waitFor(() => expect(saveAGM).toHaveBeenCalled());
		const savedAgm = saveAGM.mock.calls[0][0];
		expect(savedAgm.primaryExternalId).toBe('WB:WBStrain00051221');
		expect(savedAgm).not.toHaveProperty('agmSequenceTargetingReagentAssociations');
	});
});
