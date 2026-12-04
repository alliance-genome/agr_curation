package org.alliancegenome.curation_api.model.entities.slotAnnotations;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;

import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "SlotAnnotationType", length = 96)
@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@Schema(name = "SlotAnnotation", description = "SlotAnnotation: a slot annotation")
@ToString(callSuper = true)
@Table(indexes = {
	@Index(name = "slotannotation_createdby_index", columnList = "createdBy_id"),
	@Index(name = "slotannotation_updatedby_index", columnList = "updatedBy_id"),
	@Index(name = "slotannotation_singleallele_index", columnList = "singleallele_id"),
	@Index(name = "slotannotation_singleconstruct_index", columnList = "singleConstruct_id"),
	@Index(name = "slotannotation_singlegene_index", columnList = "singlegene_id"),
	@Index(name = "slotannotation_secondaryid_index", columnList = "secondaryid"),
	@Index(name = "slotannotation_singleagm_index", columnList = "singleagm_id"),
	@Index(name = "slotannotation_inheritancemode_index", columnList = "inheritancemode_id"),
	@Index(name = "slotannotation_phenotypeterm_index", columnList = "phenotypeterm_id"),
	@Index(name = "slotannotation_status_index", columnList = "germlinetransmissionstatus_id"),
	@Index(name = "slotannotation_nomenclatureevent_index", columnList = "nomenclatureevent_id"),
	@Index(name = "slotannotation_databasestatus_index", columnList = "databasestatus_id"),
	@Index(name = "slotannotation_componentsymbol_index", columnList = "componentSymbol"),
	@Index(name = "slotannotation_taxon_index", columnList = "taxon_id"),
	@Index(name = "slotannotation_relation_index", columnList = "relation_id"),
	@Index(name = "slotannotation_nametype_index", columnList = "nameType_id"),
	@Index(name = "slotannotation_synonymscope_index", columnList = "synonymScope_id"),
	@Index(name = "slotannotation_singlenucleicacidreagent_index", columnList = "singlenucleicacidreagent_id"),
	@Index(name = "slotannotation_displaytext_trgm_idx", columnList = "displaytext") // GIN index created via Flyway migration (v0.43.0.5)
})



@AGRCurationSchemaVersion(min = "1.4.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { AuditedObject.class })
public class SlotAnnotation extends AuditedObject {

	@IndexedEmbedded(includePaths = {
		"id", "curie", "curie_keyword",
		"primaryCrossReferenceCurie", "primaryCrossReferenceCurie_keyword", "crossReferenceCuries", "crossReferenceCuries_keyword",
		"createdBy.uniqueId", "createdBy.uniqueId_keyword", "updatedBy.uniqueId", "updatedBy.uniqueId_keyword",
		"dateCreated", "dateCreated_keyword", "dateUpdated", "dateUpdated_keyword", "dbDateCreated", "dbDateCreated_keyword",
		"dbDateUpdated", "dbDateUpdated_keyword", "internal", "internal_keyword", "obsolete", "obsolete_keyword"
	})
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@ManyToMany
	@JoinTable(indexes = {
		@Index(name = "slotannotation_reference_slotannotation_index", columnList = "slotannotation_id"),
		@Index(name = "slotannotation_reference_evidence_index", columnList = "evidence_id")
	})
	@JsonView({ CurationView.FieldsAndLists.class, CurationView.AffectedGenomicModelView.class, CurationView.AlleleView.class, CurationView.EntityDetailView.class, CurationView.GeneView.class, CurationView.ConstructView.class , CurationView.CassetteView.class, CurationView.TransgenicToolView.class, CurationView.NucleicAcidReagentView.class })
	private List<Reference> evidence;

}
