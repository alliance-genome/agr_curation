package org.alliancegenome.curation_api.dao;

import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.entities.NucleicAcidLibrary;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class NucleicAcidLibraryDAO extends BaseCurieSQLDAO<NucleicAcidLibrary> {

	protected NucleicAcidLibraryDAO() {
		super(NucleicAcidLibrary.class);
	}

}
