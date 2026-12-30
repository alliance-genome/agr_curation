package org.alliancegenome.curation_api.services.ontology;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.dao.ontology.DoTermDAO;
import org.alliancegenome.curation_api.model.document.es.DiseaseSearchResultDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-7175: identifier lists and related data links on the disease search result document. The DAO is mocked with
 * the rows its queries return, so this covers only the assembly in DoTermService, not the SQL.
 */
class DoTermServiceTest {

	private DoTermService service;

	private static List<Object[]> rows(Object[]... rows) {
		return Arrays.asList(rows);
	}

	@BeforeEach
	void setUp() {
		DoTermDAO dao = mock(DoTermDAO.class);
		when(dao.findAllBaseFields()).thenReturn(rows(
			new Object[] {1L, "DOID:0000001", "disease one", "definition"},
			new Object[] {2L, "DOID:0000002", "disease two", null}
		));
		when(dao.findAllGeneSymbols()).thenReturn(rows(new Object[] {10L, "Abc", "Mmu", "Mus musculus", "MGI:0000010"}));
		when(dao.findAllAlleleSymbols()).thenReturn(rows(new Object[] {20L, "Abc<1>", "Mmu", "Mus musculus", "MGI:0000020"}));
		when(dao.findAllAgmNames()).thenReturn(rows(new Object[] {30L, "Abc<1>/Abc<1>", "Mmu", "Mus musculus", "MGI:0000030"}));
		/* Gene 11 has no symbol, so it is left out of both genes and geneIds. */
		when(dao.findDiseaseGeneIds()).thenReturn(rows(new Object[] {1L, 10L}, new Object[] {1L, 11L}));
		when(dao.findDiseaseAlleleIds()).thenReturn(rows(new Object[] {1L, 20L}));
		when(dao.findDiseaseAgmIds()).thenReturn(rows(new Object[] {2L, 30L}));
		when(dao.findGeneCountsByDiseaseWithParents()).thenReturn(Map.of(1L, 5L, 2L, 0L));
		when(dao.findAlleleCountsByDiseaseWithParents()).thenReturn(Map.of(1L, 3L));
		when(dao.findAgmCountsByDiseaseWithParents()).thenReturn(Map.of(2L, 2L));

		service = new DoTermService();
		service.doTermDAO = dao;
	}

	private Map<String, DiseaseSearchResultDocument> buildByCurie() {
		return service.buildAllSearchResultDocuments().stream()
			.collect(Collectors.toMap(DiseaseSearchResultDocument::getCurie, Function.identity()));
	}

	@Test
	void identifierListsMatchNameLists() {
		DiseaseSearchResultDocument doc = buildByCurie().get("DOID:0000001");

		assertEquals(Set.of("Abc (Mmu)"), doc.getGenes());
		assertEquals(Set.of("MGI:0000010"), doc.getGeneIds());
		assertEquals(Set.of("MGI:0000020"), doc.getAlleleIds());
		assertEquals(Set.of(), doc.getModelIds());
	}

	@Test
	void relatedDataKeepsOnlyPositiveCounts() {
		Map<String, DiseaseSearchResultDocument> docs = buildByCurie();

		List<RelatedDataLink> first = docs.get("DOID:0000001").getRelatedData();
		assertEquals(List.of(
			new RelatedDataLink(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD, "DOID:0000001", 5L, null),
			new RelatedDataLink(SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD, "DOID:0000001", 3L, null)
		), first);

		List<RelatedDataLink> second = docs.get("DOID:0000002").getRelatedData();
		assertEquals(List.of(
			new RelatedDataLink(SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD, "DOID:0000002", 2L, null)
		), second);
		assertEquals(Set.of("MGI:0000030"), docs.get("DOID:0000002").getModelIds());
	}
}
