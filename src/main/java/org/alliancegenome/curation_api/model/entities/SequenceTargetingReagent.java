package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.enums.MatiSubdomain;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.interfaces.CurieSubdomain;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.view.CurationView;
import org.apache.commons.lang3.StringUtils;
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

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
@Indexed
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(exclude = { "sequenceTargetingReagentGeneAssociations", "agmSequenceTargetingReagentAssociations" }, callSuper = true)
@Schema(name = "SequenceTargetingReagent", description = "SequenceTargetingReagent: a sequence targeting reagent")
@AGRCurationSchemaVersion(min = "2.3.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { GenomicEntity.class }, partial = true)
@Table(indexes = @Index(name = "sequencetargetingreagent_strtype_index", columnList = "strType_id"))
@CurieSubdomain(MatiSubdomain.SEQUENCE_TARGETING_REAGENT)
public class SequenceTargetingReagent extends GenomicEntity {

	/** How many targeted genes the search results show per STR; the rest are paged in a pop-up. */
	public static final int TARGETED_GENES_PREVIEW_SIZE = 5;

	/** A targeted gene as the search results show it: relation, gene symbol and gene identifier. */
	public record TargetedGene(
		@JsonView({ CurationView.SequenceTargetingReagentView.class }) String relation,
		@JsonView({ CurationView.SequenceTargetingReagentView.class }) String geneSymbol,
		@JsonView({ CurationView.SequenceTargetingReagentView.class }) String geneIdentifier) {
	}

	@Column(columnDefinition = "TEXT")
	@JsonView({ CurationView.FieldsOnly.class, CurationView.ForPublic.class, CurationView.TransgenicAllelesDocument.class })
	private String name;

	@IndexedEmbedded(includePaths = {"curie", "name", "curie_keyword", "name_keyword"})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToOne
	@JsonView({ CurationView.FieldsOnly.class })
	private SOTerm strType;

	@IndexedEmbedded(includePaths = {"curie", "crossReferences.referencedCurie", "curie_keyword", "primaryCrossReferenceCurie_keyword", "crossReferences.referencedCurie_keyword"})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@Fetch(FetchMode.JOIN)
	@JoinTable(indexes = {
		@Index(name = "sequencetargetingreagent_reference_sqtr_index", columnList = "sequencetargetingreagent_id"),
		@Index(name = "sequencetargetingreagent_reference_references_index", columnList = "references_id")
	})
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.SequenceTargetingReagentView.class })
	private List<Reference> references;

	@ElementCollection
	@JoinTable(indexes = @Index(name = "sqtr_synonyms_sqtr_index", columnList = "sequencetargetingreagent_id"))
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.SequenceTargetingReagentView.class })
	@Column(columnDefinition = "TEXT")
	private List<String> synonyms;
	
	@FullTextField(analyzer = "autocompleteAnalyzer", searchAnalyzer = "autocompleteSearchAnalyzer")
	@KeywordField(name = "secondaryIdentifiers_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@ElementCollection
	@JoinTable(indexes = @Index(name = "sqtr_secondaryIdentifiers_sqtr_index", columnList = "sequencetargetingreagent_id"))
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.SequenceTargetingReagentView.class })
	private List<String> secondaryIdentifiers;

	// Indexed so the table can filter on the targeted genes. SHALLOW: a gene's symbol changing does
	// not reindex every STR that targets it.
	@IndexedEmbedded(includePaths = {
		"sequenceTargetingReagentGeneAssociationObject.curie", "sequenceTargetingReagentGeneAssociationObject.primaryExternalId",
		"sequenceTargetingReagentGeneAssociationObject.modInternalId",
		"sequenceTargetingReagentGeneAssociationObject.geneSymbol.formatText", "relation.name",
		"sequenceTargetingReagentGeneAssociationObject.curie_keyword", "sequenceTargetingReagentGeneAssociationObject.primaryExternalId_keyword",
		"sequenceTargetingReagentGeneAssociationObject.modInternalId_keyword",
		"sequenceTargetingReagentGeneAssociationObject.geneSymbol.formatText_keyword", "relation.name_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@OneToMany(mappedBy = "sequenceTargetingReagentAssociationSubject", cascade = CascadeType.ALL, orphanRemoval = true)
	// Detail view only: an STR nested in another response (an association's subject) leaves its
	// associations out, which is what keeps the serialization from looping
	@JsonView({ CurationView.SequenceTargetingReagentDetailView.class })
	private List<SequenceTargetingReagentGeneAssociation> sequenceTargetingReagentGeneAssociations;

	@OneToMany(mappedBy = "agmSequenceTargetingReagentAssociationObject", cascade = CascadeType.ALL, orphanRemoval = true)
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.SequenceTargetingReagentDetailView.class })
	private List<AgmSequenceTargetingReagentAssociation> agmSequenceTargetingReagentAssociations;

	// Some STRs target several hundred genes, so search results carry only the first few targeted
	// genes, reduced to what the table shows, and their total. The full associations are paged in by
	// /sqtrgeneassociation/find and are all in the detail view.
	// READ_ONLY: computed, so a client sending an STR back (an update, or a test reading one into this
	// class) must not have to drop these first
	@Transient
	@JsonView({ CurationView.SequenceTargetingReagentView.class })
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	public List<TargetedGene> getTargetedGenesPreview() {
		if (sequenceTargetingReagentGeneAssociations == null) {
			return List.of();
		}
		return sequenceTargetingReagentGeneAssociations.stream()
			.limit(TARGETED_GENES_PREVIEW_SIZE)
			.map(association -> {
				Gene gene = association.getSequenceTargetingReagentGeneAssociationObject();
				return new TargetedGene(
					association.getRelation() == null ? null : association.getRelation().getName(),
					gene == null || gene.getGeneSymbol() == null ? null : gene.getGeneSymbol().getDisplayText(),
					gene == null ? null : modIdentifier(gene));
			})
			.toList();
	}

	// The MOD identifier, which curators recognise, rather than the AGRKB curie getIdentifier() prefers.
	private static String modIdentifier(Gene gene) {
		if (StringUtils.isNotBlank(gene.getPrimaryExternalId())) {
			return gene.getPrimaryExternalId();
		}
		if (StringUtils.isNotBlank(gene.getModInternalId())) {
			return gene.getModInternalId();
		}
		return gene.getCurie();
	}

	// The STR's own cross references are in the STR views. Declared here rather than on
	// GenomicEntity.crossReferences, which genes share: a gene in an STR response (an STR gene
	// association's gene) leaves its cross references out.
	@Override
	@JsonView({ CurationView.SequenceTargetingReagentView.class })
	public List<CrossReference> getCrossReferences() {
		return super.getCrossReferences();
	}

	@Transient
	@JsonView({ CurationView.SequenceTargetingReagentView.class })
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	public int getTargetedGeneCount() {
		return sequenceTargetingReagentGeneAssociations == null ? 0 : sequenceTargetingReagentGeneAssociations.size();
	}
}
