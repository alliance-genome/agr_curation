package org.alliancegenome.curation_api.model.ingest.dto;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.slotAnnotions.NameSlotAnnotationDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SCRUM-6942: ingest form of the abstract NucleicAcidReagent. generated_by_identifiers is not mapped: Agent classes are on hold.
 *
 * Not marked submitted: nothing loads it yet (the DNA Clone, PCR Product and Oligo tickets).
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { ReagentDTO.class, NucleicAcidSourceDTO.class, ReagentSequenceDTO.class })
public abstract class NucleicAcidReagentDTO extends ReagentDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("name")
	private String name;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("taxon_curie")
	private String taxonCurie;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("nucleic_acid_reagent_type_name")
	private String nucleicAcidReagentTypeName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_availability_name")
	private String reagentAvailabilityName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_preparation_protocol")
	private String reagentPreparationProtocol;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reagent_primer_pair_identifiers")
	private List<String> reagentPrimerPairIdentifiers;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("derived_from_reagent_identifiers")
	private List<String> derivedFromReagentIdentifiers;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("nucleic_acid_reagent_synonym_dtos")
	private List<NameSlotAnnotationDTO> nucleicAcidReagentSynonymDtos;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("cross_reference_dtos")
	private List<CrossReferenceDTO> crossReferenceDtos;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reference_curies")
	private List<String> referenceCuries;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("nucleic_acid_source_dtos")
	private List<NucleicAcidSourceDTO> nucleicAcidSourceDtos;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("reagent_sequence_dtos")
	private List<ReagentSequenceDTO> reagentSequenceDtos;
}
