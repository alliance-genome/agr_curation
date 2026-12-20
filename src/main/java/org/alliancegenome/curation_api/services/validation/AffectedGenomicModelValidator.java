package org.alliancegenome.curation_api.services.validation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.AffectedGenomicModelDAO;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmFullNameSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSynonymSlotAnnotation;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.CurieMintService;
import org.alliancegenome.curation_api.services.helpers.AssociationListHelper;
import org.alliancegenome.curation_api.services.validation.associations.AgmStrAssociationValidator;
import org.alliancegenome.curation_api.services.validation.dto.slotAnnotations.AgmFullNameSlotAnnotationValidator;
import org.alliancegenome.curation_api.services.validation.dto.slotAnnotations.AgmSecondaryIdSlotAnnotationValidator;
import org.alliancegenome.curation_api.services.validation.dto.slotAnnotations.AgmSynonymSlotAnnotationValidator;
import org.apache.commons.collections4.CollectionUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

@RequestScoped
public class AffectedGenomicModelValidator extends GenomicEntityValidator<AffectedGenomicModel> {

	@Inject AffectedGenomicModelDAO affectedGenomicModelDAO;
	@Inject CurieMintService curieMintService;
	@Inject AgmFullNameSlotAnnotationValidator agmFullNameValidator;
	@Inject AgmSynonymSlotAnnotationValidator agmSynonymValidator;
	@Inject AgmSecondaryIdSlotAnnotationValidator agmSecondaryIdValidator;
	@Inject AgmStrAssociationValidator agmStrAssociationValidator;
	
	private static final String STR_ASSOCIATIONS_FIELD = "agmSequenceTargetingReagentAssociations";
	private static final String STR_ASSOCIATION_IDENTITY_FIELD = EntityFieldConstants.AGM_STR_ASSOCIATION_OBJECT;
	private static final Function<AgmSequenceTargetingReagentAssociation, String> STR_ASSOCIATION_IDENTITY = AgmStrAssociationValidator::identity;

	private String errorMessage;

	/**
	 * The AGM's lists that a save writes along with the AGM.
	 */
	private enum ListWrites {
		/** Synonyms and secondary IDs, as on create, where STR associations are written through their own endpoint. */
		SLOT_ANNOTATION_LISTS,
		/** Synonyms, secondary IDs and, when submitted, STR associations, as on an update from the AGMs table. */
		ALL,
		/** None, as on an update from the detail page, where each list is written through its own endpoint. */
		NONE;

		boolean writesSlotAnnotationLists() {
			return this != NONE;
		}

		boolean writesStrAssociations() {
			return this == ALL;
		}
	}

	/**
	 * Validates an update of an AGM.
	 *
	 * @param uiEntity the submitted AGM
	 * @param manageSubResourceFields whether the AGM's synonyms, secondary IDs and STR associations are replaced by the
	 *   submitted ones. When false, all three stay as they are stored. When true, synonyms and secondary IDs are
	 *   replaced by the submitted lists, none meaning none; a submitted AGM with no STR association list keeps the
	 *   stored associations, and an empty list removes them.
	 * @return the updated AGM
	 */
	public AffectedGenomicModel validateAffectedGenomicModelUpdate(AffectedGenomicModel uiEntity, Boolean manageSubResourceFields) {
		response = new ObjectResponse<>(uiEntity);
		errorMessage = "Could not update AGM: [" + uiEntity.getIdentifier() + "]";

		Long id = uiEntity.getId();
		if (id == null) {
			addMessageResponse("No AGM ID provided");
			throw new ApiErrorException(response);
		}

		AffectedGenomicModel dbEntity = affectedGenomicModelDAO.find(id);
		if (dbEntity == null) {
			addMessageResponse("id", ValidationConstants.INVALID_MESSAGE);
			throw new ApiErrorException(response);
		}

		dbEntity = (AffectedGenomicModel) validateAuditedObjectFields(uiEntity, dbEntity, false);

		return validateAffectedGenomicModel(uiEntity, dbEntity, manageSubResourceFields ? ListWrites.ALL : ListWrites.NONE);
	}

	public AffectedGenomicModel validateAffectedGenomicModelCreate(AffectedGenomicModel uiEntity) {
		response = new ObjectResponse<>(uiEntity);
		errorMessage = "Could not create AGM";

		AffectedGenomicModel dbEntity = new AffectedGenomicModel();

		dbEntity = (AffectedGenomicModel) validateAuditedObjectFields(uiEntity, dbEntity, true);

		return validateAffectedGenomicModel(uiEntity, dbEntity, ListWrites.SLOT_ANNOTATION_LISTS);
	}

