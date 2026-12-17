package org.alliancegenome.curation_api.services.validation.dto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.NucleicAcidLibraryDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ObjectValidationException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.NucleicAcidLibrary;
import org.alliancegenome.curation_api.model.ingest.dto.CrossReferenceDTO;
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.AffectedGenomicModelService;
import org.alliancegenome.curation_api.services.ConstructService;
import org.alliancegenome.curation_api.services.CrossReferenceService;
import org.alliancegenome.curation_api.services.ReferenceService;
import org.alliancegenome.curation_api.services.ontology.AnatomicalTermService;
import org.alliancegenome.curation_api.services.ontology.StageTermService;
import org.alliancegenome.curation_api.services.validation.dto.base.SubmittedObjectDTOValidator;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6944: validates a direct (LinkML) submission of a nucleic-acid library.
 *
 * A library is identified by its data provider plus exactly one of primary external id or MOD internal id
 * (SCRUM-7009), never by its AGRKB curie. Only the data provider and that identifier are required: name and
 * taxon are optional in the LinkML model. Every other slot is optional and replaced on reload, so a slot
 * left out of the file is cleared.
 *
 * No AGRKB curie is minted here: library curies come with SCRUM-7016.
 */
@RequestScoped
public class NucleicAcidLibraryDTOValidator extends SubmittedObjectDTOValidator<NucleicAcidLibrary, NucleicAcidLibraryDTO> {

	public static final String ONE_IDENTIFIER_MESSAGE = "Only one of primary_external_id or mod_internal_id may be given";

	@Inject NucleicAcidLibraryDAO nucleicAcidLibraryDAO;
	@Inject ConstructService constructService;
	@Inject AffectedGenomicModelService affectedGenomicModelService;
	@Inject AnatomicalTermService anatomicalTermService;
	@Inject StageTermService stageTermService;
	@Inject CrossReferenceService crossReferenceService;
	@Inject CrossReferenceDTOValidator crossReferenceDtoValidator;
	@Inject ReferenceService referenceService;

	public ObjectResponse<NucleicAcidLibrary> validateNucleicAcidLibraryDTO(NucleicAcidLibraryDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		response = new ObjectResponse<>();

		boolean hasPrimaryExternalId = StringUtils.isNotBlank(dto.getPrimaryExternalId());
		boolean hasModInternalId = StringUtils.isNotBlank(dto.getModInternalId());
		if (!hasPrimaryExternalId && !hasModInternalId) {
			response.addErrorMessage("primary_external_id", ValidationConstants.REQUIRED_UNLESS_OTHER_FIELD_POPULATED_MESSAGE + " mod_internal_id");
		} else if (hasPrimaryExternalId && hasModInternalId) {
			// setSubmittedObjectIdentifiers would otherwise keep the primary external id and drop the other silently
			response.addErrorMessage("mod_internal_id", ONE_IDENTIFIER_MESSAGE);
		}

		String submittedDataProvider = dto.getDataProviderDto() == null ? null : dto.getDataProviderDto().getSourceOrganizationAbbreviation();
		String loadDataProvider = dataProvider == null ? submittedDataProvider : dataProvider.sourceOrganization;
		if (dataProvider != null && StringUtils.isNotBlank(submittedDataProvider) && !submittedDataProvider.equals(dataProvider.sourceOrganization)) {
			// A library filed under another provider would escape this load's cleanup and fall into the other provider's
			response.addErrorMessage("data_provider_dto", ValidationConstants.INVALID_MESSAGE + " (" + submittedDataProvider + " does not match the load's data provider " + dataProvider.sourceOrganization + ")");
		}

		NucleicAcidLibrary library = null;
		if (!response.hasErrors()) {
			library = findSubmittedLibrary(dto, loadDataProvider);
			if (library != null && library.getDataProvider() != null && loadDataProvider != null && !Objects.equals(library.getDataProvider().getAbbreviation(), loadDataProvider)) {
				response.addErrorMessage("primary_external_id", ValidationConstants.INVALID_MESSAGE + " (" + dto.getPrimaryExternalId() + " is a " + library.getDataProvider().getAbbreviation() + " library)");
			}
		}
		if (library == null) {
			library = new NucleicAcidLibrary();
		}

		// Covers the audit fields, obsolete and internal, the identifiers, the data provider (required) and the notes
		library = validateSubmittedObjectDTO(library, dto, VocabularyConstants.NUCLEIC_ACID_REAGENT_NOTE_TYPES_VOCABULARY_TERM_SET);

		library.setName(handleStringField(dto.getName()));
		library.setTaxon(validateTaxon("taxon_curie", dto.getTaxonCurie()));
		library.setSourceLibraryType(validateTermInVocabulary("source_library_type_name", dto.getSourceLibraryTypeName(), VocabularyConstants.LIBRARY_TYPE_VOCABULARY));
		library.setSourceVector(validateIdentifier(constructService, "source_vector_identifier", dto.getSourceVectorIdentifier()));
		library.setSourceVectorName(handleStringField(dto.getSourceVectorName()));
		library.setSourceVectorType(validateTermInVocabulary("source_vector_type_name", dto.getSourceVectorTypeName(), VocabularyConstants.CLONE_VECTOR_TYPE_VOCABULARY));
		library.setSourceTissue(validateOntologyTerm(anatomicalTermService, "source_tissue_curie", dto.getSourceTissueCurie()));
		library.setSourceStage(validateOntologyTerm(stageTermService, "source_stage_curie", dto.getSourceStageCurie()));
		library.setSourceTissueFreeText(handleStringField(dto.getSourceTissueFreeText()));
		library.setSourceStageFreeText(handleStringField(dto.getSourceStageFreeText()));
		library.setSourceAge(handleStringField(dto.getSourceAge()));
		library.setSourceGeneticBackground(validateIdentifier(affectedGenomicModelService, "source_genetic_background_identifier", dto.getSourceGeneticBackgroundIdentifier()));
		library.setSourceCloningSites(handleStringListField(dto.getSourceCloningSites()));
		library.setReferences(validateOptionalEntities("reference_curies", dto.getReferenceCuries(), referenceService::retrieveFromDbOrLiteratureService));
		library.setCrossReferences(validateCrossReferences(dto, library));

		response.convertWarningMessagesToMap();
		response.convertErrorMessagesToMap();

		if (response.hasErrors()) {
			throw new ObjectValidationException(dto, response.errorMessagesString());
		}

		response.setEntity(nucleicAcidLibraryDAO.persist(library));

		return response;
	}

