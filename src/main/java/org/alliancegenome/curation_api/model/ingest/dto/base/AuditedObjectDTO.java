package org.alliancegenome.curation_api.model.ingest.dto.base;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.view.CurationView;

import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "1.4.0", max = LinkMLSchemaConstants.LATEST_RELEASE)
public class AuditedObjectDTO extends BaseDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	private Boolean internal = false;

	@JsonView({ CurationView.FieldsOnly.class })
	private Boolean obsolete = false;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("created_by_curie")
	private String createdByCurie;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("updated_by_curie")
	private String updatedByCurie;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("date_created")
	private String dateCreated;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("date_updated")
	private String dateUpdated;

	// LinkML slots on every AuditedObjectDTO, but the values are assigned by the Alliance database
	// itself, never taken from a submission. Declared so a schema-valid file that carries them isn't
	// reported as having unrecognised properties.
	@JsonProperty("db_date_created")
	private String dbDateCreated;

	@JsonProperty("db_date_updated")
	private String dbDateUpdated;

	/**
	 * SCRUM-7071: properties in the submitted JSON that this DTO has no field for. The ingest
	 * ObjectMapper doesn't fail on unknown properties, so without this a LinkML/Java name mismatch
	 * dropped the value without any error. The bulk loader reads these back through
	 * UnknownPropertyCollector and rejects or warns about the record.
	 */
	@JsonIgnore
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private transient Map<String, Object> unknownProperties;

	@JsonAnySetter
	public void addUnknownProperty(String name, Object value) {
		if (unknownProperties == null) {
			unknownProperties = new LinkedHashMap<>();
		}
		unknownProperties.put(name, value);
	}

}
