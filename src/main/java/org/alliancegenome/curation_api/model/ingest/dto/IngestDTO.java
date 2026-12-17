package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.model.ingest.dto.associations.AgmAgmAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.AgmAlleleAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.AgmSequenceTargetingReagentAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.AlleleConstructAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.AlleleGeneAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.AlleleVariantAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.CassetteGenomicEntityAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.CassetteStrAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.CassetteTransgenicToolAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.ConstructCassetteAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.ConstructGenomicEntityAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.StrGeneAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.associations.TransgenicToolTransgenicToolAssociationDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;

@Data
public class IngestDTO {

	@JsonView({CurationView.FieldsOnly.class})
	@JsonProperty("linkml_version")
	private String linkMLVersion;

	@JsonView({CurationView.FieldsOnly.class})
	@JsonProperty("alliance_member_release_version")
	private String allianceMemberReleaseVersion;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("agm_ingest_set")
	private List<AffectedGenomicModelDTO> agmIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("allele_ingest_set")
	private List<AlleleDTO> alleleIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("disease_agm_ingest_set")
	private List<AGMDiseaseAnnotationDTO> diseaseAgmIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("disease_allele_ingest_set")
	private List<AlleleDiseaseAnnotationDTO> diseaseAlleleIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("disease_gene_ingest_set")
	private List<GeneDiseaseAnnotationDTO> diseaseGeneIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("gene_ingest_set")
	private List<GeneDTO> geneIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("construct_ingest_set")
	private List<ConstructDTO> constructIngestSet;

	@JsonProperty("cassette_ingest_set")
	private List<CassetteDTO> cassetteIngestSet;

	@JsonProperty("transgenic_tool_ingest_set")
	private List<TransgenicToolDTO> transgenicToolIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("str_ingest_set")
	private List<SequenceTargetingReagentDTO> strIngestSet;

	// SCRUM-6944: loaded by the NUCLEIC_ACID_LIBRARY load type only
	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("nucleic_acid_library_ingest_set")
	private List<NucleicAcidLibraryDTO> nucleicAcidLibraryIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("str_gene_association_ingest_set")
	private List<StrGeneAssociationDTO> strGeneAssociationIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("antibody_ingest_set")
	private List<AntibodyDTO> antibodyIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("high_throughput_expression_dataset_annotation_ingest_set")
	private List<HTPExpressionDatasetAnnotationDTO> highThroughputExpressionDatasetAnnotationIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("high_throughput_expression_dataset_sample_annotation_ingest_set")
	private List<HTPExpressionDatasetSampleAnnotationDTO> highThroughputExpressionDatasetSampleAnnotationIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("variant_ingest_set")
	private List<VariantDTO> variantIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("allele_construct_association_ingest_set")
	private List<AlleleConstructAssociationDTO> alleleConstructAssociationIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("allele_gene_association_ingest_set")
	private List<AlleleGeneAssociationDTO> alleleGeneAssociationIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("allele_variant_association_ingest_set")
	private List<AlleleVariantAssociationDTO> alleleVariantAssociationIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("construct_genomic_entity_association_ingest_set")
	private List<ConstructGenomicEntityAssociationDTO> constructGenomicEntityAssociationIngestSet;

	@JsonProperty("construct_cassette_association_ingest_set")
	private List<ConstructCassetteAssociationDTO> constructCassetteAssociationIngestSet;

	@JsonProperty("cassette_genomic_entity_association_ingest_set")
	private List<CassetteGenomicEntityAssociationDTO> cassetteGenomicEntityAssociationIngestSet;

	@JsonProperty("cassette_transgenic_tool_association_ingest_set")
	private List<CassetteTransgenicToolAssociationDTO> cassetteTransgenicToolAssociationIngestSet;

	@JsonProperty("cassette_str_association_ingest_set")
	private List<CassetteStrAssociationDTO> cassetteStrAssociationIngestSet;

	@JsonProperty("transgenic_tool_transgenic_tool_association_ingest_set")
	private List<TransgenicToolTransgenicToolAssociationDTO> transgenicToolTransgenicToolAssociationIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("agm_sequence_targeting_reagent_association_ingest_set")
	private List<AgmSequenceTargetingReagentAssociationDTO> agmStrAssociationIngestSet;

	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("agm_allele_association_ingest_set")
	private List<AgmAlleleAssociationDTO> agmAlleleAssociationIngestSet;
	
	@JsonView({CurationView.FieldsAndLists.class})
	@JsonProperty("agm_agm_association_ingest_set")
	private List<AgmAgmAssociationDTO> agmAgmAssociationIngestSet;
}

