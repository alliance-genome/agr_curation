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
@JsonView({ CurationView.FieldsOnly.class })
public class PCRProductPrimerUseDTO extends BaseDTO {

	@JsonProperty("primer_oligo_identifier")
	private String primerOligoIdentifier;

	@JsonProperty("primer_sequence")
	private String primerSequence;

	@JsonProperty("primer_use_name")
	private String primerUseName;

	@JsonProperty("primer_orientation_name")
	private String primerOrientationName;

	@JsonProperty("primer_source_relation")
	private String primerSourceRelation;

	@JsonProperty("primer_source_release")
	private String primerSourceRelease;

	@JsonProperty("primer_source_detail")
	private String primerSourceDetail;
}
