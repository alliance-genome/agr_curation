import { AssociationsForm } from '../../../components/associations/AssociationsForm';
import { OBJECT_SEARCH_TEXT_FIELD } from '../../../utils/associationRows';
import { STR_ASSOCIATION_COLUMNS } from './strAssociationColumns';
import { strAssociationEditors } from './strAssociationEditors';
import { strSearchText } from './strAssociationRows';

const OBJECT_FIELD = 'agmSequenceTargetingReagentAssociationObject';

// Each column's filter and sort key: the relation's name, the STR's name and identifier, and the plain fields.
const FILTER_FIELDS = {
	relation: 'relation.name',
	[OBJECT_FIELD]: OBJECT_SEARCH_TEXT_FIELD,
	internal: 'internal',
	obsolete: 'obsolete',
	createdBy: 'createdBy.uniqueId',
	dateCreated: 'dateCreated',
	updatedBy: 'updatedBy.uniqueId',
	dateUpdated: 'dateUpdated',
};

const NEW_ROW_FIELDS = { internal: false, obsolete: false };

/**
 * The AGM detail and create pages' STR associations section: one row per AGM - STR association, with the table
 * pop-up's columns and editors.
 *
 * @param {Object} props
 * @param {'detail'|'create'} [props.mode]
 */
export const StrAssociationsForm = ({ mode = 'detail' }) => (
	<AssociationsForm
		type="agmSequenceTargetingReagentAssociations"
		objectField={OBJECT_FIELD}
		relationTermSet="agm_str_relation"
		searchText={strSearchText}
		columns={STR_ASSOCIATION_COLUMNS}
		editorsFor={strAssociationEditors}
		filterFields={FILTER_FIELDS}
		tableName="AGM STR Associations"
		addLabel="Add STR Association"
		newRowFields={NEW_ROW_FIELDS}
		mode={mode}
	/>
);
