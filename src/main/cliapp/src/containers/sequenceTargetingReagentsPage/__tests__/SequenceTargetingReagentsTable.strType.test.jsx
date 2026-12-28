import { MemoryRouter } from 'react-router-dom';
import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { renderWithClient } from '../../../tools/jest/utils';
import { data } from '../mockData/mockData.js';

const search = vi.hoisted(() => vi.fn());

vi.mock('../../../service/SearchService', async () =>
	(await import('../../allelesPage/__tests__/alleleServiceMocks')).mockSearchService({ search })
);

vi.mock('../../../service/PersonSettingsService', () => ({
	PersonSettingsService: class {
		getUserSettings = () => Promise.resolve({ entity: null });
		saveUserSettings = () => Promise.resolve({});
	},
}));

const { SequenceTargetingReagentsTable } = await import('../SequenceTargetingReagentsTable');

const [typedStr] = data.results;
const untypedStr = {
	...typedStr,
	id: 2002,
	curie: 'AGRKB:107000000000002',
	name: 'STR without a type',
	strType: undefined,
};

const renderTable = async () => {
	renderWithClient(
		<MemoryRouter>
			<SequenceTargetingReagentsTable />
		</MemoryRouter>
	);
	await screen.findByText('STR without a type', {}, { timeout: 5000 });
};

const headerNames = () => screen.getAllByRole('columnheader').map((header) => header.textContent.trim());

const strTypeColumn = () => headerNames().indexOf('STR Type');

describe('<SequenceTargetingReagentsTable /> STR Type', () => {
	beforeEach(() => {
		localStorage.clear();
		search.mockReset();
		search.mockResolvedValue({ results: [typedStr, untypedStr], totalResults: 2 });
	});

	it('shows the term after the name, and an empty cell for an STR without a type', async () => {
		await renderTable();

		expect(strTypeColumn()).toBe(headerNames().indexOf('Name') + 1);

		const strTypeCell = (name) => within(screen.getByText(name).closest('tr')).getAllByRole('cell')[strTypeColumn()];
		expect(strTypeCell('TALEN1-mir430')).toHaveTextContent('nuclease_binding_site (SO:0000059)');
		expect(strTypeCell('STR without a type')).toHaveTextContent(/^$/);
	});

	it('sorts by the name of the term', async () => {
		await renderTable();

		fireEvent.click(screen.getByText('STR Type'));

		await waitFor(() => expect(search.mock.lastCall[3]).toEqual([{ field: 'strType.name', order: 1 }]));
	});

	it('filters by the curie and the name of the term', async () => {
		await renderTable();

		const filterRow = screen.getAllByRole('row').find((row) => within(row).queryAllByRole('textbox').length > 0);
		const input = within(filterRow.children[strTypeColumn()]).getByRole('textbox');
		fireEvent.change(input, { target: { value: 'nuclease' } });

		await waitFor(() =>
			expect(Object.keys(search.mock.lastCall[4].strTypeFilter)).toEqual(['strType.curie', 'strType.name'])
		);
		expect(search.mock.lastCall[4].strTypeFilter['strType.name'].queryString).toBe('nuclease');
	});
});
