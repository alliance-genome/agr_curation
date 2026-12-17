package org.alliancegenome.curation_api.enums;

public enum BackendBulkLoadType {
	DISEASE_ANNOTATION("json"),
	GENE("json"),
	ALLELE("json"),
	AGM("json"),
	CONSTRUCT("json"),
	CASSETTE("json"),
	TRANSGENIC_TOOL("json"),
	ANTIBODY("json"),
	AGM_DISEASE_ANNOTATION("json"),
	ALLELE_DISEASE_ANNOTATION("json"),
	GENE_DISEASE_ANNOTATION("json"),
	ONTOLOGY("owl"),
	PHENOTYPE("json"),
	MOLECULE("json"),
	FULL_INGEST("json"),
	ORTHOLOGY("json"),
	ALLELE_ASSOCIATION("json"),
	CONSTRUCT_ASSOCIATION("json"),
	CONSTRUCT_CASSETTE_ASSOCIATION("json"),
	CASSETTE_GENOMIC_ENTITY_ASSOCIATION("json"),
	CASSETTE_TRANSGENIC_TOOL_ASSOCIATION("json"),
	CASSETTE_STR_ASSOCIATION("json"),
	AGM_ASSOCIATION("json"),
	AGM_AGM_ASSOCIATION("json"),
	VARIANT("json"),
	VARIATION("json"), // FMS variants as opposed to direct submission for VARIANT
	VEPTRANSCRIPT("tsv"),
	VEPGENE("tsv"),

	// GFF all from the same file but split out
	GFF("gff"), // For Database entries
	
	GFF_EXON("gff"),
	GFF_CDS("gff"),
	GFF_TRANSCRIPT("gff"),
	GFF_GENE("gff"),
	
	GEOXREF("xml"),
	INTERACTION_MOL("tsv"),
	EXPRESSION_ATLAS("tsv"),
	GAF("tsv"),
	INTERACTION_GEN("tsv"),
	BIOGRID_ORCS("tsv"),
	PARALOGY("json"),
	SEQUENCE_TARGETING_REAGENT("json"), // FMS SQTR, as opposed to direct submission for STR
	STR("json"),
	STR_GENE_ASSOCIATION("json"), // direct submission of the STR-gene associations the FMS SQTR load carries as targetGeneIds
	NUCLEIC_ACID_LIBRARY("json"), // SCRUM-6944: direct submission of nucleic-acid libraries
	EXPRESSION("json"),
	HTP_EXPRESSION_DATASET_ANNOTATION("json"),
	HTP_EXPRESSION_DATASET_SAMPLE_ANNOTATION("json"),
	GOOGLE_ANALYTICS("data"),
	;

	public String fileExtension;

	private BackendBulkLoadType(String fileExtension) {
		this.fileExtension = fileExtension;
	}
}
