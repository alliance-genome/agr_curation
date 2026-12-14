package org.alliancegenome.curation_api.controllers.crud;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.NucleicAcidSequenceRecordDAO;
import org.alliancegenome.curation_api.interfaces.crud.NucleicAcidSequenceRecordCrudInterface;
import org.alliancegenome.curation_api.model.entities.NucleicAcidSequenceRecord;
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidSequenceRecordDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.NucleicAcidSequenceRecordService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6942. */
@RequestScoped
public class NucleicAcidSequenceRecordCrudController extends SubmittedObjectCrudController<NucleicAcidSequenceRecordService, NucleicAcidSequenceRecord, NucleicAcidSequenceRecordDTO, NucleicAcidSequenceRecordDAO> implements NucleicAcidSequenceRecordCrudInterface {

	@Inject NucleicAcidSequenceRecordService nucleicAcidSequenceRecordService;

	@Override
	@PostConstruct
	protected void init() {
		setService(nucleicAcidSequenceRecordService);
	}

	// The responses are fresh reads made after the write's transaction, as in CassetteCrudController: the
	// written entity's lazy collections would otherwise be serialized after its session has closed.
	@Override
	public ObjectResponse<NucleicAcidSequenceRecord> create(NucleicAcidSequenceRecord entity) {
		ObjectResponse<NucleicAcidSequenceRecord> response = nucleicAcidSequenceRecordService.create(entity);
		return nucleicAcidSequenceRecordService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<NucleicAcidSequenceRecord> update(NucleicAcidSequenceRecord entity) {
		ObjectResponse<NucleicAcidSequenceRecord> response = nucleicAcidSequenceRecordService.update(entity);
		return nucleicAcidSequenceRecordService.getById(response.getEntity().getId());
	}

}
