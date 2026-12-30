package org.alliancegenome.curation_api.services;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.dao.AffectedGenomicModelDAO;
import org.alliancegenome.curation_api.dao.NucleicAcidLibraryDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.document.es.ModelSearchResultDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.ingest.dto.AffectedGenomicModelDTO;
import org.alliancegenome.curation_api.response.ObjectListResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.associations.ConstructGenomicEntityAssociationService;
import org.alliancegenome.curation_api.services.base.SubmittedObjectCrudService;
import org.alliancegenome.curation_api.services.helpers.AssociationListHelper;
import org.alliancegenome.curation_api.services.helpers.SearchResultDocumentHelper;
import org.alliancegenome.curation_api.services.helpers.SubResourceListHelper;
import org.alliancegenome.curation_api.services.validation.AffectedGenomicModelValidator;
import org.alliancegenome.curation_api.services.validation.dto.AffectedGenomicModelDTOValidator;
import org.apache.commons.collections.CollectionUtils;

import io.quarkus.logging.Log;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class AffectedGenomicModelService extends SubmittedObjectCrudService<AffectedGenomicModel, AffectedGenomicModelDTO, AffectedGenomicModelDAO> {

	@Inject AffectedGenomicModelDAO agmDAO;
	@Inject NucleicAcidLibraryDAO nucleicAcidLibraryDAO;
	@Inject AffectedGenomicModelValidator agmValidator;
	@Inject AffectedGenomicModelDTOValidator agmDtoValidator;
	@Inject DiseaseAnnotationService diseaseAnnotationService;
	@Inject PhenotypeAnnotationService phenotypeAnnotationService;
	@Inject PersonService personService;
	@Inject ConstructGenomicEntityAssociationService constructGenomicEntityAssociationService;
	@Inject NoteService noteService;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(agmDAO);
	}

	@Override
	@Transactional
	public ObjectResponse<AffectedGenomicModel> update(AffectedGenomicModel uiEntity) {
		AffectedGenomicModel dbEntity = agmValidator.validateAffectedGenomicModelUpdate(uiEntity, true);
		return new ObjectResponse<>(dbEntity);
	}

	/**
	 * Updates an AGM from its detail page, leaving its synonyms, secondary IDs and STR associations as they are stored.
	 *
	 * @param uiEntity the submitted AGM
	 * @return the updated AGM
	 */
	@Transactional
	public ObjectResponse<AffectedGenomicModel> updateDetail(AffectedGenomicModel uiEntity) {
		AffectedGenomicModel dbEntity = agmValidator.validateAffectedGenomicModelUpdate(uiEntity, false);
		return new ObjectResponse<>(dbEntity);
	}

	/**
	 * The AGM's synonyms.
	 *
	 * @param id the AGM
	 * @return the synonyms
	 */
	public ObjectListResponse<AgmSynonymSlotAnnotation> getSynonyms(Long id) {
		return SubResourceListHelper.listResponse(findAgmOrThrow(id).getAgmSynonyms());
	}

	/**
	 * Replaces the AGM's synonyms with the submitted list: an entry with an id updates that synonym, one without creates
	 * one, and synonyms the list omits are deleted.
	 *
	 * @param id the AGM
	 * @param synonyms the submitted synonyms
	 * @return the AGM's synonyms
	 */
	@Transactional
	public ObjectListResponse<AgmSynonymSlotAnnotation> updateSynonyms(Long id, List<AgmSynonymSlotAnnotation> synonyms) {
		AffectedGenomicModel agm = findAgmOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(agm, agmValidator.validateSynonymReplacement(agm, synonyms), AffectedGenomicModel::getAgmSynonyms, AffectedGenomicModel::setAgmSynonyms);
	}

	/**
	 * The AGM's secondary IDs.
	 *
	 * @param id the AGM
	 * @return the secondary IDs
	 */
	public ObjectListResponse<AgmSecondaryIdSlotAnnotation> getSecondaryIds(Long id) {
		return SubResourceListHelper.listResponse(findAgmOrThrow(id).getAgmSecondaryIds());
	}

	/**
	 * Replaces the AGM's secondary IDs with the submitted list: an entry with an id updates that secondary ID, one
	 * without creates one, and secondary IDs the list omits are deleted.
	 *
	 * @param id the AGM
	 * @param secondaryIds the submitted secondary IDs
	 * @return the AGM's secondary IDs
	 */
	@Transactional
	public ObjectListResponse<AgmSecondaryIdSlotAnnotation> updateSecondaryIds(Long id, List<AgmSecondaryIdSlotAnnotation> secondaryIds) {
		AffectedGenomicModel agm = findAgmOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(agm, agmValidator.validateSecondaryIdReplacement(agm, secondaryIds), AffectedGenomicModel::getAgmSecondaryIds, AffectedGenomicModel::setAgmSecondaryIds);
	}

	/**
	 * The AGM's STR associations.
	 *
	 * @param id the AGM
	 * @return the associations
	 */
	public ObjectListResponse<AgmSequenceTargetingReagentAssociation> getStrAssociations(Long id) {
		return SubResourceListHelper.listResponse(findAgmOrThrow(id).getAgmSequenceTargetingReagentAssociations());
	}

	/**
	 * Replaces the AGM's STR associations with the submitted list: an entry with an id updates that row, one without
	 * creates one, and rows the list omits are deleted.
	 *
	 * @param id the AGM
	 * @param associations the submitted associations
	 */
	@Transactional
	public void replaceStrAssociations(Long id, List<AgmSequenceTargetingReagentAssociation> associations) {
		AffectedGenomicModel agm = findAgmOrThrow(id);
		List<AgmSequenceTargetingReagentAssociation> validated = agmValidator.validateStrAssociationReplacement(agm, associations);
		AssociationListHelper.replace(agm, validated, AffectedGenomicModel::getAgmSequenceTargetingReagentAssociations, AffectedGenomicModel::setAgmSequenceTargetingReagentAssociations,
			AgmSequenceTargetingReagentAssociation::getAgmSequenceTargetingReagentAssociationObject, SequenceTargetingReagent::getAgmSequenceTargetingReagentAssociations);
	}

	private AffectedGenomicModel findAgmOrThrow(Long id) {
		AffectedGenomicModel agm = agmDAO.find(id);
		if (agm == null) {
			ObjectResponse<AffectedGenomicModel> response = new ObjectResponse<>();
			response.addErrorMessage("id", ValidationConstants.INVALID_MESSAGE);
			throw new ApiErrorException(response);
		}
		return agm;
	}

	@Override
	@Transactional
	public ObjectResponse<AffectedGenomicModel> create(AffectedGenomicModel uiEntity) {
		AffectedGenomicModel dbEntity = agmValidator.validateAffectedGenomicModelCreate(uiEntity);
		return new ObjectResponse<>(dbEntity);
	}

	@Override
	@Transactional
	public ObjectResponse<AffectedGenomicModel> upsert(AffectedGenomicModelDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		return agmDtoValidator.validateAffectedGenomicModelDTO(dto, dataProvider);
	}

	@Override
	@Transactional
	public ObjectResponse<AffectedGenomicModel> deleteById(Long id) {
		deprecateOrDelete(id, true, "AGM DELETE API call", false);
		ObjectResponse<AffectedGenomicModel> ret = new ObjectResponse<>();
		return ret;
	}

	@Override
	@Transactional
	public AffectedGenomicModel deprecateOrDelete(Long id, Boolean throwApiError, String requestSource, Boolean forceDeprecate) {
		AffectedGenomicModel agm = agmDAO.find(id);
		List<String> deprecationReasons = new ArrayList<>();
		if (agm != null) {
			if (forceDeprecate) {
				deprecationReasons.add(ValidationConstants.DEPRECATION_INSTEAD_OF_DELETION_REASON);
			}
			if (agmDAO.hasReferencingDiseaseAnnotations(id)) {
				deprecationReasons.add("AGM is referenced by disease annotation(s)");
			}
			if (agmDAO.hasReferencingPhenotypeAnnotations(id)) {
				deprecationReasons.add("AGM is referenced by phenotype annotation(s)");
			}
			if (agmDAO.hasReferencingHTPExpressionDatasetSampleAnnotation(id)) {
				deprecationReasons.add("AGM is referenced by HTP expression dataset annotation(s)");
			}
			if (CollectionUtils.isNotEmpty(agm.getConstructGenomicEntityAssociations())) {
				deprecationReasons.add("AGM has construct association(s)");
			}
			if (CollectionUtils.isNotEmpty(agm.getAgmSequenceTargetingReagentAssociations())) {
				deprecationReasons.add("AGM has STR association(s)");
			}
			if (CollectionUtils.isNotEmpty(agm.getComponents())) {
				deprecationReasons.add("AGM has allele association(s)");
			}
			if (CollectionUtils.isNotEmpty(agm.getParentalPopulations())) {
				deprecationReasons.add("AGM has AGM association(s)");
			}
			if (isLibraryGeneticBackground(id)) {
				deprecationReasons.add("AGM is the genetic background of nucleic acid library(ies)");
			}
			if (CollectionUtils.isNotEmpty(deprecationReasons)) {
				if (!agm.getObsolete()) {
					agm.setUpdatedBy(personService.fetchByUniqueIdOrCreate(requestSource));
					agm.setDateUpdated(OffsetDateTime.now());
					agm.setObsolete(true);
					
					Note deprecationNote = noteService.createDeprecationNote(agm.getIdentifier(), requestSource, deprecationReasons);
					if (agm.getRelatedNotes() == null) {
						agm.setRelatedNotes(new ArrayList<>());
					}
					agm.getRelatedNotes().add(deprecationNote);
					
					return agmDAO.persist(agm);
				} else {
					return agm;
				}
			} else {
				agmDAO.remove(id);
			}
		} else {
			String errorMessage = "Could not find AGM with id: " + id;
			if (throwApiError) {
				ObjectResponse<AffectedGenomicModel> response = new ObjectResponse<>();
				response.addErrorMessage("id", errorMessage);
				throw new ApiErrorException(response);
			}
			Log.error(errorMessage);
		}
		return null;
	}

	/** SCRUM-6944: NucleicAcidLibrary.sourceGeneticBackground. */
	private boolean isLibraryGeneticBackground(Long agmId) {
		Map<String, Object> params = new HashMap<>();
		params.put("sourceGeneticBackground.id", agmId);
		return CollectionUtils.isNotEmpty(nucleicAcidLibraryDAO.findIdsByParams(params));
	}

	@Override
	@Transactional
	public ObjectResponse<AffectedGenomicModel> deleteByIdentifier(String identifierString) {
		AffectedGenomicModel agm = findByIdentifierString(identifierString);
		if (agm == null) {
			ObjectResponse<AffectedGenomicModel> response = new ObjectResponse<>();
			response.setErrorMessage("Could not find AGM with identifier: " + identifierString);
			throw new ApiErrorException(response);
		}

		List<String> referencingReasons = new ArrayList<>();
		if (agmDAO.hasReferencingDiseaseAnnotations(agm.getId())) {
			referencingReasons.add("AGM is referenced by disease annotation(s)");
		}
		if (agmDAO.hasReferencingPhenotypeAnnotations(agm.getId())) {
			referencingReasons.add("AGM is referenced by phenotype annotation(s)");
		}
		if (agmDAO.hasReferencingHTPExpressionDatasetSampleAnnotation(agm.getId())) {
			referencingReasons.add("AGM is referenced by HTP expression dataset annotation(s)");
		}
		if (CollectionUtils.isNotEmpty(agm.getConstructGenomicEntityAssociations())) {
			referencingReasons.add("AGM has construct association(s)");
		}
		if (CollectionUtils.isNotEmpty(agm.getAgmSequenceTargetingReagentAssociations())) {
			referencingReasons.add("AGM has STR association(s)");
		}
		if (CollectionUtils.isNotEmpty(agm.getComponents())) {
			referencingReasons.add("AGM has allele association(s)");
		}
		if (CollectionUtils.isNotEmpty(agm.getParentalPopulations())) {
			referencingReasons.add("AGM has AGM association(s)");
		}
		if (isLibraryGeneticBackground(agm.getId())) {
			referencingReasons.add("AGM is the genetic background of nucleic acid library(ies)");
		}
		if (CollectionUtils.isNotEmpty(referencingReasons)) {
			ObjectResponse<AffectedGenomicModel> response = new ObjectResponse<>();
			response.setErrorMessage("AGM " + agm.getIdentifier() + " is in use and cannot be deleted: " + String.join("; ", referencingReasons));
			throw new ApiErrorException(response);
		}

		agmDAO.remove(agm.getId());
		return new ObjectResponse<>(agm);
	}

	public List<Long> getAllIds() {
		return agmDAO.getAllIds();
	}

	public List<AffectedGenomicModel> findByIds(List<Long> ids) {
		return agmDAO.findByIds(ids);
	}

	public SearchResponse<ModelSearchResultDocument> findAgmsForSummaryByIds(List<Long> ids) {
		SearchResponse<ModelSearchResultDocument> response = new SearchResponse<>();
		if (CollectionUtils.isEmpty(ids)) {
			response.setTotalResults(0L);
			return response;
		}
		Map<Long, ModelSearchResultDocument> docMap = agmDAO.findAgmSummaryDocumentsByIds(ids);
		if (!docMap.isEmpty()) {
			addRelatedData(docMap, ids);
		}
		response.setResults(new ArrayList<>(docMap.values()));
		response.setTotalResults((long) docMap.size());
		return response;
	}

	/**
	 * Builds the related data links of each model. Each count is the number of target search-result documents whose
	 * modelIds hold this model's primaryExternalId: gene modelIds, allele modelIds and disease modelIds.
	 */
	private void addRelatedData(Map<Long, ModelSearchResultDocument> docMap, List<Long> ids) {
		Map<Long, Long> geneCounts = agmDAO.getAgmGeneCounts(ids);
		Map<Long, Long> alleleCounts = agmDAO.getAgmAlleleCounts(ids);
		Map<Long, Long> diseaseCounts = agmDAO.getAgmDiseaseCounts(ids);
		for (Map.Entry<Long, ModelSearchResultDocument> entry : docMap.entrySet()) {
			ModelSearchResultDocument doc = entry.getValue();
			String sourceName = doc.getPrimaryKey();
			List<RelatedDataLink> links = new ArrayList<>();
			SearchResultDocumentHelper.addRelatedDataLink(links, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, sourceName, geneCounts.get(entry.getKey()));
			SearchResultDocumentHelper.addRelatedDataLink(links, SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, sourceName, alleleCounts.get(entry.getKey()));
			SearchResultDocumentHelper.addRelatedDataLink(links, SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, sourceName, diseaseCounts.get(entry.getKey()));
			doc.setRelatedData(links);
		}
	}

	public List<Long> getIdsByDataProvider(String dataProvider) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.DATA_PROVIDER, dataProvider);
		List<Long> ids = agmDAO.findIdsByParams(params);
		ids.removeIf(Objects::isNull);
		return ids;
	}

}
