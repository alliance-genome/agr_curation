import { AssociationsForm } from '../../../components/associations/AssociationsForm';
import { TARGETED_GENE_FIELD, targetedGeneSearchText } from './targetedGeneRows';
import { TARGETED_GENE_COLUMNS, TARGETED_GENE_FILTER_FIELDS, targetedGeneEditors } from './targetedGeneColumns';

const NEW_ROW_FIELDS = { evidence: [], internal: false, obsolete: false };

/**
 * The STR detail page's Targeted Genes section: one row per STR - gene association, with its relation, gene and
 * evidence editable. Rows are paged, as some STRs target several hundred genes.
 *
 * @param {Object} props
 * @param {'detail'|'create'} [props.mode]
 */
export const TargetedGenesForm = ({ mode = 'detail' }) => (
	<AssociationsForm
		type="sequenceTargetingReagentGeneAssociations"
		objectField={TARGETED_GENE_FIELD}
		relationTermSet="str_gene_relation"
		searchText={targetedGeneSearchText}
		columns={TARGETED_GENE_COLUMNS}
		editorsFor={targetedGeneEditors}
		filterFields={TARGETED_GENE_FILTER_FIELDS}
		tableName="Targeted Genes"
		addLabel="Add Targeted Gene"
		newRowFields={NEW_ROW_FIELDS}
		mode={mode}
	/>
);
