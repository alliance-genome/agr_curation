import { StringTemplate } from '../../../components/Templates/StringTemplate';
import { BooleanTemplate } from '../../../components/Templates/BooleanTemplate';
import { strLabel } from '../../../components/Editors/autocomplete/sequenceTargetingReagent/utils';

/**
 * The columns of an AGM - STR association, each with its header and a read-only cell: the relation, the STR's name and
 * identifier, internal and obsolete, then the audit fields.
 */
export const STR_ASSOCIATION_COLUMNS = [
	{
		field: 'relation',
		header: 'Relation',
		body: (association) => <StringTemplate string={association?.relation?.name} />,
	},
	{
		field: 'agmSequenceTargetingReagentAssociationObject',
		header: 'STR',
		body: (association) => (
			<StringTemplate string={strLabel(association?.agmSequenceTargetingReagentAssociationObject)} />
		),
	},
	{ field: 'internal', header: 'Internal', body: (association) => <BooleanTemplate value={association?.internal} /> },
	{ field: 'obsolete', header: 'Obsolete', body: (association) => <BooleanTemplate value={association?.obsolete} /> },
	{
		field: 'createdBy',
		header: 'Created By',
		body: (association) => <StringTemplate string={association?.createdBy?.uniqueId} />,
	},
	{
		field: 'dateCreated',
		header: 'Date Created',
		body: (association) => <StringTemplate string={association?.dateCreated} />,
	},
	{
		field: 'updatedBy',
		header: 'Updated By',
		body: (association) => <StringTemplate string={association?.updatedBy?.uniqueId} />,
	},
	{
		field: 'dateUpdated',
		header: 'Date Updated',
		body: (association) => <StringTemplate string={association?.dateUpdated} />,
	},
];
