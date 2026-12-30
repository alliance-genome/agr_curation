package org.alliancegenome.curation_api.model.document.es;

import java.util.List;
import java.util.Set;

import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;

@Data
@JsonView(CurationView.GeneSearchResultDocument.class)
public class GeneSearchResultDocument extends ESDocument {

	{
		category = SearchResultConstants.GENE_CATEGORY;
		searchable = true;
	}

	private String curie;
	private String automatedGeneDescription;
	private String geneDescription;
	private String name;
	private String nameKey;
	private String species;
	private String symbol;
	private String soTermId;
	private String soTermName;
	private String systematicName;
	
	private Set<String> chromosomes;
	private Set<String> crossReferences;
	private Set<String> synonyms;
	private Set<String> secondaryIds;
	private Set<String> alleles;
	private Set<String> phenotypeStatements;
	private Set<String> biotypes;
	private Set<String> biotype0;
	private Set<String> biotype1;
	private Set<String> biotype2;
	private Set<String> soTermNameWithParents;
	private Set<String> expressionStages;
	private Set<String> whereExpressed;
	private Set<String> diseases;
	private Set<String> diseasesAgrSlim;
	private Set<String> diseasesWithParents;
	private Set<String> molecularFunctionAgrSlim;
	private Set<String> molecularFunctionWithParents;
	private Set<String> biologicalProcessAgrSlim;
	private Set<String> biologicalProcessWithParents;
	private Set<String> cellularComponentAgrSlim;
	private Set<String> cellularComponentWithParents;
	private Set<String> subcellularExpressionAgrSlim;
	private Set<String> subcellularExpressionWithParents;
	private Set<String> anatomicalExpressionSlim;
	private Set<String> anatomicalExpressionWithParents;
	private Set<String> strictOrthologySymbols;
	private Set<String> models;
	private Set<String> alleleIds;
	private Set<String> modelIds;
	private Set<String> diseaseIdsWithParents;
	private Set<String> biologicalProcessIdsWithParents;
	private Set<String> molecularFunctionIdsWithParents;
	private Set<String> cellularComponentIdsWithParents;
	private Set<String> subcellularExpressionIdsWithParents;
	private List<RelatedDataLink> relatedData;

}
