import { useEffect, useRef, useState } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { MultiSelect } from 'primereact/multiselect';
import { DeleteAction } from '../Actions/DeletionAction';

/**
 * @typedef {Object} AssociationColumn
 * @property {string} field the association's field the column shows, and the field its editor writes
 * @property {string} header
 * @property {(association: Object) => JSX.Element} body the read-only cell
 */

const initialFilters = (filterFields) =>
	Object.fromEntries(
		Object.entries(filterFields).map(([field, filterField]) => [
			filterField,
			{ value: null, matchMode: field === 'relation' ? 'in' : 'contains' },
		])
	);

/**
 * A detail or create page's association section table: every row always in edit mode, paged, sortable and
 * filterable by the columns `filterFields` names, with a delete action per row. The relation column filters by the relations the rows hold. When a row is
 * added, the filters and sort are cleared and the first page shown, where the new row is. Its editors read and write
 * rows through the table strategy its parent provides.
 *
 * @param {Object} props
 * @param {Object[]} props.associations - rows, each carrying a `dataKey`
 * @param {Object} props.editingRows - PrimeReact editing state, keyed by `dataKey`
 * @param {Function} props.onRowEditChange - PrimeReact row-edit handler
 * @param {Function} props.deletionHandler - `(event, dataKey)`
 * @param {AssociationColumn[]} props.columns - the columns after the delete action, in display order
 * @param {Object<string, (editorOptions: Object) => JSX.Element>} props.editors - the editable columns' editors,
 *   keyed by field; the other columns show their read-only cell
 * @param {Object<string, string>} props.filterFields - the filter and sort key of each column that can be filtered
 *   and sorted, keyed by field
 */
export const AssociationsFormTable = ({
	associations,
	editingRows,
	onRowEditChange,
	deletionHandler,
	columns,
	editors,
	filterFields,
}) => {
	const [rows, setRows] = useState(5);
	const [first, setFirst] = useState(0);
	const [filters, setFilters] = useState(() => initialFilters(filterFields));
	const [sort, setSort] = useState({ sortField: null, sortOrder: null });

	// A row added above the others lands on the first page; another page, a filter or a sort would hide or move it.
	const rowCount = useRef(associations.length);
	useEffect(() => {
		if (associations.length > rowCount.current) {
			setFilters(initialFilters(filterFields));
			setSort({ sortField: null, sortOrder: null });
			setFirst(0);
		}
		rowCount.current = associations.length;
	}, [associations.length, filterFields]);

	const relationNames = [...new Set(associations.map((association) => association.relation?.name).filter(Boolean))];

	return (
		<DataTable
			value={associations}
			dataKey="dataKey"
			showGridlines
			editMode="row"
			removableSort
			filterDisplay="row"
			filters={filters}
			sortField={sort.sortField}
			sortOrder={sort.sortOrder}
			onSort={(options) => setSort({ sortField: options.sortField, sortOrder: options.sortOrder })}
			onFilter={(options) => setFilters(options.filters)}
			onPage={(options) => {
				setRows(options.rows);
				setFirst(options.first);
			}}
			size="small"
			editingRows={editingRows}
			onRowEditChange={onRowEditChange}
			cellMemo={false}
			paginator
			paginatorTemplate="CurrentPageReport FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
			currentPageReportTemplate="Showing {first} to {last} of {totalRecords}"
			rows={rows}
			first={first}
			rowsPerPageOptions={[5, 10, 20, 50]}
		>
			<Column
				editor={(editorOptions) => (
					<DeleteAction deletionHandler={deletionHandler} id={editorOptions.rowData?.dataKey} />
				)}
				className="max-w-4rem"
				bodyClassName="text-center"
				headerClassName="surface-0"
				frozen
			/>
			{columns.map(({ field, header, body }) => (
				<Column
					key={field}
					field={field}
					header={header}
					headerClassName="surface-0"
					body={body}
					editor={editors[field] ?? ((editorOptions) => body(editorOptions.rowData))}
					sortable={field in filterFields}
					sortField={filterFields[field]}
					filter={field in filterFields}
					filterField={filterFields[field]}
					showFilterMenu={false}
					filterElement={
						field === 'relation'
							? (options) => (
									<MultiSelect
										value={options.value}
										options={relationNames}
										onChange={(event) => options.filterApplyCallback(event.value)}
										className="p-column-filter"
									/>
								)
							: undefined
					}
				/>
			))}
		</DataTable>
	);
};
