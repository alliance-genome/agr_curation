package org.alliancegenome.curation_api.services.associations;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.dao.AlleleDAO;
import org.alliancegenome.curation_api.dao.NoteDAO;
import org.alliancegenome.curation_api.dao.PersonDAO;
import org.alliancegenome.curation_api.dao.associations.AlleleConstructAssociationDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.interfaces.crud.BaseUpsertServiceInterface;
import org.alliancegenome.curation_api.model.document.builders.TransgenicAlleleDocumentBuilder;
import org.alliancegenome.curation_api.model.document.es.TransgenicAlleleDocument;
import org.alliancegenome.curation_api.model.entities.associations.AlleleConstructAssociation;
import org.alliancegenome.curation_api.model.ingest.dto.associations.AlleleConstructAssociationDTO;
import org.alliancegenome.curation_api.model.input.Pagination;
import org.alliancegenome.curation_api.model.input.TransgenicAlleleDocumentFilter;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.PersonService;
import org.alliancegenome.curation_api.services.base.BaseAssociationDTOCrudService;
import org.alliancegenome.curation_api.services.validation.associations.AlleleConstructAssociationValidator;
import org.alliancegenome.curation_api.services.validation.dto.associations.AlleleConstructAssociationDTOValidator;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import lombok.extern.jbosslog.JBossLog;

@JBossLog
@RequestScoped
public class AlleleConstructAssociationService extends BaseAssociationDTOCrudService<AlleleConstructAssociation, AlleleConstructAssociationDTO, AlleleConstructAssociationDAO> implements BaseUpsertServiceInterface<AlleleConstructAssociation, AlleleConstructAssociationDTO> {

	private static final String INTERNAL_FILTER = "internal";
	private static final String OBSOLETE_FILTER = "obsolete";
	private static final String ALLELE_PRIMARY_EXTERNAL_ID_FILTER = "alleleAssociationSubject.primaryExternalId";
	private static final List<String> TRANSGENIC_ALLELE_DOCUMENT_FILTERS = List.of(INTERNAL_FILTER, OBSOLETE_FILTER, ALLELE_PRIMARY_EXTERNAL_ID_FILTER);

