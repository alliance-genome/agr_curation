package org.alliancegenome.curation_api.model.entities.associations;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.EvidenceAssociation;
import org.alliancegenome.curation_api.model.entities.GenomicEntity;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.NucleicAcidReagent;
import org.alliancegenome.curation_api.model.entities.NucleicAcidSequenceRecord;
import org.alliancegenome.curation_api.model.entities.PrimerPair;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.base.SubmittedObject;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.search.engine.backend.types.Aggregable;
import org.hibernate.search.engine.backend.types.Searchable;
import org.hibernate.search.engine.backend.types.Sortable;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.AssociationOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * SCRUM-6942: a typed, evidenced relationship from a nucleic-acid record to a GenomicEntity (encodes,
 * hybridizes_to, amplifies, contains_gene, ...). Not an expression-detection assertion.
 *
 * The LinkML subject (nucleic_acid_reagent_association_subject) can be a NucleicAcidReagent, a PrimerPair
 * or a NucleicAcidSequenceRecord. They share no table, so there is one column per subject type and the
 * table's CHECK requires exactly one of them; {@link #getSubject()} returns whichever is set. The LinkML
 * abstract parent NucleicAcidReagentAssociation is folded in here, as it has only this one subclass.
 *
 * The subjects are loaded by separate SELECTs (FetchMode.SELECT): joined into the association's own SELECT,
 * the three subject hierarchies (each Reagent subclass, a primer pair's two Oligos with theirs) pass
 * PostgreSQL's 1664-column limit. Not LAZY: a proxy of the abstract NucleicAcidReagent would serialize with
 * its proxy class as the JSON type id, which cannot be read back.
 */
@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"relatedNotes", "supportingSequenceIdentifiers", "supportingTranscriptIdentifiers"}, callSuper = true)
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { EvidenceAssociation.class })
@Schema(name = "NucleicAcidReagentGenomicEntityAssociation", description = "NucleicAcidReagentGenomicEntityAssociation: a nucleic-acid record to genomic entity association")
@Table(indexes = {
	@Index(name = "narge_narsubject_index", columnList = "nucleicacidreagentsubject_id"),
	@Index(name = "narge_primerpairsubject_index", columnList = "primerpairsubject_id"),
	@Index(name = "narge_sequencerecordsubject_index", columnList = "sequencerecordsubject_id"),
	@Index(name = "narge_object_index", columnList = "nucleicacidreagentgenomicentityassociationobject_id"),
	@Index(name = "narge_relation_index", columnList = "relation_id"),
	@Index(name = "narge_method_index", columnList = "reagentassociationmethod_id"),
	@Index(name = "narge_createdby_index", columnList = "createdBy_id"),
	@Index(name = "narge_updatedby_index", columnList = "updatedBy_id"),
	@Index(name = "narge_internal_index", columnList = "internal"),
	@Index(name = "narge_obsolete_index", columnList = "obsolete")
})
@AssociationOverride(
	name = "evidence",
	joinTable = @JoinTable(
		name = "nucleicacidreagentgenomicentityassociation_reference",
		joinColumns = @JoinColumn(name = "association_id"),
		inverseJoinColumns = @JoinColumn(name = "evidence_id"),
		indexes = {
			@Index(name = "narge_reference_association_index", columnList = "association_id"),
			@Index(name = "narge_reference_evidence_index", columnList = "evidence_id")
		}
	)
)
public class NucleicAcidReagentGenomicEntityAssociation extends EvidenceAssociation {

	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@Fetch(FetchMode.SELECT)
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({
		"nucleicAcidReagentSynonyms", "references", "crossReferences", "reagentPrimerPairs", "derivedFromReagents",
		"nucleicAcidSources", "reagentSequences", "relatedNotes", "secondaryIdentifiers",
		"cloneCollectionStatuses", "cloneKnownProblems", "replacesClones", "cloneCloningSites",
		"pcrPrimerUses", "pcrTemplateSourceIdentifiers", "oligoModifications"
	})
	private NucleicAcidReagent nucleicAcidReagentSubject;

	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@Fetch(FetchMode.SELECT)
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({ "references", "crossReferences", "relatedNotes" })
	private PrimerPair primerPairSubject;

	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "name", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@Fetch(FetchMode.SELECT)
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({ "references", "crossReferences", "relatedNotes", "nucleicAcidSources", "reagentSequences" })
	private NucleicAcidSequenceRecord sequenceRecordSubject;

