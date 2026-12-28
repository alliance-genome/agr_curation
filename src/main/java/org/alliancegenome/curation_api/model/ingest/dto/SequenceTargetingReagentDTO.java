package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** SCRUM-6713: ingest form of SequenceTargetingReagent, submitted in str_ingest_set. */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.14.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { GenomicEntityDTO.class }, submitted = true)
public class SequenceTargetingReagentDTO extends GenomicEntityDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("name")
	private String name;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("str_type_curie")
	private String strTypeCurie;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reference_curies")
	private List<String> referenceCuries;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("synonyms")
	private List<String> synonyms;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("secondary_identifiers")
	private List<String> secondaryIdentifiers;
}
