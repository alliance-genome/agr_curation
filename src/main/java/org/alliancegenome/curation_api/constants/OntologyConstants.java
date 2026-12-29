package org.alliancegenome.curation_api.constants;

public final class OntologyConstants {
	private OntologyConstants() {
		// Hidden from view, as it is a utility class
	}
	public static final String ZECO_AGR_SLIM_SUBSET = "ZECO_0000267";

	public static final String ECO_TERM_ABBREVIATION_VOCABULARY = VocabularyConstants.ECO_TERM_ABBREVIATION_VOCABULARY;
	
	public static final String AGR_ECO_TERM_SUBSET = "agr_eco_terms";

	// Stands in for an UBERON slim term when none of the slim terms apply
	public static final String UBERON_OTHER = "Other";

	/** GO namespaces, the value of GOTerm.namespace */
	public static final String GO_BIOLOGICAL_PROCESS_NAMESPACE = "biological_process";
	public static final String GO_MOLECULAR_FUNCTION_NAMESPACE = "molecular_function";
	public static final String GO_CELLULAR_COMPONENT_NAMESPACE = "cellular_component";
}
