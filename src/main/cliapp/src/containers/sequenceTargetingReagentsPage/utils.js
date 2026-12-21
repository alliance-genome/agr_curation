import { getPendingFields } from '../../utils/pendingFields';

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
 * as none without reporting it missing, so it is sent as unset and reported as required. The association lists are
 * left out: the detail save ignores them, and the page reads and saves them through their own endpoints.
 *
 * @param {Object} str the STR as the form holds it
 * @returns {Object} a copy to send; the argument is not modified
 */
export const buildStrDetailPayload = (str) => {
	/* eslint-disable-next-line no-unused-vars */
	const { sequenceTargetingReagentGeneAssociations, agmSequenceTargetingReagentAssociations, ...fields } = str;
	return { ...fields, taxon: str.taxon?.curie ? str.taxon : undefined };
};
