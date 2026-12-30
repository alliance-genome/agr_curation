package org.alliancegenome.curation_api.model.document.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.alliancegenome.curation_api.constants.OntologyConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.model.document.es.GOSearchResultDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.GeneOntologyAnnotation;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptorPage;
import org.alliancegenome.curation_api.model.entities.Species;
import org.alliancegenome.curation_api.model.entities.ontology.GOTerm;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSymbolSlotAnnotation;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-7175: gene ids and related data links on the GO search result document. Plain objects, no database: the
 * counts are passed in as the service would get them from GoTermDAO.
 */
class GODocumentBuilderTest {

	private ResourceDescriptorPage page() {
		ResourceDescriptorPage page = new ResourceDescriptorPage();
		page.setUrlTemplate("https://example.org/[%s]");
		return page;
	}

	private GOTerm goTerm(String curie, String namespace) {
		GOTerm term = new GOTerm();
		term.setId(1L);
		term.setCurie(curie);
		term.setName(curie + " name");
		term.setNamespace(namespace);
		return term;
	}

	private GeneOntologyAnnotation annotation(String geneId, String symbol, boolean annotationObsolete) {
		Species species = new Species();
		species.setAbbreviation("Mmu");
		species.setFullName("Mus musculus");
		NCBITaxonTerm taxon = new NCBITaxonTerm();
		taxon.setSpecies(species);
		GeneSymbolSlotAnnotation geneSymbol = new GeneSymbolSlotAnnotation();
		geneSymbol.setDisplayText(symbol);
		Gene gene = new Gene();
		gene.setPrimaryExternalId(geneId);
		gene.setGeneSymbol(geneSymbol);
		gene.setTaxon(taxon);
		gene.setObsolete(false);
		gene.setInternal(false);
		GeneOntologyAnnotation annotation = new GeneOntologyAnnotation();
		annotation.setSingleGene(gene);
		annotation.setObsolete(annotationObsolete);
		annotation.setInternal(false);
		return annotation;
	}

	@Test
	void geneIdsFollowGenesList() {
		GOTerm term = goTerm("GO:0008150", OntologyConstants.GO_BIOLOGICAL_PROCESS_NAMESPACE);
		term.setGeneOntologyAnnotations(List.of(annotation("MGI:1", "Abc", false), annotation("MGI:2", "Def", true)));

		GOSearchResultDocument doc = GODocumentBuilder.buildSearchResultDocument(term, page(), null, null);

		assertEquals(Set.of("Abc (Mmu)"), doc.getGenes());
		assertEquals(Set.of("MGI:1"), doc.getGeneIds());
	}

	@Test
	void biologicalProcessHasOnlyAnnotatedGenesLink() {
		GOSearchResultDocument doc = GODocumentBuilder.buildSearchResultDocument(goTerm("GO:0008150", OntologyConstants.GO_BIOLOGICAL_PROCESS_NAMESPACE), page(), 5L, 7L);

		assertEquals(List.of(new RelatedDataLink(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.BIOLOGICAL_PROCESS_IDS_WITH_PARENTS_FIELD, "GO:0008150", 5L, SearchResultConstants.GO_ANNOTATED_GENES_LABEL)), doc.getRelatedData());
	}

	@Test
	void molecularFunctionLinkTargetsMolecularFunctionField() {
		GOSearchResultDocument doc = GODocumentBuilder.buildSearchResultDocument(goTerm("GO:0003674", OntologyConstants.GO_MOLECULAR_FUNCTION_NAMESPACE), page(), 3L, null);

		assertEquals(1, doc.getRelatedData().size());
		assertEquals(SearchResultConstants.MOLECULAR_FUNCTION_IDS_WITH_PARENTS_FIELD, doc.getRelatedData().get(0).getTargetField());
	}

	@Test
	void cellularComponentHasAnnotatedAndExpressedLinks() {
		GOSearchResultDocument doc = GODocumentBuilder.buildSearchResultDocument(goTerm("GO:0005575", OntologyConstants.GO_CELLULAR_COMPONENT_NAMESPACE), page(), 2L, 4L);

		assertEquals(List.of(
			new RelatedDataLink(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.CELLULAR_COMPONENT_IDS_WITH_PARENTS_FIELD, "GO:0005575", 2L, SearchResultConstants.GO_ANNOTATED_GENES_LABEL),
			new RelatedDataLink(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.SUBCELLULAR_EXPRESSION_IDS_WITH_PARENTS_FIELD, "GO:0005575", 4L, SearchResultConstants.GO_EXPRESSED_GENES_LABEL)
		), doc.getRelatedData());
	}

	@Test
	void zeroOrMissingCountsAreLeftOut() {
		GOSearchResultDocument doc = GODocumentBuilder.buildSearchResultDocument(goTerm("GO:0005575", OntologyConstants.GO_CELLULAR_COMPONENT_NAMESPACE), page(), 0L, null);

		assertTrue(doc.getRelatedData().isEmpty());
	}
}