	@IndexedEmbedded(includeDepth = 1)
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JoinColumn(nullable = false)
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({
		"alleleGeneAssociations", "constructGenomicEntityAssociations", "sequenceTargetingReagentGeneAssociations",
		"transcriptGenomicLocationAssociations", "exonGenomicLocationAssociations", "codingSequenceGenomicLocationAssociations",
		"transcriptGeneAssociations", "geneGenomicLocationAssociations", "transcriptExonAssociations", "transcriptCodingSequenceAssociations"
	})
	private GenomicEntity nucleicAcidReagentGenomicEntityAssociationObject;

	/** Proposed CV: Nucleic Acid Reagent Genomic Entity Association Relation. */
	@IndexedEmbedded(includePaths = {"name", "name_keyword"})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm relation;

	/** The provider's own association identifier, where supplied; not a minted public ID. */
	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@KeywordField(name = "sourceAssociationIdentifier_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String sourceAssociationIdentifier;

	/** The original relationship value; an empty string is kept when that was the original encoding. */
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String reagentAssociationSourceRelation;

	/** Method supporting this relationship (e.g. AEVAST with BLAST); absence does not imply manual curation. */
	@IndexedEmbedded(includePaths = {"name", "name_keyword"})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm reagentAssociationMethod;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String reagentAssociationMethodVersion;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String reagentAssociationSourceRelease;

	@ElementCollection
	@CollectionTable(
		name = "narge_supportingsequenceidentifiers",
		joinColumns = @JoinColumn(name = "association_id"),
		indexes = @Index(name = "narge_supportingseqids_association_index", columnList = "association_id")
	)
	@Column(name = "supportingsequenceidentifiers", columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<String> supportingSequenceIdentifiers;

	/** Transcripts on the derivation path to a gene link, kept so a derived gene link keeps its support. */
	@ElementCollection
	@CollectionTable(
		name = "narge_supportingtranscriptidentifiers",
		joinColumns = @JoinColumn(name = "association_id"),
		indexes = @Index(name = "narge_supportingtxids_association_index", columnList = "association_id")
	)
	@Column(name = "supportingtranscriptidentifiers", columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<String> supportingTranscriptIdentifiers;

	@IndexedEmbedded(includePaths = {"freeText", "noteType.name", "references.curie",
		"references.primaryCrossReferenceCurie", "freeText_keyword", "noteType.name_keyword", "references.curie_keyword",
		"references.primaryCrossReferenceCurie_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "narge_note",
		joinColumns = @JoinColumn(name = "association_id"),
		inverseJoinColumns = @JoinColumn(name = "relatednotes_id"),
		indexes = {
			@Index(name = "narge_note_association_index", columnList = "association_id"),
			@Index(name = "narge_note_relatednotes_index", columnList = "relatednotes_id")
		}
	)
	private List<Note> relatedNotes;

	/** The subject, whichever of the three subject types it is; null if none is set yet. */
	@Transient
	@JsonIgnore
	public SubmittedObject getSubject() {
		if (nucleicAcidReagentSubject != null) {
			return nucleicAcidReagentSubject;
		}
		if (primerPairSubject != null) {
			return primerPairSubject;
		}
		return sequenceRecordSubject;
	}

	/**
	 * Sets the subject in the column for its type and clears the other two, so the row always satisfies
	 * the single-subject CHECK.
	 *
	 * @throws IllegalArgumentException for a type the schema does not allow as subject
	 */
	@Transient
	@JsonIgnore
	public void setSubject(SubmittedObject subject) {
		nucleicAcidReagentSubject = null;
		primerPairSubject = null;
		sequenceRecordSubject = null;
		if (subject == null) {
			return;
		}
		if (subject instanceof NucleicAcidReagent reagent) {
			nucleicAcidReagentSubject = reagent;
		} else if (subject instanceof PrimerPair primerPair) {
			primerPairSubject = primerPair;
		} else if (subject instanceof NucleicAcidSequenceRecord sequenceRecord) {
			sequenceRecordSubject = sequenceRecord;
		} else {
			throw new IllegalArgumentException(subject.getClass().getSimpleName()
				+ " cannot be the subject of a NucleicAcidReagentGenomicEntityAssociation; it must be a"
				+ " NucleicAcidReagent, PrimerPair or NucleicAcidSequenceRecord");
		}
	}
}
