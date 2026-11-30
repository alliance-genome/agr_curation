package org.alliancegenome.curation_api.model.entities;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * SCRUM-6942: one primer use scoped to one PCR product. Product primers and separate confirmation
 * primers stay distinct (primerUse), and direction belongs to the use (primerOrientation), never to the
 * Oligo. Either primerOligo or primerSequence must be set, or both: the schema's any_of, enforced by a
 * CHECK in the table as well as by the validator.
 *
 * An embedded value object with no identity of its own; its audit context is the PCR product.
 */
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"pcrProduct"}, callSuper = true)
@Schema(name = "PCRProductPrimerUse", description = "PCRProductPrimerUse: a primer use scoped to one PCR product")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { AuditedObject.class })
@Table(indexes = {
	@Index(name = "pcrproductprimeruse_pcrproduct_index", columnList = "pcrproduct_id"),
	@Index(name = "pcrproductprimeruse_primeroligo_index", columnList = "primeroligo_id"),
	@Index(name = "pcrproductprimeruse_primeruse_index", columnList = "primeruse_id"),
	@Index(name = "pcrproductprimeruse_primerorientation_index", columnList = "primerorientation_id"),
	@Index(name = "pcrproductprimeruse_createdby_index", columnList = "createdby_id"),
	@Index(name = "pcrproductprimeruse_updatedby_index", columnList = "updatedby_id")
})
public class PCRProductPrimerUse extends AuditedObject {

	@ManyToOne
	@JoinColumn(nullable = false)
	@JsonBackReference(value = "pcrProduct-primerUses")
	private PCRProduct pcrProduct;

	@IndexedEmbedded(includePaths = { "curie", "primaryExternalId", "modInternalId", "curie_keyword", "primaryExternalId_keyword", "modInternalId_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	@JsonIgnoreProperties({
		"nucleicAcidReagentSynonyms", "references", "crossReferences", "reagentPrimerPairs", "derivedFromReagents",
		"nucleicAcidSources", "reagentSequences", "relatedNotes", "secondaryIdentifiers", "oligoModifications"
	})
	private Oligo primerOligo;

	/** The recorded sequence for this use, including any cloning tails. */
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String primerSequence;

	/** Primer Use CV: product or confirmation. Required by the schema. */
	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JoinColumn(nullable = false)
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm primerUse;

	/** Primer Orientation CV: forward or reverse; null when unresolved. */
	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm primerOrientation;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String primerSourceRelation;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String primerSourceRelease;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String primerSourceDetail;
}
