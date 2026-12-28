package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.base.SubmittedObjectDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.0.0", max = "2.22.0", dependencies = { SubmittedObjectDTO.class })
public class ReagentDTO extends SubmittedObjectDTO {

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("secondary_identifiers")
	private List<String> secondaryIdentifiers;

	@JsonView({ CurationView.FieldsOnly.class })
	private Boolean placeholder;
}
