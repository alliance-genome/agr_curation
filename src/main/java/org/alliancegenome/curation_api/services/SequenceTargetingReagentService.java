package org.alliancegenome.curation_api.services;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.dao.SequenceTargetingReagentDAO;
import org.alliancegenome.curation_api.dao.associations.AgmSequenceTargetingReagentAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.CassetteGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.CassetteStrAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.ConstructGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.NucleicAcidReagentGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.SequenceTargetingReagentGeneAssociationDAO;
import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.interfaces.crud.BaseUpsertServiceInterface;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.Variant;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.ingest.dto.SequenceTargetingReagentDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.SequenceTargetingReagentFmsDTO;
import org.alliancegenome.curation_api.response.ObjectListResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.base.SubmittedObjectCrudService;
import org.alliancegenome.curation_api.services.helpers.AssociationListHelper;
import org.alliancegenome.curation_api.services.helpers.SubResourceListHelper;
import org.alliancegenome.curation_api.services.validation.SequenceTargetingReagentValidator;
import org.alliancegenome.curation_api.services.validation.dto.SequenceTargetingReagentDTOValidator;
import org.alliancegenome.curation_api.services.validation.dto.fms.SequenceTargetingReagentFmsDTOValidator;
import org.apache.commons.collections.CollectionUtils;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class SequenceTargetingReagentService extends SubmittedObjectCrudService<SequenceTargetingReagent, SequenceTargetingReagentDTO, SequenceTargetingReagentDAO> implements BaseUpsertServiceInterface<SequenceTargetingReagent, SequenceTargetingReagentDTO> {

	@Inject SequenceTargetingReagentDTOValidator strDtoValidator;
	@Inject SequenceTargetingReagentFmsDTOValidator strFmsDtoValidator;
	@Inject SequenceTargetingReagentDAO strDAO;
	@Inject SequenceTargetingReagentGeneAssociationDAO strGeneAssociationDAO;
	@Inject AgmSequenceTargetingReagentAssociationDAO agmStrAssociationDAO;
	@Inject CassetteStrAssociationDAO cassetteStrAssociationDAO;
	@Inject CassetteGenomicEntityAssociationDAO cassetteGenomicEntityAssociationDAO;
	@Inject ConstructGenomicEntityAssociationDAO constructGenomicEntityAssociationDAO;
	@Inject NucleicAcidReagentGenomicEntityAssociationDAO nucleicAcidReagentGenomicEntityAssociationDAO;
	@Inject PersonService personService;
	@Inject NoteService noteService;
	@Inject SequenceTargetingReagentValidator strValidator;
	@Inject CrossReferenceService crossReferenceService;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(strDAO);
	}

	@Override
	@Transactional
	public ObjectResponse<SequenceTargetingReagent> create(SequenceTargetingReagent uiEntity) {
		return new ObjectResponse<>(loadViewLists(strValidator.validateStrCreate(uiEntity)));
	}

	/** SequenceTargetingReagentView carries the related notes, synonyms, secondary IDs, references and cross references, so this path manages them. */
	@Override
	@Transactional
	public ObjectResponse<SequenceTargetingReagent> update(SequenceTargetingReagent uiEntity) {
		return new ObjectResponse<>(loadViewLists(strValidator.validateStrUpdate(uiEntity, true)));
	}

	/** SCRUM-6704: the detail page's save, which leaves every list as stored; the page saves those through the sub-resources. */
	@Transactional
	public ObjectResponse<SequenceTargetingReagent> updateDetail(SequenceTargetingReagent uiEntity) {
		return new ObjectResponse<>(loadViewLists(strValidator.validateStrUpdate(uiEntity, false)));
	}

	/**
	 * Loads the lists SequenceTargetingReagentView writes, while the transaction is open, as the response is written
	 * after it closes: the related notes and references, each with its references' cross references, the synonyms,
	 * the secondary IDs, the cross references, and the gene associations the targeted genes preview reads.
	 *
	 * @param str the saved STR
	 * @return the same STR
	 */
	private SequenceTargetingReagent loadViewLists(SequenceTargetingReagent str) {
		if (str.getRelatedNotes() != null) {
			str.getRelatedNotes().forEach(note -> loadReferences(note.getReferences()));
		}
		loadReferences(str.getReferences());
		loadList(str.getSynonyms());
		loadList(str.getSecondaryIdentifiers());
		loadList(str.getCrossReferences());
		loadList(str.getSequenceTargetingReagentGeneAssociations());
		return str;
	}

	/** Loads the references, each with its cross references, which ReferenceView writes. */
	private static void loadReferences(List<Reference> references) {
		if (references != null) {
			references.forEach(reference -> loadList(reference.getCrossReferences()));
		}
	}

	private static void loadList(Collection<?> list) {
		if (list != null) {
			list.size();
		}
	}

	public ObjectListResponse<String> getSynonyms(Long id) {
		return SubResourceListHelper.listResponse(findByIdOrThrow(id).getSynonyms());
	}

	@Transactional
	public ObjectListResponse<String> updateSynonyms(Long id, List<String> synonyms) {
		SequenceTargetingReagent str = findByIdOrThrow(id);
		return SubResourceListHelper.replaceList(str, strValidator.validateSynonymReplacement(str, synonyms), SequenceTargetingReagent::getSynonyms, SequenceTargetingReagent::setSynonyms);
	}

	public ObjectListResponse<String> getSecondaryIds(Long id) {
		return SubResourceListHelper.listResponse(findByIdOrThrow(id).getSecondaryIdentifiers());
	}

	@Transactional
	public ObjectListResponse<String> updateSecondaryIds(Long id, List<String> secondaryIds) {
		SequenceTargetingReagent str = findByIdOrThrow(id);
		return SubResourceListHelper.replaceList(str, strValidator.validateSecondaryIdReplacement(str, secondaryIds), SequenceTargetingReagent::getSecondaryIdentifiers,
			SequenceTargetingReagent::setSecondaryIdentifiers);
	}

	public ObjectListResponse<CrossReference> getCrossReferences(Long id) {
		return SubResourceListHelper.listResponse(findByIdOrThrow(id).getCrossReferences());
	}

	@Transactional
	public ObjectListResponse<CrossReference> updateCrossReferences(Long id, List<CrossReference> crossReferences) {
		return crossReferenceService.replaceForOwner(findByIdOrThrow(id), crossReferences);
	}

	/**
	 * The response is serialized after this transaction closes, so each note's references, with their cross
	 * references, are loaded while it is open.
	 */
	@Transactional
	public ObjectListResponse<Note> getRelatedNotes(Long id) {
		List<Note> relatedNotes = findByIdOrThrow(id).getRelatedNotes();
		if (relatedNotes != null) {
			relatedNotes.forEach(note -> loadReferences(note.getReferences()));
		}
		return SubResourceListHelper.listResponse(relatedNotes);
	}

	@Transactional
	public ObjectListResponse<Note> updateRelatedNotes(Long id, List<Note> relatedNotes) {
		SequenceTargetingReagent str = findByIdOrThrow(id);
		return SubResourceListHelper.replaceRelatedNotes(str, strValidator.validateRelatedNoteReplacement(str, relatedNotes));
	}

	/**
	 * The response is serialized after this transaction closes, so the references' cross references are loaded while
	 * it is open.
	 */
	@Transactional
	public ObjectListResponse<Reference> getReferences(Long id) {
		List<Reference> references = findByIdOrThrow(id).getReferences();
		loadReferences(references);
		return SubResourceListHelper.listResponse(references);
	}

	@Transactional
	public ObjectListResponse<Reference> updateReferences(Long id, List<Reference> references) {
		SequenceTargetingReagent str = findByIdOrThrow(id);
		List<Reference> resolvedReferences = strValidator.validateReferenceReplacement(str, references);
		ObjectListResponse<Reference> response = SubResourceListHelper.replaceList(str, resolvedReferences, SequenceTargetingReagent::getReferences, SequenceTargetingReagent::setReferences);

		/* The response is serialized after this transaction closes, so each reference's cross references are loaded while it is open. */
		loadReferences(resolvedReferences);

		return response;
	}

	/**
	 * The STR's gene associations, read with each one's relation, evidence and gene in two queries, as an STR can
	 * target several hundred genes. The STR itself is not loaded. Both queries run in this transaction, so the
	 * second fills in the evidence the first returns.
	 *
	 * @param id the STR
	 * @return the STR's gene associations
	 * @throws ApiErrorException when no STR has the id
	 */
	@Transactional
	public ObjectListResponse<SequenceTargetingReagentGeneAssociation> getGeneAssociations(Long id) {
		checkIdExists(id);
		return SubResourceListHelper.listResponse(strGeneAssociationDAO.findByStrWithGeneAndEvidence(id));
	}

	/**
	 * Replaces the STR's gene associations with the submitted list: an entry with an id updates that row, one without
	 * creates one, and rows the list omits are deleted.
	 *
	 * @param id the STR
	 * @param associations the submitted associations
	 */
	@Transactional
	public void replaceGeneAssociations(Long id, List<SequenceTargetingReagentGeneAssociation> associations) {
		SequenceTargetingReagent str = findByIdOrThrow(id);
		List<SequenceTargetingReagentGeneAssociation> validated = strValidator.validateGeneAssociationReplacement(str, associations);
		AssociationListHelper.replace(str, validated, SequenceTargetingReagent::getSequenceTargetingReagentGeneAssociations, SequenceTargetingReagent::setSequenceTargetingReagentGeneAssociations,
			SequenceTargetingReagentGeneAssociation::getSequenceTargetingReagentGeneAssociationObject, Gene::getSequenceTargetingReagentGeneAssociations);
	}

	/** SCRUM-6713: the direct (LinkML) submission. */
	@Override
	@Transactional
	public ObjectResponse<SequenceTargetingReagent> upsert(SequenceTargetingReagentDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		return strDtoValidator.validateSequenceTargetingReagentDTO(dto, dataProvider);
	}

	/** The FMS SQTR submission, until that load is retired. */
	@Transactional
	public ObjectResponse<SequenceTargetingReagent> upsertFms(SequenceTargetingReagentFmsDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		return strFmsDtoValidator.validateStrFmsDTO(dto, dataProvider);
	}

	/**
	 * Hard-deletes an STR on a curator's request, with its lists and its associations to the genes it targets. Anything
	 * listed by {@link #getReferencingReasons} blocks the deletion. A curator can deprecate such an STR instead.
	 *
	 * An STR saved without any identifier (one created while MaTI was down) is deleted by its database ID, which is
	 * tried when no identifier matches.
	 *
	 * @param identifierString curie, primary external ID or MOD internal ID of the STR, else its database ID
	 * @return response holding the deleted STR
	 * @throws ApiErrorException when no STR matches or the STR is still in use
	 */
	@Override
	@Transactional
	public ObjectResponse<SequenceTargetingReagent> deleteByIdentifier(String identifierString) {
		SequenceTargetingReagent str = findByIdentifierStringOrDatabaseId(identifierString);
		if (str == null) {
			ObjectResponse<SequenceTargetingReagent> response = new ObjectResponse<>();
			response.setErrorMessage("Could not find STR with identifier: " + identifierString);
			throw new ApiErrorException(response);
		}

		List<String> referencingReasons = getReferencingReasons(str.getId());
		if (CollectionUtils.isNotEmpty(referencingReasons)) {
			ObjectResponse<SequenceTargetingReagent> response = new ObjectResponse<>();
			response.setErrorMessage("STR " + Objects.requireNonNullElse(str.getIdentifier(), identifierString) + " is in use and cannot be deleted: " + String.join("; ", referencingReasons));
			throw new ApiErrorException(response);
		}

		strDAO.remove(str.getId());
		return new ObjectResponse<>(str);
	}

	/**
	 * The AGMs, constructs, cassettes and nucleic acid reagents that use the STR, each kind as a reason it cannot be
	 * deleted. An STR is also a genomic entity, so a cassette can hold it in either of two associations.
	 *
	 * @param id database ID of the STR
	 * @return the reasons, empty when nothing uses the STR
	 */
	private List<String> getReferencingReasons(Long id) {
		List<String> reasons = new ArrayList<>();
		if (isReferenced(agmStrAssociationDAO, EntityFieldConstants.AGM_STR_ASSOCIATION_OBJECT, id)) {
			reasons.add("STR is used by AGM(s)");
		}
		if (isReferenced(constructGenomicEntityAssociationDAO, EntityFieldConstants.CONSTRUCT_GENOMIC_ENTITY_ASSOCIATION_OBJECT, id)) {
			reasons.add("STR is used by construct(s)");
		}
		if (isReferenced(cassetteStrAssociationDAO, EntityFieldConstants.CASSETTE_STR_ASSOCIATION_OBJECT, id)
			|| isReferenced(cassetteGenomicEntityAssociationDAO, EntityFieldConstants.CASSETTE_GENOMIC_ENTITY_ASSOCIATION_OBJECT, id)) {
			reasons.add("STR is used by cassette(s)");
		}
		if (isReferenced(nucleicAcidReagentGenomicEntityAssociationDAO, EntityFieldConstants.NUCLEIC_ACID_REAGENT_GENOMIC_ENTITY_ASSOCIATION_OBJECT, id)) {
			reasons.add("STR is used by nucleic acid reagent(s)");
		}
		return reasons;
	}

	private boolean isReferenced(BaseSQLDAO<?> associationDAO, String objectField, Long id) {
		return CollectionUtils.isNotEmpty(associationDAO.findIdsByParams(Map.of(objectField + ".id", id)));
	}

	@Override
	@Transactional
	public SequenceTargetingReagent deprecateOrDelete(Long id, Boolean throwApiError, String requestSource, Boolean forceDeprecate) {
		SequenceTargetingReagent str = strDAO.find(id);
		List<String> deprecationReasons = new ArrayList<>();
		if (str != null) {
			if (forceDeprecate) {
				deprecationReasons.add(ValidationConstants.DEPRECATION_INSTEAD_OF_DELETION_REASON);
			}
			if (CollectionUtils.isNotEmpty(str.getAgmSequenceTargetingReagentAssociations())) {
				deprecationReasons.add("STR has AGM association(s)");
			}
			if (CollectionUtils.isNotEmpty(str.getSequenceTargetingReagentGeneAssociations())) {
				deprecationReasons.add("STR has curated gene association(s)");
			}
			if (CollectionUtils.isNotEmpty(deprecationReasons)) {
				if (!str.getObsolete()) {
					str.setUpdatedBy(personService.fetchByUniqueIdOrCreate(requestSource));
					str.setDateUpdated(OffsetDateTime.now());
					str.setObsolete(true);

					Note deprecationNote = noteService.createDeprecationNote(str.getIdentifier(), requestSource, deprecationReasons);
					if (str.getRelatedNotes() == null) {
						str.setRelatedNotes(new ArrayList<>());
					}
					str.getRelatedNotes().add(deprecationNote);

					return strDAO.persist(str);
				} else {
					return str;
				}
			} else {
				strDAO.remove(id);
			}
		} else {
			String errorMessage = "Could not find SequenceTargetingReagent with id: " + id;
			if (throwApiError) {
				ObjectResponse<Variant> response = new ObjectResponse<>();
				response.addErrorMessage("id", errorMessage);
				throw new ApiErrorException(response);
			}
		}
		return null;
	}

	public List<Long> getIdsByDataProvider(String dataProvider) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.DATA_PROVIDER, dataProvider);
		List<Long> ids = strDAO.findIdsByParams(params);
		ids.removeIf(Objects::isNull);
		return ids;
	}
}
