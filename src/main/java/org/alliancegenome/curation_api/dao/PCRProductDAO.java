package org.alliancegenome.curation_api.dao;

import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.entities.PCRProduct;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class PCRProductDAO extends BaseCurieSQLDAO<PCRProduct> {

	protected PCRProductDAO() {
		super(PCRProduct.class);
	}

}
