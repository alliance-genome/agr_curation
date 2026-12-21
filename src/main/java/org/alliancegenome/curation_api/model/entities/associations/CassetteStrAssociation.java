package org.alliancegenome.curation_api.model.entities.associations;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.view.CurationView;
import org.alliancegenome.curation_api.view.FilterPrivateData;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonView;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/** SCRUM-6535: a sequence targeting reagent that is a component of the cassette. */
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(callSuper = true)
@AGRCurationSchemaVersion(min = "2.18.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = {CassetteAssociation.class})
@Schema(name = "CassetteStrAssociation", description = "CassetteStrAssociation: a sequence targeting reagent that is a component of the cassette.")

@Table(indexes = {
	@Index(name = "cassettestrassoc_internal_index", columnList = "internal"),
	@Index(name = "cassettestrassoc_obsolete_index", columnList = "obsolete"),
	@Index(name = "cassettestrassoc_createdby_index", columnList = "createdBy_id"),
	@Index(name = "cassettestrassoc_updatedby_index", columnList = "updatedBy_id"),
	@Index(name = "cassettestrassoc_subject_index", columnList = "cassetteassociationsubject_id"),
	@Index(name = "cassettestrassoc_object_index", columnList = "cassettestrassociationobject_id"),
	@Index(name = "cassettestrassoc_relation_index", columnList = "relation_id")
})

public class CassetteStrAssociation extends CassetteAssociation {

	@IndexedEmbedded(includeDepth = 1)
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class, CurationView.TransgenicAllelesDocument.class })
	@JsonIgnoreProperties({"cassetteStrAssociations", "sequenceTargetingReagentGeneAssociations"})
	private SequenceTargetingReagent cassetteStrAssociationObject;

	@IndexedEmbedded(includePaths = {"freeText", "noteType.name", "references.curie",
		"references.primaryCrossReferenceCurie", "freeText_keyword", "noteType.name_keyword", "references.curie_keyword",
		"references.primaryCrossReferenceCurie_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.CassetteView.class, CurationView.TransgenicAllelesDocument.class })
	@JsonSerialize(using = FilterPrivateData.class)
	@JoinTable(
		name = "cassettestrassociation_note",
		joinColumns = @JoinColumn(name = "cassettestrassociation_id"),
		inverseJoinColumns = @JoinColumn(name = "relatednotes_id"),
		indexes = {
			@Index(name = "cassettestrassoc_note_assoc_index", columnList = "cassettestrassociation_id"),
			@Index(name = "cassettestrassoc_note_relatednotes_index", columnList = "relatednotes_id")
		}
	)
	private List<Note> relatedNotes;
}
