package org.alliancegenome.curation_api.model.document.builders;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.alliancegenome.curation_api.constants.OntologyConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.model.document.es.GOSearchResultDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.GeneOntologyAnnotation;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptorPage;
import org.alliancegenome.curation_api.model.entities.Synonym;
import org.alliancegenome.curation_api.model.entities.ontology.GOTerm;
import org.alliancegenome.curation_api.services.helpers.SearchResultDocumentHelper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GODocumentBuilder {

	public static GOSearchResultDocument buildSearchResultDocument(GOTerm goTerm, ResourceDescriptorPage resourceDescriptorPage, Long annotatedGeneCount, Long subcellularExpressionGeneCount) {
		GOSearchResultDocument doc = new GOSearchResultDocument();
		doc.setCurie(goTerm.getCurie());
		doc.setBranch(goTerm.getNamespace());
		doc.setDefinition(goTerm.getDefinition());
		doc.setName(goTerm.getName());
		doc.setNameKey(goTerm.getName());

		String href = resourceDescriptorPage.getUrlTemplate().replace("[%s]", goTerm.getCurie());
		doc.setHref(href);

		List<GeneOntologyAnnotation> goAnnotations = goTerm.getGeneOntologyAnnotations();
		if (goAnnotations != null) {
			Set<String> genes = new HashSet<>();
			Set<String> geneIds = new HashSet<>();
			Set<String> associatedSpecies = new HashSet<>();
			for (GeneOntologyAnnotation goAnnotation : goAnnotations) {
				if (Boolean.TRUE.equals(goAnnotation.getObsolete()) || Boolean.TRUE.equals(goAnnotation.getInternal())) {
					continue;
				}
				Gene gene = goAnnotation.getSingleGene();
				if (gene == null || Boolean.TRUE.equals(gene.getObsolete()) || Boolean.TRUE.equals(gene.getInternal())
						|| gene.getGeneSymbol() == null || gene.getTaxon() == null
						|| gene.getTaxon().getSpecies() == null) {
					continue;
				}
				String geneSymbol = gene.getGeneSymbol().getDisplayText();
				String speciesAbbreviation = gene.getTaxon().getSpecies().getAbbreviation();
				String geneDisplayString = SearchResultDocumentHelper.composeWithSpecies(geneSymbol, speciesAbbreviation);

				String taxonName = gene.getTaxon().getSpecies().getFullName() != null
						? gene.getTaxon().getSpecies().getFullName()
						: gene.getTaxon().getName();

				if (geneDisplayString != null) {
					genes.add(geneDisplayString);
				}
				if (gene.getPrimaryExternalId() != null) {
					geneIds.add(gene.getPrimaryExternalId());
				}
				associatedSpecies.add(taxonName);
			}
			doc.setGenes(genes);
			doc.setGeneIds(geneIds);
			doc.setAssociatedSpecies(associatedSpecies);
		}
		List<Synonym> synonyms = goTerm.getSynonyms();
		if (synonyms != null) {
			Set<String> synonymSet = new HashSet<>();
			for (Synonym synonym : synonyms) {
				synonymSet.add(synonym.getName());
			}
			doc.setSynonyms(synonymSet);
		}

		doc.setRelatedData(buildRelatedData(goTerm, annotatedGeneCount, subcellularExpressionGeneCount));

		return doc;

	}

	private static List<RelatedDataLink> buildRelatedData(GOTerm goTerm, Long annotatedGeneCount, Long subcellularExpressionGeneCount) {
		List<RelatedDataLink> relatedData = new ArrayList<>();
		String namespace = goTerm.getNamespace();
		if (namespace == null) {
			return relatedData;
		}
		String annotatedGenesField = switch (namespace) {
			case OntologyConstants.GO_BIOLOGICAL_PROCESS_NAMESPACE -> SearchResultConstants.BIOLOGICAL_PROCESS_IDS_WITH_PARENTS_FIELD;
			case OntologyConstants.GO_MOLECULAR_FUNCTION_NAMESPACE -> SearchResultConstants.MOLECULAR_FUNCTION_IDS_WITH_PARENTS_FIELD;
			case OntologyConstants.GO_CELLULAR_COMPONENT_NAMESPACE -> SearchResultConstants.CELLULAR_COMPONENT_IDS_WITH_PARENTS_FIELD;
			default -> null;
		};
		if (annotatedGenesField == null) {
			return relatedData;
		}
		SearchResultDocumentHelper.addRelatedDataLink(relatedData, SearchResultConstants.GENE_CATEGORY, annotatedGenesField, goTerm.getCurie(), annotatedGeneCount, SearchResultConstants.GO_ANNOTATED_GENES_LABEL);
		if (OntologyConstants.GO_CELLULAR_COMPONENT_NAMESPACE.equals(namespace)) {
			SearchResultDocumentHelper.addRelatedDataLink(relatedData, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.SUBCELLULAR_EXPRESSION_IDS_WITH_PARENTS_FIELD, goTerm.getCurie(), subcellularExpressionGeneCount, SearchResultConstants.GO_EXPRESSED_GENES_LABEL);
		}
		return relatedData;
	}

}