	/**
	 * The library a submission names: by primary external id, which is unique across providers, otherwise by MOD
	 * internal id within the load's provider. Never by AGRKB curie (SCRUM-7009). With no unique constraint on the
	 * MOD internal id, the oldest of any duplicates is the one updated.
	 */
	private NucleicAcidLibrary findSubmittedLibrary(NucleicAcidLibraryDTO dto, String dataProvider) {
		Map<String, Object> params = new HashMap<>();
		if (StringUtils.isNotBlank(dto.getPrimaryExternalId())) {
			params.put(EntityFieldConstants.PRIMARY_EXTERNAL_ID, dto.getPrimaryExternalId());
		} else if (StringUtils.isNotBlank(dto.getModInternalId()) && StringUtils.isNotBlank(dataProvider)) {
			params.put(EntityFieldConstants.MOD_INTERNAL_ID, dto.getModInternalId());
			params.put(EntityFieldConstants.DATA_PROVIDER, dataProvider);
		} else {
			return null;
		}
		SearchResponse<NucleicAcidLibrary> libraries = nucleicAcidLibraryDAO.findByParams(params);
		if (libraries.getResults() == null) {
			return null;
		}
		return libraries.getResults().stream().min(Comparator.comparing(NucleicAcidLibrary::getId)).orElse(null);
	}

	/** As TransgenicToolDTOValidator.validateCrossReferences: an unchanged xref keeps its row across reloads. */
	private List<CrossReference> validateCrossReferences(NucleicAcidLibraryDTO dto, NucleicAcidLibrary library) {
		List<CrossReference> validatedXrefs = new ArrayList<>();
		if (CollectionUtils.isNotEmpty(dto.getCrossReferenceDtos())) {
			for (CrossReferenceDTO xrefDto : dto.getCrossReferenceDtos()) {
				ObjectResponse<CrossReference> xrefResponse = crossReferenceDtoValidator.validateCrossReferenceDTO(xrefDto, null);
				if (xrefResponse.hasErrors()) {
					response.addErrorMessage("cross_reference_dtos", xrefResponse.errorMessagesString());
					return library.getCrossReferences();
				}
				validatedXrefs.add(xrefResponse.getEntity());
			}
		}

		return crossReferenceService.getUpdatedXrefList(validatedXrefs, library.getCrossReferences());
	}
}
