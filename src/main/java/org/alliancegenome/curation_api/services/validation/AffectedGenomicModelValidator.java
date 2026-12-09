package org.alliancegenome.curation_api.services.validation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.AffectedGenomicModelDAO;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmFullNameSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSynonymSlotAnnotation;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.CurieMintService;
import org.alliancegenome.curation_api.services.helpers.AgmStrAssociationListHelper;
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
	private static final String STR_ASSOCIATION_IDENTITY_FIELD = "agmSequenceTargetingReagentAssociationObject";
	private static final Function<AgmSequenceTargetingReagentAssociation, String> STR_ASSOCIATION_IDENTITY =
		association -> association.getRelation().getName() + "|" + association.getAgmSequenceTargetingReagentAssociationObject().getId();

	private String errorMessage;

	/**
	 * Validates an update of an AGM.
	 *
	 * @param uiEntity the submitted AGM
	 * @param manageStrAssociations whether the AGM's STR associations are replaced by the submitted ones. A submitted
	 *   AGM with no list keeps the stored associations; an empty list removes them.
	 * @return the updated AGM
	 */
	public AffectedGenomicModel validateAffectedGenomicModelUpdate(AffectedGenomicModel uiEntity, Boolean manageStrAssociations) {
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

		return validateAffectedGenomicModel(uiEntity, dbEntity, manageStrAssociations);
	}

	public AffectedGenomicModel validateAffectedGenomicModelCreate(AffectedGenomicModel uiEntity) {
		response = new ObjectResponse<>(uiEntity);
		errorMessage = "Could not create AGM";

		AffectedGenomicModel dbEntity = new AffectedGenomicModel();

		dbEntity = (AffectedGenomicModel) validateAuditedObjectFields(uiEntity, dbEntity, true);

		return validateAffectedGenomicModel(uiEntity, dbEntity, false);
	}

	private AffectedGenomicModel validateAffectedGenomicModel(AffectedGenomicModel uiEntity, AffectedGenomicModel dbEntity, Boolean manageStrAssociations) {

		// A curator-created AGM has no MOD of record to supply a primaryExternalId/modInternalId - the
		// AGRKB curie minted below is its identifier. Same opt-out Allele uses, and for the same reason.
		dbEntity = validateGenomicEntityFields(uiEntity, dbEntity, VocabularyConstants.AGM_NOTE_TYPES_VOCABULARY_TERM_SET, false);

		AgmFullNameSlotAnnotation fullName = validateAgmFullName(uiEntity, dbEntity);
		List<AgmSynonymSlotAnnotation> synonyms = validateAgmSynonyms(uiEntity, dbEntity);
		List<AgmSecondaryIdSlotAnnotation> secondaryIds = validateAgmSecondaryIds(uiEntity, dbEntity);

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

		if (replaceStrAssociations) {
			AgmStrAssociationListHelper.replace(dbEntity, strAssociations);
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
