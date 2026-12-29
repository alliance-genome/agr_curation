package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.dao.AffectedGenomicModelDAO;
import org.alliancegenome.curation_api.model.document.es.ModelSearchResultDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-7175: related data links on the model search result document. The DAO is mocked with the counts its queries
 * return, so this covers only the assembly in AffectedGenomicModelService, not the SQL.
 */
class AffectedGenomicModelServiceTest {

	private static final List<Long> AGM_IDS = List.of(1L, 2L, 3L);

	private AffectedGenomicModelService service;

	private static ModelSearchResultDocument modelDocument(String primaryKey) {
		ModelSearchResultDocument doc = new ModelSearchResultDocument();
		doc.setPrimaryKey(primaryKey);
		return doc;
	}

	@BeforeEach
	void setUp() {
		AffectedGenomicModelDAO dao = mock(AffectedGenomicModelDAO.class);
		/* AGM 3 was asked for but has no document. */
		Map<Long, ModelSearchResultDocument> docMap = new LinkedHashMap<>();
		docMap.put(2L, modelDocument("MGI:0000002"));
		docMap.put(1L, modelDocument("MGI:0000001"));
		when(dao.findAgmSummaryDocumentsByIds(AGM_IDS)).thenReturn(docMap);
		when(dao.getAgmGeneCounts(AGM_IDS)).thenReturn(Map.of(1L, 2L));
		when(dao.getAgmAlleleCounts(AGM_IDS)).thenReturn(Map.of(1L, 1L, 2L, 0L));
		when(dao.getAgmDiseaseCounts(AGM_IDS)).thenReturn(Map.of(1L, 5L));

		service = new AffectedGenomicModelService();
		service.agmDAO = dao;
	}

	@Test
	void relatedDataKeepsOnlyPositiveCountsInDocumentOrder() {
		SearchResponse<ModelSearchResultDocument> response = service.findAgmsForSummaryByIds(AGM_IDS);

		assertEquals(2L, response.getTotalResults());
		List<ModelSearchResultDocument> docs = response.getResults();
		assertEquals("MGI:0000002", docs.get(0).getPrimaryKey());
		assertEquals(List.of(), docs.get(0).getRelatedData());
		assertEquals(List.of(
			new RelatedDataLink(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, "MGI:0000001", 2L, null),
			new RelatedDataLink(SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, "MGI:0000001", 1L, null),
			new RelatedDataLink(SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, "MGI:0000001", 5L, null)
		), docs.get(1).getRelatedData());
	}

	@Test
	void noIdsGivesEmptyResponse() {
		SearchResponse<ModelSearchResultDocument> response = service.findAgmsForSummaryByIds(List.of());

		assertEquals(0L, response.getTotalResults());
		assertEquals(List.of(), response.getResults());
	}
}
