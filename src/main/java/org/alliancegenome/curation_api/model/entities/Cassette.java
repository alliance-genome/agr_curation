package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.enums.MatiSubdomain;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.interfaces.CurieSubdomain;
import org.alliancegenome.curation_api.model.entities.associations.CassetteGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteStrAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteTransgenicToolAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteComponentSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteFullNameSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteUseSlotAnnotation;
import org.alliancegenome.curation_api.view.CurationView;
import org.alliancegenome.curation_api.view.FilterPrivateData;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonView;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * SCRUM-6535: a Cassette, the second entity of the new Constructs model (epic SCRUM-6382).
 *
 * A Cassette is a segment of a Construct. Its components come in two forms that sit side by side:
 * the three association lists below, for components that are themselves curated entities with a
 * curie, and cassetteComponents, for components named only by symbol. LinkML requires at least one
 * of cassetteGenomicEntityAssociations or cassetteComponents to be populated.
 */
@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@Schema(name = "cassette", description = "Cassette: a segment of a construct")
@ToString(exclude = {"cassetteSymbol", "cassetteFullName", "cassetteSynonyms", "cassetteComponents", "cassetteUses", "cassetteGenomicEntityAssociations", "cassetteTransgenicToolAssociations", "cassetteStrAssociations", "constructCassetteAssociations"}, callSuper = true)
@AGRCurationSchemaVersion(min = "2.19.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { Reagent.class })
@CurieSubdomain(MatiSubdomain.CASSETTE)
public class Cassette extends Reagent {

	@IndexedEmbedded(includePaths = { "formatText", "formatText_keyword", "nameType.name_keyword", "synonymScope.name_keyword", "evidence.curie_keyword"})
	@OneToOne(mappedBy = "singleCassette", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsOnly.class, CurationView.TransgenicAllelesDocument.class })
	private CassetteSymbolSlotAnnotation cassetteSymbol;

	@IndexedEmbedded(includePaths = { "formatText", "formatText_keyword", "nameType.name_keyword", "synonymScope.name_keyword", "evidence.curie_keyword"})
	@OneToOne(mappedBy = "singleCassette", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsOnly.class })
	private CassetteFullNameSlotAnnotation cassetteFullName;

	@IndexedEmbedded(includePaths = { "formatText", "formatText_keyword", "nameType.name_keyword", "synonymScope.name_keyword", "evidence.curie_keyword"})
	@OneToMany(mappedBy = "singleCassette", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.CassetteView.class })
	private List<CassetteSynonymSlotAnnotation> cassetteSynonyms;

	@IndexedEmbedded(
		includePaths = {
			"crossReferences.referencedCurie", "curie", "primaryCrossReferenceCurie_keyword",
			"crossReferences.referencedCurie_keyword", "crossReferences.displayName_keyword", "curie_keyword"
		}
	)
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.CassetteView.class })
	@JoinTable(indexes = {
		@Index(name = "cassette_reference_cassette_index", columnList = "cassette_id"),
		@Index(name = "cassette_reference_references_index", columnList = "references_id")
	})
	private List<Reference> references;

	@IndexedEmbedded(includePaths = { "relation.name", "relation.name_keyword", "componentSymbol", "componentSymbol_keyword", "taxon.curie_keyword", "taxonText_keyword"})
	@OneToMany(mappedBy = "singleCassette", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.CassetteView.class, CurationView.CassetteSearchView.class, CurationView.TransgenicAllelesDocument.class })
	@JsonSerialize(using = FilterPrivateData.class)
	private List<CassetteComponentSlotAnnotation> cassetteComponents;

	@IndexedEmbedded(includePaths = { "uses.curie", "uses.name", "uses.curie_keyword", "uses.name_keyword" })
	@OneToMany(mappedBy = "singleCassette", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.CassetteView.class })
	private List<CassetteUseSlotAnnotation> cassetteUses;

	@IndexedEmbedded(includePaths = {
		"cassetteGenomicEntityAssociationObject.curie", "cassetteGenomicEntityAssociationObject.primaryExternalId", "cassetteGenomicEntityAssociationObject.modInternalId",
		"cassetteGenomicEntityAssociationObject.name", "cassetteGenomicEntityAssociationObject.symbol", "relation.name", "cassetteGenomicEntityAssociationObject.curie_keyword",
		"cassetteGenomicEntityAssociationObject.primaryExternalId_keyword", "cassetteGenomicEntityAssociationObject.modInternalId_keyword", "cassetteGenomicEntityAssociationObject.name_keyword",
		"cassetteGenomicEntityAssociationObject.symbol_keyword", "relation.name_keyword"
	})
	@OneToMany(mappedBy = "cassetteAssociationSubject", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.CassetteView.class, CurationView.CassetteSearchView.class, CurationView.TransgenicAllelesDocument.class })
	@JsonSerialize(using = FilterPrivateData.class)
	private List<CassetteGenomicEntityAssociation> cassetteGenomicEntityAssociations;

	@IndexedEmbedded(includePaths = {
		"cassetteTransgenicToolAssociationObject.curie", "cassetteTransgenicToolAssociationObject.primaryExternalId", "cassetteTransgenicToolAssociationObject.modInternalId",
		"cassetteTransgenicToolAssociationObject.transgenicToolSymbol.formatText",
		"relation.name", "cassetteTransgenicToolAssociationObject.curie_keyword", "cassetteTransgenicToolAssociationObject.primaryExternalId_keyword",
		"cassetteTransgenicToolAssociationObject.modInternalId_keyword",
		"cassetteTransgenicToolAssociationObject.transgenicToolSymbol.formatText_keyword", "relation.name_keyword"
	})
	@OneToMany(mappedBy = "cassetteAssociationSubject", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.CassetteView.class, CurationView.CassetteSearchView.class, CurationView.TransgenicAllelesDocument.class })
	@JsonSerialize(using = FilterPrivateData.class)
	private List<CassetteTransgenicToolAssociation> cassetteTransgenicToolAssociations;

	@IndexedEmbedded(includePaths = {
		"cassetteStrAssociationObject.curie", "cassetteStrAssociationObject.primaryExternalId", "cassetteStrAssociationObject.modInternalId",
		"cassetteStrAssociationObject.name", "relation.name", "cassetteStrAssociationObject.curie_keyword", "cassetteStrAssociationObject.primaryExternalId_keyword",
		"cassetteStrAssociationObject.modInternalId_keyword", "cassetteStrAssociationObject.name_keyword", "relation.name_keyword"
	})
	@OneToMany(mappedBy = "cassetteAssociationSubject", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.CassetteView.class, CurationView.CassetteSearchView.class, CurationView.TransgenicAllelesDocument.class })
	@JsonSerialize(using = FilterPrivateData.class)
	private List<CassetteStrAssociation> cassetteStrAssociations;

	// The constructs using this cassette, which block its deletion (SCRUM-6749). Not cascaded: the associations belong to
	// the construct.
	@OneToMany(mappedBy = "constructCassetteAssociationObject")
	@JsonIgnore
	private List<ConstructCassetteAssociation> constructCassetteAssociations;

	// The views a cassette is serialized under (cassette and construct rows, the cassette views) plus the transgenic
	// allele document (SCRUM-6759: the cassette's description). Declared here, not on SubmittedObject, so the genes,
	// tools and STRs in that document leave their own notes out. Same pattern as
	// SequenceTargetingReagent.getCrossReferences(). SubmittedObject.relatedNotes' FilterPrivateData still applies.
	@Override
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.ConstructView.class, CurationView.CassetteView.class, CurationView.TransgenicAllelesDocument.class })
	public List<Note> getRelatedNotes() {
		return super.getRelatedNotes();
	}

	// AuditedObject.internal's views plus the transgenic allele document (SCRUM-6759): the public site hides an
	// internal cassette's symbol. Only the cassette's flag is in that document.
	@Override
	@JsonView({ CurationView.FieldsOnly.class, CurationView.ForPublic.class, CurationView.GeneSummaryDocument.class, CurationView.EntityDetailView.class, CurationView.TransgenicAllelesDocument.class })
	public Boolean getInternal() {
		return super.getInternal();
	}
}
