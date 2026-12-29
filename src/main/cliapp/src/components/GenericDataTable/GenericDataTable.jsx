import React, { useRef, useMemo, useCallback } from 'react';

import { DataTable } from 'primereact/datatable';
import { Dialog } from 'primereact/dialog';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { MultiSelect } from 'primereact/multiselect';

import { FilterComponent } from '../Filters/FilterComponent';
import { DataTableHeaderTemplate } from '../DataTableHeaderFooterTemplate';
import { DeleteAction } from '../Actions/DeletionAction';
import { DuplicationAction } from '../Actions/DuplicationAction';
import { EntityDetailsAction } from '../Actions/EntityDetailsAction';
import { RowEditorAction } from '../Actions/RowEditorAction';

import { filterColumns, orderColumns, getDetailIdentifier } from '../../utils/utils';
import { useGenericDataTable } from './useGenericDataTable';
import { useDeleteOrDeprecateDialogs } from '../DeleteOrDeprecateDialogs';

import './styles.scss';
import { DataTableFooter } from './DataTableFooter';
import { TableEditorProvider } from '../Editors/fields/TableEditorContext';
import { usePrimeRowEditStrategy } from '../Editors/fields/strategies/usePrimeRowEditStrategy';

/**
 * The table behind every main entity table: one page of records with paging, sorting, filters, and columns that can
 * be reordered, resized and hidden. When it is editable, rows are edited in place, and it can offer to delete,
 * deprecate and duplicate them. While a row is open for editing, the table is in edit mode, which turns off the
 * controls that could move the user away from the row.
 *
 * @param {Object} props
 * @param {string} props.tableName - shown in the title, as "<tableName> Table". "Disease Annotations" also turns on a
 *   check, before a row is saved, that its subject and SGD strain background were picked from the suggestions
 * @param {string} props.endpoint - the entity's REST endpoint, which the filters use to load their options
 * @param {Object[]} props.columns - the data columns: `header`, `field`, `columnKey`, `sortField`, `sortable`,
 *   `filterConfig`, `body` and `editor`
 * @param {Object[]} props.entities - the records of the current page
 * @param {(entities: Object[]|((previousEntities: Object[]) => Object[])) => void} props.setEntities - the state setter
 *   for `entities`, also called with an updater function
 * @param {number} props.totalRecords - the number of records on all pages
 * @param {(totalRecords: number) => void} props.setTotalRecords
 * @param {Object} props.tableState - the page, sorting, filters, and column order, widths and selection
 * @param {(tableState: Object) => void} props.setTableState - saves the table state
 * @param {number} props.defaultColumnWidth - the width every column returns to on Reset Table, in vw
 * @param {Object} [props.defaultFilters] - the filters Reset Table returns to
 * @param {{toast_topleft: Object, toast_topright: Object}} props.toasts - refs to the toasts that show messages
 * @param {Object} props.errorObject - the rows' field errors, keyed by row index and then field, with their state
 *   setters: `errorMessages` and `setErrorMessages` for the server's, and optionally `uiErrorMessages` and
 *   `setUiErrorMessages` for those found before a row is sent
 * @param {boolean} props.fetching - whether the records are loading
 * @param {boolean} props.isEditable - shows the Edit column. Without it there is no delete or duplicate column either
 * @param {Object} [props.mutation] - the TanStack Query mutation that saves or deprecates one row
 * @param {string[]} [props.curieFields] - fields sent as only `{ curie }` when a row is saved
 * @param {string[]} [props.idFields] - fields sent as only `{ id }` when a row is saved
 * @param {boolean} [props.deletionEnabled] - shows the delete column
 * @param {(entity: Object) => Promise<{isError: boolean, message?: string}>} [props.deletionMethod] - deletes a record
 * @param {boolean} [props.deprecateOption=false] - lets the delete dialog deprecate the record instead
 * @param {boolean} [props.duplicationEnabled] - shows the duplicate column
 * @param {(entity: Object) => void} [props.handleDuplication] - starts a new record from a row
 * @param {boolean} [props.hasDetails=false] - shows the column that links to a record's detail page
 * @param {string} [props.detailsEndpoint=props.endpoint] - the route of the detail page
 * @param {(entity: Object) => string|null} [props.getDetailsIdentifier=getDetailIdentifier] - gives the identifier
 *   used in the link to the detail page
 * @param {(isInEditMode: boolean) => JSX.Element} [props.headerButtons] - renders the buttons above the table
 * @param {string} [props.dataKey='id'] - the property that identifies a row
 * @param {boolean} [props.modReset=false] - shows the button that resets the table to the MOD's defaults
 * @param {boolean} [props.highlightObsolete=true] - grays out obsolete rows
 * @param {string[]} [props.aggregationFields] - passed on to the column filters
 * @returns {JSX.Element}
 */
