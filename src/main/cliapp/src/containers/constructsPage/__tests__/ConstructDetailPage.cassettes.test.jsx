import React from 'react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import {
	setupSettingsHandler,
	setupFindHandler,
	setupSaveSettingsHandler,
} from '../../../tools/jest/commonMswhandlers';

const { getConstruct, getRows, replaceRows, search } = vi.hoisted(() => ({
	getConstruct: vi.fn(),
	getRows: vi.fn(),
	replaceRows: vi.fn(),
	search: vi.fn(),
}));

// msw cannot intercept this app's fetch based ApiClient, so stub the services directly.
vi.mock('../../../service/ConstructService', async () =>
	(await import('./constructServiceMocks')).mockConstructService({ getConstruct })
);
vi.mock('../../../service/ConstructSubResourceService', async () =>
	(await import('./constructServiceMocks')).mockConstructSubResourceService({ getRows, replaceRows })
);
vi.mock('../../../service/SearchService', () => ({
	SearchService: class {
		search = search;
		find = vi.fn(() => Promise.resolve({ results: [], totalResults: 0 }));
	},
}));

const ConstructDetailPage = (await import('../ConstructDetailPage')).default;

// each wait follows a stubbed call through a full render of the page, which can outlast the default under load
const PAGE_LOAD_WAIT = { timeout: 5000 };

const construct = {
	id: 7,
	curie: 'AGRKB:102000000000001',
	primaryExternalId: 'FB:FBtp0000001',
	constructSymbol: { displayText: 'P{KK102259}', formatText: 'P{KK102259}' },
};

const CASSETTE_ASSOCIATIONS = [
	{
		id: 3,
		relation: { name: 'has_transcriptional_unit' },
		constructCassetteAssociationObject: { id: 200133829, cassetteSymbol: { displayText: 'cas1' } },
	},
];

/**
 * Renders the detail page for the construct, holding the given cassette associations.
 *
 * @param {Object[]} cassetteAssociations the associations the cassette associations sub-resource returns
 */
const renderPageWith = (cassetteAssociations) => {
	getConstruct.mockResolvedValue({ data: { entity: construct } });
	getRows.mockImplementation((path) =>
		Promise.resolve({ data: { entities: path === 'cassetteassociations' ? cassetteAssociations : [] } })
	);
	renderWithClient(
		<MemoryRouter initialEntries={['/construct/FB:FBtp0000001']}>
			<Routes>
				<Route path="/construct/:identifier" element={<ConstructDetailPage />} />
			</Routes>
		</MemoryRouter>
	);
};

describe('<ConstructDetailPage /> cassettes', () => {
	beforeEach(() => {
		getConstruct.mockReset();
		getRows.mockReset();
		replaceRows.mockReset();
		replaceRows.mockImplementation((path, constructId, rows) => Promise.resolve({ data: { entities: rows } }));
		setupFindHandler();
		setupSettingsHandler();
		setupSaveSettingsHandler();
		search.mockReset();
		search.mockResolvedValue({ results: [], totalResults: 0 });
	});

	it('Shows one row per cassette association instead of the component tables', async () => {
		renderPageWith(CASSETTE_ASSOCIATIONS);

		await waitFor(() => expect(screen.getByRole('heading', { name: 'Cassettes' })).toBeInTheDocument(), PAGE_LOAD_WAIT);
		expect(await screen.findByText('has_transcriptional_unit', {}, PAGE_LOAD_WAIT)).toBeInTheDocument();
		expect(screen.getByText('cas1')).toBeInTheDocument();
		expect(screen.queryByRole('heading', { name: 'Free Text Components' })).not.toBeInTheDocument();
		expect(screen.queryByRole('heading', { name: 'Component Associations' })).not.toBeInTheDocument();
	});

	it('Shows no table when the construct has no cassettes', async () => {
		renderPageWith([]);

		await waitFor(() => expect(screen.getByRole('heading', { name: 'Cassettes' })).toBeInTheDocument(), PAGE_LOAD_WAIT);
		expect(screen.queryByText('Association Relation')).not.toBeInTheDocument();
	});

	it('removes a cassette association from the table, keeping it pending until its own Save writes the list', async () => {
		const user = userEvent.setup();
		renderPageWith(CASSETTE_ASSOCIATIONS);

		await screen.findByText('has_transcriptional_unit', {}, PAGE_LOAD_WAIT);
		const cassettesSection = screen.getByRole('button', { name: 'Save Cassettes' }).closest('.grid');
		const cassettesTable = screen.getByRole('heading', { name: 'Cassettes' }).closest('.col-12');
		await user.click(cassettesTable.querySelector('tbody .pi-trash').closest('button'));

		expect(screen.queryByText('has_transcriptional_unit')).not.toBeInTheDocument();
		expect(within(cassettesSection).getByText('Pending Edits!')).toBeInTheDocument();

		await user.click(screen.getByRole('button', { name: 'Save Cassettes' }));

		await waitFor(() => expect(replaceRows).toHaveBeenCalledWith('cassetteassociations', construct.id, []));
	});

	it('adds a cassette below the others in the table instead of a pop-up', async () => {
		const user = userEvent.setup();
		renderPageWith(CASSETTE_ASSOCIATIONS);

		await screen.findByText('has_transcriptional_unit', {}, PAGE_LOAD_WAIT);
		expect(screen.queryByRole('button', { name: 'Edit Cassettes' })).not.toBeInTheDocument();

		await user.click(screen.getByRole('button', { name: 'Add Cassette' }));

		const cassettesTable = screen.getByRole('heading', { name: 'Cassettes' }).closest('.col-12');
		const rows = cassettesTable.querySelectorAll('tbody tr');
		expect(rows).toHaveLength(2);
		expect(within(rows[0]).getByText('has_transcriptional_unit')).toBeInTheDocument();
		expect(rows[0].querySelector('.p-autocomplete')).toBeNull();
		expect(rows[1].querySelector('.p-autocomplete')).not.toBeNull();
		expect(rows[1].querySelector('.p-dropdown')).not.toBeNull();
		expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
		const cassettesSection = screen.getByRole('button', { name: 'Save Cassettes' }).closest('.grid');
		expect(within(cassettesSection).getByText('Pending Edits!')).toBeInTheDocument();
	});
});
