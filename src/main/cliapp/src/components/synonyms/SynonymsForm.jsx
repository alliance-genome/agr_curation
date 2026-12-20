import { Button } from 'primereact/button';
import { useRef } from 'react';
import { FormTableWrapper } from '../FormTableWrapper';
import { useSubResource } from '../SubResourcesContext';
import { TableEditorProvider } from '../Editors/fields/TableEditorContext';
import { useSubResourceRows } from '../../hooks/useSubResourceRows';
import { useControlledVocabularyService } from '../../service/useControlledVocabularyService';
import { SubResourceSaveButton } from '../SubResourceSaveButton';
import { SubResourceLoadError } from '../SubResourceLoadError';
import { useSubResourceFormStrategy } from '../../hooks/useSubResourceFormStrategy';
import { addDataKey, KEEP_ROWS_IN_EDIT_MODE } from '../../utils/rows';
import { SynonymsFormTable } from './SynonymsFormTable';
import { PlainSynonymsFormTable } from './PlainSynonymsFormTable';

/**
 * A detail or create page's synonyms section.
 *
 * Its rows are saved by the page along with the entity, and on the detail page also by this section's own
 * button, which saves them alone. Synonyms are written through their own sub-resource rather than in the
 * entity payload, so either save makes that call itself.
 *
 * @param {Object} props
 * @param {string} props.type the name the page provides the list under
 * @param {string} [props.labelColumnSize] grid class for the section label column
 * @param {'detail'|'create'} [props.mode]
 * @param {boolean} [props.plainSynonyms] - whether the entity holds its synonyms as plain strings, as a reagent does,
 *   rather than as slot annotations with a scope, name type and evidence
 */
export const SynonymsForm = ({ type, labelColumnSize, mode = 'detail', plainSynonyms = false }) => {
	const subResource = useSubResource(type);
	const { rows: synonyms, isDirty } = subResource;
	const { editingRows, addRow, deletionHandler } = useSubResourceRows(subResource, { prepend: true });
	const strategy = useSubResourceFormStrategy(subResource);
	const tableRef = useRef(null);
	const isDetail = mode === 'detail';
	const synonymScopeTerms = useControlledVocabularyService('synonym_scope');
	// Synonym name types come from the name_type vocabulary, where symbol and full name use a
	// vocabulary term set.
	const nameTypeTerms = useControlledVocabularyService('name_type');

	const createNewRowHandler = (event) => {
		event.preventDefault();
		const newRow = plainSynonyms
			? { synonym: '' }
			: {
					synonymUrl: '',
					internal: false,
					obsolete: false,
					nameType: null,
					formatText: '',
					displayText: '',
				};

		addDataKey(newRow);
		addRow(newRow);
	};

	return (
		<FormTableWrapper
			labelColumnSize={labelColumnSize}
			table={
				<TableEditorProvider strategy={strategy}>
					{plainSynonyms ? (
						<PlainSynonymsFormTable
							synonyms={synonyms}
							editingRows={editingRows}
							onRowEditChange={KEEP_ROWS_IN_EDIT_MODE}
							tableRef={tableRef}
							deletionHandler={deletionHandler}
						/>
					) : (
						<SynonymsFormTable
							synonyms={synonyms}
							editingRows={editingRows}
							onRowEditChange={KEEP_ROWS_IN_EDIT_MODE}
							tableRef={tableRef}
							deletionHandler={deletionHandler}
							synonymScopeTerms={synonymScopeTerms}
							nameTypeTerms={nameTypeTerms}
						/>
					)}
				</TableEditorProvider>
			}
			tableName="Synonyms"
			showTable={synonyms.length > 0}
			isPending={isDetail && isDirty}
			titleAction={isDetail && <SubResourceSaveButton type={type} />}
			button={
				<>
					<Button label="Add Synonym" onClick={createNewRowHandler} className="w-4 p-button-text" />
					<SubResourceLoadError type={type} />
				</>
			}
		/>
	);
};
