package org.alliancegenome.curation_api.model.document.es;

import java.io.Serializable;

import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonView;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonView({ CurationView.GeneSearchResultDocument.class, CurationView.DiseaseSearchResultDocument.class, CurationView.GOSearchResultDocument.class, CurationView.ModelSearchResultDocument.class, CurationView.AlleleSummaryDocument.class })
public class RelatedDataLink implements Serializable {
	private String category;
	private String targetField;
	private String sourceName;
	private Long count;
	private String label;
}
