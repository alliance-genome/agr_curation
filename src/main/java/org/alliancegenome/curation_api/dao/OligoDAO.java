package org.alliancegenome.curation_api.dao;

import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.entities.Oligo;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class OligoDAO extends BaseCurieSQLDAO<Oligo> {

	protected OligoDAO() {
		super(Oligo.class);
	}

}
