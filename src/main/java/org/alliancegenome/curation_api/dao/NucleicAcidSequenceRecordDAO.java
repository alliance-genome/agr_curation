package org.alliancegenome.curation_api.dao;

import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.model.entities.NucleicAcidSequenceRecord;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class NucleicAcidSequenceRecordDAO extends BaseCurieSQLDAO<NucleicAcidSequenceRecord> {

	protected NucleicAcidSequenceRecordDAO() {
		super(NucleicAcidSequenceRecord.class);
	}

}
