package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.dao.AlleleDAO;
import org.alliancegenome.curation_api.model.document.es.AlleleSummaryDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Models, model ids, related data links and construct components on the allele summary document. The DAO is mocked with
 * the rows its queries return, so this covers only the assembly in AlleleService, not the SQL.
 */
class AlleleServiceTest {

	private static final List<Long> ALLELE_IDS = List.of(1L, 2L, 3L);

	private AlleleService service;

	private static AlleleSummaryDocument summaryDocument(Long id, String primaryExternalId) {
		Allele allele = new Allele();
		allele.setId(id);
		allele.setPrimaryExternalId(primaryExternalId);
		AlleleSummaryDocument doc = new AlleleSummaryDocument();
		doc.setAllele(allele);
		return doc;
	}

	@BeforeEach
	void setUp() {
		AlleleDAO dao = mock(AlleleDAO.class);
		/* Allele 3 was asked for but has no document, so it is not queried for models or counts. */
		SearchResponse<AlleleSummaryDocument> response = new SearchResponse<>();
		response.setResults(List.of(summaryDocument(1L, "MGI:0000001"), summaryDocument(2L, "MGI:0000002")));
		when(dao.findAllelesForSummaryByIds(ALLELE_IDS)).thenReturn(response);
		List<Long> documentAlleleIds = List.of(1L, 2L);
		when(dao.findAlleleModels(documentAlleleIds)).thenReturn(Arrays.asList(
			new Object[] {1L, "MGI:0000021", "Abc<1>/Abc<1>", "Mmu", 21L},
			new Object[] {1L, "MGI:0000022", "Abc<1>/Abc<2>", null, 22L},
			new Object[] {1L, "MGI:0000023", null, "Mmu", 23L},
			new Object[] {1L, "MGI:0000023", null, "Mmu", 23L},
			new Object[] {1L, null, null, "Mmu", 24L}
		));
		when(dao.getAlleleDiseaseCounts(documentAlleleIds)).thenReturn(Map.of(1L, 4L, 2L, 0L));
		when(dao.getAlleleGeneCounts(documentAlleleIds)).thenReturn(Map.of(1L, 1L));
		when(dao.findAlleleConstructComponents(documentAlleleIds)).thenReturn(Arrays.asList(
			new Object[] {1L, "expresses", "Abc", "Mmu"},
			new Object[] {1L, "expresses", "EGFP", null},
			new Object[] {1L, "is_regulated_by", "Def", "Sce"},
			new Object[] {1L, "targets", "Ghi", "Dme"},
			new Object[] {1L, "tagged_with", "HA tag", null},
			new Object[] {1L, "contains", "polyA", null},
			new Object[] {1L, "expresses_3'_UTR_of", "Jkl", "Mmu"},
			new Object[] {2L, "expresses", "Mno", "Mmu"}
		));

		service = new AlleleService();
		service.alleleDAO = dao;
	}

	@Test
	void modelsAndModelIdsComeFromModelRows() {
		AlleleSummaryDocument doc = service.findAllelesForSummaryByIds(ALLELE_IDS).getResults().get(0);

		assertEquals(Set.of("Abc<1>/Abc<1> (Mmu)", "Abc<1>/Abc<2>"), doc.getModels());
		assertEquals(Set.of("MGI:0000021", "MGI:0000022", "MGI:0000023"), doc.getModelIds());
	}

	/** Each relation fills its own field. The document has no field for the gene whose 3' UTR is expressed. */
	@Test
	void constructComponentsGoToTheFieldOfTheirRelation() {
		List<AlleleSummaryDocument> docs = service.findAllelesForSummaryByIds(ALLELE_IDS).getResults();

		AlleleSummaryDocument doc = docs.get(0);
		assertEquals(Set.of("Abc (Mmu)", "EGFP"), doc.getConstructExpressedComponents());
		assertEquals(Set.of("Def (Sce)"), doc.getConstructRegulatoryRegions());
		assertEquals(Set.of("Ghi (Dme)"), doc.getConstructKnockdownComponents());
		assertEquals(Set.of("HA tag"), doc.getConstructTaggedWithComponents());
		assertEquals(Set.of("polyA"), doc.getConstructOtherComponents());

		assertEquals(Set.of("Mno (Mmu)"), docs.get(1).getConstructExpressedComponents());
		assertNull(docs.get(1).getConstructRegulatoryRegions());
	}

	/** Model 23 has two rows and counts once. Model 24 has no primaryExternalId, but it has a document, so it counts. */
	@Test
	void relatedDataKeepsOnlyPositiveCounts() {
		List<AlleleSummaryDocument> docs = service.findAllelesForSummaryByIds(ALLELE_IDS).getResults();

		assertEquals(List.of(
			new RelatedDataLink(SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, "MGI:0000001", 4L, null),
			new RelatedDataLink(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, "MGI:0000001", 1L, null),
			new RelatedDataLink(SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, "MGI:0000001", 4L, null)
		), docs.get(0).getRelatedData());
		assertEquals(List.of(), docs.get(1).getRelatedData());
		assertNull(docs.get(1).getModels());
		assertNull(docs.get(1).getModelIds());
	}
}
