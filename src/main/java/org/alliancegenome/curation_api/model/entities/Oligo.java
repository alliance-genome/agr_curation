package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;

import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * SCRUM-6942: a separately identified physical oligonucleotide. Direction belongs to a primer use or a
 * primer pair, never to the oligo itself. The sequence is not indexed: it can be long, and sequence
 * search is not something the curation search box offers.
 */
@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"oligoModifications"}, callSuper = true)
@Schema(name = "Oligo", description = "Oligo: a separately identified oligonucleotide")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { NucleicAcidReagent.class })
@Table(indexes = {
	@Index(name = "oligo_oligochemicaltype_index", columnList = "oligochemicaltype_id"),
	@Index(name = "oligo_oligosequencecontext_index", columnList = "oligosequencecontext_id")
})
public class Oligo extends NucleicAcidReagent {

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String oligoSequence;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm oligoChemicalType;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm oligoSequenceContext;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "oligo_oligomodifications",
		joinColumns = @JoinColumn(name = "oligo_id"),
		inverseJoinColumns = @JoinColumn(name = "oligomodifications_id"),
		indexes = {
			@Index(name = "oligo_oligomodifications_oligo_index", columnList = "oligo_id"),
			@Index(name = "oligo_oligomodifications_oligomodifications_index", columnList = "oligomodifications_id")
		}
	)
	private List<VocabularyTerm> oligoModifications;
}
