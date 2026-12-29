package org.alliancegenome.curation_api.constants;

public final class SearchResultConstants {

	private SearchResultConstants() {
		// Hidden from view, as it is a utility class
	}

	/** Categories of the public search-result documents, as used by the agr_java_software search. */
	public static final String GENE_CATEGORY = "gene_search_result";
	public static final String DISEASE_CATEGORY = "disease_search_result";
	public static final String ALLELE_CATEGORY = "allele_search_result";
	public static final String MODEL_CATEGORY = "model_search_result";
	public static final String GO_CATEGORY = "go_search_result";

	/** Identifier list fields that related data links filter on. */
	public static final String GENE_IDS_FIELD = "geneIds";
	public static final String ALLELE_IDS_FIELD = "alleleIds";
	public static final String MODEL_IDS_FIELD = "modelIds";
	public static final String DISEASE_IDS_WITH_PARENTS_FIELD = "diseaseIdsWithParents";
	public static final String BIOLOGICAL_PROCESS_IDS_WITH_PARENTS_FIELD = "biologicalProcessIdsWithParents";
	public static final String MOLECULAR_FUNCTION_IDS_WITH_PARENTS_FIELD = "molecularFunctionIdsWithParents";
	public static final String CELLULAR_COMPONENT_IDS_WITH_PARENTS_FIELD = "cellularComponentIdsWithParents";
	public static final String SUBCELLULAR_EXPRESSION_IDS_WITH_PARENTS_FIELD = "subcellularExpressionIdsWithParents";

	/** Allele full name of the alleles that get no allele search-result document. */
	public static final String WILD_TYPE_ALLELE_FULL_NAME = "wild type";

	/** Labels of related data links that differ from the default category name. */
	public static final String GO_ANNOTATED_GENES_LABEL = "Genes Annotated with this GO Term";
	public static final String GO_EXPRESSED_GENES_LABEL = "Genes Expressed in this Structure";
}
