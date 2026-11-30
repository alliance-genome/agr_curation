package org.alliancegenome.curation_api.services;

import org.alliancegenome.curation_api.dao.DNACloneDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.DNAClone;
import org.alliancegenome.curation_api.model.ingest.dto.DNACloneDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.base.SubmittedObjectCrudService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6942. create and update persist the entity as submitted: the curator validators come with the
 * nucleic-acid vocabularies (SCRUM-6943).
 *
 * Loading DNA clones is not implemented yet (the load tickets add the DTO validator), so upsert, the
 * bulk-load entry point, refuses every DTO rather than half-loading it.
 */
@RequestScoped
public class DNACloneService extends SubmittedObjectCrudService<DNAClone, DNACloneDTO, DNACloneDAO> {

	@Inject DNACloneDAO dnaCloneDAO;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(dnaCloneDAO);
	}

	@Override
	public ObjectResponse<DNAClone> upsert(DNACloneDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		ObjectResponse<DNAClone> response = new ObjectResponse<>();
		response.setErrorMessage("Loading DNA clones is not implemented yet");
		throw new ApiErrorException(response);
	}
}
