package org.alliancegenome.curation_api.services.validation.associations;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.GeneDAO;
import org.alliancegenome.curation_api.dao.associations.SequenceTargetingReagentGeneAssociationDAO;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.response.ObjectResponse;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6704: validates an STR's targeted gene association submitted from the curation UI, without its STR. */
@RequestScoped
public class SequenceTargetingReagentGeneAssociationValidator extends EvidenceAssociationValidator<SequenceTargetingReagentGeneAssociation> {

	@Inject GeneDAO geneDAO;
	@Inject SequenceTargetingReagentGeneAssociationDAO strGeneAssociationDAO;

	/**
	 * Validates an association: its relation, in the STR gene relation term set; its gene, which must exist and not
	 * be obsolete unless the association already has it; and its evidence references. Internal and obsolete default
	 * to false. The STR is assigned by the caller.
	 *
	 * @param uiEntity the submitted association
	 * @return the response, holding the validated association, or no entity and the field errors
	 * @throws ApiErrorException when the association's id is unknown
	 */
	public ObjectResponse<SequenceTargetingReagentGeneAssociation> validateStrGeneAssociation(SequenceTargetingReagentGeneAssociation uiEntity) {
		response = new ObjectResponse<>(uiEntity);

		Long id = uiEntity.getId();
		SequenceTargetingReagentGeneAssociation dbEntity;
		if (id != null) {
			dbEntity = strGeneAssociationDAO.find(id);
			if (dbEntity == null) {
				addMessageResponse("Could not find SequenceTargetingReagentGeneAssociation with ID: [" + id + "]");
				throw new ApiErrorException(response);
			}
		} else {
			dbEntity = new SequenceTargetingReagentGeneAssociation();
		}

		dbEntity = validateEvidenceAssociationFields(uiEntity, dbEntity);

		Gene gene = validateRequiredEntity(geneDAO, EntityFieldConstants.SQTR_GENE_ASSOCIATION_OBJECT, uiEntity.getSequenceTargetingReagentGeneAssociationObject(),
			dbEntity.getSequenceTargetingReagentGeneAssociationObject());
		dbEntity.setSequenceTargetingReagentGeneAssociationObject(gene);

		VocabularyTerm relation = validateRequiredTermInVocabularyTermSet(EntityFieldConstants.RELATION, VocabularyConstants.STR_GENE_RELATION_VOCABULARY_TERM_SET, uiEntity.getRelation(),
			dbEntity.getRelation());
		dbEntity.setRelation(relation);

		response.setEntity(response.hasErrors() ? null : dbEntity);
		return response;
	}

	/**
	 * What makes two of an STR's gene associations the same: their relation and their gene.
	 *
	 * @param association a validated association
	 * @return the relation name and gene id, joined
	 */
	public static String identity(SequenceTargetingReagentGeneAssociation association) {
		return association.getRelation().getName() + "|" + association.getSequenceTargetingReagentGeneAssociationObject().getId();
	}
}