	@Inject
	AlleleConstructAssociationDAO alleleConstructAssociationDAO;
	@Inject
	AlleleConstructAssociationValidator alleleConstructAssociationValidator;
	@Inject
	AlleleConstructAssociationDTOValidator alleleConstructAssociationDtoValidator;
	@Inject
	AlleleDAO alleleDAO;
	@Inject
	NoteDAO noteDAO;
	@Inject
	PersonService personService;
	@Inject
	PersonDAO personDAO;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(alleleConstructAssociationDAO);
	}

	@Transactional
	public ObjectResponse<AlleleConstructAssociation> upsert(AlleleConstructAssociation uiEntity) {
		AlleleConstructAssociation dbEntity = alleleConstructAssociationValidator.validateAlleleConstructAssociation(uiEntity, true, true);
		if (dbEntity == null) {
			return null;
		}
		dbEntity = alleleConstructAssociationDAO.persist(dbEntity);
		return new ObjectResponse<AlleleConstructAssociation>(dbEntity);
	}

	public ObjectResponse<AlleleConstructAssociation> validate(AlleleConstructAssociation uiEntity) {
		AlleleConstructAssociation aga = alleleConstructAssociationValidator.validateAlleleConstructAssociation(uiEntity, true, false);
		return new ObjectResponse<AlleleConstructAssociation>(aga);
	}

	@Override
	@Transactional
	public ObjectResponse<AlleleConstructAssociation> upsert(AlleleConstructAssociationDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		return alleleConstructAssociationDtoValidator.validateAlleleConstructAssociationDTO(dto, dataProvider);
	}

	public List<Long> getAssociationsByDataProvider(BackendBulkDataProvider dataProvider) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.ALLELE_ASSOCIATION_SUBJECT_DATA_PROVIDER, dataProvider.sourceOrganization);
		List<Long> associationIds = alleleConstructAssociationDAO.findIdsByParams(params);
		associationIds.removeIf(Objects::isNull);

		return associationIds;
	}

	@Override
	@Transactional
	public AlleleConstructAssociation deprecateOrDelete(Long id, Boolean throwApiError, String loadDescription, Boolean deprecate) {
		AlleleConstructAssociation association = alleleConstructAssociationDAO.find(id);

		if (association == null) {
			String errorMessage = "Could not find AlleleConstructAssociation with id: " + id;
			if (throwApiError) {
				ObjectResponse<AlleleConstructAssociation> response = new ObjectResponse<>();
				response.addErrorMessage("id", errorMessage);
				throw new ApiErrorException(response);
			}
			log.error(errorMessage);
			return null;
		}
		if (deprecate) {
			if (!association.getObsolete()) {
				association.setObsolete(true);
				if (authenticatedPerson.getId() != null) {
					association.setUpdatedBy(personDAO.find(authenticatedPerson.getId()));
				} else {
					association.setUpdatedBy(personService.fetchByUniqueIdOrCreate(loadDescription));
				}
				association.setDateUpdated(OffsetDateTime.now());
				return alleleConstructAssociationDAO.persist(association);
			}
			return association;
		}

		Long noteId = null;
		if (association.getRelatedNote() != null) {
			noteId = association.getRelatedNote().getId();
		}
		alleleConstructAssociationDAO.remove(association.getId());
		if (noteId != null) {
			noteDAO.remove(noteId);
		}

		return null;
	}

	public ObjectResponse<AlleleConstructAssociation> getAssociation(Long alleleId, String relationName, Long constructId) {
		AlleleConstructAssociation association = null;

		Map<String, Object> params = new HashMap<>();
		params.put("alleleAssociationSubject.id", alleleId);
		params.put("relation.name", relationName);
		params.put("alleleConstructAssociationObject.id", constructId);

		SearchResponse<AlleleConstructAssociation> resp = alleleConstructAssociationDAO.findByParams(params);
		if (resp != null && resp.getSingleResult() != null) {
			association = resp.getSingleResult();
		}

		ObjectResponse<AlleleConstructAssociation> response = new ObjectResponse<>();
		response.setEntity(association);

		return response;
	}

	/**
	 * SCRUM-6759: one page of transgenic allele documents, one per public allele with a matching allele - construct
	 * association, holding the constructs of all its matching associations. Pages and totalResults count alleles.
	 *
	 * Not transactional: the documents' deeper graph (cross references, resource descriptor pages, the cassettes and
	 * their components) lazy-loads while the response is serialized, which needs the request-scoped session that a
	 * transaction would close.
	 *
	 * @param pagination the page and its size
	 * @param params the filters: internal and obsolete on the association, and
	 *        alleleAssociationSubject.primaryExternalId
	 * @return the page of documents
	 * @throws ApiErrorException when params holds any other key, or a value of the wrong type
	 */
	public SearchResponse<TransgenicAlleleDocument> findTransgenicAlleleDocuments(Pagination pagination, Map<String, Object> params) {
		TransgenicAlleleDocumentFilter filter = transgenicAlleleDocumentFilter(params);

		List<Long> alleleIds = alleleConstructAssociationDAO.findTransgenicAlleleIds(pagination, filter);
		List<TransgenicAlleleDocument> documents = new ArrayList<>();
		if (!alleleIds.isEmpty()) {
			Map<Long, List<AlleleConstructAssociation>> associationsByAllele = new LinkedHashMap<>();
			for (AlleleConstructAssociation association : alleleConstructAssociationDAO.findTransgenicAlleleAssociations(alleleIds, filter)) {
				associationsByAllele.computeIfAbsent(association.getAlleleAssociationSubject().getId(), alleleId -> new ArrayList<>()).add(association);
			}
			TransgenicAlleleDocumentBuilder builder = new TransgenicAlleleDocumentBuilder();
			for (List<AlleleConstructAssociation> associations : associationsByAllele.values()) {
				/* The allele's references are written on the document; size() loads them. */
				associations.getFirst().getAlleleAssociationSubject().getReferences().size();
				documents.add(builder.buildTransgenicAlleleDocument(associations));
			}
		}

		SearchResponse<TransgenicAlleleDocument> response = new SearchResponse<>(documents);
		response.setTotalResults(alleleConstructAssociationDAO.countTransgenicAlleles(filter));
		return response;
	}

	private static TransgenicAlleleDocumentFilter transgenicAlleleDocumentFilter(Map<String, Object> params) {
		Map<String, Object> filters = params == null ? Map.of() : params;
		ObjectResponse<TransgenicAlleleDocument> response = new ObjectResponse<>();
		for (String key : filters.keySet()) {
			if (!TRANSGENIC_ALLELE_DOCUMENT_FILTERS.contains(key)) {
				response.addErrorMessage(key, ValidationConstants.INVALID_MESSAGE + " (accepted: " + String.join(", ", TRANSGENIC_ALLELE_DOCUMENT_FILTERS) + ")");
			}
		}
		Boolean internal = booleanFilter(filters, INTERNAL_FILTER, response);
		Boolean obsolete = booleanFilter(filters, OBSOLETE_FILTER, response);
		Object allelePrimaryExternalId = filters.get(ALLELE_PRIMARY_EXTERNAL_ID_FILTER);
		if (allelePrimaryExternalId != null && !(allelePrimaryExternalId instanceof String)) {
			response.addErrorMessage(ALLELE_PRIMARY_EXTERNAL_ID_FILTER, ValidationConstants.INVALID_MESSAGE);
		}
		if (response.hasErrors()) {
			response.setErrorMessage("Could not read the transgenic allele document filters");
			throw new ApiErrorException(response);
		}
		return new TransgenicAlleleDocumentFilter(internal, obsolete, (String) allelePrimaryExternalId);
	}

	private static Boolean booleanFilter(Map<String, Object> filters, String key, ObjectResponse<?> response) {
		Object value = filters.get(key);
		if (value == null || value instanceof Boolean) {
			return (Boolean) value;
		}
		if (value instanceof String text && ("true".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text))) {
			return Boolean.valueOf(text);
		}
		response.addErrorMessage(key, ValidationConstants.INVALID_MESSAGE);
		return null;
	}
}
