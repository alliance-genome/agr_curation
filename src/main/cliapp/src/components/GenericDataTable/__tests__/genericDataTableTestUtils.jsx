import { useState } from 'react';
import { MemoryRouter } from 'react-router-dom';
import { render, screen } from '@testing-library/react';
import { GenericDataTable } from '../GenericDataTable';
import { FILTER_CONFIGS } from '../../../constants/FilterFields';
import { getDefaultTableState } from '../../../service/TableStateService';

/** The data columns of the table `tableWith` renders. */
export const columns = [
	{ field: 'curie', header: 'Curie', sortable: true, filterConfig: FILTER_CONFIGS.curieFilterConfig },
	{ field: 'name', header: 'Name', sortable: true, filterConfig: FILTER_CONFIGS.nameFilterConfig },
];

const rows = [
	{ id: 1, curie: 'AGRKB:1', name: 'first row' },
	{ id: 2, curie: 'AGRKB:2', name: 'second row' },
];

const toasts = {
	toast_topleft: { current: { show: vi.fn() } },
	toast_topright: { current: { show: vi.fn() } },
};

/** Stands in for the row save. Its second argument holds the `onSuccess` and `onError` callbacks. */
export const mutate = vi.fn();

/**
 * A table with every action column, holding the state a page's table component holds.
 *
 * @param {Object} props - passed to the table over its own props
 */
const TableWithActions = (props) => {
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
			mutation={{ mutate }}
			toasts={toasts}
			errorObject={{ errorMessages, setErrorMessages }}
			fetching={false}
			{...props}
		/>
	);
};

/**
 * @param {Object} [props] - passed to the table over its own props
 * @returns {JSX.Element} an editable table of two rows, inside a router
 */
export const tableWith = (props) => (
	<MemoryRouter>
		<TableWithActions {...props} />
	</MemoryRouter>
);

/**
 * Renders the table of `tableWith`.
 *
 * @param {Object} [props] - passed to the table over its own props
 * @returns {Object} React Testing Library's render result
 */
export const renderTable = (props) => render(tableWith(props));

/**
 * Opens the first row that is not being edited.
 *
 * @param {Object} user - the user-event session
 * @returns {Promise<void>}
 */
export const editFirstClosedRow = (user) => user.click(screen.getAllByRole('button', { name: 'Edit row' })[0]);
