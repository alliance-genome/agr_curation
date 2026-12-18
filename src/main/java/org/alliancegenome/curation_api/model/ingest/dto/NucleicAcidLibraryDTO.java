package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.base.SubmittedObjectDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SCRUM-6942: ingest form of a reusable NucleicAcidLibrary.
 *
 * SCRUM-6944: loaded from nucleic_acid_library_ingest_set by the NUCLEIC_ACID_LIBRARY load type.
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { SubmittedObjectDTO.class }, submitted = true)
public class NucleicAcidLibraryDTO extends SubmittedObjectDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("name")
	private String name;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("taxon_curie")
	private String taxonCurie;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_library_type_name")
	private String sourceLibraryTypeName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_vector_identifier")
	private String sourceVectorIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_vector_name")
	private String sourceVectorName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_vector_type_name")
	private String sourceVectorTypeName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_tissue_curie")
	private String sourceTissueCurie;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_stage_curie")
	private String sourceStageCurie;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_tissue_free_text")
	private String sourceTissueFreeText;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_stage_free_text")
	private String sourceStageFreeText;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_age")
	private String sourceAge;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_genetic_background_identifier")
	private String sourceGeneticBackgroundIdentifier;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("source_cloning_sites")
	private List<String> sourceCloningSites;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reference_curies")
	private List<String> referenceCuries;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("cross_reference_dtos")
	private List<CrossReferenceDTO> crossReferenceDtos;
}
