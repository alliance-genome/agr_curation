package org.alliancegenome.curation_api.dao;

import java.util.List;

import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.entities.NucleicAcidLibrary;
import org.alliancegenome.curation_api.services.helpers.SubmittedObjectIds;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class NucleicAcidLibraryDAO extends BaseCurieSQLDAO<NucleicAcidLibrary> {

	protected NucleicAcidLibraryDAO() {
		super(NucleicAcidLibrary.class);
	}

	/** SCRUM-6944: a provider's libraries with their identifiers, for the load's cleanup. */
	public List<SubmittedObjectIds> findSubmittedObjectIdsByDataProvider(String dataProviderAbbreviation) {
		return entityManager.createQuery(
				"SELECT new org.alliancegenome.curation_api.services.helpers.SubmittedObjectIds(l.id, l.primaryExternalId, l.modInternalId)"
				+ " FROM NucleicAcidLibrary l WHERE l.dataProvider.abbreviation = :dataProvider", SubmittedObjectIds.class)
			.setParameter("dataProvider", dataProviderAbbreviation)
			.getResultList();
	}

	/** SCRUM-6944: how many nucleic-acid sources point at the library (NucleicAcidSource.sourceLibrary). */
	public long countSourcesReferencing(Long libraryId) {
		return entityManager.createQuery(
				"SELECT COUNT(s) FROM NucleicAcidSource s WHERE s.sourceLibrary.id = :id", Long.class)
			.setParameter("id", libraryId)
			.getSingleResult();
	}
}
