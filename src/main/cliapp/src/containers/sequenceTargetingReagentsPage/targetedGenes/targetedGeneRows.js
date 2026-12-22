import { associationRows } from '../../../utils/associationRows';
import { sortedCuries } from '../../../utils/rows';
import { geneLabel } from '../../../components/Editors/autocomplete/gene/utils';

/** The association's field holding the targeted gene. */
export const TARGETED_GENE_FIELD = 'sequenceTargetingReagentGeneAssociationObject';

/**
 * The text the Targeted Gene column filters and sorts on: the gene's symbol and identifier, or the text typed for one
 * not yet picked.
 *
 * @param {Object} [gene] the association's gene
 * @returns {string}
 */
export const targetedGeneSearchText = (gene) => (gene?.id ? geneLabel(gene) : gene?.primaryExternalId ?? '');

/**
 * The row handling of an STR's targeted genes: one row per relation and gene, compared by id, relation, gene,
 * evidence, internal and obsolete. The API assigns each association's STR.
 *
 * @type {import('../../../utils/associationRows').AssociationRows}
 */
export const targetedGeneRows = associationRows({
	objectField: TARGETED_GENE_FIELD,
	subjectField: 'sequenceTargetingReagentAssociationSubject',
	searchText: targetedGeneSearchText,
	comparedValues: (association) => [
		sortedCuries(association.evidence),
		Boolean(association.internal),
		Boolean(association.obsolete),
	],
});
