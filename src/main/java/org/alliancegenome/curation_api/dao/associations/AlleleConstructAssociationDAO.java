package org.alliancegenome.curation_api.dao.associations;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.model.entities.associations.AlleleConstructAssociation;
import org.alliancegenome.curation_api.model.input.Pagination;
import org.alliancegenome.curation_api.model.input.TransgenicAlleleDocumentFilter;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.TypedQuery;

@ApplicationScoped
public class AlleleConstructAssociationDAO extends BaseSQLDAO<AlleleConstructAssociation> {

	protected AlleleConstructAssociationDAO() {
		super(AlleleConstructAssociation.class);
	}

	/**
	 * SCRUM-6759: one page of the alleles the transgenic allele document lists: public alleles with an allele -
	 * construct association that matches the filter, in database id order.
	 *
	 * @param pagination the page and its size
	 * @param filter the association and allele filters
	 * @return the alleles' database ids
	 */
	public List<Long> findTransgenicAlleleIds(Pagination pagination, TransgenicAlleleDocumentFilter filter) {
		Map<String, Object> parameters = new HashMap<>();
		String where = transgenicAlleleWhere(filter, parameters);
		TypedQuery<Long> query = entityManager.createQuery(
				"SELECT DISTINCT a.alleleAssociationSubject.id FROM AlleleConstructAssociation a" + where
				+ " ORDER BY a.alleleAssociationSubject.id",
				Long.class)
			.setFirstResult(pagination.getPage() * pagination.getLimit())
			.setMaxResults(pagination.getLimit());
		parameters.forEach(query::setParameter);
		return query.getResultList();
	}

	/**
	 * @param filter the association and allele filters
	 * @return how many alleles {@link #findTransgenicAlleleIds} pages over
	 */
	public long countTransgenicAlleles(TransgenicAlleleDocumentFilter filter) {
		Map<String, Object> parameters = new HashMap<>();
		String where = transgenicAlleleWhere(filter, parameters);
		TypedQuery<Long> query = entityManager.createQuery(
				"SELECT COUNT(DISTINCT a.alleleAssociationSubject.id) FROM AlleleConstructAssociation a" + where,
				Long.class);
		parameters.forEach(query::setParameter);
		return query.getSingleResult();
	}

	/**
	 * @param alleleIds the alleles from one page of {@link #findTransgenicAlleleIds}
	 * @param filter the same filters
	 * @return the alleles' matching associations, ordered by allele, then in the order they were created
	 */
	public List<AlleleConstructAssociation> findTransgenicAlleleAssociations(List<Long> alleleIds, TransgenicAlleleDocumentFilter filter) {
		Map<String, Object> parameters = new HashMap<>();
		String where = transgenicAlleleWhere(filter, parameters) + " AND a.alleleAssociationSubject.id IN :alleleIds";
		parameters.put("alleleIds", alleleIds);
		TypedQuery<AlleleConstructAssociation> query = entityManager.createQuery(
				"SELECT a FROM AlleleConstructAssociation a" + where + " ORDER BY a.alleleAssociationSubject.id, a.id",
				AlleleConstructAssociation.class);
		parameters.forEach(query::setParameter);
		return query.getResultList();
	}

	private static String transgenicAlleleWhere(TransgenicAlleleDocumentFilter filter, Map<String, Object> parameters) {
		StringBuilder where = new StringBuilder(" WHERE a.alleleAssociationSubject.internal = false AND a.alleleAssociationSubject.obsolete = false");
		if (filter.internal() != null) {
			where.append(" AND a.internal = :internal");
			parameters.put("internal", filter.internal());
		}
		if (filter.obsolete() != null) {
			where.append(" AND a.obsolete = :obsolete");
			parameters.put("obsolete", filter.obsolete());
		}
		if (filter.allelePrimaryExternalId() != null) {
			where.append(" AND a.alleleAssociationSubject.primaryExternalId = :allelePrimaryExternalId");
			parameters.put("allelePrimaryExternalId", filter.allelePrimaryExternalId());
		}
		return where.toString();
	}
}
