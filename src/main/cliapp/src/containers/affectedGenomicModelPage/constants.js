import { secondaryIdFields, slotAnnotationList, synonymFields } from '../../utils/slotAnnotations';
import {
	buildStrAssociationCopies,
	haveSameStrAssociations,
	markUnsavableStrAssociations,
	prepareStrAssociations,
	stripStrAssociation,
} from './associatedSTRs/strAssociationRows';

/**
 * The lists an AGM holds through sub-resources of its own, keyed by the name the pages provide each under. The pages
 * edit them only through those sub-resources; PUT /agm/updateDetail leaves them as stored.
 *
 * Each entry configures `useEntitySubResource` (`path`, `label`, `errorField`, `prepare`, `strip`, `isSame`, and
 * optionally `markUnsavableRows` with `unsavableRowsMessage`) and:
 * - `section` the form section that shows the list
 * - `buildCopies`, optional: turns the rows an AGM holds into rows for a new AGM, for Clone and Save & Add Another;
 *   a list without it starts a new AGM empty
 */
export const AGM_SUB_RESOURCES = {
	agmSynonyms: {
		...slotAnnotationList({
			path: 'synonyms',
			label: 'synonyms',
			errorField: 'agmSynonyms',
			fieldsOf: synonymFields,
		}),
		section: 'Synonyms',
	},
	agmSecondaryIds: {
		...slotAnnotationList({
			path: 'secondaryids',
			label: 'secondary IDs',
			errorField: 'agmSecondaryIds',
			fieldsOf: secondaryIdFields,
		}),
		// A secondary ID names the AGM it was given to, so a new AGM does not take it on.
		buildCopies: undefined,
		section: 'Secondary IDs',
	},
	agmSequenceTargetingReagentAssociations: {
		path: 'strassociations',
		label: 'STR associations',
		errorField: 'agmSequenceTargetingReagentAssociations',
		prepare: prepareStrAssociations,
		strip: stripStrAssociation,
		isSame: haveSameStrAssociations,
		buildCopies: buildStrAssociationCopies,
		markUnsavableRows: markUnsavableStrAssociations,
		unsavableRowsMessage: 'Some rows are marked',
		section: 'AGM STR Associations',
	},
};
