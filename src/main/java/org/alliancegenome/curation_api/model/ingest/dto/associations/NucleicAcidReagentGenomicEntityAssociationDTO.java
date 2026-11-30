package org.alliancegenome.curation_api.model.ingest.dto.associations;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.NoteDTO;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SCRUM-6942: ingest form of NucleicAcidReagentGenomicEntityAssociation. nucleic_acid_reagent_identifier names a
 * nucleic-acid reagent, a PrimerPair or a NucleicAcidSequenceRecord.
 *
 * Not marked submitted: nothing loads it yet (the DNA Clone, PCR Product and Oligo tickets).
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { EvidenceAssociationDTO.class, NoteDTO.class })
public class NucleicAcidReagentGenomicEntityAssociationDTO extends EvidenceAssociationDTO {

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("nucleic_acid_reagent_identifier")
	private String nucleicAcidReagentIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("relation_name")
	private String relationName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("genomic_entity_identifier")
	private String genomicEntityIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("source_association_identifier")
	private String sourceAssociationIdentifier;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_association_source_relation")
	private String reagentAssociationSourceRelation;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_association_method_name")
	private String reagentAssociationMethodName;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_association_method_version")
	private String reagentAssociationMethodVersion;

	@JsonView({ CurationView.FieldsOnly.class })
	@JsonProperty("reagent_association_source_release")
	private String reagentAssociationSourceRelease;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("supporting_sequence_identifiers")
	private List<String> supportingSequenceIdentifiers;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("supporting_transcript_identifiers")
	private List<String> supportingTranscriptIdentifiers;

	@JsonView({ CurationView.FieldsAndLists.class })
	@JsonProperty("note_dtos")
	private List<NoteDTO> noteDtos;
}
