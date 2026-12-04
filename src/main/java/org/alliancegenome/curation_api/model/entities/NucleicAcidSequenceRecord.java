package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.base.SubmittedObject;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.engine.backend.types.Aggregable;
import org.hibernate.search.engine.backend.types.Searchable;
import org.hibernate.search.engine.backend.types.Sortable;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.AssociationOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * SCRUM-6942: a provider-identified sequence or read-anchoring record with no asserted cloned material,
 * such as a never-cloned FlyBase FBcl record. It keeps its source identity, library memberships, sequence
 * evidence and references. Not a Reagent, and not usable as an expression detection material.
 */
@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"references", "crossReferences", "nucleicAcidSources", "reagentSequences"}, callSuper = true)
@Schema(name = "NucleicAcidSequenceRecord", description = "NucleicAcidSequenceRecord: a sequence or read-anchoring record")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { SubmittedObject.class })
@Table(indexes = {
	@Index(name = "nasequencerecord_curie_index", columnList = "curie"),
	@Index(name = "nasequencerecord_primaryexternalid_index", columnList = "primaryexternalid"),
	@Index(name = "nasequencerecord_modinternalid_index", columnList = "modinternalid"),
	@Index(name = "nasequencerecord_dataprovider_index", columnList = "dataprovider_id"),
	@Index(name = "nasequencerecord_dataprovidercrossreference_index", columnList = "dataprovidercrossreference_id"),
	@Index(name = "nasequencerecord_createdby_index", columnList = "createdby_id"),
	@Index(name = "nasequencerecord_updatedby_index", columnList = "updatedby_id"),
	@Index(name = "nasequencerecord_internal_index", columnList = "internal"),
	@Index(name = "nasequencerecord_obsolete_index", columnList = "obsolete"),
	@Index(name = "nasequencerecord_name_index", columnList = "name"),
	@Index(name = "nasequencerecord_taxon_index", columnList = "taxon_id"),
	@Index(name = "nasequencerecord_sequencerecordtype_index", columnList = "sequencerecordtype_id")
})
@AssociationOverride(
	name = "relatedNotes",
	joinTable = @JoinTable(
		name = "nucleicacidsequencerecord_note",
		joinColumns = @JoinColumn(name = "submittedobject_id"),
		inverseJoinColumns = @JoinColumn(name = "relatednotes_id"),
		indexes = {
			@Index(name = "nasequencerecord_note_submittedobject_index", columnList = "submittedobject_id"),
			@Index(name = "nasequencerecord_note_relatednotes_index", columnList = "relatednotes_id")
		}
	)
)
public class NucleicAcidSequenceRecord extends SubmittedObject {

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@KeywordField(name = "name_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String name;

	@IndexedEmbedded(includePaths = {"name", "curie", "name_keyword", "curie_keyword"})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private NCBITaxonTerm taxon;

	/** Sequence Record Type CV: read anchor or sequence record. */
	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm sequenceRecordType;

	@IndexedEmbedded(includePaths = {
		"primaryCrossReferenceCurie", "crossReferences.referencedCurie", "curie",
		"primaryCrossReferenceCurie_keyword", "crossReferences.referencedCurie_keyword", "curie_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "nucleicacidsequencerecord_reference",
		joinColumns = @JoinColumn(name = "nucleicacidsequencerecord_id"),
		inverseJoinColumns = @JoinColumn(name = "references_id"),
		indexes = {
			@Index(name = "nasequencerecord_reference_record_index", columnList = "nucleicacidsequencerecord_id"),
			@Index(name = "nasequencerecord_reference_references_index", columnList = "references_id")
		}
	)
	private List<Reference> references;

	@IndexedEmbedded(includePaths = { "referencedCurie", "displayName", "resourceDescriptorPage.name", "referencedCurie_keyword", "displayName_keyword", "resourceDescriptorPage.name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "nucleicacidsequencerecord_crossreference",
		joinColumns = @JoinColumn(name = "nucleicacidsequencerecord_id"),
		inverseJoinColumns = @JoinColumn(name = "crossreferences_id"),
		indexes = {
			@Index(name = "nasequencerecord_crossreference_record_index", columnList = "nucleicacidsequencerecord_id"),
			@Index(name = "nasequencerecord_crossreference_xref_index", columnList = "crossreferences_id")
		}
	)
	private List<CrossReference> crossReferences;

	@IndexedEmbedded(includePaths = {
		"sourceLibraryName", "sourceLibrary.name", "sourceLibrary.primaryExternalId", "sourceVectorName", "sourceTissue.curie", "sourceTissue.name",
		"sourceLibraryName_keyword", "sourceLibrary.name_keyword", "sourceLibrary.primaryExternalId_keyword", "sourceVectorName_keyword", "sourceTissue.curie_keyword", "sourceTissue.name_keyword"
	})
	@OneToMany(mappedBy = "nucleicAcidSequenceRecord", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference(value = "nucleicAcidSequenceRecord-sources")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<NucleicAcidSource> nucleicAcidSources;

	@IndexedEmbedded(includePaths = {
		"reagentSequenceSourceIdentifier", "reagentSequenceAccessions", "reagentSequenceRole.name",
		"reagentSequenceSourceIdentifier_keyword", "reagentSequenceAccessions_keyword", "reagentSequenceRole.name_keyword"
	})
	@OneToMany(mappedBy = "nucleicAcidSequenceRecord", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference(value = "nucleicAcidSequenceRecord-sequences")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<ReagentSequence> reagentSequences;
}
