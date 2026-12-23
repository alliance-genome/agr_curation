package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.enums.MatiSubdomain;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.interfaces.CurieSubdomain;
import org.alliancegenome.curation_api.model.entities.associations.AlleleConstructAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructComponentSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructFullNameSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructSynonymSlotAnnotation;
import org.alliancegenome.curation_api.view.CurationView;
import org.alliancegenome.curation_api.view.FilterPrivateData;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;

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

@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@Schema(name = "construct", description = "Construct: a construct")
@ToString(exclude = {"constructSymbol", "constructFullName", "constructSynonyms", "constructComponents", "constructGenomicEntityAssociations", "constructCassetteAssociations", "alleleConstructAssociations"}, callSuper = true)
@AGRCurationSchemaVersion(min = "2.19.0", max = "2.19.0", dependencies = { Reagent.class })

@CurieSubdomain(MatiSubdomain.CONSTRUCT)
public class Construct extends Reagent {

	@IndexedEmbedded(includePaths = { "formatText", "formatText_keyword", "nameType.name_keyword", "synonymScope.name_keyword", "evidence.curie_keyword"})
	@OneToOne(mappedBy = "singleConstruct", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsOnly.class, CurationView.TransgenicAllelesDocument.class, CurationView.AlleleSummaryDocument.class, CurationView.ForPublic.class, CurationView.ConstructDetailView.class })
	private ConstructSymbolSlotAnnotation constructSymbol;

	@IndexedEmbedded(includePaths = { "formatText", "formatText_keyword", "nameType.name_keyword", "synonymScope.name_keyword", "evidence.curie_keyword"})
	@OneToOne(mappedBy = "singleConstruct", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsOnly.class, CurationView.ConstructDetailView.class })
	private ConstructFullNameSlotAnnotation constructFullName;

	@IndexedEmbedded(includePaths = { "formatText", "formatText_keyword", "nameType.name_keyword", "synonymScope.name_keyword", "evidence.curie_keyword"})
	@OneToMany(mappedBy = "singleConstruct", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.ConstructView.class })
	private List<ConstructSynonymSlotAnnotation> constructSynonyms;

	@IndexedEmbedded(
		includePaths = {
			"crossReferences.referencedCurie", "curie", "primaryCrossReferenceCurie_keyword",
			"crossReferences.referencedCurie_keyword", "crossReferences.displayName_keyword", "curie_keyword"
		}
	)
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.ConstructView.class })
	@JoinTable(indexes = {
		@Index(name = "construct_reference_construct_index", columnList = "construct_id"),
		@Index(name = "construct_reference_references_index", columnList = "references_id")
	})
	private List<Reference> references;

	@IndexedEmbedded(includePaths = { "relation.name_keyword", "componentSymbol_keyword", "taxon.curie_keyword", "taxonText_keyword"})
	@OneToMany(mappedBy = "singleConstruct", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonManagedReference
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.ConstructView.class })
	private List<ConstructComponentSlotAnnotation> constructComponents;

	@IndexedEmbedded(includePaths = {
		"constructGenomicEntityAssociationObject.curie_keyword",
		"constructGenomicEntityAssociationObject.primaryExternalId_keyword", "constructGenomicEntityAssociationObject.modInternalId_keyword", "constructGenomicEntityAssociationObject.name_keyword",
		"constructGenomicEntityAssociationObject.symbol_keyword", "relation.name_keyword"
	})
	@OneToMany(mappedBy = "constructAssociationSubject", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.ConstructView.class })
	private List<ConstructGenomicEntityAssociation> constructGenomicEntityAssociations;

	@IndexedEmbedded(includePaths = {
		"constructCassetteAssociationObject.primaryExternalId", "constructCassetteAssociationObject.modInternalId",
		"constructCassetteAssociationObject.cassetteSymbol.formatText", "relation.name",
		"constructCassetteAssociationObject.curie_keyword", "constructCassetteAssociationObject.primaryExternalId_keyword", "constructCassetteAssociationObject.modInternalId_keyword",
		"constructCassetteAssociationObject.cassetteSymbol.formatText_keyword", "relation.name_keyword"
	})
	@OneToMany(mappedBy = "constructAssociationSubject", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.ConstructView.class, CurationView.TransgenicAllelesDocument.class })
	@JsonSerialize(using = FilterPrivateData.class)
	private List<ConstructCassetteAssociation> constructCassetteAssociations;
	
	@OneToMany(mappedBy = "alleleConstructAssociationObject", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.FieldsAndLists.class })
	private List<AlleleConstructAssociation> alleleConstructAssociations;

	/**
	 * The views SubmittedObject writes the notes under, plus the transgenic allele document (SCRUM-6759: the
	 * construct's public notes, such as its comment). Declared here, not on SubmittedObject, so the allele and the
	 * genes, tools and STRs in that document leave their own notes out, as Cassette.getRelatedNotes() does.
	 * FilterPrivateData leaves the internal and obsolete notes, and those of type internal_note, out of the document.
	 */
	@Override
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.AlleleView.class, CurationView.GeneView.class, CurationView.AffectedGenomicModelView.class, CurationView.ConstructView.class,
		CurationView.VariantView.class, CurationView.AlleleSummaryDocument.class, CurationView.GeneSummaryDocument.class, CurationView.VariantSummaryDocument.class, CurationView.CassetteView.class,
		CurationView.TransgenicToolView.class, CurationView.SequenceTargetingReagentView.class, CurationView.NucleicAcidReagentView.class, CurationView.TransgenicAllelesDocument.class })
	@JsonSerialize(using = FilterPrivateData.class)
	public List<Note> getRelatedNotes() {
		return super.getRelatedNotes();
	}
}
