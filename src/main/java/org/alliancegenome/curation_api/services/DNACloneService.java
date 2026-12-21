package org.alliancegenome.curation_api.services;

import org.alliancegenome.curation_api.dao.DNACloneDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.DNAClone;
import org.alliancegenome.curation_api.model.ingest.dto.DNACloneDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.base.SubmittedObjectCrudService;
import org.apache.commons.lang3.NotImplementedException;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6942. create and update persist the entity as submitted: the curator validators, which check the
 * vocabulary slots against their term sets, are not written yet.
 *
 * Loading DNA clones is not implemented yet either: there is no /upsert endpoint, and upsert, the bulk-load
 * entry point, throws until the load ticket adds the DTO validator.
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
		throw new NotImplementedException("Loading DNA clones is not implemented yet");
	}
}
