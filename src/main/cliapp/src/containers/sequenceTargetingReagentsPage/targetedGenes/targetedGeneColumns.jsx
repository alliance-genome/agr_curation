import { StringTemplate } from '../../../components/Templates/StringTemplate';
import { StringListTemplate } from '../../../components/Templates/StringListTemplate';
import { BooleanTemplate } from '../../../components/Templates/BooleanTemplate';
import { FormattingHtml } from '../../../components/FormattingHtml';
import { ControlledVocabularyTableEditor } from '../../../components/Editors/dropdown/vocabulary/ControlledVocabularyTableEditor';
import { TargetedGeneTableEditor } from '../../../components/Editors/autocomplete/gene/TargetedGeneTableEditor';
import { EvidenceTableEditor } from '../../../components/Editors/autocomplete/references/EvidenceTableEditor';
import { getIdentifier, getRefStrings, labelWithIdentifier } from '../../../utils/utils';
import { OBJECT_SEARCH_TEXT_FIELD } from '../../../utils/associationRows';
import { TARGETED_GENE_FIELD } from './targetedGeneRows';

/**
 * The columns of an STR's targeted gene, each with its header and a read-only cell: the relation, the gene's symbol
 * and identifier, the evidence, internal and obsolete, then the audit fields.
 *
 * @type {import('../../../components/associations/AssociationsFormTable').AssociationColumn[]}
 */
export const TARGETED_GENE_COLUMNS = [
	{
		field: 'relation',
		header: 'Relation',
		body: (association) => <StringTemplate string={association?.relation?.name} />,
	},
	{
		field: TARGETED_GENE_FIELD,
		header: 'Targeted Gene',
		body: (association) => {
			const gene = association?.[TARGETED_GENE_FIELD];
			return <FormattingHtml html={labelWithIdentifier(gene?.geneSymbol?.displayText, getIdentifier(gene))} />;
		},
	},
	{
		field: 'evidence',
		header: 'Evidence',
		body: (association) => <StringListTemplate list={getRefStrings(association?.evidence)} />,
	},
	{ field: 'internal', header: 'Internal', body: (association) => <BooleanTemplate value={association?.internal} /> },
	{ field: 'obsolete', header: 'Obsolete', body: (association) => <BooleanTemplate value={association?.obsolete} /> },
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
];

/**
 * Each targeted gene column's filter and sort key: the relation's name, the gene's symbol and identifier, and the
 * plain fields. Evidence is a list of references, so it is neither filtered nor sorted.
 */
export const TARGETED_GENE_FILTER_FIELDS = {
	relation: 'relation.name',
	[TARGETED_GENE_FIELD]: OBJECT_SEARCH_TEXT_FIELD,
	internal: 'internal',
	obsolete: 'obsolete',
	updatedBy: 'updatedBy.uniqueId',
	dateUpdated: 'dateUpdated',
	createdBy: 'createdBy.uniqueId',
	dateCreated: 'dateCreated',
};

/**
 * The editors of a targeted gene's editable columns, keyed by the column's field: the relation dropdown, the gene
 * autosuggest and the evidence autosuggest. They read and write rows through the table strategy their table is
 * given.
 *
 * @param {Object[]} [relationTerms] the str_gene_relation term set, undefined until it loads
 * @returns {Object<string, (editorOptions: Object) => JSX.Element>}
 */
export const targetedGeneEditors = (relationTerms) => ({
	relation: (editorOptions) => (
		<ControlledVocabularyTableEditor
			editorOptions={editorOptions}
			field="relation"
			options={relationTerms}
			dataKey="id"
			showClear={false}
		/>
	),
	[TARGETED_GENE_FIELD]: (editorOptions) => <TargetedGeneTableEditor editorOptions={editorOptions} />,
	evidence: (editorOptions) => <EvidenceTableEditor editorOptions={editorOptions} />,
});
