package org.alliancegenome.curation_api.constants;

public final class VocabularyConstants {
	private VocabularyConstants() {
		// Hidden from view, as it is a utility class
	}
	public static final String ANNOTATION_TYPE_VOCABULARY = "annotation_type";
	public static final String DISEASE_QUALIFIER_VOCABULARY = "disease_qualifier";
	public static final String DISEASE_GENETIC_MODIFIER_RELATION_VOCABULARY = "disease_genetic_modifier_relation";
	public static final String GENETIC_SEX_VOCABULARY = "genetic_sex";
	public static final String CONDITION_RELATION_TYPE_VOCABULARY = "condition_relation";
	public static final String DISEASE_RELATION_VOCABULARY = "disease_relation";
	public static final String ECO_TERM_ABBREVIATION_VOCABULARY = "agr_da_eco_term";

	public static final String GENE_DISEASE_RELATION_VOCABULARY_TERM_SET = "gene_disease_relation";
	public static final String ALLELE_DISEASE_RELATION_VOCABULARY_TERM_SET = "allele_disease_relation";
	public static final String AGM_DISEASE_RELATION_VOCABULARY_TERM_SET = "agm_disease_relation";

	public static final String AGM_RELATION_VOCABULARY = "agm_relation";
	public static final String AGM_STR_RELATION_VOCABULARY_TERM_SET = "agm_str_relation";
	public static final String AGM_ALLELE_RELATION_VOCABULARY_TERM_SET = "agm_allele_relation";
	public static final String AGM_ALLELE_GENOTYPE_TERMS_VOCABULARY = "agm_allele_association_geno_terms";
	public static final String AGM_AGM_RELATION_VOCABULARY_TERM_SET = "agm_agm_relation";

	public static final String PHENOTYPE_RELATION_VOCABULARY = "phenotype_relation";

	public static final String ALLELE_INHERITANCE_MODE_VOCABULARY = "allele_inheritance_mode";
	public static final String ALLELE_DATABASE_STATUS_VOCABULARY = "allele_db_status";
	public static final String ALLELE_FUNCTIONAL_IMPACT_VOCABULARY = "allele_functional_impact";
	public static final String ALLELE_COLLECTION_VOCABULARY = "allele_collection";
	public static final String GERMLINE_TRANSMISSION_STATUS_VOCABULARY = "allele_germline_transmission_status";
	public static final String ALLELE_NOMENCLATURE_EVENT_VOCABULARY = "allele_nomenclature_event";

	public static final String ALLELE_RELATION_VOCABULARY = "allele_relation";
	public static final String ALLELE_CONSTRUCT_RELATION_VOCABULARY_TERM_SET = "allele_construct_relation";
	public static final String ALLELE_GENE_RELATION_VOCABULARY_TERM_SET = "allele_gene_relation";
	public static final String ALLELE_VARIANT_RELATION_VOCABULARY_TERM_SET = "allele_variant_relation";
	
	public static final String LOCATION_ASSOCIATION_RELATION_VOCABULARY = "location_association_relation";

	public static final String FULL_NAME_TYPE_TERM_SET = "full_name_type";
	public static final String SYSTEMATIC_NAME_TYPE_TERM_SET = "systematic_name_type";
	public static final String SYMBOL_NAME_TYPE_TERM_SET = "symbol_name_type";

	public static final String SYNONYM_SCOPE_VOCABULARY = "synonym_scope";
	public static final String NAME_TYPE_VOCABULARY = "name_type";

	public static final String AGM_SUBTYPE_VOCABULARY = "agm_subtype";

	public static final String ORTHOLOGY_BEST_SCORE_VOCABULARY = "ortho_best_score";
	public static final String ORTHOLOGY_BEST_REVERSE_SCORE_VOCABULARY_TERM_SET = "ortho_best_rev_score";

	public static final String HOMOLOGY_CONFIDENCE_VOCABULARY = "homology_confidence";
	public static final String HOMOLOGY_PREDICTION_METHOD_VOCABULARY = "homology_prediction_method";

	public static final String ORTHOLOGY_PREDICTION_METHOD_VOCABULARY_TERM_SET = "orthology_prediction_method";
	public static final String PARALOGY_PREDICTION_METHOD_VOCABULARY_TERM_SET = "paralogy_prediction_method";

	public static final String CONSTRUCT_RELATION_VOCABULARY = "construct_relation";

	/*
	 * SCRUM-6535: there is deliberately no CASSETTE_RELATION_VOCABULARY. An earlier version of this
	 * file declared one and claimed the label existed on alpha; it does not. The new Constructs
	 * model's relation term sets are built over construct_relation and new_construct_relation, which
	 * already hold every term it needs, so no code has a vocabulary label to name here - v0.54.0.8
	 * refers to them directly.
	 */
	public static final String CONSTRUCT_GENOMIC_ENTITY_RELATION_VOCABULARY_TERM_SET = "construct_genomic_entity_relation";

