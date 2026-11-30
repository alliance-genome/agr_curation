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
 * SCRUM-6942: ingest form of PCRProduct. Taxon and either primer may be absent in legitimate legacy records.
 *
 * Not marked submitted: nothing loads it yet (the DNA Clone, PCR Product and Oligo tickets).
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { NucleicAcidReagentDTO.class, PCRProductPrimerUseDTO.class })
public class PCRProductDTO extends NucleicAcidReagentDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("pcr_primer_pair_identifier")
	private String pcrPrimerPairIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("pcr_template_origin_name")
	private String pcrTemplateOriginName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("pcr_assay_method_name")
	private String pcrAssayMethodName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("pcr_amplification_successful")
	private Boolean pcrAmplificationSuccessful;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("forward_primer_sequence")
	private String forwardPrimerSequence;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reverse_primer_sequence")
	private String reversePrimerSequence;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("pcr_assay_conditions")
	private String pcrAssayConditions;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("pcr_template_description")
	private String pcrTemplateDescription;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("pcr_template_source_identifiers")
	private List<String> pcrTemplateSourceIdentifiers;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("pcr_primer_use_dtos")
	private List<PCRProductPrimerUseDTO> pcrPrimerUseDtos;
}
