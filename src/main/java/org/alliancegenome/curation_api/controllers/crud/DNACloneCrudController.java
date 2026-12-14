package org.alliancegenome.curation_api.controllers.crud;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.DNACloneDAO;
import org.alliancegenome.curation_api.interfaces.crud.DNACloneCrudInterface;
import org.alliancegenome.curation_api.model.entities.DNAClone;
import org.alliancegenome.curation_api.model.ingest.dto.DNACloneDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.DNACloneService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6942. */
@RequestScoped
public class DNACloneCrudController extends SubmittedObjectCrudController<DNACloneService, DNAClone, DNACloneDTO, DNACloneDAO> implements DNACloneCrudInterface {

	@Inject DNACloneService dnaCloneService;

	@Override
	@PostConstruct
	protected void init() {
		setService(dnaCloneService);
	}

	// The responses are fresh reads made after the write's transaction, as in CassetteCrudController: the
	// written entity's lazy collections would otherwise be serialized after its session has closed.
	@Override
	public ObjectResponse<DNAClone> create(DNAClone entity) {
		ObjectResponse<DNAClone> response = dnaCloneService.create(entity);
		return dnaCloneService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<DNAClone> update(DNAClone entity) {
		ObjectResponse<DNAClone> response = dnaCloneService.update(entity);
		return dnaCloneService.getById(response.getEntity().getId());
	}

}
