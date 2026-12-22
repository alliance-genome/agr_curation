import { Button } from 'primereact/button';
import { FormTableWrapper } from '../FormTableWrapper';
import { useSubResource } from '../SubResourcesContext';
import { SubResourceSaveButton } from '../SubResourceSaveButton';
import { SubResourceLoadError } from '../SubResourceLoadError';
import { TableEditorProvider } from '../Editors/fields/TableEditorContext';
import { useDataKeyRowsStrategy } from '../Editors/fields/strategies/useDataKeyRowsStrategy';
import { useSubResourceRows } from '../../hooks/useSubResourceRows';
import { useVocabularyTermSetService } from '../../service/useVocabularyTermSetService';
import { addDataKey, KEEP_ROWS_IN_EDIT_MODE } from '../../utils/rows';
import { OBJECT_SEARCH_TEXT_FIELD } from '../../utils/associationRows';
import { AssociationsFormTable } from './AssociationsFormTable';

/**
 * A detail or create page's section for a list of associations, each naming a relation and an entity picked from an
 * autosuggest: one row per association, always in edit mode, whose trash icon removes the association and leaves the
 * entity itself alone. A new row is added above the others. Its rows are saved by the page's Save along with the
 * entity, and on the detail page also by this section's own button, which saves them alone. The rows are read and
 * written as `associationRows` in `utils/associationRows.js` readies them.
 *
 * @param {Object} props
 * @param {string} props.type - the name the page provides the list under
 * @param {string} props.objectField - the association's field holding the picked entity
 * @param {string} props.relationTermSet - the vocabulary term set the relations come from
 * @param {(object: Object|null) => string} props.searchText - the text the object column filters and sorts on
 * @param {import('./AssociationsFormTable').AssociationColumn[]} props.columns - the table's columns
 * @param {(relationTerms?: Object[]) => Object<string, Function>} props.editorsFor - the editable columns' editors,
 *   keyed by field, given the relation terms, which are undefined until they load
 * @param {Object<string, string>} props.filterFields - the filter and sort key of each column that can be filtered
 *   and sorted, keyed by field
 * @param {string} props.tableName - the section's heading
 * @param {string} props.addLabel - the label of the button that adds a row
 * @param {Object} [props.newRowFields] - the fields a new row starts with besides its relation and object
 * @param {'detail'|'create'} [props.mode]
 */
export const AssociationsForm = ({
	type,
	objectField,
	relationTermSet,
	searchText,
	columns,
	editorsFor,
	filterFields,
	tableName,
	addLabel,
	newRowFields = {},
	mode = 'detail',
}) => {
	const subResource = useSubResource(type);
	const { rows: associations, errorMessages, isDirty, isLoading, loadError } = subResource;
	const { editingRows, addRow, updateRow, deletionHandler } = useSubResourceRows(subResource, { prepend: true });
	const relationTerms = useVocabularyTermSetService(relationTermSet);
	const isDetail = mode === 'detail';

	const strategy = useDataKeyRowsStrategy({
		rows: associations,
		errors: errorMessages,
		write: ({ rowKey, field, value }) =>
			updateRow(rowKey, (association) => ({
				...association,
				[field]: value,
				...(field === objectField ? { [OBJECT_SEARCH_TEXT_FIELD]: searchText(value) } : {}),
			})),
	});

	const createNewRowHandler = (event) => {
		event.preventDefault();
		const newRow = { relation: null, [objectField]: null, ...newRowFields, [OBJECT_SEARCH_TEXT_FIELD]: '' };
		addDataKey(newRow);
		addRow(newRow);
	};

	return (
		<FormTableWrapper
			table={
				<TableEditorProvider strategy={strategy}>
					<AssociationsFormTable
						associations={associations}
						editingRows={editingRows}
						onRowEditChange={KEEP_ROWS_IN_EDIT_MODE}
						deletionHandler={deletionHandler}
						columns={columns}
						editors={editorsFor(relationTerms)}
						filterFields={filterFields}
					/>
				</TableEditorProvider>
			}
			tableName={tableName}
			showTable={associations.length > 0}
			isPending={isDetail && isDirty}
			titleAction={isDetail && <SubResourceSaveButton type={type} />}
			button={
				<>
					<Button
						label={addLabel}
						onClick={createNewRowHandler}
						disabled={isLoading || Boolean(loadError)}
						className="w-4 p-button-text"
					/>
					<SubResourceLoadError type={type} />
				</>
			}
		/>
	);
};