export const GenericDataTable = (props) => {
	const {
		tableName,
		aggregationFields,
		endpoint,
		columns,
		headerButtons,
		handleDuplication,
		hasDetails = false,
		// Overrides for a table whose detail-page route differs from its REST search endpoint, or
		// whose entities need a different identifier resolution than getDetailIdentifier's default.
		detailsEndpoint = endpoint,
		getDetailsIdentifier = getDetailIdentifier,
		dataKey = 'id',
		deprecateOption = false,
		modReset = false,
		highlightObsolete = true,
		fetching,
		isEditable,
	} = props;

	// SCRUM-6933: deleting and duplicating are edits, so a table that is not editable has neither column. Hiding
	// their cells instead left their header cells in place, which shifted every row two columns left of its header.
	const deletionEnabled = Boolean(props.deletionEnabled && isEditable);
	const duplicationEnabled = Boolean(props.duplicationEnabled && isEditable);

	const {
		setSelectedColumnNames,
		tableStateConfirm,
		onFilter,
		entities,
		dataTable,
		editingRows,
		onRowEditInit,
		onRowEditCancel,
		onRowEditSave,
		onRowEditChange,
		onSort,
		colReorderHandler,
		handleColumnResizeEnd,
		totalRecords,
		onLazyLoad,
		handleDeletion,
		handleDeprecation,
		tableState,
		exceptionDialog,
		setExceptionDialog,
		setToModDefault,
		resetTableState,
		exceptionMessage,
		errorMessages,
		uiErrorMessages,
	} = useGenericDataTable({ ...props, deletionEnabled, duplicationEnabled });

	const toast_topleft = useRef(null);
	const toast_topright = useRef(null);
	const { openDeleteOrDeprecateDialog, deleteOrDeprecateDialogs } = useDeleteOrDeprecateDialogs({
		deprecateOption,
		onDelete: handleDeletion,
		onDeprecate: handleDeprecation,
	});
	const strategy = usePrimeRowEditStrategy({ errorMessages, uiErrorMessages });

	const isInEditMode = Boolean(entities?.some((entity) => editingRows[entity?.[dataKey]]));

	const createMultiselectComponent = () => {
		return (
			<MultiSelect
				aria-label="columnToggle"
				value={tableState.selectedColumnNames}
				options={tableState.defaultColumnNames}
				filter
				resetFilterOnHide
				onChange={(e) => {
					let orderedSelectedColumnNames = tableState.orderedColumnNames.filter((columnName) => {
						return e.value.some((selectedColumn) => selectedColumn === columnName);
					});

					setSelectedColumnNames(orderedSelectedColumnNames);
				}}
				className="w-20rem text-center"
				disabled={isInEditMode}
				maxSelectedLabels={4}
			/>
		);
	};

	const header = (
		<DataTableHeaderTemplate
			title={tableName + ' Table'}
			tableState={tableState}
			multiselectComponent={createMultiselectComponent()}
			buttons={headerButtons ? headerButtons(isInEditMode) : undefined}
			tableStateConfirm={tableStateConfirm}
			setToModDefault={setToModDefault}
			resetTableState={resetTableState}
			isInEditMode={isInEditMode}
			modReset={modReset}
		/>
	);

	const filterComponentTemplate = useCallback(
		(config) => {
			return (
				<FilterComponent
					filterConfig={config}
					isInEditMode={isInEditMode}
					onFilter={onFilter}
					aggregationFields={aggregationFields}
					tableState={tableState}
					endpoint={endpoint}
				/>
			);
		},
		[isInEditMode, onFilter, aggregationFields, tableState, endpoint]
	);

	const columnList = useMemo(() => {
		const orderedColumns = orderColumns(columns, tableState.orderedColumnNames);
		const filteredColumns = filterColumns(orderedColumns, tableState.selectedColumnNames);
		return filteredColumns.map((col) => {
			if (col) {
				const key = col.columnKey || col.field;
				return (
					<Column
						style={{
							minWidth: `${tableState.columnWidths[key]}vw`,
							maxWidth: `${tableState.columnWidths[key]}vw`,
							padding: '4px 10px 4px',
						}}
						headerClassName="surface-0"
						showClearButton={false}
						columnKey={key}
						key={key}
						field={col.field}
						sortField={col.sortField || col.columnKey}
						filterField={col.filterField || col.columnKey}
						header={col.header}
						body={col.body}
						sortable={col.sortable && !isInEditMode}
						filter
						editor={col.editor}
						showFilterMenu={false}
						filterElement={() => filterComponentTemplate(col.filterConfig)}
						headerStyle={{ padding: '1rem' }}
					/>
				);
			} else {
				return null;
			}
		});
	}, [
		columns,
		tableState.orderedColumnNames,
		tableState.selectedColumnNames,
		tableState.columnWidths,
		isInEditMode,
		filterComponentTemplate,
	]);

	const showDeleteOrDeprecateDialog = (props) => {
		let _idToDelete = props.rowData ? props.rowData[dataKey] : props[dataKey];
		openDeleteOrDeprecateDialog(_idToDelete, props);
	};

	const deleteAction = (props, disabled) => {
		return (
			<DeleteAction
				className="p-0 text-base"
				disabled={disabled}
				deletionHandler={() => showDeleteOrDeprecateDialog(props)}
			/>
		);
	};

	const hideExceptionDialog = () => {
		setExceptionDialog(false);
	};

	const exceptionDialogFooter = () => {
		return (
			<React.Fragment>
				<Button label="OK" icon="pi pi-times" className="p-button-text" onClick={hideExceptionDialog} />
			</React.Fragment>
		);
	};

	const getRowClass = (props) => {
		if (props?.obsolete && highlightObsolete) {
			return 'bg-gray-500 text-white';
		}
		return null;
	};

	return (
		<div className="card">
			<Toast ref={toast_topleft} position="top-left" />
			<Toast ref={toast_topright} position="top-right" />
			<TableEditorProvider strategy={strategy}>
				<DataTable
					dataKey={dataKey}
					value={entities}
					header={header}
					ref={dataTable}
					filterDisplay="row"
					scrollHeight="62vh"
					scrollable={true}
					className={isInEditMode ? 'row-open' : undefined}
					tableClassName="p-datatable-md"
					editMode="row"
					onRowEditInit={onRowEditInit}
					onRowEditCancel={onRowEditCancel}
					onRowEditSave={onRowEditSave}
					editingRows={editingRows}
					onRowEditChange={onRowEditChange}
					sortMode="multiple"
					removableSort={true}
					onSort={onSort}
					multiSortMeta={tableState.multiSortMeta}
					onColReorder={colReorderHandler}
					reorderableColumns={true}
					resizableColumns={true}
					columnResizeMode="expand"
					showGridlines={true}
					onColumnResizeEnd={handleColumnResizeEnd}
					totalRecords={totalRecords}
					lazy={true}
					rowClassName={(props) => getRowClass(props)}
					loading={fetching}
					loadingIcon="pi pi-spin pi-spinner"
					footer={
						<DataTableFooter
							first={tableState.first}
							rows={tableState.rows}
							totalRecords={totalRecords}
							onLazyLoad={onLazyLoad}
							isInEditMode={isInEditMode}
						/>
					}
				>
					{isEditable && (
						<Column
							field="rowEditor"
							rowEditor
							body={(rowData, options) => <RowEditorAction rowEditor={options.rowEditor} />}
							className={`text-center row-editor-column p-0 text-base`}
							bodyStyle={{ textAlign: 'center' }}
							frozen
							headerClassName={`surface-0 row-editor-column sticky`}
						/>
					)}
					{deletionEnabled && (
						<Column
							field="delete"
							editor={(props) => deleteAction(props, true)}
							body={(props) => deleteAction(props, isInEditMode)}
							className="text-center p-0 action-column"
							bodyStyle={{ textAlign: 'center' }}
							frozen
							headerClassName="surface-0 action-column sticky"
						/>
					)}
					{duplicationEnabled && (
						<Column
							field="duplicate"
							editor={(props) => (
								<DuplicationAction props={props} handleDuplication={handleDuplication} disabled={true} />
							)}
							body={(props) => (
								<DuplicationAction props={props} handleDuplication={handleDuplication} disabled={isInEditMode} />
							)}
							className="text-center p-0 action-column"
							bodyStyle={{ textAlign: 'center' }}
							frozen
							headerClassName="surface-0 action-column sticky"
						/>
					)}
					{hasDetails && (
						<Column
							field="details"
							editor={(props) => (
								<EntityDetailsAction
									endpoint={detailsEndpoint}
									identifier={getDetailsIdentifier(props.rowData)}
									disabled={true}
								/>
							)}
							body={(props) => (
								<EntityDetailsAction
									endpoint={detailsEndpoint}
									identifier={getDetailsIdentifier(props)}
									disabled={isInEditMode}
								/>
							)}
							className="text-center p-0 action-column"
							bodyStyle={{ textAlign: 'center' }}
							frozen
							headerClassName="surface-0 action-column sticky"
						/>
					)}
					{columnList}
				</DataTable>
			</TableEditorProvider>

			{deleteOrDeprecateDialogs}

			<Dialog
				visible={exceptionDialog}
				className="w-34rem"
				header="Exception"
				modal
				footer={exceptionDialogFooter}
				onHide={hideExceptionDialog}
			>
				<div className="error-message-dialog">
					<i className="pi pi-ban mr-3 text-4xl" />
					{<span>Exception Occurred!!</span>}
				</div>
				<hr />
				<div className="error-message-detail">{<span className="text-sm">{exceptionMessage}</span>}</div>
			</Dialog>
		</div>
	);
};