	/**
	 * SCRUM-6535: relation term sets for the new Constructs model (epic SCRUM-6382).
	 *
	 * The cassette_relation and new_construct_relation vocabularies these sit on already exist on
	 * alpha but carry no term sets yet, and they were created through the curation UI rather than by
	 * a migration in this repo, so the sets have to be added the same way before a load can use them.
	 */
	/**
	 * SCRUM-6535: components named only by symbol validate against their own set, separate from the
	 * genomic entity associations', per Chris Grove on the ticket. The two carry the same terms
	 * today but are curated independently.
	 */
	public static final String CASSETTE_FREE_TEXT_COMPONENT_RELATION_VOCABULARY_TERM_SET = "cassette_free_text_component_relation";
	public static final String CASSETTE_GENOMIC_ENTITY_RELATION_VOCABULARY_TERM_SET = "cassette_genomic_entity_relation";
	public static final String CASSETTE_TRANSGENIC_TOOL_RELATION_VOCABULARY_TERM_SET = "cassette_transgenic_tool_relation";
	public static final String TRANSGENIC_TOOL_ASSOCIATION_RELATION_VOCABULARY_TERM_SET = "transgenic_tool_association_relation";
	public static final String CASSETTE_STR_RELATION_VOCABULARY_TERM_SET = "cassette_str_relation";
	/** SCRUM-6718: relations between an STR and a gene it targets; v0.56.0.13 creates it over construct_relation. */
	public static final String STR_GENE_RELATION_VOCABULARY_TERM_SET = "str_gene_relation";
	/** The construct_relation term for a gene that an STR or a construct component targets (knocks down). */
	public static final String TARGETS_RELATION_TERM = "targets";
	public static final String CONSTRUCT_CASSETTE_RELATION_VOCABULARY_TERM_SET = "construct_cassette_relation";

	public static final String ANTIBODY_CLONALITY_VOCABULARY = "antibody_clonality";
	public static final String ANTIBODY_HEAVY_CHAIN_ISOTYPE_VOCABULARY = "antibody_heavy_chain_isotype";
	public static final String ANTIBODY_LIGHT_CHAIN_ISOTYPE_VOCABULARY = "antibody_light_chain_isotype";
	public static final String ANTIBODY_HOST_TAXON_VOCABULARY_TERM_SET = "antibody_host_taxon";
	public static final String ANTIBODY_ANTIGEN_TAXON_VOCABULARY_TERM_SET = "antibody_antigen_taxon";

	public static final String NOTE_TYPE_VOCABULARY = "note_type";
	// Notes of this type are private: left out of public documents even when they are not flagged internal
	public static final String INTERNAL_NOTE_TYPE = "internal_note";
	public static final String AGM_NOTE_TYPES_VOCABULARY_TERM_SET = "agm_note_type";
	public static final String ALLELE_NOTE_TYPES_VOCABULARY_TERM_SET = "allele_note_type";
	public static final String DISEASE_ANNOTATION_NOTE_TYPES_VOCABULARY_TERM_SET = "da_note_type";
	public static final String GENE_NOTE_TYPES_VOCABULARY_TERM_SET = "gene_note_type";
	public static final String CONSTRUCT_COMPONENT_NOTE_TYPES_VOCABULARY_TERM_SET = "construct_component_note_type";
	public static final String CONSTRUCT_NOTE_TYPES_VOCABULARY_TERM_SET = "construct_note_type";
	/**
	 * SCRUM-6535: note type sets for the new Constructs model. The labels are the ones curators
	 * already created on alpha through the UI, not names invented here, so that v0.54.0.7 adds only
	 * what is missing rather than a parallel set.
	 *
	 * One set covers the entity level notes of both Cassette and TransgenicTool: alpha names it
	 * "Cassette &amp; Transgenic Tool Note Type", and it is the only one of the five carrying more
	 * than a single member term. There is deliberately no separate cassette_note_type.
	 */
	public static final String CASSETTE_AND_TRANSGENIC_TOOL_NOTE_TYPES_VOCABULARY_TERM_SET = "transgenic_tool_note_type";
	public static final String CASSETTE_COMPONENT_NOTE_TYPES_VOCABULARY_TERM_SET = "cassette_component_note_type";
	public static final String CASSETTE_GENOMIC_ENTITY_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET = "cassette_genomic_entity_association_note_type";
	/**
	 * Label deliberately lacks the _note_type suffix its four siblings carry. That is how the set was
	 * created on alpha - its name is "Cassette Transgenic Tool Association Note Type" - and matching
	 * it is what keeps this code working against the existing data. Worth a curator correcting at
	 * source; changing it here alone would only break the lookup.
	 */
	public static final String CASSETTE_TRANSGENIC_TOOL_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET = "cassette_transgenic_tool_association";
	/** The one set with no counterpart on alpha; v0.54.0.7 creates it. */
	public static final String CASSETTE_STR_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET = "cassette_str_association_note_type";
	public static final String CONSTRUCT_CASSETTE_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET = "construct_cassette_association_note_type";
	public static final String ANTIBODY_NOTE_TYPES_VOCABULARY_TERM_SET = "antibody_note_type";
	public static final String VARIANT_NOTE_TYPES_VOCABULARY_TERM_SET = "variant_note_type";
	public static final String STR_NOTE_TYPES_VOCABULARY_TERM_SET = "str_note_type";
	public static final String NUCLEIC_ACID_REAGENT_NOTE_TYPES_VOCABULARY_TERM_SET = "nucleic_acid_reagent_note_type";
	public static final String LIBRARY_TYPE_VOCABULARY = "library_type";
	public static final String CLONE_VECTOR_TYPE_VOCABULARY = "clone_vector_type";
	public static final String ALLELE_GENOMIC_ENTITY_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET = "allele_genomic_entity_association_note_type";

