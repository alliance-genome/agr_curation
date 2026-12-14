package org.alliancegenome.curation_api.controllers.crud;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.OligoDAO;
import org.alliancegenome.curation_api.interfaces.crud.OligoCrudInterface;
import org.alliancegenome.curation_api.model.entities.Oligo;
import org.alliancegenome.curation_api.model.ingest.dto.OligoDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.OligoService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6942. */
@RequestScoped
public class OligoCrudController extends SubmittedObjectCrudController<OligoService, Oligo, OligoDTO, OligoDAO> implements OligoCrudInterface {

	@Inject OligoService oligoService;

	@Override
	@PostConstruct
	protected void init() {
		setService(oligoService);
	}

	// The responses are fresh reads made after the write's transaction, as in CassetteCrudController: the
	// written entity's lazy collections would otherwise be serialized after its session has closed.
	@Override
	public ObjectResponse<Oligo> create(Oligo entity) {
		ObjectResponse<Oligo> response = oligoService.create(entity);
		return oligoService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<Oligo> update(Oligo entity) {
		ObjectResponse<Oligo> response = oligoService.update(entity);
		return oligoService.getById(response.getEntity().getId());
	}

}
