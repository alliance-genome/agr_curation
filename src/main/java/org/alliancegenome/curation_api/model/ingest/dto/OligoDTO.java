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
 * SCRUM-6942: ingest form of Oligo; the source identity is kept even when the sequence is unavailable.
 *
 * Not marked submitted: nothing loads it yet (the DNA Clone, PCR Product and Oligo tickets).
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { NucleicAcidReagentDTO.class })
public class OligoDTO extends NucleicAcidReagentDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("oligo_sequence")
	private String oligoSequence;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("oligo_chemical_type_name")
	private String oligoChemicalTypeName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("oligo_sequence_context_name")
	private String oligoSequenceContextName;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("oligo_modification_names")
	private List<String> oligoModificationNames;
}
