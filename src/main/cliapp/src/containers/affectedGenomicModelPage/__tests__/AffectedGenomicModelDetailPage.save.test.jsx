import React from 'react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { fireEvent, screen, waitFor } from '@testing-library/react';
import { renderWithClient } from '../../../tools/jest/utils';

const getAGM = vi.fn();
const saveAGM = vi.fn();
const saveAGMDetail = vi.fn();

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/AffectedGenomicModelService', () => ({
	AffectedGenomicModelService: class {
		getAGM = getAGM;
		saveAGM = saveAGM;
		saveAGMDetail = saveAGMDetail;
	},
}));

vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
		find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));

const AffectedGenomicModelDetailPage = (await import('../AffectedGenomicModelDetailPage')).default;

// each wait follows a stubbed call through a full render of the form, which can outlast the default under load
const FORM_LOAD_WAIT = { timeout: 5000 };

const agm = {
	id: 3,
	curie: 'AGRKB:104000000000001',
	primaryExternalId: 'ZFIN:ZDB-FISH-150901-1',
	agmFullName: { displayText: 'AB', formatText: 'AB' },
	agmSequenceTargetingReagentAssociations: [{ id: 11, relation: { name: 'contains' } }],
};

describe('<AffectedGenomicModelDetailPage /> save', () => {
	beforeEach(() => {
		getAGM.mockReset();
		saveAGM.mockReset();
		saveAGMDetail.mockReset();
		getAGM.mockResolvedValue({ data: { entity: agm } });
		saveAGMDetail.mockResolvedValue({ data: { entity: agm } });
	});

	it('Saves through the detail update, which leaves the STR associations as stored', async () => {
		renderWithClient(
			<MemoryRouter initialEntries={['/agm/ZFIN:ZDB-FISH-150901-1']}>
				<Routes>
					<Route path="/agm/:identifier" element={<AffectedGenomicModelDetailPage />} />
				</Routes>
			</MemoryRouter>
		);
		await waitFor(() => expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('AGM: AB'), FORM_LOAD_WAIT);

		fireEvent.click(screen.getByRole('button', { name: 'Save' }));

		await waitFor(() => expect(saveAGMDetail).toHaveBeenCalledWith(expect.objectContaining({ id: 3 })), FORM_LOAD_WAIT);
		expect(saveAGM).not.toHaveBeenCalled();
	});
});