	public static final String VARIANT_STATUS_VOCABULARY = "variant_status";

	public static final String ALLELE_OF_VOCABULARY_TERM = "is_allele_of";

	public static final String GENE_INTERACTION_RELATION_VOCABULARY = "gene_interaction_relation";
	public static final String GENE_MOLECULAR_INTERACTION_RELATION_VOCABULARY_TERM_SET = "gene_molecular_interaction_relation";
	public static final String GENE_GENETIC_INTERACTION_RELATION_VOCABULARY_TERM_SET = "gene_genetic_interaction_relation";
	public static final String GENE_GENETIC_INTERACTION_RELATION_TERM = "genetically_interacts_with";
	public static final String GENE_MOLECULAR_INTERACTION_RELATION_TERM = "physically_interacts_with";

	public static final String GENE_EXPRESSION_VOCABULARY = "gene_expression";
	public static final String GENE_EXPRESSION_RELATION_TERM = "is_expressed_in";

	public static final String TRANSCRIPT_RELATION_VOCABULARY = "transcript_relation";
	public static final String TRANSCRIPT_CHILD_TERM = "is_child_of";
	public static final String TRANSCRIPT_PARENT_TERM = "is_parent_of";

	public static final String STAGE_UBERON_SLIM_TERMS = "stage_uberon_slim_terms";
	public static final String ANATOMICAL_STRUCTURE_UBERON_SLIM_TERMS = "anatomical_structure_uberon_slim_terms";
	public static final String SPATIAL_EXPRESSION_QUALIFIERS = "spatial_expression_qualifiers";
	public static final String ANATOMICAL_STRUCTURE_QUALIFIER = "anatomical_structure_qualifier";
	public static final String ANATOMICAL_SUBSTRUCTURE_QUALIFIER = "anatomical_subtructure_qualifier";
	public static final String CELLULAR_COMPONENT_QUALIFIER = "cellular_component_qualifier";

	public static final String HTP_DATASET_CATEGORY_TAGS_VOCABULARY = "data_set_category_tags";
	public static final String HTP_DATASET_NOTE_TYPE_VOCABULARY_TERM_SET = "htp_expression_dataset_note_type";
	public static final String HTP_DATASET_SAMPLE_NOTE_TYPE_VOCABULARY_TERM_SET = "htp_expression_dataset_sample_note_type";
	
	public static final String VEP_IMPACT_VOCABULARY = "vep_impact";
	public static final String VEP_CONSEQUENCE_VOCABULARY = "vep_consequence";
	public static final String SIFT_PREDICTION_VOCABULARY = "sift_prediction";
	public static final String POLYPHEN_PREDICTION_VOCABULARY = "polyphen_prediction";

	public static final String HTP_DATASET_SAMPLE_SEQUENCE_FORMAT_VOCABULARY = "htp_data_sample_sequencing_format";
	
	public static final String DEPRECATION_REASON_TERM = "deprecation_reason";

	public static final String ANATOMICAL_STRUCTURE_SLIM_TERMS_PUBLIC_SITE = "anatomical_structure_slim_terms_public_site";
	public static final String STAGE_SLIM_TERMS_PUBLIC_SITE = "stage_slim_terms_public_site";
	public static final String GO_SLIM_TERMS_PUBLIC_SITE = "cellular_component_slim_terms_public_site";
}
