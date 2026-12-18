import { AddButton } from '../../../components/Actions/AddButton';
import { FormTableWrapper } from '../../../components/FormTableWrapper';
import { useSubResource } from '../../../components/SubResourcesContext';
import { SubResourceSaveButton } from '../../../components/SubResourceSaveButton';
import { SubResourceLoadError } from '../../../components/SubResourceLoadError';
import { TableEditorProvider } from '../../../components/Editors/fields/TableEditorContext';
import { useSubResourceRows } from '../../../hooks/useSubResourceRows';
import { useDataKeyRowsStrategy } from '../../../components/Editors/fields/strategies/useDataKeyRowsStrategy';
import { useVocabularyTermSetService } from '../../../service/useVocabularyTermSetService';
import { addDataKey } from '../../../utils/rows';
import { ConstructCassettesTable } from './ConstructCassettesTable';
import { asTypedCassette } from '../utils';

const TYPE = 'constructCassetteAssociations';
const OBJECT_FIELD = 'constructCassetteAssociationObject';

/**
 * The construct detail page's cassettes section: one row per construct cassette association, whose trash icon removes
 * the association and leaves the cassette itself alone. A new row, added below the others so the save reports a
 * duplicate on it rather than on the row already held, picks its relation and a cassette from the autosuggest in the
 * table. Its rows are saved by the page along with the construct, and on the detail page also by this section's own
 * button, which saves them alone.
 *
 * @param {Object} props
 * @param {'detail'|'create'} [props.mode]
 */
export const CassettesForm = ({ mode = 'detail' }) => {
	const subResource = useSubResource(TYPE);
	const { rows: associations, setRows, errorMessages, isDirty, isLoading, loadError } = subResource;
	const { addRow, deletionHandler } = useSubResourceRows(subResource);
	const strategy = useDataKeyRowsStrategy({
		rows: associations,
		errors: errorMessages,
		write: ({ rowKey, field, value }) =>
			setRows((previous) =>
				previous.map((row) =>
					row.dataKey === rowKey ? { ...row, [field]: field === OBJECT_FIELD ? asTypedCassette(value) : value } : row
				)
			),
	});
	const relationTerms = useVocabularyTermSetService('construct_cassette_relation');
	const isDetail = mode === 'detail';

	const createNewRowHandler = (event) => {
		event.preventDefault();
		const newRow = {
			relation: null,
			[OBJECT_FIELD]: null,
			evidence: [],
			relatedNotes: [],
			internal: false,
			obsolete: false,
		};
		addDataKey(newRow);
		addRow(newRow);
	};

	return (
		<FormTableWrapper
			table={
				<TableEditorProvider strategy={strategy}>
					<ConstructCassettesTable
						associations={associations}
						deletionHandler={deletionHandler}
						relationTerms={relationTerms}
					/>
				</TableEditorProvider>
			}
			tableName="Cassettes"
			showTable={associations?.length > 0}
			isPending={isDetail && isDirty}
			titleAction={isDetail && <SubResourceSaveButton type={TYPE} />}
			button={
				<>
					<AddButton
						label="Add Cassette"
						onClick={createNewRowHandler}
						disabled={isLoading || Boolean(loadError)}
						className="w-4"
					/>
					<SubResourceLoadError type={TYPE} />
				</>
			}
		/>
	);
};
