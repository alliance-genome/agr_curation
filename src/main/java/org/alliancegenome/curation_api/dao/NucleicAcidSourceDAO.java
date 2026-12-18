package org.alliancegenome.curation_api.dao;

import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.model.entities.NucleicAcidSource;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class NucleicAcidSourceDAO extends BaseSQLDAO<NucleicAcidSource> {

	protected NucleicAcidSourceDAO() {
		super(NucleicAcidSource.class);
	}
}
