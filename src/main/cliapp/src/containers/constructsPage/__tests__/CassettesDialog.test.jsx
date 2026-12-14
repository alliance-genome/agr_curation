import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import { screen } from '@testing-library/react';
import { renderWithClient } from '../../../tools/jest/utils';

vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));

const { CassettesDialog } = await import('../CassettesDialog');

const renderDialog = () =>
	renderWithClient(
		<BrowserRouter>
			<CassettesDialog
				originalCassettesData={{
					dialog: true,
					originalCassettes: [
						{
							id: 1,
							relation: { name: 'has_component' },
							constructCassetteAssociationObject: { id: 200096001, cassetteSymbol: { displayText: 'cas1' } },
						},
					],
				}}
				setOriginalCassettesData={() => {}}
			/>
		</BrowserRouter>
	);

describe('<CassettesDialog />', () => {
	it('shows the construct cassette associations', async () => {
		renderDialog();

		expect(await screen.findByText('has_component')).toBeInTheDocument();
		expect(screen.getByText('cas1')).toBeInTheDocument();
		expect(screen.getByText('Association Relation')).toBeInTheDocument();
	});

	it('does not offer editing or removing cassettes', async () => {
		renderDialog();

		await screen.findByText('has_component');
		expect(screen.queryByText(/New Cassette/i)).not.toBeInTheDocument();
		expect(screen.queryByText('Actions')).not.toBeInTheDocument();
		expect(document.querySelector('.pi-trash')).toBeNull();
	});
});
