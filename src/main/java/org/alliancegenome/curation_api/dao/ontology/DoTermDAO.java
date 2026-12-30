package org.alliancegenome.curation_api.dao.ontology;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.model.entities.ontology.DOTerm;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.Query;

@ApplicationScoped
public class DoTermDAO extends BaseSQLDAO<DOTerm> {

	protected DoTermDAO() {
		super(DOTerm.class);
	}

	public List<String> getDoTermCuries() {
		String sql = """
			SELECT curie
			FROM ontologyterm
			WHERE ontologytermtype = 'DOTerm'
		""";

		Query query = entityManager.createNativeQuery(sql);
		List<Object> objects = query.getResultList();
		List<String> list = new ArrayList<>();

		objects.forEach(object -> {
			list.add((String) object);
		});

		return list;
	}

	public List<Object[]> findAllBaseFields() {
		String sql = """
			SELECT id, curie, name, definition
			FROM ontologyterm
			WHERE ontologytermtype = 'DOTerm' AND obsolete = false AND internal = false
			ORDER BY id
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findAllSynonyms() {
		String sql = """
			SELECT os.ontologyterm_id, s.name
			FROM ontologyterm_synonym os
			JOIN synonym s ON s.id = os.synonyms_id
			JOIN ontologyterm ot ON ot.id = os.ontologyterm_id
			WHERE ot.ontologytermtype = 'DOTerm' AND ot.obsolete = false AND ot.internal = false
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findAllCrossReferences() {
		String sql = """
			SELECT ocr.ontologyterm_id, cr.displayname
			FROM ontologyterm_crossreference ocr
			JOIN crossreference cr ON cr.id = ocr.crossreferences_id
			JOIN ontologyterm ot ON ot.id = ocr.ontologyterm_id
			WHERE ot.ontologytermtype = 'DOTerm' AND ot.obsolete = false AND ot.internal = false
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findAllSecondaryIds() {
		String sql = """
			SELECT osi.ontologyterm_id, osi.secondaryidentifiers
			FROM ontologyterm_secondaryidentifiers osi
			JOIN ontologyterm ot ON ot.id = osi.ontologyterm_id
			WHERE ot.ontologytermtype = 'DOTerm' AND ot.obsolete = false AND ot.internal = false
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findAllGeneSymbols() {
		String sql = """
			SELECT sa.singlegene_id, sa.displaytext, sp.abbreviation,
				sp.fullname AS genus_species, be.primaryexternalid
			FROM slotannotation sa
			JOIN biologicalentity be ON be.id = sa.singlegene_id
			JOIN species sp ON sp.taxon_id = be.taxon_id
			WHERE sa.slotannotationtype = 'GeneSymbolSlotAnnotation'
			AND sa.singlegene_id IS NOT NULL
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findDiseaseGeneIds() {
		String sql = """
			WITH direct_genes AS (
				SELECT da.diseaseannotationobject_id AS doterm_id, gda.diseaseannotationsubject_id AS gene_id
				FROM diseaseannotation da
				JOIN genediseaseannotation gda ON gda.id = da.id
				WHERE da.internal = false AND da.obsolete = false
				UNION
				SELECT da.diseaseannotationobject_id, agmda.inferredgene_id
				FROM diseaseannotation da
				JOIN agmdiseaseannotation agmda ON agmda.id = da.id
				WHERE da.internal = false AND da.obsolete = false AND agmda.inferredgene_id IS NOT NULL
				UNION
				SELECT da.diseaseannotationobject_id, ag.assertedgenes_id
				FROM diseaseannotation da
				JOIN agmdiseaseannotation agmda ON agmda.id = da.id
				JOIN agmdiseaseannotation_gene ag ON ag.agmdiseaseannotation_id = agmda.id
				WHERE da.internal = false AND da.obsolete = false
				UNION
				SELECT da.diseaseannotationobject_id, ada.inferredgene_id
				FROM diseaseannotation da
				JOIN allelediseaseannotation ada ON ada.id = da.id
				WHERE da.internal = false AND da.obsolete = false AND ada.inferredgene_id IS NOT NULL
				UNION
				SELECT da.diseaseannotationobject_id, adag.assertedgenes_id
				FROM diseaseannotation da
				JOIN allelediseaseannotation ada ON ada.id = da.id
				JOIN allelediseaseannotation_gene adag ON adag.allelediseaseannotation_id = ada.id
				WHERE da.internal = false AND da.obsolete = false
			)
			SELECT doterm_id, gene_id FROM direct_genes
			UNION
			SELECT dg.doterm_id, g2g.objectgene_id
			FROM direct_genes dg
			JOIN genetogeneorthology g2g ON g2g.subjectgene_id = dg.gene_id
			JOIN genetogeneorthologygenerated g2gg ON g2gg.id = g2g.id AND g2gg.strictfilter = true
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findAllAlleleSymbols() {
		String sql = """
			SELECT sa.singleallele_id, sa.formattext, sp.abbreviation,
				sp.fullname AS genus_species, be.primaryexternalid
			FROM slotannotation sa
			JOIN biologicalentity be ON be.id = sa.singleallele_id
			JOIN species sp ON sp.taxon_id = be.taxon_id
			WHERE sa.slotannotationtype = 'AlleleSymbolSlotAnnotation'
			AND sa.singleallele_id IS NOT NULL
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findAllAgmNames() {
		String sql = """
			SELECT sa.singleagm_id, sa.formattext, sp.abbreviation,
				sp.fullname AS genus_species, be.primaryexternalid
			FROM slotannotation sa
			JOIN biologicalentity be ON be.id = sa.singleagm_id
			JOIN species sp ON sp.taxon_id = be.taxon_id
			WHERE sa.slotannotationtype = 'AgmFullNameSlotAnnotation'
			AND sa.singleagm_id IS NOT NULL
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findDiseaseAlleleIds() {
		String sql = """
			SELECT da.diseaseannotationobject_id AS doterm_id,
				ada.diseaseannotationsubject_id AS allele_id
			FROM diseaseannotation da
			JOIN allelediseaseannotation ada ON ada.id = da.id
			WHERE da.internal = false AND da.obsolete = false
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findDiseaseAgmIds() {
		String sql = """
			SELECT da.diseaseannotationobject_id AS doterm_id,
				agmda.diseaseannotationsubject_id AS agm_id
			FROM diseaseannotation da
			JOIN agmdiseaseannotation agmda ON agmda.id = da.id
			WHERE da.internal = false AND da.obsolete = false
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	public List<Object[]> findAllDiseaseGroups() {
		String sql = """
			SELECT DISTINCT otc.closuresubject_id, ancestor.name
			FROM ontologytermclosure otc
			JOIN ontologyterm ancestor ON ancestor.id = otc.closureobject_id
			JOIN ontologyterm_subsets sub ON sub.ontologyterm_id = ancestor.id
			JOIN ontologyterm doterm ON doterm.id = otc.closuresubject_id
			WHERE sub.subsets = 'DO_AGR_slim'
				AND doterm.ontologytermtype = 'DOTerm' AND doterm.obsolete = false AND doterm.internal = false
			""";
		return entityManager.createNativeQuery(sql).getResultList();
	}

	/**
	 * Per DO term, the number of gene search result docs whose diseaseIdsWithParents contain it. Reverse of
	 * GeneDAO.getDirectGeneDiseases plus getOrthologDiseases: direct gene annotations and annotations of any ortholog,
	 * with no internal or obsolete filter on the annotations, then the term and its closure ancestors. Limited to the
	 * genes in GeneDAO.getAllIds.
	 */
	public Map<Long, Long> findGeneCountsByDiseaseWithParents() {
		String sql = """
			WITH gene_terms AS MATERIALIZED (
				SELECT gda.diseaseannotationsubject_id AS gene_id, da.diseaseannotationobject_id AS term_id
				FROM genediseaseannotation gda
				JOIN diseaseannotation da ON da.id = gda.id
				UNION
				SELECT o.subjectgene_id, da.diseaseannotationobject_id
				FROM genetogeneorthology o
				JOIN genediseaseannotation gda ON gda.diseaseannotationsubject_id = o.objectgene_id
				JOIN diseaseannotation da ON da.id = gda.id
			),
			indexed_genes AS MATERIALIZED (
				SELECT candidate.gene_id
				FROM (SELECT DISTINCT gene_id FROM gene_terms) candidate
				JOIN gene g ON g.id = candidate.gene_id
				JOIN biologicalentity be ON be.id = g.id AND be.obsolete = false AND be.internal = false
				JOIN species sp ON sp.taxon_id = be.taxon_id
			),
			distinct_terms AS MATERIALIZED (
				SELECT DISTINCT term_id FROM gene_terms
			),
			term_ancestors AS MATERIALIZED (
				SELECT dt.term_id, dt.term_id AS ancestor_id
				FROM distinct_terms dt
				UNION
				SELECT dt.term_id, otc.closureobject_id
				FROM distinct_terms dt
				JOIN ontologytermclosure otc ON otc.closuresubject_id = dt.term_id
			)
			SELECT ancestor_id, COUNT(*)
			FROM (
				SELECT DISTINCT ta.ancestor_id, gt.gene_id
				FROM gene_terms gt
				JOIN indexed_genes ig ON ig.gene_id = gt.gene_id
				JOIN term_ancestors ta ON ta.term_id = gt.term_id
			) gene_ancestors
			GROUP BY ancestor_id
			""";
		return findCountsByNativeQuery(sql, Map.of());
	}

	/**
	 * Per DO term, the number of allele search result docs whose diseaseIdsWithParents contain it. Reverse of the
	 * diseasesWithParents query in AlleleDAO.findAllelesForSummaryByIds: allele annotation subjects plus inferred and
	 * asserted alleles of AGM annotations, with no internal or obsolete filter on the annotations, then the term and
	 * its closure ancestors. Limited to the alleles in AlleleDAO.getAllAlleleSummaryIds that also pass the inner joins
	 * of findAllelesForSummaryByIds, because only those get a doc.
	 */
	public Map<Long, Long> findAlleleCountsByDiseaseWithParents() {
		String sql = """
			WITH allele_terms AS MATERIALIZED (
				SELECT ada.diseaseannotationsubject_id AS allele_id, da.diseaseannotationobject_id AS term_id
				FROM allelediseaseannotation ada
				JOIN diseaseannotation da ON da.id = ada.id
				UNION
				SELECT agm.inferredallele_id, da.diseaseannotationobject_id
				FROM agmdiseaseannotation agm
				JOIN diseaseannotation da ON da.id = agm.id
				WHERE agm.inferredallele_id IS NOT NULL
				UNION
				SELECT agma.assertedalleles_id, da.diseaseannotationobject_id
				FROM agmdiseaseannotation_allele agma
				JOIN diseaseannotation da ON da.id = agma.agmdiseaseannotation_id
			),
			indexed_allele_terms AS MATERIALIZED (
				SELECT DISTINCT at.allele_id, at.term_id
				FROM allele_terms at
				JOIN allele a ON a.id = at.allele_id
				JOIN biologicalentity b ON b.id = a.id AND b.obsolete = false AND b.internal = false
				JOIN ontologyterm taxon ON taxon.id = b.taxon_id
				JOIN crossreference cr ON cr.id = b.dataprovidercrossreference_id
				JOIN resourcedescriptorpage rd ON rd.id = cr.resourcedescriptorpage_id
				JOIN organization org ON org.id = b.dataprovider_id
				LEFT JOIN slotannotation fn ON fn.singleallele_id = a.id AND fn.slotannotationtype = 'AlleleFullNameSlotAnnotation'
				WHERE (fn.displaytext IS NULL OR fn.displaytext <> :wildType)
				AND EXISTS (
					SELECT 1 FROM slotannotation s
					WHERE s.singleallele_id = a.id AND s.slotannotationtype = 'AlleleSymbolSlotAnnotation' AND s.formattext IS NOT NULL
				)
			)
			SELECT term_id, COUNT(DISTINCT allele_id)
			FROM (
				SELECT allele_id, term_id FROM indexed_allele_terms
				UNION ALL
				SELECT iat.allele_id, otc.closureobject_id
				FROM indexed_allele_terms iat
				JOIN ontologytermclosure otc ON otc.closuresubject_id = iat.term_id
			) allele_terms_with_parents
			GROUP BY term_id
			""";
		return findCountsByNativeQuery(sql, Map.of("wildType", SearchResultConstants.WILD_TYPE_ALLELE_FULL_NAME));
	}

	/**
	 * Per DO term, the number of model search result docs whose diseaseIdsWithParents contain it. Reverse of
	 * AffectedGenomicModelDAO.enrichWithDiseases: AGM annotation subjects, with no internal or obsolete filter on the
	 * annotations, then the term and its closure ancestors. Limited to the AGMs in AffectedGenomicModelDAO.getAllIds.
	 */
	public Map<Long, Long> findAgmCountsByDiseaseWithParents() {
		String sql = """
			WITH indexed_agm_terms AS MATERIALIZED (
				SELECT DISTINCT agmda.diseaseannotationsubject_id AS agm_id, da.diseaseannotationobject_id AS term_id
				FROM agmdiseaseannotation agmda
				JOIN diseaseannotation da ON da.id = agmda.id
				JOIN affectedgenomicmodel agm ON agm.id = agmda.diseaseannotationsubject_id
				JOIN biologicalentity be ON be.id = agm.id AND be.obsolete = false AND be.internal = false
			)
			SELECT term_id, COUNT(DISTINCT agm_id)
			FROM (
				SELECT agm_id, term_id FROM indexed_agm_terms
				UNION ALL
				SELECT iat.agm_id, otc.closureobject_id
				FROM indexed_agm_terms iat
				JOIN ontologytermclosure otc ON otc.closuresubject_id = iat.term_id
			) agm_terms_with_parents
			GROUP BY term_id
			""";
		return findCountsByNativeQuery(sql, Map.of());
	}

}
