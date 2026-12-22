package org.alliancegenome.curation_api.dao.associations;

import java.util.List;

import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SequenceTargetingReagentGeneAssociationDAO extends BaseSQLDAO<SequenceTargetingReagentGeneAssociation> {

	protected SequenceTargetingReagentGeneAssociationDAO() {
		super(SequenceTargetingReagentGeneAssociation.class);
	}

	/**
	 * SCRUM-6704: an STR's gene associations, as its detail page lists them, in one query with each association's
	 * relation, audit people and evidence, and its gene with the gene's symbol, names, type, taxon and data provider.
	 * An STR can target several hundred genes, so these are not loaded one association at a time.
	 * <p>
	 * The evidence references' cross references are read by a second query. Fetching them in the first one would
	 * return each reference once per cross reference, as evidence is a list without an order column, and DISTINCT
	 * only removes repeated associations. The second query fills in the same references, so the caller must run
	 * both in one transaction.
	 *
	 * @param strId the STR's database id
	 * @return the STR's gene associations, in the order they were created, without repeats
	 */
	public List<SequenceTargetingReagentGeneAssociation> findByStrWithGeneAndEvidence(Long strId) {
		List<SequenceTargetingReagentGeneAssociation> associations = entityManager.createQuery(
				"SELECT DISTINCT a FROM SequenceTargetingReagentGeneAssociation a"
				+ " LEFT JOIN FETCH a.relation"
				+ " LEFT JOIN FETCH a.createdBy"
				+ " LEFT JOIN FETCH a.updatedBy"
				+ " LEFT JOIN FETCH a.evidence"
				+ " LEFT JOIN FETCH a.sequenceTargetingReagentGeneAssociationObject g"
				+ " LEFT JOIN FETCH g.geneSymbol"
				+ " LEFT JOIN FETCH g.geneFullName"
				+ " LEFT JOIN FETCH g.geneSystematicName"
				+ " LEFT JOIN FETCH g.geneType"
				+ " LEFT JOIN FETCH g.taxon"
				+ " LEFT JOIN FETCH g.dataProvider"
				+ " LEFT JOIN FETCH g.dataProviderCrossReference"
				+ " WHERE a.sequenceTargetingReagentAssociationSubject.id = :strId"
				+ " ORDER BY a.id",
				SequenceTargetingReagentGeneAssociation.class)
			.setParameter("strId", strId)
			.getResultList();

		entityManager.createQuery(
				"SELECT DISTINCT r FROM SequenceTargetingReagentGeneAssociation a"
				+ " JOIN a.evidence r"
				+ " LEFT JOIN FETCH r.crossReferences"
				+ " WHERE a.sequenceTargetingReagentAssociationSubject.id = :strId",
				Reference.class)
			.setParameter("strId", strId)
			.getResultList();

		return associations;
	}
}
