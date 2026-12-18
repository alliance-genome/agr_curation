package org.alliancegenome.curation_api.model.entities;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.entities.base.CurieObject;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.hibernate.search.engine.backend.types.Aggregable;
import org.hibernate.search.engine.backend.types.Searchable;
import org.hibernate.search.engine.backend.types.Sortable;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;

import com.fasterxml.jackson.annotation.JsonView;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Entity
@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = true)
@ToString(callSuper = true)
@Schema(name = "ExternalDataBaseEntity", description = "ExternalDataBaseEntity: an external data base entity")
@AGRCurationSchemaVersion(min = "2.6.0", max = LinkMLSchemaConstants.LATEST_RELEASE, dependencies = { CurieObject.class })
public class ExternalDataBaseEntity extends CurieObject {

	@KeywordField(name = "secondaryIdentifiers_keyword", aggregable = Aggregable.YES, sortable = Sortable.YES, searchable = Searchable.YES, normalizer = "sortNormalizer")
	@ElementCollection
	@JsonView(CurationView.FieldsAndLists.class)
	@Column(columnDefinition = "TEXT")
	@JoinTable(indexes = @Index(name = "externaldbentity_secondaryidentifiers_externaldbentity_index", columnList = "externaldatabaseentity_id"))
	private List<String> secondaryIdentifiers;

	// SCRUM-6823: cross references are deleted with the entity (REMOVE), e.g. when a sample annotation is
	// deleted or dropped by load cleanup. Not orphanRemoval: the preferred cross reference can be the same
	// row as one in crossReferences, and dropping it from one field would delete it while the other still
	// holds it. ExternalDataBaseEntityDTOValidator deletes the rows a load drops.
	@IndexedEmbedded(includeDepth = 1)
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@OneToOne(cascade = { CascadeType.MERGE, CascadeType.REMOVE })
	@JsonView({ CurationView.FieldsOnly.class })
	private CrossReference preferredCrossReference;

	@IndexedEmbedded(includeDepth = 1)
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	@OneToMany(cascade = { CascadeType.MERGE, CascadeType.REMOVE })
	@JoinTable(indexes = {
		@Index(columnList = "externaldatabaseentity_id", name = "externaldbentity_crossreference_externaldbentity_index"),
		@Index(columnList = "crossreferences_id", name = "externaldbentity_crossreference_crossreferences_index")
	})
	@JsonView({ CurationView.FieldsAndLists.class })
	private List<CrossReference> crossReferences;

	@ToString.Exclude
	@ManyToMany(mappedBy = "datasetIds")
	private List<HTPExpressionDatasetSampleAnnotation> htpExpressionDatasetSampleAnnotation;
}
