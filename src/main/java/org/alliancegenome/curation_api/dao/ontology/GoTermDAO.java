package org.alliancegenome.curation_api.dao.ontology;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.model.entities.ontology.GOTerm;
import org.apache.commons.collections.CollectionUtils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.Query;

@ApplicationScoped
public class GoTermDAO extends BaseSQLDAO<GOTerm> {

	protected GoTermDAO() {
		super(GOTerm.class);
	}

	public Map<String, Long> getAllGOIds() {
		String sql = """
						select id, curie
						from ontologyterm
						where ontologytermtype = :type
			""";
		Query query = entityManager.createNativeQuery(sql);
		query.setParameter("type", "GOTerm");
		List<Object[]> objects = query.getResultList();
		Map<String, Long> ensemblGeneMap = new HashMap<>();
		objects.forEach(object -> {
			ensemblGeneMap.put((String) object[1], (Long) object[0]);
		});
		return ensemblGeneMap;
	}

	public List<Long> getAllGOSearchResultIds() {
		String sql = """
				SELECT id
				FROM ontologyterm
				WHERE ontologytermtype = 'GOTerm'
				AND obsolete = false
				AND internal = false
				ORDER BY id
				""";
		Query query = entityManager.createNativeQuery(sql);
		List<Object> results = query.getResultList();
		return results.stream().map(obj -> (Long) obj).collect(Collectors.toList());
	}

	public List<GOTerm> findByIds(List<Long> ids) {
		if (CollectionUtils.isEmpty(ids)) {
			return new ArrayList<>();
		}
		String jpql = """
				SELECT DISTINCT g FROM GOTerm g
				LEFT JOIN FETCH g.synonyms
				WHERE g.id IN :ids
				""";
		return entityManager.createQuery(jpql, GOTerm.class)
			.setParameter("ids", ids)
			.getResultList();
	}

	/**
	 * For each GO term in termIds, counts the distinct indexed genes (same filter as GeneDAO.getAllIds) annotated to
	 * the term or any descendant, where the annotated term is in the same namespace as the counted term. This is the
	 * reverse of GeneDAO.getGeneGoTerms, which files each annotated term and its closure ancestors under the annotated
	 * term's namespace.
	 */
	public Map<Long, Long> getGoAnnotatedGeneCounts(List<Long> termIds) {
		if (CollectionUtils.isEmpty(termIds)) {
			return new HashMap<>();
		}
		String sql = """
				WITH root_terms AS MATERIALIZED (
					SELECT id AS root_id, namespace
					FROM ontologyterm
					WHERE id IN :termIds
				),
				term_scope AS MATERIALIZED (
					SELECT rt.root_id, rt.namespace, rt.root_id AS term_id
					FROM root_terms rt
					UNION
					SELECT rt.root_id, rt.namespace, otc.closuresubject_id AS term_id
					FROM root_terms rt
					JOIN ontologytermclosure otc ON otc.closureobject_id = rt.root_id
				)
				SELECT ts.root_id, COUNT(DISTINCT goa.singlegene_id)
				FROM term_scope ts
				JOIN ontologyterm ot ON ot.id = ts.term_id AND ot.ontologytermtype = 'GOTerm' AND ot.namespace = ts.namespace
				JOIN geneontologyannotation goa ON goa.goterm_id = ts.term_id
				JOIN biologicalentity be ON be.id = goa.singlegene_id AND be.obsolete = false AND be.internal = false
				WHERE EXISTS (SELECT 1 FROM species sp WHERE sp.taxon_id = be.taxon_id)
				GROUP BY ts.root_id
				""";
		return findCountsByNativeQuery(sql, Map.of("termIds", termIds));
	}

	/**
	 * For each GO term in termIds, counts the distinct indexed genes (same filter as GeneDAO.getAllIds) with an
	 * expression annotation whose cellular component is the term or any descendant. This is the reverse of
	 * GeneDAO.getExpressionSubcellularCC, which fills the gene's subcellularExpressionWithParents.
	 */
	public Map<Long, Long> getSubcellularExpressionGeneCounts(List<Long> termIds) {
		if (CollectionUtils.isEmpty(termIds)) {
			return new HashMap<>();
		}
		String sql = """
				WITH term_scope AS MATERIALIZED (
					SELECT ot.id AS root_id, ot.id AS term_id
					FROM ontologyterm ot
					WHERE ot.id IN :termIds AND ot.ontologytermtype = 'GOTerm'
					UNION
					SELECT otc.closureobject_id AS root_id, otc.closuresubject_id AS term_id
					FROM ontologytermclosure otc
					WHERE otc.closureobject_id IN :termIds
				),
				term_genes AS MATERIALIZED (
					SELECT DISTINCT ans.cellularcomponentterm_id AS term_id, gea.expressionannotationsubject_id AS gene_id
					FROM anatomicalsite ans
					JOIN expressionpattern ep ON ep.whereexpressed_id = ans.id
					JOIN geneexpressionannotation gea ON gea.expressionpattern_id = ep.id
					WHERE ans.cellularcomponentterm_id IN (SELECT term_id FROM term_scope)
				)
				SELECT ts.root_id, COUNT(DISTINCT tg.gene_id)
				FROM term_scope ts
				JOIN term_genes tg ON tg.term_id = ts.term_id
				JOIN biologicalentity be ON be.id = tg.gene_id AND be.obsolete = false AND be.internal = false
				WHERE EXISTS (SELECT 1 FROM species sp WHERE sp.taxon_id = be.taxon_id)
				GROUP BY ts.root_id
				""";
		return findCountsByNativeQuery(sql, Map.of("termIds", termIds));
	}
}
