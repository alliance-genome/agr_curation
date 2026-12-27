import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { DeleteAction } from '../Actions/DeletionAction';
import { InputTextTableEditor } from '../Editors/text/InputTextTableEditor';

/**
 * Editable table of synonyms held as plain strings, as a reagent holds them, every row always in edit mode. Each row
 * holds its synonym as `synonym`. Its editors read and write rows through the table strategy its parent provides.
 *
 * @param {Object} props
 * @param {Object[]} props.synonyms - rows, each carrying a `dataKey`
 * @param {Object} props.editingRows - PrimeReact editing state, keyed by `dataKey`
 * @param {Function} props.onRowEditChange - PrimeReact row-edit handler
 * @param {Object} props.tableRef - ref to the DataTable
 * @param {Function} props.deletionHandler - `(event, dataKey)`
 * @returns {JSX.Element}
 */
export const PlainSynonymsFormTable = ({ synonyms, editingRows, onRowEditChange, tableRef, deletionHandler }) => (
	<DataTable
		value={synonyms}
		dataKey="dataKey"
		showGridlines
		editMode="row"
		size="small"
		editingRows={editingRows}
		cellMemo={false}
		onRowEditChange={onRowEditChange}
		ref={tableRef}
	>
		<Column
			editor={(editorOptions) => (
				<DeleteAction deletionHandler={deletionHandler} id={editorOptions?.rowData?.dataKey} />
			)}
			header="Actions"
			className="max-w-4rem"
			bodyClassName="text-center"
			headerClassName="surface-0"
			frozen
		/>
		<Column
			editor={(editorOptions) => <InputTextTableEditor editorOptions={editorOptions} field="synonym" />}
			field="synonym"
			header="Synonym"
			headerClassName="surface-0"
		/>
	</DataTable>
);
