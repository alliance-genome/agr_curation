package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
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
 * SCRUM-6942: sequence evidence about a material or a sequence record, keeping the source sequence's
 * own identifier and its role (full insert, 5' EST, clone end, ...). It is not another reagent.
 *
 * Owned either by a NucleicAcidReagent or by a NucleicAcidSequenceRecord, exactly one of them (CHECK in
 * the table). Residues are not indexed: they can be very long, beyond what an Elasticsearch keyword holds.
 */
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = {"nucleicAcidReagent", "nucleicAcidSequenceRecord", "reagentSequenceResidues", "references"}, callSuper = true)
@Schema(name = "ReagentSequence", description = "ReagentSequence: sequence evidence about a material or sequence record")
@AGRCurationSchemaVersion(min = "2.21.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { AuditedObject.class })
@Table(indexes = {
	@Index(name = "reagentsequence_nucleicacidreagent_index", columnList = "nucleicacidreagent_id"),
	@Index(name = "reagentsequence_sequencerecord_index", columnList = "nucleicacidsequencerecord_id"),
	@Index(name = "reagentsequence_sourceidentifier_index", columnList = "reagentsequencesourceidentifier"),
	@Index(name = "reagentsequence_reagentsequencerole_index", columnList = "reagentsequencerole_id"),
	@Index(name = "reagentsequence_createdby_index", columnList = "createdby_id"),
	@Index(name = "reagentsequence_updatedby_index", columnList = "updatedby_id")
})
public class ReagentSequence extends AuditedObject {

	@ManyToOne
	@JsonBackReference(value = "nucleicAcidReagent-sequences")
	private NucleicAcidReagent nucleicAcidReagent;

	@ManyToOne
	@JsonBackReference(value = "nucleicAcidSequenceRecord-sequences")
	private NucleicAcidSequenceRecord nucleicAcidSequenceRecord;

	/** Provider-qualified identifier of the source sequence record; not the material's identifier. */
	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@KeywordField(name = "reagentSequenceSourceIdentifier_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String reagentSequenceSourceIdentifier;

	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@KeywordField(name = "reagentSequenceAccessions_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@ElementCollection
	@CollectionTable(
		name = "reagentsequence_accessions",
		joinColumns = @JoinColumn(name = "reagentsequence_id"),
		indexes = {
			@Index(name = "reagentsequence_accessions_sequence_index", columnList = "reagentsequence_id"),
			@Index(name = "reagentsequence_accessions_accession_index", columnList = "reagentsequenceaccessions")
		}
	)
	@Column(name = "reagentsequenceaccessions", columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	private List<String> reagentSequenceAccessions;

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class })
	private String reagentSequenceResidues;

	@IndexedEmbedded(includePaths = { "name", "name_keyword" })
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private VocabularyTerm reagentSequenceRole;

	@ManyToMany
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.NucleicAcidReagentView.class })
	@JoinTable(
		name = "reagentsequence_reference",
		joinColumns = @JoinColumn(name = "reagentsequence_id"),
		inverseJoinColumns = @JoinColumn(name = "references_id"),
		indexes = {
			@Index(name = "reagentsequence_reference_sequence_index", columnList = "reagentsequence_id"),
			@Index(name = "reagentsequence_reference_references_index", columnList = "references_id")
		}
	)
	private List<Reference> references;
}
