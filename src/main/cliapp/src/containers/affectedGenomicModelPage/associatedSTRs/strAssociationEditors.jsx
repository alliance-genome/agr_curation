import { ControlledVocabularyTableEditor } from '../../../components/Editors/dropdown/vocabulary/ControlledVocabularyTableEditor';
import { AutocompleteSingleTableEditor } from '../../../components/Editors/autocomplete/base/AutocompleteSingleTableEditor';
import { BooleanTableEditor } from '../../../components/Editors/dropdown/boolean/BooleanTableEditor';
import { strSearchConfig } from '../../../components/Editors/autocomplete/sequenceTargetingReagent/utils';
import { strSearchText } from './strAssociationRows';

const OBJECT_FIELD = 'agmSequenceTargetingReagentAssociationObject';

/**
 * The editors of an AGM - STR association's editable columns, keyed by the column's field: the relation dropdown, the
 * STR autosuggest, and internal and obsolete. They read and write rows through the table strategy their table is
 * given.
 *
 * @param {Object[]} [relationTerms] the agm_str_relation term set, undefined until it loads
 * @returns {Object<string, (editorOptions: Object) => JSX.Element>}
 */
export const strAssociationEditors = (relationTerms) => ({
	relation: (editorOptions) => (
		<ControlledVocabularyTableEditor
			editorOptions={editorOptions}
			field="relation"
			options={relationTerms}
			dataKey="id"
			showClear={false}
		/>
	),
	[OBJECT_FIELD]: (editorOptions) => (
		<AutocompleteSingleTableEditor
			editorOptions={editorOptions}
			field={OBJECT_FIELD}
			subField="primaryExternalId"
			toDisplay={strSearchText}
			{...strSearchConfig}
		/>
	),
	internal: (editorOptions) => <BooleanTableEditor editorOptions={editorOptions} field="internal" />,
	obsolete: (editorOptions) => <BooleanTableEditor editorOptions={editorOptions} field="obsolete" />,
});
