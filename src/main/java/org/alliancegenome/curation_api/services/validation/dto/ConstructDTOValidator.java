package org.alliancegenome.curation_api.services.validation.dto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.dao.ConstructDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ObjectValidationException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.Construct;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructComponentSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructFullNameSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.ingest.dto.ConstructDTO;
import org.alliancegenome.curation_api.model.ingest.dto.slotAnnotions.ConstructComponentSlotAnnotationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.slotAnnotions.NameSlotAnnotationDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.CurieMintService;
import org.alliancegenome.curation_api.services.ReferenceService;
import org.alliancegenome.curation_api.services.helpers.ConstructUniqueIdHelper;
import org.alliancegenome.curation_api.services.helpers.SlotAnnotationIdentityHelper;
import org.alliancegenome.curation_api.services.helpers.UniqueIdentifierHelper;
import org.alliancegenome.curation_api.services.validation.dto.slotAnnotations.ConstructComponentSlotAnnotationDTOValidator;
import org.alliancegenome.curation_api.services.validation.dto.slotAnnotations.ConstructFullNameSlotAnnotationDTOValidator;
import org.alliancegenome.curation_api.services.validation.dto.slotAnnotations.ConstructSymbolSlotAnnotationDTOValidator;
import org.alliancegenome.curation_api.services.validation.dto.slotAnnotations.ConstructSynonymSlotAnnotationDTOValidator;
import org.apache.commons.collections.CollectionUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class ConstructDTOValidator extends ReagentDTOValidator<Construct, ConstructDTO> {

	static final String NOT_SUPPORTED_YET_MESSAGE = ValidationConstants.UNSUPPORTED_MESSAGE + " - not supported by the construct load yet";

	@Inject
	ConstructSymbolSlotAnnotationDTOValidator constructSymbolDtoValidator;
	@Inject
	ConstructFullNameSlotAnnotationDTOValidator constructFullNameDtoValidator;
	@Inject
	ConstructSynonymSlotAnnotationDTOValidator constructSynonymDtoValidator;
	@Inject
	ConstructDAO constructDAO;
	@Inject
	ConstructComponentSlotAnnotationDTOValidator constructComponentDtoValidator;
	@Inject
	SlotAnnotationIdentityHelper identityHelper;
	@Inject
	ReferenceService referenceService;
	@Inject
	CurieMintService curieMintService;

	@Transactional
	public ObjectResponse<Construct> validateConstructDTO(ConstructDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {

		response = new ObjectResponse<Construct>();

		Construct construct = new Construct();

		String uniqueId = ConstructUniqueIdHelper.getConstructUniqueId(dto);
		String constructId = UniqueIdentifierHelper.setSubmittedObjectIdentifiers(dto, construct, uniqueId);
		String identifyingField = UniqueIdentifierHelper.getIdentifyingField(dto);

		boolean existing = false;

		SearchResponse<Construct> resp = constructDAO.findByField(identifyingField, constructId);
		if (resp != null) {
			Construct dbConstruct = resp.getSingleResult();
			if (dbConstruct != null) {
				construct = dbConstruct;
				existing = true;
			}
		}

		construct.setUniqueId(uniqueId);
		UniqueIdentifierHelper.setObsoleteAndInternal(dto, construct);

		construct = validateReagentDTO(construct, dto, null);

		List<Reference> refs = validateOptionalEntities("reference_curies", dto.getReferenceCuries(), referenceService::retrieveFromDbOrLiteratureService);

		construct.setReferences(refs);

		ConstructSymbolSlotAnnotation symbol = validateConstructSymbol(construct, dto);
		construct.setConstructSymbol(symbol);

		ConstructFullNameSlotAnnotation fullName = validateConstructFullName(construct, dto);
		construct.setConstructFullName(fullName);

		List<ConstructSynonymSlotAnnotation> synonyms = validateConstructSynonyms(construct, dto);
		if (construct.getConstructSynonyms() != null) {
			construct.getConstructSynonyms().clear();
		}
		if (synonyms != null) {
			if (construct.getConstructSynonyms() == null) {
				construct.setConstructSynonyms(new ArrayList<>());
			}
			construct.getConstructSynonyms().addAll(synonyms);
		}

		List<ConstructComponentSlotAnnotation> components = validateConstructComponents(construct, dto);
		if (construct.getConstructComponents() != null) {
			construct.getConstructComponents().clear();
		}
		if (components != null) {
			if (construct.getConstructComponents() == null) {
				construct.setConstructComponents(new ArrayList<>());
			}
			construct.getConstructComponents().addAll(components);
		}

		rejectUnsupportedSlots(dto);

		response.convertWarningMessagesToMap();
		response.convertErrorMessagesToMap();

		if (response.hasErrors()) {
			throw new ObjectValidationException(dto, response.errorMessagesString());
		}

		// SCRUM-6536: mint an AGRKB curie for a construct that has none, in this transaction. Nothing in
		// the DTO field-copy chain assigns curie, so a re-load of a construct that already has one is a
		// no-op and its AGRKB id stays stable; one loaded before minting was wired in gets its curie here.
		curieMintService.mintCurieIfAbsent(construct);

		if (!existing) {
			construct = constructDAO.persist(construct);
		}

		response.setEntity(construct);
		
		return response;
	}

	/**
	 * Fails a record that fills a LinkML 2.21.0 construct slot the curation database cannot store yet, so its
	 * sequences or progenitor clones are not lost on a load that would otherwise succeed.
	 */
	private void rejectUnsupportedSlots(ConstructDTO dto) {
		if (CollectionUtils.isNotEmpty(dto.getConstructSequenceDtos())) {
			response.addErrorMessage("construct_sequence_dtos", NOT_SUPPORTED_YET_MESSAGE);
		}
		if (CollectionUtils.isNotEmpty(dto.getConstructProgenitorCloneIdentifiers())) {
			response.addErrorMessage("construct_progenitor_clone_identifiers", NOT_SUPPORTED_YET_MESSAGE);
		}
	}

	private ConstructSymbolSlotAnnotation validateConstructSymbol(Construct construct, ConstructDTO dto) {
		String field = "construct_symbol_dto";

		if (dto.getConstructSymbolDto() == null) {
			response.addErrorMessage(field, ValidationConstants.REQUIRED_MESSAGE);
			return null;
		}

		ObjectResponse<ConstructSymbolSlotAnnotation> symbolResponse = constructSymbolDtoValidator.validateConstructSymbolSlotAnnotationDTO(construct.getConstructSymbol(), dto.getConstructSymbolDto());
		if (symbolResponse.hasErrors()) {
			response.addErrorMessage(field, symbolResponse.errorMessagesString());
			response.addErrorMessages(field, symbolResponse.getErrorMessages());
			return null;
		}

		if (symbolResponse.hasWarnings()) {
			response.addWarningMessage(field, symbolResponse.warningMessagesString());
			response.addWarningMessages(field, symbolResponse.getWarningMessages());
		}

		ConstructSymbolSlotAnnotation symbol = symbolResponse.getEntity();
		symbol.setSingleConstruct(construct);

		return symbol;
	}

	private ConstructFullNameSlotAnnotation validateConstructFullName(Construct construct, ConstructDTO dto) {
		if (dto.getConstructFullNameDto() == null) {
			return null;
		}

		String field = "construct_full_name_dto";

		ObjectResponse<ConstructFullNameSlotAnnotation> nameResponse = constructFullNameDtoValidator.validateConstructFullNameSlotAnnotationDTO(construct.getConstructFullName(), dto.getConstructFullNameDto());
		if (nameResponse.hasErrors()) {
			response.addErrorMessage(field, nameResponse.errorMessagesString());
			response.addErrorMessages(field, nameResponse.getErrorMessages());
			return null;
		}

		if (nameResponse.hasWarnings()) {
			response.addWarningMessage(field, nameResponse.warningMessagesString());
			response.addWarningMessages(field, nameResponse.getWarningMessages());
		}

		ConstructFullNameSlotAnnotation fullName = nameResponse.getEntity();
		fullName.setSingleConstruct(construct);

		return fullName;
	}

	private List<ConstructSynonymSlotAnnotation> validateConstructSynonyms(Construct construct, ConstructDTO dto) {
		String field = "construct_synonym_dtos";

		Map<String, ConstructSynonymSlotAnnotation> existingSynonyms = new HashMap<>();
		if (CollectionUtils.isNotEmpty(construct.getConstructSynonyms())) {
			for (ConstructSynonymSlotAnnotation existingSynonym : construct.getConstructSynonyms()) {
				existingSynonyms.put(SlotAnnotationIdentityHelper.nameSlotAnnotationIdentity(existingSynonym), existingSynonym);
			}
		}

		List<ConstructSynonymSlotAnnotation> validatedSynonyms = new ArrayList<ConstructSynonymSlotAnnotation>();
		Boolean allValid = true;
		if (CollectionUtils.isNotEmpty(dto.getConstructSynonymDtos())) {
			for (int ix = 0; ix < dto.getConstructSynonymDtos().size(); ix++) {
				NameSlotAnnotationDTO synDto = dto.getConstructSynonymDtos().get(ix);
				ConstructSynonymSlotAnnotation syn = existingSynonyms.remove(identityHelper.nameSlotAnnotationDtoIdentity(synDto));
				ObjectResponse<ConstructSynonymSlotAnnotation> synResponse = constructSynonymDtoValidator.validateConstructSynonymSlotAnnotationDTO(syn, synDto);
				if (synResponse.hasErrors()) {
					allValid = false;
					response.addErrorMessages(field, ix, synResponse.getErrorMessages());
				} else {
					syn = synResponse.getEntity();
					syn.setSingleConstruct(construct);
					validatedSynonyms.add(syn);
				}
				if (synResponse.hasWarnings()) {
					response.addWarningMessages(field, ix, synResponse.getWarningMessages());
				}
			}
		}

		if (!allValid) {
			response.convertMapToErrorMessages(field);
			return null;
		}

		response.convertMapToWarningMessages(field);

		if (CollectionUtils.isEmpty(validatedSynonyms)) {
			return null;
		}

		return validatedSynonyms;
	}

	private List<ConstructComponentSlotAnnotation> validateConstructComponents(Construct construct, ConstructDTO dto) {
		String field = "construct_component_dtos";

		Map<String, ConstructComponentSlotAnnotation> existingComponents = new HashMap<>();
		if (CollectionUtils.isNotEmpty(construct.getConstructComponents())) {
			for (ConstructComponentSlotAnnotation existingComponent : construct.getConstructComponents()) {
				existingComponents.put(SlotAnnotationIdentityHelper.constructComponentIdentity(existingComponent), existingComponent);
			}
		}

		List<ConstructComponentSlotAnnotation> validatedComponents = new ArrayList<ConstructComponentSlotAnnotation>();
		Boolean allValid = true;
		if (CollectionUtils.isNotEmpty(dto.getConstructComponentDtos())) {
			for (int ix = 0; ix < dto.getConstructComponentDtos().size(); ix++) {
				ConstructComponentSlotAnnotationDTO compDto = dto.getConstructComponentDtos().get(ix);
				ConstructComponentSlotAnnotation comp = existingComponents.remove(identityHelper.constructComponentDtoIdentity(compDto));
				ObjectResponse<ConstructComponentSlotAnnotation> compResponse = constructComponentDtoValidator.validateConstructComponentSlotAnnotationDTO(comp, compDto);
				if (compResponse.hasErrors()) {
					allValid = false;
					response.addErrorMessages(field, ix, compResponse.getErrorMessages());
				} else {
					comp = compResponse.getEntity();
					comp.setSingleConstruct(construct);
					validatedComponents.add(comp);
				}
				if (compResponse.hasWarnings()) {
					response.addWarningMessages(field, ix, compResponse.getWarningMessages());
				}
			}
		}

		if (!allValid) {
			response.convertMapToErrorMessages(field);
			return null;
		}

		response.convertMapToWarningMessages(field);

		if (CollectionUtils.isEmpty(validatedComponents)) {
			return null;
		}

		return validatedComponents;
	}
}
