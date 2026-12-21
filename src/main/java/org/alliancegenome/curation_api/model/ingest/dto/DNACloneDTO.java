package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SCRUM-6942: ingest form of DNAClone, with known or unknown insert origin.
 *
 * Not marked submitted: nothing loads it yet (the DNA Clone, PCR Product and Oligo tickets).
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { NucleicAcidReagentDTO.class })
public class DNACloneDTO extends NucleicAcidReagentDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("clone_vector_identifier")
	private String cloneVectorIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("clone_vector_name")
	private String cloneVectorName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("clone_vector_type_name")
	private String cloneVectorTypeName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("clone_insert_origin_name")
	private String cloneInsertOriginName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("clone_insert_length")
	private Integer cloneInsertLength;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("clone_backbone_length")
	private Integer cloneBackboneLength;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("clone_assessment")
	private String cloneAssessment;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("clone_collection_status_names")
	private List<String> cloneCollectionStatusNames;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("clone_known_problems")
	private List<String> cloneKnownProblems;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("replaces_clone_identifiers")
	private List<String> replacesCloneIdentifiers;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("clone_cloning_sites")
	private List<String> cloneCloningSites;
}
