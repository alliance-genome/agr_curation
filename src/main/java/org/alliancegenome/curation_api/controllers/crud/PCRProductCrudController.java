package org.alliancegenome.curation_api.controllers.crud;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.PCRProductDAO;
import org.alliancegenome.curation_api.interfaces.crud.PCRProductCrudInterface;
import org.alliancegenome.curation_api.model.entities.PCRProduct;
import org.alliancegenome.curation_api.model.ingest.dto.PCRProductDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.PCRProductService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6942. */
@RequestScoped
public class PCRProductCrudController extends SubmittedObjectCrudController<PCRProductService, PCRProduct, PCRProductDTO, PCRProductDAO> implements PCRProductCrudInterface {

	@Inject PCRProductService pcrProductService;

	@Override
	@PostConstruct
	protected void init() {
		setService(pcrProductService);
	}

	// The responses are fresh reads made after the write's transaction, as in CassetteCrudController: the
	// written entity's lazy collections would otherwise be serialized after its session has closed.
	@Override
	public ObjectResponse<PCRProduct> create(PCRProduct entity) {
		ObjectResponse<PCRProduct> response = pcrProductService.create(entity);
		return pcrProductService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<PCRProduct> update(PCRProduct entity) {
		ObjectResponse<PCRProduct> response = pcrProductService.update(entity);
		return pcrProductService.getById(response.getEntity().getId());
	}

}
