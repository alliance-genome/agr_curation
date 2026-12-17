package org.alliancegenome.curation_api.services;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import org.alliancegenome.curation_api.dao.NucleicAcidLibraryDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.NucleicAcidLibrary;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.base.SubmittedObjectCrudService;
import org.alliancegenome.curation_api.services.helpers.SubmittedObjectIds;
import org.alliancegenome.curation_api.services.validation.dto.NucleicAcidLibraryDTOValidator;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * SCRUM-6942. create and update persist the entity as submitted: the curator validators, which check the
 * vocabulary slots against their term sets, are not written yet.
 *
 * SCRUM-6944: upsert is the direct (LinkML) load of nucleic_acid_library_ingest_set (NucleicAcidLibraryExecutor).
 */
@RequestScoped
public class NucleicAcidLibraryService extends SubmittedObjectCrudService<NucleicAcidLibrary, NucleicAcidLibraryDTO, NucleicAcidLibraryDAO> {

	@Inject NucleicAcidLibraryDAO nucleicAcidLibraryDAO;
	@Inject NucleicAcidLibraryDTOValidator nucleicAcidLibraryDtoValidator;
	@Inject PersonService personService;
	@Inject NoteService noteService;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(nucleicAcidLibraryDAO);
	}

	@Override
	@Transactional
	public ObjectResponse<NucleicAcidLibrary> upsert(NucleicAcidLibraryDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		return nucleicAcidLibraryDtoValidator.validateNucleicAcidLibraryDTO(dto, dataProvider);
	}

	/** The provider's libraries with their identifiers: the load's cleanup candidates. */
	public List<SubmittedObjectIds> getSubmittedObjectIdsByDataProvider(String dataProvider) {
		return nucleicAcidLibraryDAO.findSubmittedObjectIdsByDataProvider(dataProvider);
	}

	/**
	 * A library that nucleic-acid sources still point at (NucleicAcidSource.sourceLibrary) is made obsolete, with a
	 * deprecation note, rather than deleted; any other is deleted.
	 */
	@Override
	@Transactional
	public NucleicAcidLibrary deprecateOrDelete(Long id, Boolean throwApiError, String requestSource, Boolean forceDeprecate) {
		NucleicAcidLibrary library = nucleicAcidLibraryDAO.find(id);
		if (library == null) {
			String errorMessage = "Could not find NucleicAcidLibrary with id: " + id;
			if (throwApiError) {
				ObjectResponse<NucleicAcidLibrary> response = new ObjectResponse<>();
				response.addErrorMessage("id", errorMessage);
				throw new ApiErrorException(response);
			}
			return null;
		}

		List<String> deprecationReasons = new ArrayList<>();
		if (forceDeprecate) {
			deprecationReasons.add("Deprecation instead of deletion rule applied");
		}
		if (nucleicAcidLibraryDAO.countSourcesReferencing(id) > 0) {
			deprecationReasons.add("Library is referenced by nucleic acid source(s)");
		}

		if (deprecationReasons.isEmpty()) {
			nucleicAcidLibraryDAO.remove(id);
			return null;
		}
		if (library.getObsolete()) {
			return library;
		}

		library.setUpdatedBy(personService.fetchByUniqueIdOrCreate(requestSource));
		library.setDateUpdated(OffsetDateTime.now());
		library.setObsolete(true);
		Note deprecationNote = noteService.createDeprecationNote(library.getIdentifier(), requestSource, deprecationReasons);
		if (library.getRelatedNotes() == null) {
			library.setRelatedNotes(new ArrayList<>());
		}
		library.getRelatedNotes().add(deprecationNote);
		return nucleicAcidLibraryDAO.persist(library);
	}
}
