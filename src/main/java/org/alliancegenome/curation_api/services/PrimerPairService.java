package org.alliancegenome.curation_api.services;

import org.alliancegenome.curation_api.dao.PrimerPairDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.PrimerPair;
import org.alliancegenome.curation_api.model.ingest.dto.PrimerPairDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.base.SubmittedObjectCrudService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6942. create and update persist the entity as submitted: the curator validators come with the
 * nucleic-acid vocabularies (SCRUM-6943).
 *
 * Loading primer pairs is not implemented yet (the load tickets add the DTO validator), so upsert, the
 * bulk-load entry point, refuses every DTO rather than half-loading it.
 */
@RequestScoped
public class PrimerPairService extends SubmittedObjectCrudService<PrimerPair, PrimerPairDTO, PrimerPairDAO> {

	@Inject PrimerPairDAO primerPairDAO;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(primerPairDAO);
	}

	@Override
	public ObjectResponse<PrimerPair> upsert(PrimerPairDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		ObjectResponse<PrimerPair> response = new ObjectResponse<>();
		response.setErrorMessage("Loading primer pairs is not implemented yet");
		throw new ApiErrorException(response);
	}
}
