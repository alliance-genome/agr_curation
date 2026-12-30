import { getPendingFields } from '../../utils/pendingFields';
import { getIdentifier } from '../../utils/utils';
import { stripUiFields } from '../../components/crossReferences/utils';
import { stripRelatedNote } from '../../components/relatedNotes/utils';
import { stripReference } from '../../components/references/utils';

// How many targeted genes the API's search results show per STR.
const TARGETED_GENES_PREVIEW_SIZE = 5;

// "relation: gene symbol" for a targeted gene of the search results' preview, the gene identifier
// when the gene has no symbol.
export const targetedGeneText = (targetedGene) => {
	const gene = targetedGene?.geneSymbol || targetedGene?.geneIdentifier || '';
	return targetedGene?.relation ? `${targetedGene.relation}: ${gene}` : gene;
};

// The search results carry only the first few targeted genes; how many more there are.
export const moreTargetedGenesText = (targetedGeneCount, shown) => {
	const more = (targetedGeneCount || 0) - (shown || 0);
	return more > 0 ? `and ${more} more` : null;
};

// Restricts a gene association find to the associations of one STR.
export const targetedGenesFindParams = (sequenceTargetingReagentId) => ({
	'sequenceTargetingReagentAssociationSubject.id': sequenceTargetingReagentId,
});

// The value each of the STR's single-value fields is compared by, with an unset or blank value read as none.
const STR_FIELD_VALUES = {
	name: (str) => str?.name || null,
	strType: (str) => str?.strType?.curie || null,
	taxon: (str) => str?.taxon?.curie || null,
	internal: (str) => str?.internal ?? null,
	obsolete: (str) => str?.obsolete ?? null,
};

/**
 * The STR's single-value fields whose value on the form differs from the STR as last saved.
 *
 * @param {Object} str the STR as the form holds it
 * @param {Object} [savedStr] the STR as the API last returned it
 * @returns {Set<string>} the pending fields' names, none while there is no saved STR
 */
export const getPendingStrFields = (str, savedStr) => getPendingFields(str, savedStr, STR_FIELD_VALUES);

/**
 * The STR as the detail save sends it. A cleared taxon is held as a term with a blank curie, which the API would read
 * as none without reporting it missing, so it is sent as unset and reported as required. A cleared STR type is
 * held the same way and sent as null, which removes the stored one. The association lists are left out: the detail save
 * ignores them, and the page reads and saves them through their own endpoints.
 *
 * @param {Object} str the STR as the form holds it
 * @returns {Object} a copy to send; the argument is not modified
 */
export const buildStrDetailPayload = (str) => {
	/* eslint-disable-next-line no-unused-vars */
	const { sequenceTargetingReagentGeneAssociations, agmSequenceTargetingReagentAssociations, ...fields } = str;
	return {
		...fields,
		strType: str.strType?.curie ? str.strType : null,
		taxon: str.taxon?.curie ? str.taxon : undefined,
	};
};

/**
 * The STR a create form starts from, and returns to on Clear.
 *
 * @returns {Object} a fresh STR, not yet saved
 */
export const buildNewStr = () => ({
	type: 'SequenceTargetingReagent',
	name: '',
	strType: null,
	taxon: null,
	internal: false,
	obsolete: false,
});

/**
 * A new STR carrying the fields of a stored one that the create form edits, for Save & Add Another to start the next
 * STR from. The stored STR's identifiers, data provider and audit fields are left behind, and so is the value of any
 * field whose section is hidden, so nothing the curator cannot see is saved. The lists in STR_SUB_RESOURCES are copied
 * separately.
 *
 * @param {Object} str an STR as the API returns it
 * @param {(fieldName: string) => boolean} isVisible whether the form shows a field's section
 * @returns {Object} an STR without an id, not obsolete
 */
export const buildStrCopy = (str, isVisible) => ({
	...buildNewStr(),
	name: str.name,
	strType: isVisible('STR Type') ? str.strType ?? null : null,
	taxon: str.taxon,
	internal: isVisible('Internal') ? str.internal ?? false : false,
});

/**
 * The STR as a row save sends it. The API clears a list that is missing, so every list is sent. A cleared taxon is
 * sent as {@link buildStrDetailPayload} sends it. The targeted genes the row shows are left out: the API computes them,
 * and they are saved through their own endpoint.
 *
 * @param {Object} str the STR as the table row holds it
 * @returns {Object} a copy to send; the argument is not modified
 */
export const buildStrRowPayload = (str) => {
	/* eslint-disable-next-line no-unused-vars */
	const { targetedGenesPreview, targetedGeneCount, ...fields } = str;
	return {
		...buildStrDetailPayload(fields),
		synonyms: str.synonyms ?? [],
		secondaryIdentifiers: str.secondaryIdentifiers ?? [],
		crossReferences: (str.crossReferences ?? []).map(stripUiFields),
		relatedNotes: (str.relatedNotes ?? []).map(stripRelatedNote),
		references: (str.references ?? []).map(stripReference),
	};
};

/**
 * An STR's gene associations as the search results show them: the first few and their total. Associations already
 * stored come before new ones, as the API lists them.
 *
 * @param {Object[]} associations the STR's gene associations
 * @returns {{targetedGenesPreview: Object[], targetedGeneCount: number}}
 */
export const summarizeTargetedGenes = (associations) => {
	const ordered = [
		...associations.filter((association) => association.id),
		...associations.filter((association) => !association.id),
	];
	return {
		targetedGenesPreview: ordered.slice(0, TARGETED_GENES_PREVIEW_SIZE).map((association) => {
			const gene = association.sequenceTargetingReagentGeneAssociationObject;
			return {
				relation: association.relation?.name ?? null,
				geneSymbol: gene?.geneSymbol?.displayText ?? null,
				geneIdentifier: getIdentifier(gene) || null,
			};
		}),
		targetedGeneCount: associations.length,
	};
};
