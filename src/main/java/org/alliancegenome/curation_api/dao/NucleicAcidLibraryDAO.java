package org.alliancegenome.curation_api.dao;

import java.util.List;

import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.entities.NucleicAcidLibrary;
import org.alliancegenome.curation_api.services.helpers.SubmittedObjectIds;
import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class NucleicAcidLibraryDAO extends BaseCurieSQLDAO<NucleicAcidLibrary> {

	protected NucleicAcidLibraryDAO() {
		super(NucleicAcidLibrary.class);
	}

	/**
	 * SCRUM-6944: the library a direct submission names, by primary external id (unique across providers) or,
	 * failing that, by MOD internal id within the submitting provider. Never by AGRKB curie (SCRUM-7009).
	 */
	public NucleicAcidLibrary findBySubmittedIdentifier(String primaryExternalId, String modInternalId, String dataProviderAbbreviation) {
		if (StringUtils.isNotBlank(primaryExternalId)) {
			List<NucleicAcidLibrary> results = entityManager.createQuery(
					"SELECT l FROM NucleicAcidLibrary l WHERE l.primaryExternalId = :id", NucleicAcidLibrary.class)
				.setParameter("id", primaryExternalId)
				.getResultList();
			return results.isEmpty() ? null : results.get(0);
		}
		if (StringUtils.isNotBlank(modInternalId) && StringUtils.isNotBlank(dataProviderAbbreviation)) {
			List<NucleicAcidLibrary> results = entityManager.createQuery(
					"SELECT l FROM NucleicAcidLibrary l WHERE l.modInternalId = :id AND l.dataProvider.abbreviation = :dataProvider ORDER BY l.id", NucleicAcidLibrary.class)
				.setParameter("id", modInternalId)
				.setParameter("dataProvider", dataProviderAbbreviation)
				.getResultList();
			return results.isEmpty() ? null : results.get(0);
		}
		return null;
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
