package org.alliancegenome.curation_api.services;

import org.alliancegenome.curation_api.dao.NucleicAcidLibraryDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.NucleicAcidLibrary;
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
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
 * Loading nucleic-acid libraries is not implemented yet either: there is no /upsert endpoint, and upsert, the bulk-load
 * entry point, throws until the load ticket adds the DTO validator.
 */
@RequestScoped
public class NucleicAcidLibraryService extends SubmittedObjectCrudService<NucleicAcidLibrary, NucleicAcidLibraryDTO, NucleicAcidLibraryDAO> {

	@Inject NucleicAcidLibraryDAO nucleicAcidLibraryDAO;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(nucleicAcidLibraryDAO);
	}

	@Override
	public ObjectResponse<NucleicAcidLibrary> upsert(NucleicAcidLibraryDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		throw new NotImplementedException("Loading nucleic-acid libraries is not implemented yet");
	}
}
