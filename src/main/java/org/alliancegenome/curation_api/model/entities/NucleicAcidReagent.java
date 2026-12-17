package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.NucleicAcidReagentSynonymSlotAnnotation;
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

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonView;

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
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * SCRUM-6942: an experimentally used nucleic-acid material or a separately identified preparation of
 * it (LinkML NucleicAcidReagent, abstract). DNAClone, PCRProduct and Oligo are the concrete subclasses;
 * NucleicAcidProbePreparation is not implemented yet. Sequence-only records, primer-pair definitions
 * and libraries are not reagents and live in their own SubmittedObject tables.
 *
 * generated_by is not mapped: Agent classes are on hold.
 */
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"nucleicAcidReagentSynonyms", "nucleicAcidSources", "reagentSequences", "derivedFromReagents", "reagentPrimerPairs"}, callSuper = true)
@Schema(name = "NucleicAcidReagent", description = "NucleicAcidReagent: a nucleic-acid material or preparation")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { Reagent.class })
// Reagent declares the "type" property; the concrete subtypes are named here so that the abstract-typed
// fields below (derivedFromReagents) can be read back from JSON.
@JsonSubTypes({
	@JsonSubTypes.Type(value = DNAClone.class, name = "DNAClone"),
	@JsonSubTypes.Type(value = PCRProduct.class, name = "PCRProduct"),
	@JsonSubTypes.Type(value = Oligo.class, name = "Oligo")
})
@Table(indexes = {
	@Index(name = "nucleicacidreagent_name_index", columnList = "name"),
	@Index(name = "nucleicacidreagent_taxon_index", columnList = "taxon_id"),
	@Index(name = "nucleicacidreagent_nucleicacidreagenttype_index", columnList = "nucleicacidreagenttype_id"),
	@Index(name = "nucleicacidreagent_reagentavailability_index", columnList = "reagentavailability_id")
})
public abstract class NucleicAcidReagent extends Reagent {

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

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm nucleicAcidReagentType;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm reagentAvailability;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String reagentPreparationProtocol;

	@IndexedEmbedded(includePaths = { "formatText", "formatText_keyword", "nameType.name_keyword", "synonymScope.name_keyword", "evidence.curie_keyword"})
	@OneToMany(mappedBy = "singleNucleicAcidReagent", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<NucleicAcidReagentSynonymSlotAnnotation> nucleicAcidReagentSynonyms;

	@IndexedEmbedded(includePaths = {
		"crossReferences.referencedCurie", "curie",
		"primaryCrossReferenceCurie_keyword", "crossReferences.referencedCurie_keyword", "curie_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "nucleicacidreagent_reference",
		joinColumns = @JoinColumn(name = "nucleicacidreagent_id"),
		inverseJoinColumns = @JoinColumn(name = "references_id"),
		indexes = {
			@Index(name = "nucleicacidreagent_reference_nucleicacidreagent_index", columnList = "nucleicacidreagent_id"),
			@Index(name = "nucleicacidreagent_reference_references_index", columnList = "references_id")
		}
	)
	private List<Reference> references;

	// The same paths as GenomicEntity.crossReferences, so the shared Cross References filter works.
	@IndexedEmbedded(includePaths = { "referencedCurie", "displayName", "resourceDescriptorPage.name", "referencedCurie_keyword", "displayName_keyword", "resourceDescriptorPage.name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@OneToMany(orphanRemoval = true)
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "nucleicacidreagent_crossreference",
		joinColumns = @JoinColumn(name = "nucleicacidreagent_id"),
		inverseJoinColumns = @JoinColumn(name = "crossreferences_id"),
		indexes = @Index(name = "nucleicacidreagent_crossreference_nucleicacidreagent_index", columnList = "nucleicacidreagent_id"),
		uniqueConstraints = @UniqueConstraint(name = "nucleicacidreagent_crossreference_crossreferences_id_uk", columnNames = "crossreferences_id")
	)
	private List<CrossReference> crossReferences;

	/** Primer-pair definitions used in preparing or using this reagent; does not make it a PCR product. */
	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JsonIgnoreProperties({ "references", "crossReferences", "relatedNotes" })
	@JoinTable(
		name = "nucleicacidreagent_primerpair",
		joinColumns = @JoinColumn(name = "nucleicacidreagent_id"),
		inverseJoinColumns = @JoinColumn(name = "reagentprimerpairs_id"),
		indexes = {
			@Index(name = "nucleicacidreagent_primerpair_nucleicacidreagent_index", columnList = "nucleicacidreagent_id"),
			@Index(name = "nucleicacidreagent_primerpair_reagentprimerpairs_index", columnList = "reagentprimerpairs_id")
		}
	)
	private List<PrimerPair> reagentPrimerPairs;

	/** Separately identified nucleic-acid reagents used as templates or starting materials for this one. */
	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	// Fields only for the nested reagents: their own lists could lead back to this one (A -> B -> A).
	@JsonIgnoreProperties({
		"nucleicAcidReagentSynonyms", "references", "crossReferences", "reagentPrimerPairs", "derivedFromReagents",
		"nucleicAcidSources", "reagentSequences", "relatedNotes", "secondaryIdentifiers",
		"cloneCollectionStatuses", "cloneKnownProblems", "replacesClones", "cloneCloningSites",
		"pcrPrimerUses", "pcrTemplateSourceIdentifiers", "oligoModifications"
	})
	@JoinTable(
		name = "nucleicacidreagent_derivedfrom",
		joinColumns = @JoinColumn(name = "nucleicacidreagent_id"),
		inverseJoinColumns = @JoinColumn(name = "derivedfromreagents_id"),
		indexes = {
			@Index(name = "nucleicacidreagent_derivedfrom_nucleicacidreagent_index", columnList = "nucleicacidreagent_id"),
			@Index(name = "nucleicacidreagent_derivedfrom_derivedfromreagents_index", columnList = "derivedfromreagents_id")
		}
	)
	private List<NucleicAcidReagent> derivedFromReagents;

	@IndexedEmbedded(includePaths = {
		"sourceLibraryName", "sourceLibrary.name", "sourceLibrary.primaryExternalId", "sourceVectorName", "sourceTissue.curie", "sourceTissue.name",
		"sourceLibraryName_keyword", "sourceLibrary.name_keyword", "sourceLibrary.primaryExternalId_keyword", "sourceVectorName_keyword", "sourceTissue.curie_keyword", "sourceTissue.name_keyword"
	})
	@OneToMany(mappedBy = "nucleicAcidReagent", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference(value = "nucleicAcidReagent-sources")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<NucleicAcidSource> nucleicAcidSources;

	@IndexedEmbedded(includePaths = {
		"reagentSequenceSourceIdentifier", "reagentSequenceAccessions", "reagentSequenceRole.name",
		"reagentSequenceSourceIdentifier_keyword", "reagentSequenceAccessions_keyword", "reagentSequenceRole.name_keyword"
	})
	@OneToMany(mappedBy = "nucleicAcidReagent", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference(value = "nucleicAcidReagent-sequences")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<ReagentSequence> reagentSequences;
}
