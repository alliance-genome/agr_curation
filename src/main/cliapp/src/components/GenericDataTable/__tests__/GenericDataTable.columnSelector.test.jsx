import { MemoryRouter } from 'react-router-dom';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithClient } from '../../../tools/jest/utils';
import { data } from '../../../containers/sequenceTargetingReagentsPage/mockData/mockData.js';

const search = vi.hoisted(() => vi.fn());
const getUserSettings = vi.hoisted(() => vi.fn());

vi.mock('../../../service/SearchService', async () =>
	(await import('../../../containers/allelesPage/__tests__/alleleServiceMocks')).mockSearchService({ search })
);

vi.mock('../../../service/PersonSettingsService', () => ({
	PersonSettingsService: class {
		getUserSettings = getUserSettings;
		saveUserSettings = () => Promise.resolve({});
	},
}));

const { SequenceTargetingReagentsTable } = await import(
	'../../../containers/sequenceTargetingReagentsPage/SequenceTargetingReagentsTable'
);

const SETTINGS_KEY = 'SequenceTargetingReagentsTableSettings';

// Saved when the table had only these two columns
const savedSettings = {
	page: 0,
	first: 0,
	rows: 10,
	multiSortMeta: [],
	filters: {},
	selectedColumnNames: ['Curie', 'Name'],
	orderedColumnNames: ['Curie', 'Name'],
	defaultColumnNames: ['Curie', 'Name'],
	columnWidths: { curie: 10, name: 10 },
	defaultColumnWidths: { curie: 10, name: 10 },
	tableKeyName: 'SequenceTargetingReagents',
	tableSettingsKeyName: SETTINGS_KEY,
};

const strTypeHeader = () => screen.queryByRole('columnheader', { name: 'STR Type' });

const hideStrTypeInColumnSelector = async () => {
	renderWithClient(
		<MemoryRouter>
			<SequenceTargetingReagentsTable />
		</MemoryRouter>
	);
	await screen.findByRole('columnheader', { name: 'STR Type' }, { timeout: 5000 });
	const user = userEvent.setup();
	const selector = screen.getByLabelText('columnToggle', { selector: '.p-multiselect' });
	await user.click(selector.querySelector('.p-multiselect-trigger'));
	// The panel's opening animation never finishes in jsdom, so its options count as hidden
	await user.click(await screen.findByRole('option', { name: 'STR Type', hidden: true }));
};

describe('<GenericDataTable /> column selector', () => {
	beforeEach(() => {
		localStorage.clear();
		search.mockReset();
		search.mockResolvedValue({ results: data.results, totalResults: data.results.length });
		getUserSettings.mockReset();
	});

	it('can hide a column added after the settings were saved on the server', async () => {
		getUserSettings.mockResolvedValue({ entity: { settingsKey: SETTINGS_KEY, settingsMap: savedSettings } });

		await hideStrTypeInColumnSelector();

		expect(strTypeHeader()).not.toBeInTheDocument();
		expect(screen.getByRole('columnheader', { name: 'Name' })).toBeInTheDocument();
	});

	it('can hide a column added after the settings were saved in local storage', async () => {
		localStorage.setItem(SETTINGS_KEY, JSON.stringify(savedSettings));
		getUserSettings.mockResolvedValue({ entity: null });

		await hideStrTypeInColumnSelector();

		expect(strTypeHeader()).not.toBeInTheDocument();
		expect(screen.getByRole('columnheader', { name: 'Name' })).toBeInTheDocument();
	});
});