	private AffectedGenomicModel validateAffectedGenomicModel(AffectedGenomicModel uiEntity, AffectedGenomicModel dbEntity, ListWrites listWrites) {
		boolean manageSlotAnnotationLists = listWrites.writesSlotAnnotationLists();
		boolean manageStrAssociations = listWrites.writesStrAssociations();

		// A curator-created AGM has no MOD of record to supply a primaryExternalId/modInternalId - the
		// AGRKB curie minted below is its identifier. Same opt-out Allele uses, and for the same reason.
		dbEntity = validateGenomicEntityFields(uiEntity, dbEntity, VocabularyConstants.AGM_NOTE_TYPES_VOCABULARY_TERM_SET, false);

		AgmFullNameSlotAnnotation fullName = validateAgmFullName(uiEntity, dbEntity);
		List<AgmSynonymSlotAnnotation> synonyms = manageSlotAnnotationLists ? validateAgmSynonyms(uiEntity, dbEntity) : null;
		List<AgmSecondaryIdSlotAnnotation> secondaryIds = manageSlotAnnotationLists ? validateAgmSecondaryIds(uiEntity, dbEntity) : null;

		VocabularyTerm subtype = validateRequiredTermInVocabulary("subtype", VocabularyConstants.AGM_SUBTYPE_VOCABULARY, uiEntity.getSubtype(), dbEntity.getSubtype());
		dbEntity.setSubtype(subtype);

		boolean replaceStrAssociations = manageStrAssociations && uiEntity.getAgmSequenceTargetingReagentAssociations() != null;
		List<AgmSequenceTargetingReagentAssociation> strAssociations = null;
		if (replaceStrAssociations) {
			AffectedGenomicModel agm = dbEntity;
			strAssociations = validateListRows(dbEntity.getAgmSequenceTargetingReagentAssociations(), uiEntity.getAgmSequenceTargetingReagentAssociations(), STR_ASSOCIATIONS_FIELD,
				association -> agmStrAssociationValidator.validateAgmStrAssociation(association),
				association -> association.setAgmAssociationSubject(agm),
				STR_ASSOCIATION_IDENTITY, STR_ASSOCIATION_IDENTITY_FIELD);
		}

		if (response.hasErrors()) {
			response.setErrorMessage(errorMessage);
			throw new ApiErrorException(response);
		}
		
		// SCRUM-6501: mint an AGRKB curie for a NEW AGM that has none, set before persist so the curie
		// is written by the same insert. A curator-supplied curie is left alone.
		//
		// The getId() == null guard is load-bearing, as it is for alleles: validateAffectedGenomicModel
		// is shared by validateAffectedGenomicModelCreate and validateAffectedGenomicModelUpdate, and
		// the field-copy chain above (validateGenomicEntityFields -> ... ->
		// SubmittedObjectValidator.validateSubmittedObjectFields) assigns
		// dbEntity.setCurie(handleStringField(uiEntity.getCurie())) unconditionally. So an update whose
		// payload omits curie nulls it; without this guard the mint would then issue a fresh curie and
		// the AGM's AGRKB id would silently change on every such update.
		if (dbEntity.getId() == null) {
			curieMintService.mintCurieIfAbsent(dbEntity);
		}
		dbEntity = affectedGenomicModelDAO.persist(dbEntity);
		
		if (fullName != null) {
			fullName.setSingleAgm(dbEntity);
		}
		dbEntity.setAgmFullName(fullName);

		if (manageSlotAnnotationLists) {
			if (dbEntity.getAgmSynonyms() != null) {
				dbEntity.getAgmSynonyms().clear();
			}
			if (synonyms != null) {
				if (dbEntity.getAgmSynonyms() == null) {
					dbEntity.setAgmSynonyms(new ArrayList<>());
				}
				dbEntity.getAgmSynonyms().addAll(synonyms);
			}

			if (dbEntity.getAgmSecondaryIds() != null) {
				dbEntity.getAgmSecondaryIds().clear();
			}
			if (secondaryIds != null) {
				if (dbEntity.getAgmSecondaryIds() == null) {
					dbEntity.setAgmSecondaryIds(new ArrayList<>());
				}
				dbEntity.getAgmSecondaryIds().addAll(secondaryIds);
			}
		}

		if (replaceStrAssociations) {
			AssociationListHelper.replace(dbEntity, strAssociations, AffectedGenomicModel::getAgmSequenceTargetingReagentAssociations, AffectedGenomicModel::setAgmSequenceTargetingReagentAssociations,
				AgmSequenceTargetingReagentAssociation::getAgmSequenceTargetingReagentAssociationObject, SequenceTargetingReagent::getAgmSequenceTargetingReagentAssociations);
		}
		
		return dbEntity;
	}

	/**
	 * Validates the STR associations submitted to replace the AGM's stored ones. No two may hold the same relation to the
	 * same STR.
	 *
	 * @param dbEntity the AGM
	 * @param incoming the submitted associations
	 * @return the validated associations, each assigned to the AGM
	 */
	public List<AgmSequenceTargetingReagentAssociation> validateStrAssociationReplacement(AffectedGenomicModel dbEntity, List<AgmSequenceTargetingReagentAssociation> incoming) {
		return validateListReplacement(dbEntity.getId(), dbEntity.getAgmSequenceTargetingReagentAssociations(), incoming, STR_ASSOCIATIONS_FIELD, "STR Associations",
			association -> agmStrAssociationValidator.validateAgmStrAssociation(association),
			association -> association.setAgmAssociationSubject(dbEntity),
			STR_ASSOCIATION_IDENTITY, STR_ASSOCIATION_IDENTITY_FIELD);
	}

