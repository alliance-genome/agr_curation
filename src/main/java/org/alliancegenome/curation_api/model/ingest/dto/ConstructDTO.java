package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.slotAnnotions.ConstructComponentSlotAnnotationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.slotAnnotions.NameSlotAnnotationDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.19.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { ReagentDTO.class, ConstructComponentSlotAnnotationDTO.class }, submitted = true, partial = true)
public class ConstructDTO extends ReagentDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("construct_symbol_dto")
	private NameSlotAnnotationDTO constructSymbolDto;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("construct_full_name_dto")
	private NameSlotAnnotationDTO constructFullNameDto;
	
	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("construct_synonym_dtos")
	private List<NameSlotAnnotationDTO> constructSynonymDtos;
	
	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reference_curies")
	private List<String> referenceCuries;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("construct_component_dtos")
	private List<ConstructComponentSlotAnnotationDTO> constructComponentDtos;

	// The two construct slots of LinkML 2.21.0, read only so the load can warn about a record that fills them:
	// Construct does not store them yet, and an unread field would be dropped without a word.
	// ReagentSequenceDTO is not a dependency here, as its 2.21.0 minimum would exclude 2.19 and 2.20 files.

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("construct_sequence_dtos")
	private List<ReagentSequenceDTO> constructSequenceDtos;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("construct_progenitor_clone_identifiers")
	private List<String> constructProgenitorCloneIdentifiers;
}
