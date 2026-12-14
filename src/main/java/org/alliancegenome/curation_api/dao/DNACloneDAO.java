package org.alliancegenome.curation_api.dao;

import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.entities.DNAClone;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class DNACloneDAO extends BaseCurieSQLDAO<DNAClone> {

	protected DNACloneDAO() {
		super(DNAClone.class);
	}

}
