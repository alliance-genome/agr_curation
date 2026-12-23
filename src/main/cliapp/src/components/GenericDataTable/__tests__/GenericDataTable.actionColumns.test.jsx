import { useState } from 'react';
import { MemoryRouter } from 'react-router-dom';
import { render, screen, within } from '@testing-library/react';
import { GenericDataTable } from '../GenericDataTable';
import { FILTER_CONFIGS } from '../../../constants/FilterFields';
import { getDefaultTableState } from '../../../service/TableStateService';

const columns = [
	{ field: 'curie', header: 'Curie', filterConfig: FILTER_CONFIGS.curieFilterConfig },
	{ field: 'name', header: 'Name', filterConfig: FILTER_CONFIGS.nameFilterConfig },
];

const rows = [
	{ id: 1, curie: 'AGRKB:1', name: 'first row' },
	{ id: 2, curie: 'AGRKB:2', name: 'second row' },
];

const toasts = {
	toast_topleft: { current: { show: vi.fn() } },
	toast_topright: { current: { show: vi.fn() } },
};

/** A table with every action column, holding the state a page's table component holds. */
const TableWithActions = () => {
	const [entities, setEntities] = useState(rows);
	const [tableState, setTableState] = useState(() => getDefaultTableState('ActionColumns', columns, 10));
	const [isInEditMode, setIsInEditMode] = useState(false);
	const [errorMessages, setErrorMessages] = useState({});

	return (
		<GenericDataTable
			tableName="Action Columns"
			endpoint="gene"
			columns={columns}
			entities={entities}
			setEntities={setEntities}
			totalRecords={rows.length}
			setTotalRecords={vi.fn()}
			tableState={tableState}
			setTableState={setTableState}
			defaultColumnWidth={10}
			isEditable
			isInEditMode={isInEditMode}
			setIsInEditMode={setIsInEditMode}
			deletionEnabled
			duplicationEnabled
			handleDuplication={vi.fn()}
			hasDetails
			toasts={toasts}
			errorObject={{ errorMessages, setErrorMessages }}
			fetching={false}
		/>
	);
};

const renderTable = () =>
	render(
		<MemoryRouter>
			<TableWithActions />
		</MemoryRouter>
	);

const ACTION_COLUMN_COUNT = 4;

describe('<GenericDataTable /> action columns', () => {
	it('leaves the filter cells of the action columns empty', () => {
		renderTable();

		const [titleRow, filterRow] = screen.getAllByRole('row');
		expect(filterRow.children).toHaveLength(titleRow.children.length);
		expect(filterRow.children).toHaveLength(ACTION_COLUMN_COUNT + columns.length);

		[...filterRow.children].slice(0, ACTION_COLUMN_COUNT).forEach((filterCell) => {
			expect(filterCell.textContent).toBe('');
			expect(filterCell.querySelector('input, button, i, svg')).toBeNull();
		});
		expect(screen.queryByText('Filters')).toBeNull();
	});

	it('keeps the filter field and icon of each data column', () => {
		renderTable();

		const filterRow = screen.getAllByRole('row')[1];
		[...filterRow.children].slice(ACTION_COLUMN_COUNT).forEach((filterCell) => {
			expect(within(filterCell).getByRole('textbox')).toBeInTheDocument();
			expect(filterCell.querySelector('.pi-filter')).toBeInTheDocument();
		});
	});
});
