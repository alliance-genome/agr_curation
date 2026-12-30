package org.alliancegenome.curation_api.services.base;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import org.alliancegenome.curation_api.dao.base.BaseEntityDAO;
import org.alliancegenome.curation_api.interfaces.crud.BaseUpsertServiceInterface;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.base.SubmittedObject;
import org.alliancegenome.curation_api.model.ingest.dto.base.BaseDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.NoteService;
import org.alliancegenome.curation_api.services.PersonService;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

public abstract class SubmittedObjectCrudService<E extends SubmittedObject, T extends BaseDTO, D extends BaseEntityDAO<E>> extends BaseEntityCrudService<E, D> implements BaseUpsertServiceInterface<E, T> {

	@Inject PersonService personService;
	@Inject NoteService noteService;

	/**
	 * Makes the record obsolete instead of deleting it, and adds a deprecation note giving the reasons. A record that
	 * is already obsolete is returned unchanged. For deprecateOrDelete overrides.
	 */
	protected E deprecateWithNote(E entity, String requestSource, List<String> deprecationReasons) {
		if (entity.getObsolete()) {
			return entity;
		}
		entity.setUpdatedBy(personService.fetchByUniqueIdOrCreate(requestSource));
		entity.setDateUpdated(OffsetDateTime.now());
		entity.setObsolete(true);
		Note deprecationNote = noteService.createDeprecationNote(entity.getIdentifier(), requestSource, deprecationReasons);
		if (entity.getRelatedNotes() == null) {
			entity.setRelatedNotes(new ArrayList<>());
		}
		entity.getRelatedNotes().add(deprecationNote);
		return dao.persist(entity);
	}

	public ObjectResponse<E> getByIdentifier(String identifier) {
		E object = findByIdentifierString(identifier);
		ObjectResponse<E> ret = new ObjectResponse<>(object);
		return ret;
	}
	
	public List<Long> getIdsByIdentifier(String identifier) {
		return findIdsByIdentifierString(identifier);
	}

	@Transactional
	public ObjectResponse<E> deleteByIdentifier(String identifierString) {
		E object = findByIdentifierString(identifierString);
		if (object != null) {
			dao.remove(object.getId());
		}
		ObjectResponse<E> ret = new ObjectResponse<>(object);
		return ret;
	}

	public E findByIdentifierString(String id) {
		if (id != null && id.startsWith("AGRKB:")) {
			return findByCurie(id);
		}

		return findByAlternativeFields(List.of("primaryExternalId", "modInternalId"), id);
	}
	
	/**
	 * Finds a record by its identifier, else by its database ID. A record created while no curie could be minted may
	 * have no identifier at all.
	 *
	 * @param identifierString curie, primary external ID or MOD internal ID of the record, else its database ID
	 * @return the record, or null when none matches
	 */
	protected E findByIdentifierStringOrDatabaseId(String identifierString) {
		E object = findByIdentifierString(identifierString);
		if (object == null && identifierString != null && identifierString.matches("\\d+")) {
			try {
				return dao.find(Long.valueOf(identifierString));
			} catch (NumberFormatException e) {
				// Too large to be a database ID, so no record has it.
				return null;
			}
		}
		return object;
	}

	public List<Long> findIdsByIdentifierString(String id) {
		if (id != null && id.startsWith("AGRKB:")) {
			E object = findByCurie(id);
			ArrayList<Long> ids = new ArrayList<>();
			ids.add(object.getId());
			return ids;
		}

		return findIdsByAlternativeFields(List.of("primaryExternalId", "modInternalId"), id);
	}
	
	
}

