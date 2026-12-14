package org.alliancegenome.curation_api.model.ingest.dto.base;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@JsonView({ CurationView.FieldsOnly.class })
@AGRCurationSchemaVersion(min = "1.4.0", max = LinkMLSchemaConstants.LATEST_RELEASE)
public class AuditedObjectDTO extends BaseDTO {

	private Boolean internal = false;

	private Boolean obsolete = false;

	@JsonProperty("created_by_curie")
	private String createdByCurie;

	@JsonProperty("updated_by_curie")
	private String updatedByCurie;

	@JsonProperty("date_created")
	private String dateCreated;

	@JsonProperty("date_updated")
	private String dateUpdated;

}
