import { Button } from 'primereact/button';
import { FormTableWrapper } from '../../../components/FormTableWrapper';
import { useSubResource } from '../../../components/SubResourcesContext';
import { SubResourceSaveButton } from '../../../components/SubResourceSaveButton';
import { SubResourceLoadError } from '../../../components/SubResourceLoadError';
import { TableEditorProvider } from '../../../components/Editors/fields/TableEditorContext';
import { useDataKeyRowsStrategy } from '../../../components/Editors/fields/strategies/useDataKeyRowsStrategy';
import { useSubResourceRows } from '../../../hooks/useSubResourceRows';
import { useVocabularyTermSetService } from '../../../service/useVocabularyTermSetService';
import { addDataKey, KEEP_ROWS_IN_EDIT_MODE } from '../../../utils/rows';
import { StrAssociationsFormTable } from './StrAssociationsFormTable';
import { strSearchText } from './strAssociationRows';

const TYPE = 'agmSequenceTargetingReagentAssociations';
const OBJECT_FIELD = 'agmSequenceTargetingReagentAssociationObject';

/**
 * The AGM detail and create pages' STR associations section: one row per AGM - STR association, always in edit mode,
 * whose trash icon removes the association and leaves the STR itself alone. A new row is added below the others, so
 * the save reports a duplicate on it rather than on the row already held. Its rows are saved by the page's Save along
 * with the AGM, and on the detail page also by this section's own button, which saves them alone.
 *
 * @param {Object} props
 * @param {'detail'|'create'} [props.mode]
 */
export const StrAssociationsForm = ({ mode = 'detail' }) => {
	const subResource = useSubResource(TYPE);
	const { rows: associations, errorMessages, isDirty, isLoading, loadError } = subResource;
	const { editingRows, addRow, updateRow, deletionHandler } = useSubResourceRows(subResource);
	const relationTerms = useVocabularyTermSetService('agm_str_relation');
	const isDetail = mode === 'detail';

	const strategy = useDataKeyRowsStrategy({
		rows: associations,
		errors: errorMessages,
		write: ({ rowKey, field, value }) =>
			updateRow(rowKey, (association) => ({
				...association,
				[field]: value,
				...(field === OBJECT_FIELD ? { strSearchFilter: strSearchText(value) } : {}),
			})),
	});

	const createNewRowHandler = (event) => {
		event.preventDefault();
		const newRow = { relation: null, [OBJECT_FIELD]: null, internal: false, obsolete: false, strSearchFilter: '' };
		addDataKey(newRow);
		addRow(newRow);
	};

	return (
		<FormTableWrapper
			table={
				<TableEditorProvider strategy={strategy}>
					<StrAssociationsFormTable
						associations={associations}
						editingRows={editingRows}
						onRowEditChange={KEEP_ROWS_IN_EDIT_MODE}
						deletionHandler={deletionHandler}
						relationTerms={relationTerms}
					/>
				</TableEditorProvider>
			}
			tableName="AGM STR Associations"
			showTable={associations.length > 0}
			isPending={isDetail && isDirty}
			titleAction={isDetail && <SubResourceSaveButton type={TYPE} />}
			button={
				<>
					<Button
						label="Add STR Association"
						onClick={createNewRowHandler}
						disabled={isLoading || Boolean(loadError)}
						className="w-4 p-button-text"
					/>
					<SubResourceLoadError type={TYPE} />
				</>
			}
		/>
	);
};
