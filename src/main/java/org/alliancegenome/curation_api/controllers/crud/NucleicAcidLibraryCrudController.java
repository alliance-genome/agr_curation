package org.alliancegenome.curation_api.controllers.crud;

import java.util.List;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.NucleicAcidLibraryDAO;
import org.alliancegenome.curation_api.interfaces.crud.NucleicAcidLibraryCrudInterface;
import org.alliancegenome.curation_api.jobs.executors.NucleicAcidLibraryExecutor;
import org.alliancegenome.curation_api.model.entities.NucleicAcidLibrary;
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
import org.alliancegenome.curation_api.response.APIResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.NucleicAcidLibraryService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6942. */
@RequestScoped
public class NucleicAcidLibraryCrudController extends SubmittedObjectCrudController<NucleicAcidLibraryService, NucleicAcidLibrary, NucleicAcidLibraryDTO, NucleicAcidLibraryDAO> implements NucleicAcidLibraryCrudInterface {

	@Inject NucleicAcidLibraryService nucleicAcidLibraryService;
	@Inject NucleicAcidLibraryExecutor nucleicAcidLibraryExecutor;

	@Override
	@PostConstruct
	protected void init() {
		setService(nucleicAcidLibraryService);
	}

	// The responses are fresh reads made after the write's transaction, as in CassetteCrudController: the
	// written entity's lazy collections would otherwise be serialized after its session has closed.
	@Override
	public ObjectResponse<NucleicAcidLibrary> create(NucleicAcidLibrary entity) {
		ObjectResponse<NucleicAcidLibrary> response = nucleicAcidLibraryService.create(entity);
		return nucleicAcidLibraryService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<NucleicAcidLibrary> update(NucleicAcidLibrary entity) {
		ObjectResponse<NucleicAcidLibrary> response = nucleicAcidLibraryService.update(entity);
		return nucleicAcidLibraryService.getById(response.getEntity().getId());
	}

	/** SCRUM-6944: loads without cleanup; the bulk load's NUCLEIC_ACID_LIBRARY load type does the cleanup. */
	@Override
	public APIResponse updateNucleicAcidLibraries(String dataProvider, List<NucleicAcidLibraryDTO> data) {
		return nucleicAcidLibraryExecutor.runLoadApi(nucleicAcidLibraryService, dataProvider, data);
	}

}
