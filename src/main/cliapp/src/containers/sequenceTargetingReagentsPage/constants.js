import { plainStringList } from '../../utils/plainStringLists';
import {
	buildCrossReferenceCopies,
	haveSameCrossReferences,
	prepareCrossReferences,
	seedResourceDescriptors,
	stripUiFields,
} from '../../components/crossReferences/utils';
import {
	buildRelatedNoteCopies,
	haveSameRelatedNotes,
	prepareRelatedNotes,
	stripRelatedNote,
} from '../../components/relatedNotes/utils';
import { haveSameReferences, prepareReferences, stripReference } from '../allelesPage/referencesTable/utils';
import { targetedGeneRows } from './targetedGenes/targetedGeneRows';

/**
 * The lists an STR holds through sub-resources of its own rather than in its payload, keyed by the name the detail
 * page provides each under, in the order the page saves them. PUT /sqtr/updateDetail leaves them as stored. Each
 * entry configures `useEntitySubResource` (`path`, `label`, `errorField`, `prepare`, `strip`, `isSame`, and
 * optionally `markUnsavableRows` with `unsavableRowsMessage`), and carries `buildCopies`, which turns the rows an STR
 * holds into rows for a new STR.
 */
export const STR_SUB_RESOURCES = {
	synonyms: plainStringList({ path: 'synonyms', label: 'synonyms', errorField: 'synonyms', rowField: 'synonym' }),
	secondaryIdentifiers: plainStringList({
		path: 'secondaryids',
		label: 'secondary IDs',
		errorField: 'secondaryIdentifiers',
		rowField: 'secondaryId',
	}),
	crossReferences: {
		path: 'crossreferences',
		label: 'cross references',
		errorField: 'crossReferences',
		prepare: prepareCrossReferences,
		strip: stripUiFields,
		isSame: haveSameCrossReferences,
		buildCopies: async (crossReferences) => seedResourceDescriptors(buildCrossReferenceCopies(crossReferences)),
	},
	sequenceTargetingReagentGeneAssociations: {
		path: 'geneassociations',
		label: 'targeted genes',
		errorField: 'sequenceTargetingReagentGeneAssociations',
		prepare: targetedGeneRows.prepare,
		strip: targetedGeneRows.strip,
		isSame: targetedGeneRows.isSame,
		buildCopies: targetedGeneRows.buildCopies,
		markUnsavableRows: targetedGeneRows.markUnsavableRows,
		unsavableRowsMessage: 'Some rows are marked',
	},
	relatedNotes: {
		path: 'relatednotes',
		label: 'related notes',
		errorField: 'relatedNotes',
		prepare: prepareRelatedNotes,
		strip: stripRelatedNote,
		isSame: haveSameRelatedNotes,
		buildCopies: buildRelatedNoteCopies,
	},
	references: {
		path: 'references',
		label: 'references',
		errorField: 'references',
		prepare: prepareReferences,
		strip: stripReference,
		isSame: haveSameReferences,
		buildCopies: prepareReferences,
	},
};
