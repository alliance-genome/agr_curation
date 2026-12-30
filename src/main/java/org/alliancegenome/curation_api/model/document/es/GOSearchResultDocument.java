package org.alliancegenome.curation_api.model.document.es;

import java.util.List;
import java.util.Set;

import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;

@Data
@JsonView(CurationView.GOSearchResultDocument.class)
public class GOSearchResultDocument extends ESDocument {

	{
		category = SearchResultConstants.GO_CATEGORY;
		searchable = true;
	}

	private String curie;
	private String branch;
	private String definition;
	private String name;
	private String href;
	private String nameKey;
	private Set<String> associatedSpecies;
	private Set<String> genes;
	private Set<String> geneIds;
	private List<RelatedDataLink> relatedData;
	private Set<String> synonyms;

}
