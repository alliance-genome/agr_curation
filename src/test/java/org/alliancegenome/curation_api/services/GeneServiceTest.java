package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.constants.OntologyConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.dao.GeneDAO;
import org.alliancegenome.curation_api.model.document.es.GeneSearchResultDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-7175: identifier lists and related data links on the gene search result document. The DAO is mocked with the
 * rows its queries return, so this covers only the assembly in GeneService, not the SQL.
 */
class GeneServiceTest {

	private static final List<Long> GENE_IDS = List.of(1L, 2L);

	private GeneService service;

	private static List<Object[]> rows(Object[]... rows) {
		return Arrays.asList(rows);
	}

	@BeforeEach
	void setUp() {
		GeneDAO dao = mock(GeneDAO.class);
		when(dao.getBaseGeneInfo(GENE_IDS)).thenReturn(rows(
			new Object[] {1L, "MGI:0000001", "gene one", "Mus musculus", "Mmu", "Abc", "SO:0001217", "protein_coding_gene"},
			new Object[] {2L, "MGI:0000002", "gene two", "Mus musculus", "Mmu", "Def", "SO:0001217", "protein_coding_gene"}
		));
		when(dao.getGeneAlleles(GENE_IDS)).thenReturn(rows(
			new Object[] {1L, "Abc<1>", "MGI:0000011"},
			new Object[] {1L, "Abc<2>", "MGI:0000012"}
		));
		when(dao.getGeneModels(GENE_IDS)).thenReturn(rows(new Object[] {1L, "Abc<1>/Abc<1>", "MGI:0000021"}));
		when(dao.getDirectGeneDiseases(GENE_IDS)).thenReturn(rows(
			new Object[] {1L, "disease one", "disease parent", "DOID:0000001", "DOID:0000100"},
			new Object[] {1L, "disease one", null, "DOID:0000001", null}
		));
		when(dao.getOrthologDiseases(GENE_IDS)).thenReturn(rows(new Object[] {1L, "disease two", null, "DOID:0000002", null}));
		when(dao.getGeneGoTerms(GENE_IDS)).thenReturn(rows(
			new Object[] {1L, OntologyConstants.GO_BIOLOGICAL_PROCESS_NAMESPACE, "process", false, "GO:0000001"},
			new Object[] {1L, OntologyConstants.GO_MOLECULAR_FUNCTION_NAMESPACE, "function", false, "GO:0000002"},
			new Object[] {1L, OntologyConstants.GO_CELLULAR_COMPONENT_NAMESPACE, "component", true, "GO:0000003"}
		));
		when(dao.getExpressionSubcellularCC(GENE_IDS)).thenReturn(rows(new Object[] {1L, "nucleus", false, "GO:0005634"}));
		when(dao.getGeneDiseaseCounts(GENE_IDS)).thenReturn(Map.of(1L, 2L));
		when(dao.getGeneAlleleCounts(GENE_IDS)).thenReturn(Map.of(1L, 2L, 2L, 0L));
		when(dao.getGeneGoTermCounts(GENE_IDS)).thenReturn(Map.of(1L, 3L));
		when(dao.getGeneModelCounts(GENE_IDS)).thenReturn(Map.of(1L, 1L));

		service = new GeneService();
		service.geneDAO = dao;
	}

	@Test
	void identifierListsMatchNameLists() {
		GeneSearchResultDocument doc = service.buildSearchResultDocuments(GENE_IDS).get(0);

		assertEquals(Set.of("Abc<1> (Mmu)", "Abc<2> (Mmu)"), doc.getAlleles());
		assertEquals(Set.of("MGI:0000011", "MGI:0000012"), doc.getAlleleIds());
		assertEquals(Set.of("MGI:0000021"), doc.getModelIds());
		assertEquals(Set.of("disease one", "disease parent", "disease two"), doc.getDiseasesWithParents());
		assertEquals(Set.of("DOID:0000001", "DOID:0000100", "DOID:0000002"), doc.getDiseaseIdsWithParents());
		assertEquals(Set.of("GO:0000001"), doc.getBiologicalProcessIdsWithParents());
		assertEquals(Set.of("GO:0000002"), doc.getMolecularFunctionIdsWithParents());
		assertEquals(Set.of("GO:0000003"), doc.getCellularComponentIdsWithParents());
		assertEquals(Set.of("GO:0005634"), doc.getSubcellularExpressionIdsWithParents());
	}

	@Test
	void relatedDataKeepsOnlyPositiveCounts() {
		List<GeneSearchResultDocument> docs = service.buildSearchResultDocuments(GENE_IDS);

		assertEquals(List.of(
			new RelatedDataLink(SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, "MGI:0000001", 2L, null),
			new RelatedDataLink(SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, "MGI:0000001", 2L, null),
			new RelatedDataLink(SearchResultConstants.GO_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, "MGI:0000001", 3L, null),
			new RelatedDataLink(SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, "MGI:0000001", 1L, null)
		), docs.get(0).getRelatedData());
		assertEquals(List.of(), docs.get(1).getRelatedData());
		assertEquals(Set.of(), docs.get(1).getAlleleIds());
	}
}
