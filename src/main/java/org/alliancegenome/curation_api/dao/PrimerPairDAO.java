package org.alliancegenome.curation_api.dao;

import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.entities.PrimerPair;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class PrimerPairDAO extends BaseCurieSQLDAO<PrimerPair> {

	protected PrimerPairDAO() {
		super(PrimerPair.class);
	}

}
