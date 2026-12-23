import { useState } from 'react';
import { MemoryRouter } from 'react-router-dom';
import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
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

const mutate = vi.fn();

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

const tableWith = (props) => (
	<MemoryRouter>
		<TableWithActions {...props} />
	</MemoryRouter>
);

const renderTable = (props) => render(tableWith(props));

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

describe('<GenericDataTable /> room for the Save and Cancel buttons', () => {
	beforeEach(() => mutate.mockReset());

	const expectRowOpen = (isRowOpen) =>
		waitFor(() => expect(document.querySelectorAll('.p-datatable.row-open')).toHaveLength(isRowOpen ? 1 : 0));
	const editFirstClosedRow = (user) => user.click(screen.getAllByRole('button', { name: 'Edit row' })[0]);

	it('is made while a row is being edited, until it is cancelled', async () => {
		const user = userEvent.setup();
		renderTable();
		await expectRowOpen(false);

		await editFirstClosedRow(user);
		await expectRowOpen(true);

		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
		await expectRowOpen(false);
	});

	it('is kept until the last open row is closed', async () => {
		const user = userEvent.setup();
		renderTable();
		await editFirstClosedRow(user);
		await editFirstClosedRow(user);
		expect(screen.getAllByRole('button', { name: 'Cancel row edit' })).toHaveLength(2);
		await expectRowOpen(true);

		await user.click(screen.getAllByRole('button', { name: 'Cancel row edit' })[0]);
		await waitFor(() => expect(screen.getAllByRole('button', { name: 'Cancel row edit' })).toHaveLength(1));
		await expectRowOpen(true);

		await user.click(screen.getByRole('button', { name: 'Cancel row edit' }));
		await expectRowOpen(false);
	});

	it('is made for an open row even when the table is not in edit mode', async () => {
		const user = userEvent.setup();
		renderTable({ isInEditMode: false });

		await editFirstClosedRow(user);
		expect(await screen.findByRole('button', { name: 'Cancel row edit' })).toBeInTheDocument();
		await expectRowOpen(true);
	});

	it('is dropped when the open row is no longer in the table', async () => {
		const user = userEvent.setup();
		const { rerender } = renderTable();
		await editFirstClosedRow(user);
		await expectRowOpen(true);

		rerender(tableWith({ entities: [{ id: 3, curie: 'AGRKB:3', name: 'third row' }] }));
		await expectRowOpen(false);
	});

	it('is dropped when the row is saved, and made again when the save fails', async () => {
		const user = userEvent.setup();
		renderTable();
		await editFirstClosedRow(user);

		await user.click(screen.getByRole('button', { name: 'Save row' }));
		await expectRowOpen(false);
		expect(mutate).toHaveBeenCalledTimes(1);

		const [, { onError }] = mutate.mock.calls[0];
		act(() => onError({ response: { data: { errorMessage: 'Could not update', errorMessages: {} } } }));
		await expectRowOpen(true);
		expect(screen.getByRole('button', { name: 'Cancel row edit' })).toBeInTheDocument();
	});
});
