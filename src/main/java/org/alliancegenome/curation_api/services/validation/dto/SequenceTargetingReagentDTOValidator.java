package org.alliancegenome.curation_api.services.validation.dto;

import java.util.List;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.SequenceTargetingReagentDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ObjectValidationException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.model.ingest.dto.SequenceTargetingReagentDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.CurieMintService;
import org.alliancegenome.curation_api.services.ReferenceService;
import org.alliancegenome.curation_api.services.ontology.SoTermService;
import org.alliancegenome.curation_api.services.validation.dto.base.GenomicEntityDTOValidator;
import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6713: validates a direct (LinkML) submission of a sequence targeting reagent.
 *
 * An STR is matched by primary external id, the identifier the FMS load stored too, so records first
 * loaded from the FMS are updated in place and keep their AGRKB curie. The targeted genes
 * (str_gene_association_ingest_set) are left untouched here; nothing loads that set yet.
 */
@RequestScoped
public class SequenceTargetingReagentDTOValidator extends GenomicEntityDTOValidator<SequenceTargetingReagent, SequenceTargetingReagentDTO> {

	@Inject SequenceTargetingReagentDAO sqtrDAO;
	@Inject ReferenceService referenceService;
	@Inject SoTermService soTermService;
	@Inject CurieMintService curieMintService;

	public ObjectResponse<SequenceTargetingReagent> validateSequenceTargetingReagentDTO(SequenceTargetingReagentDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		response = new ObjectResponse<>();

		SequenceTargetingReagent sqtr = findDatabaseObject(sqtrDAO, "primaryExternalId", "primary_external_id", dto.getPrimaryExternalId());
		if (sqtr == null) {
			sqtr = new SequenceTargetingReagent();
		}

		sqtr = validateGenomicEntityDTO(sqtr, dto, dataProvider, VocabularyConstants.STR_NOTE_TYPES_VOCABULARY_TERM_SET);

		if (StringUtils.isBlank(dto.getName())) {
			response.addErrorMessage("name", ValidationConstants.REQUIRED_MESSAGE);
		} else {
			sqtr.setName(dto.getName());
		}

		sqtr.setStrType(validateStrType(dto));

		List<Reference> references = validateOptionalEntities("reference_curies", dto.getReferenceCuries(), referenceService::retrieveFromDbOrLiteratureService);
		sqtr.setReferences(references);

		sqtr.setSynonyms(handleStringListField(dto.getSynonyms()));
		sqtr.setSecondaryIdentifiers(handleStringListField(dto.getSecondaryIdentifiers()));

		response.convertWarningMessagesToMap();
		response.convertErrorMessagesToMap();

		if (response.hasErrors()) {
			throw new ObjectValidationException(dto, response.errorMessagesString());
		}

		// Nothing above assigns the curie, so a reload of an STR that has one keeps it; a new STR gets
		// one here, in this transaction.
		curieMintService.mintCurieIfAbsent(sqtr);
		response.setEntity(sqtrDAO.persist(sqtr));

		return response;
	}

	/** Unlike the shared ontology term lookup, which accepts obsolete terms, an obsolete STR type fails the record. */
	private SOTerm validateStrType(SequenceTargetingReagentDTO dto) {
		SOTerm strType = validateOntologyTerm(soTermService, "str_type_curie", dto.getStrTypeCurie());
		if (strType != null && Boolean.TRUE.equals(strType.getObsolete())) {
			response.addErrorMessage("str_type_curie", ValidationConstants.OBSOLETE_MESSAGE + " (" + dto.getStrTypeCurie() + ")");
			return null;
		}
		return strType;
	}
}
