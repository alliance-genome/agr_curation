package org.alliancegenome.curation_api.services.validation.dto;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.dao.CrossReferenceDAO;
import org.alliancegenome.curation_api.dao.ExternalDataBaseEntityDAO;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.ExternalDataBaseEntity;
import org.alliancegenome.curation_api.model.ingest.dto.ExternalDataBaseEntityDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.CrossReferenceService;
import org.alliancegenome.curation_api.services.ExternalDataBaseEntityService;
import org.alliancegenome.curation_api.services.validation.dto.base.AuditedObjectDTOValidator;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * SCRUM-6714: direct-submission validator for ExternalDataBaseEntity. Cross references are
 * revalidated each time via the shared CrossReferenceDTOValidator, reusing the rows an unchanged
 * cross reference already has.
 */
@RequestScoped
public class ExternalDataBaseEntityDTOValidator extends AuditedObjectDTOValidator<ExternalDataBaseEntity, ExternalDataBaseEntityDTO> {

	@Inject ExternalDataBaseEntityDAO externalDataBaseEntityDAO;
	@Inject ExternalDataBaseEntityService externalDataBaseEntityService;
	@Inject CrossReferenceDTOValidator crossReferenceDtoValidator;
	@Inject CrossReferenceDAO crossReferenceDAO;
	@Inject CrossReferenceService crossReferenceService;

	@Transactional
	public ObjectResponse<ExternalDataBaseEntity> validateExternalDataBaseEntityDTO(ExternalDataBaseEntityDTO dto) {
		response = new ObjectResponse<>();

		if (StringUtils.isBlank(dto.getCurie())) {
			response.addErrorMessage("curie", ValidationConstants.REQUIRED_MESSAGE);
			return response;
		}

		ExternalDataBaseEntity entity = externalDataBaseEntityService.findByCurie(dto.getCurie());
		if (entity == null) {
			entity = new ExternalDataBaseEntity();
			entity.setCurie(dto.getCurie());
		}

		entity = validateAuditedObjectDTO(entity, dto);

		entity.setSecondaryIdentifiers(handleStringListField(dto.getSecondaryIdentifiers()));

		// SCRUM-6823: cross references this entity holds now but the submission no longer has are deleted
		// once the entity is saved; neither field is orphanRemoval, so otherwise they'd be left orphaned.
		Set<Long> staleXrefIds = new HashSet<>();
		if (entity.getCrossReferences() != null) {
			entity.getCrossReferences().forEach(xref -> staleXrefIds.add(xref.getId()));
		}

		if (dto.getPreferredCrossReferenceDto() != null) {
			ObjectResponse<CrossReference> xrefResponse = crossReferenceDtoValidator.validateCrossReferenceDTO(dto.getPreferredCrossReferenceDto(), entity.getPreferredCrossReference());
			if (xrefResponse.hasErrors()) {
				response.addErrorMessage("preferred_cross_reference_dto", xrefResponse.errorMessagesString());
			} else {
				// crossReferences/preferredCrossReference aren't cascade-PERSIST, so a brand new
				// CrossReference needs persisting explicitly before it's assigned - otherwise
				// Hibernate rejects it as an unsaved transient reference at flush time.
				entity.setPreferredCrossReference(crossReferenceDAO.persist(xrefResponse.getEntity()));
			}
		} else {
			if (entity.getPreferredCrossReference() != null) {
				staleXrefIds.add(entity.getPreferredCrossReference().getId());
			}
			entity.setPreferredCrossReference(null);
		}

		List<CrossReference> validatedXrefs = new ArrayList<>();
		if (CollectionUtils.isNotEmpty(dto.getCrossReferenceDtos())) {
			for (int ix = 0; ix < dto.getCrossReferenceDtos().size(); ix++) {
				ObjectResponse<CrossReference> xrefResponse = crossReferenceDtoValidator.validateCrossReferenceDTO(dto.getCrossReferenceDtos().get(ix), null);
				if (xrefResponse.hasErrors()) {
					response.addErrorMessage("cross_reference_dtos", xrefResponse.errorMessagesString());
				} else {
					validatedXrefs.add(xrefResponse.getEntity());
				}
			}
		}
		// Reuses the row an existing cross reference with the same curie and page already has, and persists
		// only the new ones, so reloading an unchanged entity doesn't replace its cross references.
		List<CrossReference> crossReferences = crossReferenceService.getUpdatedXrefList(validatedXrefs, entity.getCrossReferences());
		entity.setCrossReferences(crossReferences.isEmpty() ? null : crossReferences);

		if (response.hasErrors()) {
			return response;
		}

		response.setEntity(externalDataBaseEntityDAO.persist(entity));

		crossReferences.forEach(xref -> staleXrefIds.remove(xref.getId()));
		if (entity.getPreferredCrossReference() != null) {
			staleXrefIds.remove(entity.getPreferredCrossReference().getId());
		}
		for (Long staleXrefId : staleXrefIds) {
			crossReferenceDAO.remove(staleXrefId);
		}

		return response;
	}

}
