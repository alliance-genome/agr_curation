package org.alliancegenome.curation_api.model.entities.slotAnnotations;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.NucleicAcidReagent;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonBackReference;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/** SCRUM-6942: an alternative name for a nucleic-acid reagent, with its own evidence and metadata. */
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { NameSlotAnnotation.class })
@Schema(name = "NucleicAcidReagentSynonymSlotAnnotation", description = "NucleicAcidReagentSynonymSlotAnnotation: an alternative name for a nucleic-acid reagent")
public class NucleicAcidReagentSynonymSlotAnnotation extends NameSlotAnnotation {

	@ManyToOne
	@JsonBackReference
	private NucleicAcidReagent singleNucleicAcidReagent;

}
