package org.alliancegenome.curation_api.services.validation.associations;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.AffectedGenomicModelDAO;
import org.alliancegenome.curation_api.dao.SequenceTargetingReagentDAO;
import org.alliancegenome.curation_api.dao.associations.AgmSequenceTargetingReagentAssociationDAO;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.validation.base.AuditedObjectValidator;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** Validates an AGM STR association submitted from the curation UI. */
@RequestScoped
public class AgmStrAssociationValidator extends AuditedObjectValidator<AgmSequenceTargetingReagentAssociation> {

	@Inject AffectedGenomicModelDAO affectedGenomicModelDAO;
	@Inject SequenceTargetingReagentDAO sequenceTargetingReagentDAO;
	@Inject AgmSequenceTargetingReagentAssociationDAO agmStrAssociationDAO;

	/**
	 * Validates an association without its AGM.
	 *
	 * @param uiEntity the submitted association
	 * @return the response, holding the validated association, or no entity and the field errors
	 */
	public ObjectResponse<AgmSequenceTargetingReagentAssociation> validateAgmStrAssociation(AgmSequenceTargetingReagentAssociation uiEntity) {
		AgmSequenceTargetingReagentAssociation association = validateAgmStrAssociation(uiEntity, false, false);
		response.setEntity(association);
		return response;
	}

	/**
	 * Validates an association: its relation, in the AGM STR relation term set; its STR, which must exist and not be
	 * obsolete; and, when asked, its AGM, which must exist and must not already hold the same relation to the same STR.
	 * Internal and obsolete default to false.
	 *
	 * @param uiEntity the submitted association
	 * @param throwError whether a rejected association throws rather than returning null
	 * @param validateAgm whether the association's AGM is validated
	 * @return the validated association, or null when it was rejected and throwError is false
	 * @throws ApiErrorException when the association was rejected and throwError is true, or its id is unknown
	 */
	public AgmSequenceTargetingReagentAssociation validateAgmStrAssociation(AgmSequenceTargetingReagentAssociation uiEntity, Boolean throwError, Boolean validateAgm) {
		response = new ObjectResponse<>(uiEntity);
		String errorMessage = "Could not create/update AGM STR Association: [" + uiEntity.getId() + "]";

		Long id = uiEntity.getId();
		AgmSequenceTargetingReagentAssociation dbEntity;
		if (id != null) {
			dbEntity = agmStrAssociationDAO.find(id);
			if (dbEntity == null) {
				addMessageResponse("Could not find AgmSequenceTargetingReagentAssociation with ID: [" + id + "]");
				throw new ApiErrorException(response);
			}
		} else {
			dbEntity = new AgmSequenceTargetingReagentAssociation();
		}

		dbEntity = validateAuditedObjectFields(uiEntity, dbEntity, id == null);

		if (validateAgm) {
			AffectedGenomicModel subject = validateRequiredEntity(affectedGenomicModelDAO, EntityFieldConstants.AGM_ASSOCIATION_SUBJECT, uiEntity.getAgmAssociationSubject(), dbEntity.getAgmAssociationSubject());
			dbEntity.setAgmAssociationSubject(subject);
		}

		SequenceTargetingReagent object = validateRequiredEntity(sequenceTargetingReagentDAO, EntityFieldConstants.AGM_STR_ASSOCIATION_OBJECT, uiEntity.getAgmSequenceTargetingReagentAssociationObject(),
			dbEntity.getAgmSequenceTargetingReagentAssociationObject());
		dbEntity.setAgmSequenceTargetingReagentAssociationObject(object);

		VocabularyTerm relation = validateRequiredTermInVocabularyTermSet(EntityFieldConstants.RELATION, VocabularyConstants.AGM_STR_RELATION_VOCABULARY_TERM_SET, uiEntity.getRelation(), dbEntity.getRelation());
		dbEntity.setRelation(relation);

		if (validateAgm && !response.hasErrors() && isDuplicate(dbEntity, id)) {
			addMessageResponse(EntityFieldConstants.AGM_STR_ASSOCIATION_OBJECT, ValidationConstants.DUPLICATE_MESSAGE);
		}

		if (response.hasErrors()) {
			if (throwError) {
				response.setErrorMessage(errorMessage);
				throw new ApiErrorException(response);
			}
			return null;
		}

		return dbEntity;
	}

	/**
	 * What makes two of an AGM's STR associations the same: their relation and their STR.
	 *
	 * @param association a validated association
	 * @return the relation name and STR id, joined
	 */
	public static String identity(AgmSequenceTargetingReagentAssociation association) {
		return association.getRelation().getName() + "|" + association.getAgmSequenceTargetingReagentAssociationObject().getId();
	}

	private boolean isDuplicate(AgmSequenceTargetingReagentAssociation association, Long id) {
		String associationIdentity = identity(association);
		return association.getAgmAssociationSubject().getAgmSequenceTargetingReagentAssociations() != null
			&& association.getAgmAssociationSubject().getAgmSequenceTargetingReagentAssociations().stream()
				.anyMatch(stored -> !stored.getId().equals(id) && identity(stored).equals(associationIdentity));
	}
}
