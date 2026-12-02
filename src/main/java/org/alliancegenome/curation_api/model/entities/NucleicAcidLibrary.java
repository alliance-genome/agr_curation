package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.base.SubmittedObject;
import org.alliancegenome.curation_api.model.entities.ontology.AnatomicalTerm;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.model.entities.ontology.StageTerm;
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

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.AssociationOverride;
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
 * SCRUM-6942: a separately identified library or collection carrying the biological-source, vector and
 * publication information its members share. Includes assay libraries, so membership does not assert
 * that every member is a physical clone. Members point at it through NucleicAcidSource.sourceLibrary.
 */
@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"references", "crossReferences", "sourceCloningSites"}, callSuper = true)
@Schema(name = "NucleicAcidLibrary", description = "NucleicAcidLibrary: a nucleic-acid library or collection")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { SubmittedObject.class })
@Table(indexes = {
	@Index(name = "nucleicacidlibrary_curie_index", columnList = "curie"),
	@Index(name = "nucleicacidlibrary_primaryexternalid_index", columnList = "primaryexternalid"),
	@Index(name = "nucleicacidlibrary_modinternalid_index", columnList = "modinternalid"),
	@Index(name = "nucleicacidlibrary_dataprovider_index", columnList = "dataprovider_id"),
	@Index(name = "nucleicacidlibrary_dataprovidercrossreference_index", columnList = "dataprovidercrossreference_id"),
	@Index(name = "nucleicacidlibrary_createdby_index", columnList = "createdby_id"),
	@Index(name = "nucleicacidlibrary_updatedby_index", columnList = "updatedby_id"),
	@Index(name = "nucleicacidlibrary_internal_index", columnList = "internal"),
	@Index(name = "nucleicacidlibrary_obsolete_index", columnList = "obsolete"),
	@Index(name = "nucleicacidlibrary_name_index", columnList = "name"),
	@Index(name = "nucleicacidlibrary_taxon_index", columnList = "taxon_id"),
	@Index(name = "nucleicacidlibrary_sourcelibrarytype_index", columnList = "sourcelibrarytype_id"),
	@Index(name = "nucleicacidlibrary_sourcevector_index", columnList = "sourcevector_id"),
	@Index(name = "nucleicacidlibrary_sourcevectortype_index", columnList = "sourcevectortype_id"),
	@Index(name = "nucleicacidlibrary_sourcetissue_index", columnList = "sourcetissue_id"),
	@Index(name = "nucleicacidlibrary_sourcestage_index", columnList = "sourcestage_id"),
	@Index(name = "nucleicacidlibrary_sourcegeneticbackground_index", columnList = "sourcegeneticbackground_id")
})
@AssociationOverride(
	name = "relatedNotes",
	joinTable = @JoinTable(
		name = "nucleicacidlibrary_note",
		joinColumns = @JoinColumn(name = "submittedobject_id"),
		inverseJoinColumns = @JoinColumn(name = "relatednotes_id"),
		indexes = {
			@Index(name = "nucleicacidlibrary_note_submittedobject_index", columnList = "submittedobject_id"),
			@Index(name = "nucleicacidlibrary_note_relatednotes_index", columnList = "relatednotes_id")
		}
	)
)
public class NucleicAcidLibrary extends SubmittedObject {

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

	/** The library's own classification, e.g. reagent collection or assay dataset. */
	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm sourceLibraryType;

	@IndexedEmbedded(includePaths = {
		"curie", "primaryExternalId", "modInternalId", "constructSymbol.displayText",
		"curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "constructSymbol.displayText_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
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

	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({ "parentalPopulations", "agmSequenceTargetingReagentAssociations" })
	private AffectedGenomicModel sourceGeneticBackground;

	@ElementCollection
	@CollectionTable(
		name = "nucleicacidlibrary_sourcecloningsites",
		joinColumns = @JoinColumn(name = "nucleicacidlibrary_id"),
		indexes = @Index(name = "nucleicacidlibrary_sourcecloningsites_library_index", columnList = "nucleicacidlibrary_id")
	)
	@Column(name = "sourcecloningsites", columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<String> sourceCloningSites;

	@IndexedEmbedded(includePaths = {
		"primaryCrossReferenceCurie", "crossReferences.referencedCurie", "curie",
		"primaryCrossReferenceCurie_keyword", "crossReferences.referencedCurie_keyword", "curie_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "nucleicacidlibrary_reference",
		joinColumns = @JoinColumn(name = "nucleicacidlibrary_id"),
		inverseJoinColumns = @JoinColumn(name = "references_id"),
		indexes = {
			@Index(name = "nucleicacidlibrary_reference_library_index", columnList = "nucleicacidlibrary_id"),
			@Index(name = "nucleicacidlibrary_reference_references_index", columnList = "references_id")
		}
	)
	private List<Reference> references;

	@IndexedEmbedded(includePaths = { "referencedCurie", "displayName", "resourceDescriptorPage.name", "referencedCurie_keyword", "displayName_keyword", "resourceDescriptorPage.name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "nucleicacidlibrary_crossreference",
		joinColumns = @JoinColumn(name = "nucleicacidlibrary_id"),
		inverseJoinColumns = @JoinColumn(name = "crossreferences_id"),
		indexes = {
			@Index(name = "nucleicacidlibrary_crossreference_library_index", columnList = "nucleicacidlibrary_id"),
			@Index(name = "nucleicacidlibrary_crossreference_xref_index", columnList = "crossreferences_id")
		}
	)
	private List<CrossReference> crossReferences;
}
