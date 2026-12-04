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

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.AssociationOverride;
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
 * SCRUM-6942: a provider-identified definition of two primers used together. It is a SubmittedObject,
 * not a Reagent: it is neither an amplified product nor a physical material. Refers to separately
 * identified oligos where they exist and keeps the sequence text otherwise.
 */
@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"references", "crossReferences"}, callSuper = true)
@Schema(name = "PrimerPair", description = "PrimerPair: a definition of two primers used together")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { SubmittedObject.class })
@Table(indexes = {
	@Index(name = "primerpair_curie_index", columnList = "curie"),
	@Index(name = "primerpair_primaryexternalid_index", columnList = "primaryexternalid"),
	@Index(name = "primerpair_modinternalid_index", columnList = "modinternalid"),
	@Index(name = "primerpair_dataprovider_index", columnList = "dataprovider_id"),
	@Index(name = "primerpair_dataprovidercrossreference_index", columnList = "dataprovidercrossreference_id"),
	@Index(name = "primerpair_createdby_index", columnList = "createdby_id"),
	@Index(name = "primerpair_updatedby_index", columnList = "updatedby_id"),
	@Index(name = "primerpair_internal_index", columnList = "internal"),
	@Index(name = "primerpair_obsolete_index", columnList = "obsolete"),
	@Index(name = "primerpair_name_index", columnList = "name"),
	@Index(name = "primerpair_taxon_index", columnList = "taxon_id"),
	@Index(name = "primerpair_forwardoligo_index", columnList = "forwardoligo_id"),
	@Index(name = "primerpair_reverseoligo_index", columnList = "reverseoligo_id")
})
@AssociationOverride(
	name = "relatedNotes",
	joinTable = @JoinTable(
		name = "primerpair_note",
		joinColumns = @JoinColumn(name = "submittedobject_id"),
		inverseJoinColumns = @JoinColumn(name = "relatednotes_id"),
		indexes = {
			@Index(name = "primerpair_note_submittedobject_index", columnList = "submittedobject_id"),
			@Index(name = "primerpair_note_relatednotes_index", columnList = "relatednotes_id")
		}
	)
)
public class PrimerPair extends SubmittedObject {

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

	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({
		"nucleicAcidReagentSynonyms", "references", "crossReferences", "reagentPrimerPairs", "derivedFromReagents",
		"nucleicAcidSources", "reagentSequences", "relatedNotes", "secondaryIdentifiers", "oligoModifications"
	})
	private Oligo forwardOligo;

	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({
		"nucleicAcidReagentSynonyms", "references", "crossReferences", "reagentPrimerPairs", "derivedFromReagents",
		"nucleicAcidSources", "reagentSequences", "relatedNotes", "secondaryIdentifiers", "oligoModifications"
	})
	private Oligo reverseOligo;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String forwardPrimerSequence;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String reversePrimerSequence;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String primerPairTemplateDescription;

	@IndexedEmbedded(includePaths = {
		"primaryCrossReferenceCurie", "crossReferences.referencedCurie", "curie",
		"primaryCrossReferenceCurie_keyword", "crossReferences.referencedCurie_keyword", "curie_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "primerpair_reference",
		joinColumns = @JoinColumn(name = "primerpair_id"),
		inverseJoinColumns = @JoinColumn(name = "references_id"),
		indexes = {
			@Index(name = "primerpair_reference_primerpair_index", columnList = "primerpair_id"),
			@Index(name = "primerpair_reference_references_index", columnList = "references_id")
		}
	)
	private List<Reference> references;

	@IndexedEmbedded(includePaths = { "referencedCurie", "displayName", "resourceDescriptorPage.name", "referencedCurie_keyword", "displayName_keyword", "resourceDescriptorPage.name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "primerpair_crossreference",
		joinColumns = @JoinColumn(name = "primerpair_id"),
		inverseJoinColumns = @JoinColumn(name = "crossreferences_id"),
		indexes = {
			@Index(name = "primerpair_crossreference_primerpair_index", columnList = "primerpair_id"),
			@Index(name = "primerpair_crossreference_xref_index", columnList = "crossreferences_id")
		}
	)
	private List<CrossReference> crossReferences;
}
