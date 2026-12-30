package org.alliancegenome.curation_api.dao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.constants.YeastStrainTaxonConstants;
import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.document.es.ModelSearchResultDocument;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.services.helpers.SearchResultDocumentHelper;
import org.apache.commons.collections.CollectionUtils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.Query;
import lombok.extern.log4j.Log4j2;

@Log4j2
@ApplicationScoped
public class AffectedGenomicModelDAO extends BaseCurieSQLDAO<AffectedGenomicModel> {

	@Inject DiseaseAnnotationDAO diseaseAnnotationDAO;
	@Inject AGMDiseaseAnnotationDAO agmDiseaseAnnotationDAO;
	@Inject GeneDiseaseAnnotationDAO geneDiseaseAnnotationDAO;
	@Inject AGMPhenotypeAnnotationDAO agmPhenotypeAnnotationDAO;
	@Inject GenePhenotypeAnnotationDAO genePhenotypeAnnotationDAO;
	@Inject HTPExpressionDatasetSampleAnnotationDAO htpExpressionDatasetSampleAnnotationDAO;

	protected AffectedGenomicModelDAO() {
		super(AffectedGenomicModel.class);
	}

	public Boolean hasReferencingDiseaseAnnotations(Long agmId) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.DA_SUBJECT + ".id", agmId);
		List<Long> results = agmDiseaseAnnotationDAO.findIdsByParams(params);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> sbParams = new HashMap<>();
		sbParams.put(EntityFieldConstants.STRAIN_BACKGROUND + ".id", agmId);
		results = geneDiseaseAnnotationDAO.findIdsByParams(sbParams);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> dgmParams = new HashMap<>();
		dgmParams.put(EntityFieldConstants.DA_MODIFIER_AGMS + ".id", agmId);
		results = diseaseAnnotationDAO.findIdsByParams(dgmParams);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingPhenotypeAnnotations(Long agmId) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.PA_SUBJECT + ".id", agmId);
		List<Long> results = agmPhenotypeAnnotationDAO.findIdsByParams(params);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> sbParams = new HashMap<>();
		sbParams.put(EntityFieldConstants.STRAIN_BACKGROUND + ".id", agmId);
		results = genePhenotypeAnnotationDAO.findIdsByParams(sbParams);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingHTPExpressionDatasetSampleAnnotation(Long agmId) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.GENOMIC_INFORMATION_AGM + ".id", agmId);
		List<Long> results = htpExpressionDatasetSampleAnnotationDAO.findIdsByParams(params);

		return CollectionUtils.isNotEmpty(results);
	}

	public List<Long> getAllIds() {
		String sql = """
				SELECT a.id
				FROM affectedgenomicmodel a
				INNER JOIN biologicalentity b ON b.id = a.id AND b.obsolete = false AND b.internal = false
				ORDER BY a.id
				""";

		Query query = entityManager.createNativeQuery(sql);
		List<Object> results = query.getResultList();
		return results.stream().map(obj -> (Long) obj).collect(Collectors.toList());
	}

	public List<AffectedGenomicModel> findByIds(List<Long> ids) {
		if (CollectionUtils.isEmpty(ids)) {
			return new ArrayList<>();
		}
		return entityManager.createQuery(
				"SELECT a FROM AffectedGenomicModel a"
				+ " LEFT JOIN FETCH a.agmFullName"
				+ " LEFT JOIN FETCH a.subtype"
				+ " LEFT JOIN FETCH a.dataProvider"
				+ " LEFT JOIN FETCH a.dataProviderCrossReference"
				+ " WHERE a.id IN :ids",
				AffectedGenomicModel.class)
			.setParameter("ids", ids)
			.getResultList();
	}

	private static final String DO_AGR_SLIM_SUBSET = "DO_AGR_slim";

	/**
	 * SCRUM-5124 - hydrates {@link ModelSearchResultDocument}s for the given AGM ids using a
	 * fixed number of bulk native queries (one root + one per *ToMany layer), independent of
	 * page size. Replaces the per-AGM Hibernate.initialize() walker in ModelDocumentController.
	 */
	@SuppressWarnings("unchecked")
	public Map<Long, ModelSearchResultDocument> findAgmSummaryDocumentsByIds(List<Long> agmIds) {
		if (CollectionUtils.isEmpty(agmIds)) {
			return new LinkedHashMap<>();
		}

		// Step 1: AGM root + *ToOne hops + agmFullName + species + xref + RDP in one query.
		// LinkedHashMap preserves the order of the input id list, which matches how the caller
		// chunks pages from getAllIds() and expects results back in the same order.
		Map<Long, ModelSearchResultDocument> docMap = new LinkedHashMap<>();
		Map<Long, String> speciesAbbrevById = new HashMap<>();

		String rootSql = """
			SELECT a.id,
				be.primaryexternalid,
				be.modinternalid,
				sa_full.formattext  AS full_format,
				sa_full.displaytext AS full_display,
				sp.fullname         AS species_full,
				sp.abbreviation     AS species_abbrev,
				cr.referencedcurie  AS xref_curie,
				rd.urltemplate      AS rdp_url_template
			FROM affectedgenomicmodel a
			INNER JOIN biologicalentity be ON be.id = a.id
			LEFT JOIN slotannotation sa_full
				ON sa_full.singleagm_id = a.id
				AND sa_full.slotannotationtype = 'AgmFullNameSlotAnnotation'
			LEFT JOIN ontologyterm ot ON ot.id = be.taxon_id
			-- SCRUM-6152: SGD strain-level taxa have no `species` row of their own, so they
			-- resolve through the canonical S. cerevisiae taxon. Everything else joins as-is.
			LEFT JOIN ontologyterm ot_eff
				ON ot_eff.curie = CASE WHEN ot.curie IN :strainTaxa THEN :canonicalTaxon ELSE ot.curie END
			LEFT JOIN species sp ON sp.taxon_id = ot_eff.id
			LEFT JOIN crossreference cr ON cr.id = be.dataprovidercrossreference_id
			LEFT JOIN resourcedescriptorpage rd ON rd.id = cr.resourcedescriptorpage_id
			WHERE a.id IN :ids
			""";

		Query rootQuery = entityManager.createNativeQuery(rootSql);
		rootQuery.setParameter("ids", agmIds);
		rootQuery.setParameter("strainTaxa", YeastStrainTaxonConstants.SCE_STRAIN_TAXA);
		rootQuery.setParameter("canonicalTaxon", YeastStrainTaxonConstants.CANONICAL_SCE_TAXON);
		List<Object[]> rootRows = rootQuery.getResultList();

		for (Object[] row : rootRows) {
			Long id = (Long) row[0];
			String primaryExtId = (String) row[1];
			String modInternalId = (String) row[2];
			String fullFormat = (String) row[3];
			String fullDisplay = (String) row[4];
			String speciesFull = (String) row[5];
			String speciesAbbrev = (String) row[6];
			String xrefCurie = (String) row[7];
			String urlTemplate = (String) row[8];

			ModelSearchResultDocument doc = new ModelSearchResultDocument();
			doc.setPrimaryKey(primaryExtId);
			doc.setGlobalId(primaryExtId);
			doc.setLocalId(modInternalId);
			doc.setName(fullDisplay);
			doc.setNameText(fullFormat);
			doc.setNameKey(SearchResultDocumentHelper.composeWithSpecies(fullFormat, speciesAbbrev));
			doc.setSpecies(speciesFull);
			if (urlTemplate != null && xrefCurie != null) {
				int colon = xrefCurie.indexOf(":");
				String localId = colon >= 0 ? xrefCurie.substring(colon + 1) : xrefCurie;
				doc.setModCrossRefCompleteUrl(urlTemplate.replace("[%s]", localId));
			}

			docMap.put(id, doc);
			if (speciesAbbrev != null) {
				speciesAbbrevById.put(id, speciesAbbrev);
			}
		}

		// Re-order via the input id sequence so callers see results in the order they asked for.
		Map<Long, ModelSearchResultDocument> ordered = new LinkedHashMap<>();
		for (Long id : agmIds) {
			ModelSearchResultDocument doc = docMap.get(id);
			if (doc != null) {
				ordered.put(id, doc);
			}
		}

		runEnrichment("enrichWithSynonyms", agmIds, () -> enrichWithSynonyms(ordered, agmIds));
		runEnrichment("enrichWithSecondaryIds", agmIds, () -> enrichWithSecondaryIds(ordered, agmIds));
		runEnrichment("enrichWithPhenotypes", agmIds, () -> enrichWithPhenotypes(ordered, agmIds));
		runEnrichment("enrichWithDiseases", agmIds, () -> enrichWithDiseases(ordered, agmIds));
		runEnrichment("enrichWithComponents", agmIds, () -> enrichWithComponents(ordered, agmIds));

		return ordered;
	}

	@SuppressWarnings("unchecked")
	private void enrichWithSynonyms(Map<Long, ModelSearchResultDocument> docMap, List<Long> agmIds) {
		String sql = """
			SELECT singleagm_id, displaytext
			FROM slotannotation
			WHERE slotannotationtype = 'AgmSynonymSlotAnnotation'
			AND singleagm_id IN :ids
			""";
		Query q = entityManager.createNativeQuery(sql);
		q.setParameter("ids", agmIds);
		for (Object[] row : (List<Object[]>) q.getResultList()) {
			Long agmId = (Long) row[0];
			String synonym = (String) row[1];
			ModelSearchResultDocument doc = docMap.get(agmId);
			if (doc != null && synonym != null) {
				doc.getSynonyms().add(synonym);
			}
		}
	}

	@SuppressWarnings("unchecked")
	private void enrichWithSecondaryIds(Map<Long, ModelSearchResultDocument> docMap, List<Long> agmIds) {
		String sql = """
			SELECT singleagm_id, secondaryid
			FROM slotannotation
			WHERE slotannotationtype = 'AgmSecondaryIdSlotAnnotation'
			AND singleagm_id IN :ids
			""";
		Query q = entityManager.createNativeQuery(sql);
		q.setParameter("ids", agmIds);
		for (Object[] row : (List<Object[]>) q.getResultList()) {
			Long agmId = (Long) row[0];
			String sid = (String) row[1];
			ModelSearchResultDocument doc = docMap.get(agmId);
			if (doc != null && sid != null) {
				doc.getSecondaryIds().add(sid);
			}
		}
	}

	@SuppressWarnings("unchecked")
	private void enrichWithPhenotypes(Map<Long, ModelSearchResultDocument> docMap, List<Long> agmIds) {
		// agmphenotypeannotation only holds AGM-specific columns; phenotypeannotationobject
		// lives on the parent phenotypeannotation table (joined inheritance).
		String sql = """
			SELECT a.phenotypeannotationsubject_id, p.phenotypeannotationobject
			FROM agmphenotypeannotation a
			JOIN phenotypeannotation p ON a.id = p.id
			WHERE a.phenotypeannotationsubject_id IN :ids
			""";
		Query q = entityManager.createNativeQuery(sql);
		q.setParameter("ids", agmIds);
		for (Object[] row : (List<Object[]>) q.getResultList()) {
			Long agmId = (Long) row[0];
			String statement = (String) row[1];
			ModelSearchResultDocument doc = docMap.get(agmId);
			if (doc != null && statement != null) {
				doc.getPhenotypeStatements().add(statement);
			}
		}
	}

	@SuppressWarnings("unchecked")
	private void enrichWithDiseases(Map<Long, ModelSearchResultDocument> docMap, List<Long> agmIds) {
		// agmdiseaseannotation only holds AGM-specific columns; diseaseannotationobject_id
		// lives on the parent diseaseannotation table (joined inheritance).
		String directSql = """
			SELECT da.diseaseannotationsubject_id,
				ot.id,
				ot.name,
				ot.curie,
				EXISTS(SELECT 1 FROM ontologyterm_subsets s
					WHERE s.ontologyterm_id = ot.id AND s.subsets = :slim) AS in_slim
			FROM agmdiseaseannotation da
			INNER JOIN diseaseannotation parent ON parent.id = da.id
			INNER JOIN ontologyterm ot ON ot.id = parent.diseaseannotationobject_id
			WHERE da.diseaseannotationsubject_id IN :ids
			""";
		Query direct = entityManager.createNativeQuery(directSql);
		direct.setParameter("ids", agmIds);
		direct.setParameter("slim", DO_AGR_SLIM_SUBSET);

		Map<Long, Set<Long>> agmToDiseaseIds = new HashMap<>();
		for (Object[] row : (List<Object[]>) direct.getResultList()) {
			Long agmId = (Long) row[0];
			Long diseaseTermId = (Long) row[1];
			String name = (String) row[2];
			String curie = (String) row[3];
			Boolean inSlim = (Boolean) row[4];

			ModelSearchResultDocument doc = docMap.get(agmId);
			if (doc == null) {
				continue;
			}
			String key = displayKey(name, curie);
			if (key == null) {
				continue;
			}
			doc.getDiseases().add(key);
			doc.getDiseasesWithParents().add(key);
			if (curie != null) {
				doc.getDiseaseIdsWithParents().add(curie);
			}
			if (Boolean.TRUE.equals(inSlim)) {
				doc.getDiseasesAgrSlim().add(key);
			}
			if (diseaseTermId != null) {
				agmToDiseaseIds.computeIfAbsent(agmId, k -> new HashSet<>()).add(diseaseTermId);
			}
		}

		if (agmToDiseaseIds.isEmpty()) {
			return;
		}

		Set<Long> allDiseaseIds = agmToDiseaseIds.values().stream()
			.flatMap(Set::stream).collect(Collectors.toSet());

		String ancestorSql = """
			SELECT c.closuresubject_id,
				anc.name,
				anc.curie,
				EXISTS(SELECT 1 FROM ontologyterm_subsets s
					WHERE s.ontologyterm_id = anc.id AND s.subsets = :slim) AS in_slim
			FROM ontologytermclosure c
			INNER JOIN ontologyterm anc ON anc.id = c.closureobject_id
			WHERE c.closuresubject_id IN :ids
			""";
		Query ancestors = entityManager.createNativeQuery(ancestorSql);
		ancestors.setParameter("ids", allDiseaseIds);
		ancestors.setParameter("slim", DO_AGR_SLIM_SUBSET);

		Map<Long, List<Object[]>> ancestorsByDisease = new HashMap<>();
		for (Object[] row : (List<Object[]>) ancestors.getResultList()) {
			Long diseaseId = (Long) row[0];
			ancestorsByDisease.computeIfAbsent(diseaseId, k -> new ArrayList<>()).add(row);
		}

		for (Map.Entry<Long, Set<Long>> entry : agmToDiseaseIds.entrySet()) {
			ModelSearchResultDocument doc = docMap.get(entry.getKey());
			if (doc == null) {
				continue;
			}
			for (Long diseaseId : entry.getValue()) {
				List<Object[]> rows = ancestorsByDisease.get(diseaseId);
				if (rows == null) {
					continue;
				}
				for (Object[] row : rows) {
					String key = displayKey((String) row[1], (String) row[2]);
					if (key == null) {
						continue;
					}
					doc.getDiseasesWithParents().add(key);
					if (row[2] != null) {
						doc.getDiseaseIdsWithParents().add((String) row[2]);
					}
					if (Boolean.TRUE.equals(row[3])) {
						doc.getDiseasesAgrSlim().add(key);
					}
				}
			}
		}
	}

	@SuppressWarnings("unchecked")
	private void enrichWithComponents(Map<Long, ModelSearchResultDocument> docMap, List<Long> agmIds) {
		String alleleSql = """
			SELECT comp.agmassociationsubject_id,
				allele.id,
				sa_allele.formattext,
				sp_a.abbreviation,
				be_a.primaryexternalid
			FROM agmalleleassociation comp
			INNER JOIN allele allele ON allele.id = comp.agmalleleassociationobject_id
			INNER JOIN biologicalentity be_a ON be_a.id = allele.id
			LEFT JOIN slotannotation sa_allele
				ON sa_allele.singleallele_id = allele.id
				AND sa_allele.slotannotationtype = 'AlleleSymbolSlotAnnotation'
			LEFT JOIN ontologyterm ot_a ON ot_a.id = be_a.taxon_id
			LEFT JOIN species sp_a ON sp_a.taxon_id = ot_a.id
			WHERE comp.agmassociationsubject_id IN :ids
			""";
		Query q = entityManager.createNativeQuery(alleleSql);
		q.setParameter("ids", agmIds);

		Map<Long, Set<Long>> agmToAlleleIds = new HashMap<>();
		for (Object[] row : (List<Object[]>) q.getResultList()) {
			Long agmId = (Long) row[0];
			Long alleleId = (Long) row[1];
			String alleleFormat = (String) row[2];
			String alleleSpecies = (String) row[3];
			String allelePrimaryExternalId = (String) row[4];

			ModelSearchResultDocument doc = docMap.get(agmId);
			if (doc == null) {
				continue;
			}
			if (alleleFormat != null) {
				doc.getAlleles().add(SearchResultDocumentHelper.composeWithSpecies(alleleFormat, alleleSpecies));
				if (allelePrimaryExternalId != null) {
					doc.getAlleleIds().add(allelePrimaryExternalId);
				}
			}
			if (alleleId != null) {
				agmToAlleleIds.computeIfAbsent(agmId, k -> new HashSet<>()).add(alleleId);
			}
		}

		if (agmToAlleleIds.isEmpty()) {
			return;
		}

		Set<Long> allAlleleIds = agmToAlleleIds.values().stream()
			.flatMap(Set::stream).collect(Collectors.toSet());

		String geneSql = """
			SELECT aga.alleleassociationsubject_id,
				sa_gene.formattext,
				sp_g.abbreviation,
				be_g.primaryexternalid
			FROM allelegeneassociation aga
			INNER JOIN gene g ON g.id = aga.allelegeneassociationobject_id
			INNER JOIN biologicalentity be_g ON be_g.id = g.id
			LEFT JOIN slotannotation sa_gene
				ON sa_gene.singlegene_id = g.id
				AND sa_gene.slotannotationtype = 'GeneSymbolSlotAnnotation'
			LEFT JOIN ontologyterm ot_g ON ot_g.id = be_g.taxon_id
			LEFT JOIN species sp_g ON sp_g.taxon_id = ot_g.id
			WHERE aga.alleleassociationsubject_id IN :ids
			""";

		// PostgreSQL caps prepared statements at 65,535 parameters; a 1,500-AGM batch
		// can blow past that once allele components are flattened. Chunk to stay safe.
		Map<Long, List<String>> genesByAllele = new HashMap<>();
		Map<Long, List<String>> geneIdsByAllele = new HashMap<>();
		List<Long> alleleIdList = new ArrayList<>(allAlleleIds);
		final int inClauseChunk = 10_000;
		for (int from = 0; from < alleleIdList.size(); from += inClauseChunk) {
			List<Long> chunk = alleleIdList.subList(from, Math.min(from + inClauseChunk, alleleIdList.size()));
			Query g = entityManager.createNativeQuery(geneSql);
			g.setParameter("ids", chunk);
			for (Object[] row : (List<Object[]>) g.getResultList()) {
				Long alleleId = (Long) row[0];
				String geneFormat = (String) row[1];
				String geneSpecies = (String) row[2];
				String genePrimaryExternalId = (String) row[3];
				if (geneFormat == null) {
					continue;
				}
				genesByAllele.computeIfAbsent(alleleId, k -> new ArrayList<>())
					.add(SearchResultDocumentHelper.composeWithSpecies(geneFormat, geneSpecies));
				if (genePrimaryExternalId != null) {
					geneIdsByAllele.computeIfAbsent(alleleId, key -> new ArrayList<>()).add(genePrimaryExternalId);
				}
			}
		}

		for (Map.Entry<Long, Set<Long>> entry : agmToAlleleIds.entrySet()) {
			ModelSearchResultDocument doc = docMap.get(entry.getKey());
			if (doc == null) {
				continue;
			}
			for (Long alleleId : entry.getValue()) {
				List<String> genes = genesByAllele.get(alleleId);
				if (genes != null) {
					doc.getGenes().addAll(genes);
				}
				List<String> geneIds = geneIdsByAllele.get(alleleId);
				if (geneIds != null) {
					doc.getGeneIds().addAll(geneIds);
				}
			}
		}
	}

	/**
	 * Number of gene search result docs whose modelIds hold each AGM. Reverse of GeneDAO.getGeneModels, with the
	 * filters that decide whether the gene document exists at all.
	 */
	public Map<Long, Long> getAgmGeneCounts(List<Long> agmIds) {
		String sql = """
			WITH named_agms AS MATERIALIZED (
				SELECT DISTINCT slag.singleagm_id AS agm_id
				FROM slotannotation slag
				WHERE slag.singleagm_id IN :ids
				AND slag.slotannotationtype = 'AgmFullNameSlotAnnotation'
				AND slag.formattext IS NOT NULL
			)
			SELECT aa.agmassociationsubject_id, COUNT(DISTINCT ag.allelegeneassociationobject_id)
			FROM named_agms na
			JOIN agmalleleassociation aa ON aa.agmassociationsubject_id = na.agm_id
			JOIN allelegeneassociation ag ON ag.alleleassociationsubject_id = aa.agmalleleassociationobject_id
			JOIN gene g ON g.id = ag.allelegeneassociationobject_id
			JOIN biologicalentity be_g ON be_g.id = g.id AND be_g.obsolete = false AND be_g.internal = false
			JOIN species sp_g ON sp_g.taxon_id = be_g.taxon_id
			WHERE ag.internal = false AND ag.obsolete = false
			AND aa.internal = false AND aa.obsolete = false
			GROUP BY aa.agmassociationsubject_id
			""";
		return findCountsByNativeQuery(sql, Map.of("ids", agmIds));
	}

	/**
	 * Number of allele search result docs whose modelIds hold each AGM. Reverse of AlleleDAO.findAlleleModels, with
	 * the filters that decide whether the allele document exists at all.
	 */
	public Map<Long, Long> getAgmAlleleCounts(List<Long> agmIds) {
		String sql = """
			SELECT aa.agmassociationsubject_id, COUNT(DISTINCT a.id)
			FROM agmalleleassociation aa
			JOIN allele a ON a.id = aa.agmalleleassociationobject_id
			JOIN biologicalentity be_a ON be_a.id = a.id AND be_a.obsolete = false AND be_a.internal = false
			JOIN slotannotation sa_sym ON sa_sym.singleallele_id = a.id
				AND sa_sym.slotannotationtype = 'AlleleSymbolSlotAnnotation'
				AND sa_sym.formattext IS NOT NULL
			JOIN ontologyterm ot_a ON ot_a.id = be_a.taxon_id
			JOIN crossreference cr ON cr.id = be_a.dataprovidercrossreference_id
			JOIN resourcedescriptorpage rd ON rd.id = cr.resourcedescriptorpage_id
			JOIN organization org ON org.id = be_a.dataprovider_id
			LEFT JOIN slotannotation sa_full ON sa_full.singleallele_id = a.id
				AND sa_full.slotannotationtype = 'AlleleFullNameSlotAnnotation'
			WHERE aa.agmassociationsubject_id IN :ids
			AND (sa_full.displaytext IS NULL OR sa_full.displaytext <> :wildType)
			GROUP BY aa.agmassociationsubject_id
			""";
		return findCountsByNativeQuery(sql, Map.of("ids", agmIds, "wildType", SearchResultConstants.WILD_TYPE_ALLELE_FULL_NAME));
	}

	/**
	 * Number of disease search result docs whose modelIds hold each AGM. Reverse of DoTermDAO.findDiseaseAgmIds, with
	 * the filters that decide whether the disease document exists at all.
	 */
	public Map<Long, Long> getAgmDiseaseCounts(List<Long> agmIds) {
		String sql = """
			SELECT agmda.diseaseannotationsubject_id, COUNT(DISTINCT da.diseaseannotationobject_id)
			FROM diseaseannotation da
			JOIN agmdiseaseannotation agmda ON agmda.id = da.id
			JOIN ontologyterm doterm ON doterm.id = da.diseaseannotationobject_id
				AND doterm.ontologytermtype = 'DOTerm' AND doterm.obsolete = false AND doterm.internal = false
			WHERE agmda.diseaseannotationsubject_id IN :ids
			AND da.internal = false AND da.obsolete = false
			AND EXISTS (SELECT 1 FROM slotannotation sa
				JOIN biologicalentity be ON be.id = sa.singleagm_id
				JOIN species sp ON sp.taxon_id = be.taxon_id
				WHERE sa.singleagm_id = agmda.diseaseannotationsubject_id
				AND sa.slotannotationtype = 'AgmFullNameSlotAnnotation')
			GROUP BY agmda.diseaseannotationsubject_id
			""";
		return findCountsByNativeQuery(sql, Map.of("ids", agmIds));
	}

	/**
	 * Wraps an enrichment step so a sporadic SQL/data failure pinpoints itself: the log
	 * line includes the failing step name, the batch size, and the first + last AGM IDs.
	 * That gives the indexer log a needle even when only a single batch out of hundreds
	 * blows up. Re-throws to preserve the existing error-propagation contract.
	 */
	private static void runEnrichment(String step, List<Long> agmIds, Runnable body) {
		try {
			body.run();
		} catch (RuntimeException e) {
			Long first = agmIds.isEmpty() ? null : agmIds.get(0);
			Long last = agmIds.isEmpty() ? null : agmIds.get(agmIds.size() - 1);
			log.error("[findAgmSummaryDocumentsByIds] step={} failed; batchSize={} firstId={} lastId={}",
					step, agmIds.size(), first, last, e);
			throw e;
		}
	}

	private static String displayKey(String name, String curie) {
		if (name != null) {
			return name;
		}
		return curie;
	}

}
