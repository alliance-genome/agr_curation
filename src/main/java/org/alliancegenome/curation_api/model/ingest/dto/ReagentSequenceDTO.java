package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.base.AuditedObjectDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SCRUM-6942: inline sequence evidence; multiple reads or insert sequences are kept rather than overwritten.
 *
 * Not marked submitted: nothing loads it yet (the DNA Clone, PCR Product and Oligo tickets).
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { AuditedObjectDTO.class })
public class ReagentSequenceDTO extends AuditedObjectDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_sequence_source_identifier")
	private String reagentSequenceSourceIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_sequence_residues")
	private String reagentSequenceResidues;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_sequence_role_name")
	private String reagentSequenceRoleName;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reagent_sequence_accessions")
	private List<String> reagentSequenceAccessions;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reference_curies")
	private List<String> referenceCuries;
}
