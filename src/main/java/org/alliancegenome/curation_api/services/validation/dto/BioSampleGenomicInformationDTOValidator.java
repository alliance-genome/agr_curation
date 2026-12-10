package org.alliancegenome.curation_api.services.validation.dto;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.BioSampleGenomicInformation;
import org.alliancegenome.curation_api.model.ingest.dto.BioSampleGenomicInformationDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.AffectedGenomicModelService;
import org.alliancegenome.curation_api.services.AlleleService;
import org.alliancegenome.curation_api.services.validation.dto.base.AuditedObjectDTOValidator;
import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6715: direct-submission validator for BioSampleGenomicInformation, a cascade-owned
 * sub-object (no independent CRUD) currently only reachable from
 * HTPExpressionDatasetSampleAnnotationDTO. Resolves the submitted identifier against Allele first,
 * falling back to AffectedGenomicModel.
 */
@RequestScoped
public class BioSampleGenomicInformationDTOValidator extends AuditedObjectDTOValidator<BioSampleGenomicInformation, BioSampleGenomicInformationDTO> {

	@Inject AlleleService alleleService;
	@Inject AffectedGenomicModelService affectedGenomicModelService;

	public ObjectResponse<BioSampleGenomicInformation> validateBioSampleGenomicInformationDTO(BioSampleGenomicInformationDTO dto, BioSampleGenomicInformation genomicInformation) {
		response = new ObjectResponse<>();

		if (genomicInformation == null) {
			genomicInformation = new BioSampleGenomicInformation();
		}

		genomicInformation = validateAuditedObjectDTO(genomicInformation, dto);

		if (StringUtils.isBlank(dto.getBioSampleText()) && StringUtils.isBlank(dto.getAlleleIdentifier()) && StringUtils.isBlank(dto.getAgmIdentifier())) {
			response.addErrorMessage("biosample_text", ValidationConstants.REQUIRED_UNLESS_OTHER_FIELD_POPULATED_MESSAGE + " allele_identifier or agm_identifier");
		}

		genomicInformation.setBioSampleText(handleStringField(dto.getBioSampleText()));

		if (StringUtils.isNotBlank(dto.getAlleleIdentifier())) {
			Allele allele = alleleService.findByIdentifierString(dto.getAlleleIdentifier());
			if (allele == null) {
				response.addErrorMessage("allele_identifier", ValidationConstants.INVALID_MESSAGE + " (" + dto.getAlleleIdentifier() + ")");
			} else {
				genomicInformation.setBioSampleAllele(allele);
			}
		} else {
			genomicInformation.setBioSampleAllele(null);
		}

		if (StringUtils.isNotBlank(dto.getAgmIdentifier())) {
			AffectedGenomicModel agm = affectedGenomicModelService.findByIdentifierString(dto.getAgmIdentifier());
			if (agm == null) {
				response.addErrorMessage("agm_identifier", ValidationConstants.INVALID_MESSAGE + " (" + dto.getAgmIdentifier() + ")");
			} else {
				genomicInformation.setBioSampleAgm(agm);
				// SCRUM-7071: biosample_agm_type_name is optional. When it's omitted (e.g. ZFIN's
				// samples, which carry only agm_identifier) the type comes from the AGM's own subtype,
				// a term from the same agm_subtype vocabulary.
				if (StringUtils.isNotBlank(dto.getBioSampleAgmTypeName())) {
					genomicInformation.setBioSampleAgmType(validateTermInVocabulary("biosample_agm_type_name", dto.getBioSampleAgmTypeName(), VocabularyConstants.AGM_SUBTYPE_VOCABULARY));
				} else {
					genomicInformation.setBioSampleAgmType(agm.getSubtype());
				}
			}
		} else {
			genomicInformation.setBioSampleAgm(null);
			genomicInformation.setBioSampleAgmType(null);
		}

		response.setEntity(genomicInformation);
		return response;
	}

}
