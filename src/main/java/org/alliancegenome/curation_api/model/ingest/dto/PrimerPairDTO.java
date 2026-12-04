package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.base.SubmittedObjectDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SCRUM-6942: ingest form of PrimerPair. Refers to separately identified oligos where available, sequence text otherwise.
 *
 * Not marked submitted: nothing loads it yet (the DNA Clone, PCR Product and Oligo tickets).
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { SubmittedObjectDTO.class })
public class PrimerPairDTO extends SubmittedObjectDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("name")
	private String name;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("taxon_curie")
	private String taxonCurie;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("forward_oligo_identifier")
	private String forwardOligoIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reverse_oligo_identifier")
	private String reverseOligoIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("forward_primer_sequence")
	private String forwardPrimerSequence;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reverse_primer_sequence")
	private String reversePrimerSequence;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("primer_pair_template_description")
	private String primerPairTemplateDescription;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reference_curies")
	private List<String> referenceCuries;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("cross_reference_dtos")
	private List<CrossReferenceDTO> crossReferenceDtos;
}
