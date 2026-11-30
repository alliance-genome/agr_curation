package org.alliancegenome.curation_api.model.ingest.dto;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.base.BaseDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SCRUM-6942: inline primer use of a PCRProductDTO. At least one of primer_oligo_identifier and primer_sequence is required.
 *
 * Not marked submitted: nothing loads it yet (the DNA Clone, PCR Product and Oligo tickets).
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE)
public class PCRProductPrimerUseDTO extends BaseDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("primer_oligo_identifier")
	private String primerOligoIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("primer_sequence")
	private String primerSequence;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("primer_use_name")
	private String primerUseName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("primer_orientation_name")
	private String primerOrientationName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("primer_source_relation")
	private String primerSourceRelation;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("primer_source_release")
	private String primerSourceRelease;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("primer_source_detail")
	private String primerSourceDetail;
}
