package org.alliancegenome.curation_api.services.validation.dto.associations;

import java.util.HashMap;
import java.util.List;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.GeneDAO;
import org.alliancegenome.curation_api.dao.SequenceTargetingReagentDAO;
import org.alliancegenome.curation_api.dao.associations.SequenceTargetingReagentGeneAssociationDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ObjectValidationException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.ingest.dto.associations.StrGeneAssociationDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.GeneService;
import org.alliancegenome.curation_api.services.SequenceTargetingReagentService;
import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6718: a gene targeted by a sequence targeting reagent, from a direct (LinkML) submission.
 *
 * Mirrors CassetteStrAssociationDTOValidator. An association matching STR, relation and gene is
 * reused rather than duplicated, so the associations the FMS SQTR load created keep their ids.
 */
@RequestScoped
public class StrGeneAssociationDTOValidator extends EvidenceAssociationDTOValidator<SequenceTargetingReagentGeneAssociation, StrGeneAssociationDTO> {

	@Inject SequenceTargetingReagentService sqtrService;
	@Inject GeneService geneService;
	@Inject SequenceTargetingReagentDAO sqtrDAO;
	@Inject GeneDAO geneDAO;
	@Inject SequenceTargetingReagentGeneAssociationDAO sqtrGeneAssociationDAO;

	public ObjectResponse<SequenceTargetingReagentGeneAssociation> validateStrGeneAssociationDTO(StrGeneAssociationDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		response = new ObjectResponse<>();

		SequenceTargetingReagent sqtr = null;
		if (StringUtils.isBlank(dto.getSequenceTargetingReagentIdentifier())) {
			response.addErrorMessage("sequence_targeting_reagent_identifier", ValidationConstants.REQUIRED_MESSAGE);
		} else {
			List<Long> sqtrIds = sqtrService.findIdsByIdentifierString(dto.getSequenceTargetingReagentIdentifier());
			if (sqtrIds != null && sqtrIds.size() == 1) {
				sqtr = sqtrDAO.find(sqtrIds.get(0));
			}
			if (sqtr == null) {
				response.addErrorMessage("sequence_targeting_reagent_identifier", ValidationConstants.INVALID_MESSAGE + " (" + dto.getSequenceTargetingReagentIdentifier() + ")");
			} else if (dataProvider != null && (sqtr.getDataProvider() == null || !dataProvider.sourceOrganization.equals(sqtr.getDataProvider().getAbbreviation()))) {
				response.addErrorMessage("sequence_targeting_reagent_identifier", ValidationConstants.INVALID_MESSAGE + " for " + dataProvider.name() + " load (" + dto.getSequenceTargetingReagentIdentifier() + ")");
				sqtr = null;
			}
		}

		Gene gene = null;
		if (StringUtils.isBlank(dto.getGeneIdentifier())) {
			response.addErrorMessage("gene_identifier", ValidationConstants.REQUIRED_MESSAGE);
		} else {
			List<Long> geneIds = geneService.findIdsByIdentifierString(dto.getGeneIdentifier());
			if (geneIds != null && geneIds.size() == 1) {
				gene = geneDAO.find(geneIds.get(0));
			}
			if (gene == null) {
				response.addErrorMessage("gene_identifier", ValidationConstants.INVALID_MESSAGE + " (" + dto.getGeneIdentifier() + ")");
			}
		}

		VocabularyTerm relation = validateRequiredTermInVocabularyTermSet("relation_name", dto.getRelationName(), VocabularyConstants.STR_GENE_RELATION_VOCABULARY_TERM_SET);

		SequenceTargetingReagentGeneAssociation association = null;
		if (sqtr != null && gene != null && relation != null) {
			HashMap<String, Object> params = new HashMap<>();
			params.put("sequenceTargetingReagentAssociationSubject.id", sqtr.getId());
			params.put("relation.id", relation.getId());
			params.put("sequenceTargetingReagentGeneAssociationObject.id", gene.getId());

			SearchResponse<SequenceTargetingReagentGeneAssociation> searchResponse = sqtrGeneAssociationDAO.findByParams(params);
			if (searchResponse != null && searchResponse.getResults().size() == 1) {
				association = searchResponse.getSingleResult();
			} else {
				association = new SequenceTargetingReagentGeneAssociation();
				association.setSequenceTargetingReagentAssociationSubject(sqtr);
				association.setRelation(relation);
				association.setSequenceTargetingReagentGeneAssociationObject(gene);
			}

			association = validateEvidenceAssociationDTO(association, dto);
		}

		if (response.hasErrors()) {
			throw new ObjectValidationException(dto, response.errorMessagesString());
		}

		response.setEntity(association);

		return response;
	}
}
