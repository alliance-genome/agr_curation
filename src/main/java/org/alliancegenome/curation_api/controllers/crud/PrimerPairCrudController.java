package org.alliancegenome.curation_api.controllers.crud;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.PrimerPairDAO;
import org.alliancegenome.curation_api.interfaces.crud.PrimerPairCrudInterface;
import org.alliancegenome.curation_api.model.entities.PrimerPair;
import org.alliancegenome.curation_api.model.ingest.dto.PrimerPairDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.PrimerPairService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6942. */
@RequestScoped
public class PrimerPairCrudController extends SubmittedObjectCrudController<PrimerPairService, PrimerPair, PrimerPairDTO, PrimerPairDAO> implements PrimerPairCrudInterface {

	@Inject PrimerPairService primerPairService;

	@Override
	@PostConstruct
	protected void init() {
		setService(primerPairService);
	}

	// The responses are fresh reads made after the write's transaction, as in CassetteCrudController: the
	// written entity's lazy collections would otherwise be serialized after its session has closed.
	@Override
	public ObjectResponse<PrimerPair> create(PrimerPair entity) {
		ObjectResponse<PrimerPair> response = primerPairService.create(entity);
		return primerPairService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<PrimerPair> update(PrimerPair entity) {
		ObjectResponse<PrimerPair> response = primerPairService.update(entity);
		return primerPairService.getById(response.getEntity().getId());
	}

}
