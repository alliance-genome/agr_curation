package org.alliancegenome.curation_api.dao.associations;

import java.util.List;

import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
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
	 *
	 * @param strId the STR's database id
	 * @return the STR's gene associations, without repeats
	 */
	public List<SequenceTargetingReagentGeneAssociation> findByStrWithGeneAndEvidence(Long strId) {
		return entityManager.createQuery(
				"SELECT DISTINCT a FROM SequenceTargetingReagentGeneAssociation a"
				+ " LEFT JOIN FETCH a.relation"
				+ " LEFT JOIN FETCH a.createdBy"
				+ " LEFT JOIN FETCH a.updatedBy"
				+ " LEFT JOIN FETCH a.evidence e"
				+ " LEFT JOIN FETCH e.crossReferences"
				+ " LEFT JOIN FETCH a.sequenceTargetingReagentGeneAssociationObject g"
				+ " LEFT JOIN FETCH g.geneSymbol"
				+ " LEFT JOIN FETCH g.geneFullName"
				+ " LEFT JOIN FETCH g.geneSystematicName"
				+ " LEFT JOIN FETCH g.geneType"
				+ " LEFT JOIN FETCH g.taxon"
				+ " LEFT JOIN FETCH g.dataProvider"
				+ " LEFT JOIN FETCH g.dataProviderCrossReference"
				+ " WHERE a.sequenceTargetingReagentAssociationSubject.id = :strId",
				SequenceTargetingReagentGeneAssociation.class)
			.setParameter("strId", strId)
			.getResultList();
	}
}
