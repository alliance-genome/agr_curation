package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
import org.alliancegenome.curation_api.model.entities.ontology.AnatomicalTerm;
import org.alliancegenome.curation_api.model.entities.ontology.StageTerm;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.engine.backend.types.Aggregable;
import org.hibernate.search.engine.backend.types.Searchable;
import org.hibernate.search.engine.backend.types.Sortable;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
 * SCRUM-6942: a biological-source or library-membership description scoped to one record. A reusable
 * library can be referenced (sourceLibrary) without copying its properties into every membership.
 *
 * Owned either by a NucleicAcidReagent or by a NucleicAcidSequenceRecord: exactly one of the two back
 * references is set, which the table enforces with a CHECK.
 */
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"nucleicAcidReagent", "nucleicAcidSequenceRecord", "references", "sourceCloningSites"}, callSuper = true)
@Schema(name = "NucleicAcidSource", description = "NucleicAcidSource: a biological source or library membership")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { AuditedObject.class })
@Table(indexes = {
	@Index(name = "nucleicacidsource_nucleicacidreagent_index", columnList = "nucleicacidreagent_id"),
	@Index(name = "nucleicacidsource_sequencerecord_index", columnList = "nucleicacidsequencerecord_id"),
	@Index(name = "nucleicacidsource_sourcelibrary_index", columnList = "sourcelibrary_id"),
	@Index(name = "nucleicacidsource_createdby_index", columnList = "createdby_id"),
	@Index(name = "nucleicacidsource_updatedby_index", columnList = "updatedby_id"),
	@Index(name = "nucleicacidsource_sourcelibrarytype_index", columnList = "sourcelibrarytype_id"),
	@Index(name = "nucleicacidsource_membershiprelation_index", columnList = "sourcelibrarymembershiprelation_id"),
	@Index(name = "nucleicacidsource_sourcevector_index", columnList = "sourcevector_id"),
	@Index(name = "nucleicacidsource_sourcevectortype_index", columnList = "sourcevectortype_id"),
	@Index(name = "nucleicacidsource_sourcetissue_index", columnList = "sourcetissue_id"),
	@Index(name = "nucleicacidsource_sourcestage_index", columnList = "sourcestage_id"),
	@Index(name = "nucleicacidsource_sourcegeneticbackground_index", columnList = "sourcegeneticbackground_id")
})
public class NucleicAcidSource extends AuditedObject {

	@ManyToOne
	@JsonBackReference(value = "nucleicAcidReagent-sources")
	private NucleicAcidReagent nucleicAcidReagent;

	@ManyToOne
	@JsonBackReference(value = "nucleicAcidSequenceRecord-sources")
	private NucleicAcidSequenceRecord nucleicAcidSequenceRecord;

	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({ "references", "crossReferences", "relatedNotes", "sourceCloningSites" })
	private NucleicAcidLibrary sourceLibrary;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@KeywordField(name = "sourceLibraryName_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String sourceLibraryName;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm sourceLibraryType;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm sourceLibraryMembershipRelation;

	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({ "constructGenomicEntityAssociations", "alleleConstructAssociations", "constructCassetteAssociations", "relatedNotes" })
	private Construct sourceVector;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@KeywordField(name = "sourceVectorName_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String sourceVectorName;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm sourceVectorType;

	@IndexedEmbedded(includePaths = { "curie", "name", "curie_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private AnatomicalTerm sourceTissue;

	@IndexedEmbedded(includePaths = { "curie", "name", "curie_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private StageTerm sourceStage;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String sourceTissueFreeText;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String sourceStageFreeText;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String sourceAge;

	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({ "parentalPopulations", "agmSequenceTargetingReagentAssociations" })
	private AffectedGenomicModel sourceGeneticBackground;

	@ElementCollection
	@CollectionTable(
		name = "nucleicacidsource_sourcecloningsites",
		joinColumns = @JoinColumn(name = "nucleicacidsource_id"),
		indexes = @Index(name = "nucleicacidsource_sourcecloningsites_source_index", columnList = "nucleicacidsource_id")
	)
	@Column(name = "sourcecloningsites", columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<String> sourceCloningSites;

	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "nucleicacidsource_reference",
		joinColumns = @JoinColumn(name = "nucleicacidsource_id"),
		inverseJoinColumns = @JoinColumn(name = "references_id"),
		indexes = {
			@Index(name = "nucleicacidsource_reference_source_index", columnList = "nucleicacidsource_id"),
			@Index(name = "nucleicacidsource_reference_references_index", columnList = "references_id")
		}
	)
	private List<Reference> references;
}
