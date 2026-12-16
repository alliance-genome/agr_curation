import { useEffect, useRef, useState } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { MultiSelect } from 'primereact/multiselect';
import { DeleteAction } from '../../../components/Actions/DeletionAction';
import { STR_ASSOCIATION_COLUMNS } from './strAssociationColumns';
import { strAssociationEditors } from './strAssociationEditors';

// Each column's filter and sort key: the relation's name, the STR's name and identifier, and the plain fields.
const FILTER_FIELDS = {
	relation: 'relation.name',
	agmSequenceTargetingReagentAssociationObject: 'strSearchFilter',
	internal: 'internal',
	obsolete: 'obsolete',
	createdBy: 'createdBy.uniqueId',
	dateCreated: 'dateCreated',
	updatedBy: 'updatedBy.uniqueId',
	dateUpdated: 'dateUpdated',
};

const initialFilters = () =>
	Object.fromEntries(
		Object.entries(FILTER_FIELDS).map(([field, filterField]) => [
			filterField,
			{ value: null, matchMode: field === 'relation' ? 'in' : 'contains' },
		])
	);

/**
 * The AGM STR Associations section's table: every row always in edit mode, paged, sortable and filterable, with the
 * table pop-up's columns and editors and a delete action per row. When a row is added, the filters and sort are
 * cleared and the last page shown, where the new row is. Its editors read and write rows through the table strategy
 * its parent provides.
 *
 * @param {Object} props
 * @param {Object[]} props.associations - rows, each carrying a `dataKey`
 * @param {Object} props.editingRows - PrimeReact editing state, keyed by `dataKey`
 * @param {Function} props.onRowEditChange - PrimeReact row-edit handler
 * @param {Function} props.deletionHandler - `(event, dataKey)`
 * @param {Object[]} [props.relationTerms] - the agm_str_relation term set, undefined until it loads
 */
export const StrAssociationsFormTable = ({
	associations,
	editingRows,
	onRowEditChange,
	deletionHandler,
	relationTerms,
}) => {
	const [rows, setRows] = useState(5);
	const [first, setFirst] = useState(0);
	const [filters, setFilters] = useState(initialFilters);
	const [sort, setSort] = useState({ sortField: null, sortOrder: null });
	const columnEditors = strAssociationEditors(relationTerms);

	// A row added below the others lands on the last page, and an active filter or sort would move or hide it.
	const rowCount = useRef(associations.length);
	useEffect(() => {
		if (associations.length > rowCount.current) {
			setFilters(initialFilters());
			setSort({ sortField: null, sortOrder: null });
			setFirst(Math.floor((associations.length - 1) / rows) * rows);
		}
		rowCount.current = associations.length;
	}, [associations.length, rows]);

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
			{STR_ASSOCIATION_COLUMNS.map(({ field, header, body }) => (
				<Column
					key={field}
					field={field}
					header={header}
					headerClassName="surface-0"
					body={body}
					editor={columnEditors[field] ?? ((editorOptions) => body(editorOptions.rowData))}
					sortable
					sortField={FILTER_FIELDS[field]}
					filter
					filterField={FILTER_FIELDS[field]}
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
