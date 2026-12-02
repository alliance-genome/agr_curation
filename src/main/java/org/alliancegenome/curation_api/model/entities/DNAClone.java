package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.engine.backend.types.Aggregable;
import org.hibernate.search.engine.backend.types.Searchable;
import org.hibernate.search.engine.backend.types.Sortable;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.GenericField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;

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
 * SCRUM-6942: a DNA insert cloned into a vector, whether or not the clone is still available. Insert
 * origin (cDNA or genomic DNA) is recorded separately when known; null means unknown.
 */
@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"cloneCollectionStatuses", "cloneKnownProblems", "replacesClones", "cloneCloningSites"}, callSuper = true)
@Schema(name = "DNAClone", description = "DNAClone: a DNA insert cloned into a vector")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { NucleicAcidReagent.class })
@Table(indexes = {
	@Index(name = "dnaclone_clonevector_index", columnList = "clonevector_id"),
	@Index(name = "dnaclone_clonevectortype_index", columnList = "clonevectortype_id"),
	@Index(name = "dnaclone_cloneinsertorigin_index", columnList = "cloneinsertorigin_id")
})
public class DNAClone extends NucleicAcidReagent {

	@IndexedEmbedded(includePaths = {
		"curie", "primaryExternalId", "modInternalId", "constructSymbol.displayText",
		"curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "constructSymbol.displayText_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({ "constructGenomicEntityAssociations", "alleleConstructAssociations", "constructCassetteAssociations", "relatedNotes" })
	private Construct cloneVector;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@KeywordField(name = "cloneVectorName_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String cloneVectorName;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm cloneVectorType;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm cloneInsertOrigin;

	@GenericField(aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES)
	@JsonView({ CurationView.FieldsOnly.class })
	private Integer cloneInsertLength;

	@GenericField(aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES)
	@JsonView({ CurationView.FieldsOnly.class })
	private Integer cloneBackboneLength;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String cloneAssessment;

	/** Collection designations such as BDGP or DGC gold; not availability states. */
	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "dnaclone_clonecollectionstatuses",
		joinColumns = @JoinColumn(name = "dnaclone_id"),
		inverseJoinColumns = @JoinColumn(name = "clonecollectionstatuses_id"),
		indexes = {
			@Index(name = "dnaclone_clonecollectionstatuses_dnaclone_index", columnList = "dnaclone_id"),
			@Index(name = "dnaclone_clonecollectionstatuses_status_index", columnList = "clonecollectionstatuses_id")
		}
	)
	private List<VocabularyTerm> cloneCollectionStatuses;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@ElementCollection
	@CollectionTable(
		name = "dnaclone_cloneknownproblems",
		joinColumns = @JoinColumn(name = "dnaclone_id"),
		indexes = @Index(name = "dnaclone_cloneknownproblems_dnaclone_index", columnList = "dnaclone_id")
	)
	@Column(name = "cloneknownproblems", columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<String> cloneKnownProblems;

	/** Earlier clones superseded by this one. Replacement is distinct from derivation. */
	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JsonIgnoreProperties({
		"nucleicAcidReagentSynonyms", "references", "crossReferences", "reagentPrimerPairs", "derivedFromReagents",
		"nucleicAcidSources", "reagentSequences", "relatedNotes", "secondaryIdentifiers",
		"cloneCollectionStatuses", "cloneKnownProblems", "replacesClones", "cloneCloningSites"
	})
	@JoinTable(
		name = "dnaclone_replacesclones",
		joinColumns = @JoinColumn(name = "dnaclone_id"),
		inverseJoinColumns = @JoinColumn(name = "replacesclones_id"),
		indexes = {
			@Index(name = "dnaclone_replacesclones_dnaclone_index", columnList = "dnaclone_id"),
			@Index(name = "dnaclone_replacesclones_replaced_index", columnList = "replacesclones_id")
		}
	)
	private List<DNAClone> replacesClones;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@ElementCollection
	@CollectionTable(
		name = "dnaclone_clonecloningsites",
		joinColumns = @JoinColumn(name = "dnaclone_id"),
		indexes = @Index(name = "dnaclone_clonecloningsites_dnaclone_index", columnList = "dnaclone_id")
	)
	@Column(name = "clonecloningsites", columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<String> cloneCloningSites;
}