	/**
	 * Validates the synonyms submitted to replace the AGM's stored ones.
	 *
	 * @param dbEntity the AGM
	 * @param incomingSynonyms the submitted synonyms
	 * @return the validated synonyms, each assigned to the AGM
	 */
	public List<AgmSynonymSlotAnnotation> validateSynonymReplacement(AffectedGenomicModel dbEntity, List<AgmSynonymSlotAnnotation> incomingSynonyms) {
		return validateSlotAnnotationReplacement(dbEntity, incomingSynonyms, dbEntity.getAgmSynonyms(), "agmSynonyms", "displayText", "Synonyms",
			agmSynonymValidator::validateAgmSynonymSlotAnnotation, AgmSynonymSlotAnnotation::setSingleAgm);
	}

	/**
	 * Validates the secondary IDs submitted to replace the AGM's stored ones.
	 *
	 * @param dbEntity the AGM
	 * @param incomingSecondaryIds the submitted secondary IDs
	 * @return the validated secondary IDs, each assigned to the AGM
	 */
	public List<AgmSecondaryIdSlotAnnotation> validateSecondaryIdReplacement(AffectedGenomicModel dbEntity, List<AgmSecondaryIdSlotAnnotation> incomingSecondaryIds) {
		return validateSlotAnnotationReplacement(dbEntity, incomingSecondaryIds, dbEntity.getAgmSecondaryIds(), "agmSecondaryIds", "secondaryId", "Secondary IDs",
			agmSecondaryIdValidator::validateAgmSecondaryIdSlotAnnotation, AgmSecondaryIdSlotAnnotation::setSingleAgm);
	}

	private AgmFullNameSlotAnnotation validateAgmFullName(AffectedGenomicModel uiEntity, AffectedGenomicModel dbEntity) {
		if (uiEntity.getAgmFullName() == null) {
			return null;
		}

		String field = "agmFullName";

		ObjectResponse<AgmFullNameSlotAnnotation> nameResponse = agmFullNameValidator.validateAgmFullNameSlotAnnotation(uiEntity.getAgmFullName());
		if (nameResponse.getEntity() == null) {
			addMessageResponse(field, nameResponse.errorMessagesString());
			response.addErrorMessages(field, nameResponse.getErrorMessages());
			return null;
		}

		return nameResponse.getEntity();
	}

	private List<AgmSynonymSlotAnnotation> validateAgmSynonyms(AffectedGenomicModel uiEntity, AffectedGenomicModel dbEntity) {
		String field = "agmSynonyms";

		List<AgmSynonymSlotAnnotation> validatedSynonyms = new ArrayList<AgmSynonymSlotAnnotation>();
		Boolean allValid = true;
		if (CollectionUtils.isNotEmpty(uiEntity.getAgmSynonyms())) {
			for (int ix = 0; ix < uiEntity.getAgmSynonyms().size(); ix++) {
				AgmSynonymSlotAnnotation syn = uiEntity.getAgmSynonyms().get(ix);
				ObjectResponse<AgmSynonymSlotAnnotation> synResponse = agmSynonymValidator.validateAgmSynonymSlotAnnotation(syn);
				if (synResponse.getEntity() == null) {
					response.addErrorMessages(field, ix, synResponse.getErrorMessages());
					allValid = false;
				} else {
					syn = synResponse.getEntity();
					syn.setSingleAgm(dbEntity);
					validatedSynonyms.add(syn);
				}
			}
		}

		if (!allValid) {
			convertMapToErrorMessages(field);
			return null;
		}

		if (CollectionUtils.isEmpty(validatedSynonyms)) {
			return null;
		}

		return validatedSynonyms;
	}

	private List<AgmSecondaryIdSlotAnnotation> validateAgmSecondaryIds(AffectedGenomicModel uiEntity, AffectedGenomicModel dbEntity) {
		String field = "agmSecondaryIds";

		List<AgmSecondaryIdSlotAnnotation> validatedSecondaryIds = new ArrayList<AgmSecondaryIdSlotAnnotation>();
		Boolean allValid = true;
		if (CollectionUtils.isNotEmpty(uiEntity.getAgmSecondaryIds())) {
			for (int ix = 0; ix < uiEntity.getAgmSecondaryIds().size(); ix++) {
				AgmSecondaryIdSlotAnnotation sid = uiEntity.getAgmSecondaryIds().get(ix);
				ObjectResponse<AgmSecondaryIdSlotAnnotation> sidResponse = agmSecondaryIdValidator.validateAgmSecondaryIdSlotAnnotation(sid);
				if (sidResponse.getEntity() == null) {
					response.addErrorMessages(field, ix, sidResponse.getErrorMessages());
					allValid = false;
				} else {
					sid = sidResponse.getEntity();
					sid.setSingleAgm(dbEntity);
					validatedSecondaryIds.add(sid);
				}
			}
		}

		if (!allValid) {
			convertMapToErrorMessages(field);
			return null;
		}

		if (CollectionUtils.isEmpty(validatedSecondaryIds)) {
			return null;
		}

		return validatedSecondaryIds;
	}

}
