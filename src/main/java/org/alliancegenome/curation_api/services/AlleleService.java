package org.alliancegenome.curation_api.services;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.AlleleDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.interfaces.base.BasePopularityInterface;
import org.alliancegenome.curation_api.model.document.es.AlleleSummaryDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.associations.AlleleGeneAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AlleleFunctionalImpactSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AlleleInheritanceModeSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AlleleMutationTypeSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AlleleNomenclatureEventSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AlleleSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AlleleSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.ingest.dto.AlleleDTO;
import org.alliancegenome.curation_api.response.ObjectListResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.base.SubmittedObjectCrudService;
import org.alliancegenome.curation_api.services.helpers.SearchResultDocumentHelper;
import org.alliancegenome.curation_api.services.helpers.SubResourceListHelper;
import org.alliancegenome.curation_api.services.validation.AlleleValidator;
import org.alliancegenome.curation_api.services.validation.dto.AlleleDTOValidator;
import org.apache.commons.collections.CollectionUtils;
import org.hibernate.Hibernate;

import io.quarkus.logging.Log;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class AlleleService extends SubmittedObjectCrudService<Allele, AlleleDTO, AlleleDAO> implements BasePopularityInterface {

	@Inject
	AlleleDAO alleleDAO;
	@Inject
	AlleleValidator alleleValidator;
	@Inject
	AlleleDTOValidator alleleDtoValidator;
	@Inject
	PersonService personService;
	@Inject
	NoteService noteService;
	@Inject
	CrossReferenceService crossReferenceService;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(alleleDAO);
	}

	@Override
	@Transactional
	public ObjectResponse<Allele> update(Allele uiEntity) {
		// AlleleView carries crossReferences, references, related notes and the slot annotation lists but not the
		// associations, so this path manages those only.
		Allele dbEntity = alleleValidator.validateAlleleUpdate(uiEntity, true);
		return new ObjectResponse<>(dbEntity);
	}

	@Transactional
	public ObjectResponse<Allele> updateDetail(Allele uiEntity) {
		// AlleleDetailView carries none of crossReferences, references, related notes, the slot annotation lists or the
		// gene and construct associations, so this path manages none of them; all but the construct associations are written
		// through the allele's sub-resources, and construct associations through their own endpoints.
		Allele dbEntity = alleleValidator.validateAlleleUpdate(uiEntity, false);
		return new ObjectResponse<>(dbEntity);
	}

	public ObjectListResponse<CrossReference> getCrossReferences(Long id) {
		Allele allele = findAlleleOrThrow(id);
		List<CrossReference> crossReferences = allele.getCrossReferences();
		return new ObjectListResponse<>(crossReferences == null ? new ArrayList<>() : new ArrayList<>(crossReferences));
	}

	@Transactional
	public ObjectListResponse<CrossReference> updateCrossReferences(Long id, List<CrossReference> crossReferences) {
		return crossReferenceService.replaceForOwner(findAlleleOrThrow(id), crossReferences);
	}

	public ObjectListResponse<Reference> getReferences(Long id) {
		Allele allele = findAlleleOrThrow(id);
		List<Reference> references = allele.getReferences();
		return new ObjectListResponse<>(references == null ? new ArrayList<>() : new ArrayList<>(references));
	}

	@Transactional
	public ObjectListResponse<Reference> updateReferences(Long id, List<Reference> references) {
		Allele allele = findAlleleOrThrow(id);
		List<Reference> resolvedReferences = alleleValidator.validateReferenceReplacement(allele, references);

		if (allele.getReferences() == null) {
			allele.setReferences(new ArrayList<>());
		}
		allele.getReferences().clear();
		allele.getReferences().addAll(resolvedReferences);

		// The response is serialized after this transaction closes, so each reference's cross references are
		// loaded while it is open.
		resolvedReferences.forEach(reference -> Hibernate.initialize(reference.getCrossReferences()));

		return new ObjectListResponse<>(new ArrayList<>(allele.getReferences()));
	}

	public ObjectListResponse<AlleleGeneAssociation> getGeneAssociations(Long id) {
		Allele allele = findAlleleOrThrow(id);
		List<AlleleGeneAssociation> geneAssociations = allele.getAlleleGeneAssociations();
		return new ObjectListResponse<>(geneAssociations == null ? new ArrayList<>() : new ArrayList<>(geneAssociations));
	}

	@Transactional
	public ObjectListResponse<AlleleGeneAssociation> updateGeneAssociations(Long id, List<AlleleGeneAssociation> geneAssociations) {
		Allele allele = findAlleleOrThrow(id);
		List<AlleleGeneAssociation> validatedAssociations = alleleValidator.validateGeneAssociationReplacement(allele, geneAssociations);

		if (allele.getAlleleGeneAssociations() == null) {
			allele.setAlleleGeneAssociations(new ArrayList<>());
		}
		allele.getAlleleGeneAssociations().clear();
		allele.getAlleleGeneAssociations().addAll(validatedAssociations);

		// The response is serialized after this transaction closes, so the cross references of each association's
		// evidence and note references are loaded while it is open.
		for (AlleleGeneAssociation association : validatedAssociations) {
			if (association.getEvidence() != null) {
				association.getEvidence().forEach(evidence -> {
					if (evidence instanceof Reference reference) {
						Hibernate.initialize(reference.getCrossReferences());
					}
				});
			}
			if (association.getRelatedNote() != null && association.getRelatedNote().getReferences() != null) {
				association.getRelatedNote().getReferences().forEach(reference -> Hibernate.initialize(reference.getCrossReferences()));
			}
		}

		return new ObjectListResponse<>(new ArrayList<>(allele.getAlleleGeneAssociations()));
	}

	public ObjectListResponse<AlleleSynonymSlotAnnotation> getSynonyms(Long id) {
		return SubResourceListHelper.listResponse(findAlleleOrThrow(id).getAlleleSynonyms());
	}

	@Transactional
	public ObjectListResponse<AlleleSynonymSlotAnnotation> updateSynonyms(Long id, List<AlleleSynonymSlotAnnotation> synonyms) {
		Allele allele = findAlleleOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(allele, alleleValidator.validateSynonymReplacement(allele, synonyms), Allele::getAlleleSynonyms, Allele::setAlleleSynonyms);
	}

	public ObjectListResponse<AlleleSecondaryIdSlotAnnotation> getSecondaryIds(Long id) {
		return SubResourceListHelper.listResponse(findAlleleOrThrow(id).getAlleleSecondaryIds());
	}

	@Transactional
	public ObjectListResponse<AlleleSecondaryIdSlotAnnotation> updateSecondaryIds(Long id, List<AlleleSecondaryIdSlotAnnotation> secondaryIds) {
		Allele allele = findAlleleOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(allele, alleleValidator.validateSecondaryIdReplacement(allele, secondaryIds), Allele::getAlleleSecondaryIds, Allele::setAlleleSecondaryIds);
	}

	public ObjectListResponse<AlleleNomenclatureEventSlotAnnotation> getNomenclatureEvents(Long id) {
		return SubResourceListHelper.listResponse(findAlleleOrThrow(id).getAlleleNomenclatureEvents());
	}

	@Transactional
	public ObjectListResponse<AlleleNomenclatureEventSlotAnnotation> updateNomenclatureEvents(Long id, List<AlleleNomenclatureEventSlotAnnotation> nomenclatureEvents) {
		Allele allele = findAlleleOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(allele, alleleValidator.validateNomenclatureEventReplacement(allele, nomenclatureEvents), Allele::getAlleleNomenclatureEvents, Allele::setAlleleNomenclatureEvents);
	}

	public ObjectListResponse<AlleleMutationTypeSlotAnnotation> getMutationTypes(Long id) {
		return SubResourceListHelper.listResponse(findAlleleOrThrow(id).getAlleleMutationTypes());
	}

	@Transactional
	public ObjectListResponse<AlleleMutationTypeSlotAnnotation> updateMutationTypes(Long id, List<AlleleMutationTypeSlotAnnotation> mutationTypes) {
		Allele allele = findAlleleOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(allele, alleleValidator.validateMutationTypeReplacement(allele, mutationTypes), Allele::getAlleleMutationTypes, Allele::setAlleleMutationTypes);
	}

	public ObjectListResponse<AlleleFunctionalImpactSlotAnnotation> getFunctionalImpacts(Long id) {
		return SubResourceListHelper.listResponse(findAlleleOrThrow(id).getAlleleFunctionalImpacts());
	}

	@Transactional
	public ObjectListResponse<AlleleFunctionalImpactSlotAnnotation> updateFunctionalImpacts(Long id, List<AlleleFunctionalImpactSlotAnnotation> functionalImpacts) {
		Allele allele = findAlleleOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(allele, alleleValidator.validateFunctionalImpactReplacement(allele, functionalImpacts), Allele::getAlleleFunctionalImpacts, Allele::setAlleleFunctionalImpacts);
	}

	public ObjectListResponse<AlleleInheritanceModeSlotAnnotation> getInheritanceModes(Long id) {
		return SubResourceListHelper.listResponse(findAlleleOrThrow(id).getAlleleInheritanceModes());
	}

	@Transactional
	public ObjectListResponse<AlleleInheritanceModeSlotAnnotation> updateInheritanceModes(Long id, List<AlleleInheritanceModeSlotAnnotation> inheritanceModes) {
		Allele allele = findAlleleOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(allele, alleleValidator.validateInheritanceModeReplacement(allele, inheritanceModes), Allele::getAlleleInheritanceModes, Allele::setAlleleInheritanceModes);
	}

	public ObjectListResponse<Note> getRelatedNotes(Long id) {
		return SubResourceListHelper.listResponse(findAlleleOrThrow(id).getRelatedNotes());
	}

	@Transactional
	public ObjectListResponse<Note> updateRelatedNotes(Long id, List<Note> relatedNotes) {
		Allele allele = findAlleleOrThrow(id);
		return SubResourceListHelper.replaceRelatedNotes(allele, alleleValidator.validateRelatedNoteReplacement(allele, relatedNotes));
	}

	private Allele findAlleleOrThrow(Long id) {
		Allele allele = alleleDAO.find(id);
		if (allele == null) {
			ObjectResponse<Allele> response = new ObjectResponse<>();
			response.addErrorMessage("id", ValidationConstants.INVALID_MESSAGE);
			throw new ApiErrorException(response);
		}
		return allele;
	}

	@Override
	@Transactional
	public ObjectResponse<Allele> create(Allele uiEntity) {
		Allele dbEntity = alleleValidator.validateAlleleCreate(uiEntity);
		return new ObjectResponse<>(dbEntity);
	}

	@Override
	@Transactional
	public ObjectResponse<Allele> upsert(AlleleDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		return alleleDtoValidator.validateAlleleDTO(dto, dataProvider);
	}

	@Override
	@Transactional
	public ObjectResponse<Allele> deleteById(Long id) {
		deprecateOrDelete(id, true, "Allele DELETE API call", false);
		ObjectResponse<Allele> ret = new ObjectResponse<>();
		return ret;
	}

	/**
	 * Hard-deletes an allele on a curator's request. The allele's own slot annotations, notes, cross references
	 * and gene, variant and construct associations go with it. Disease, phenotype and HTP sample annotations,
	 * AGM associations, constructs listing it as a component and genetic interactions that reference it block
	 * the deletion.
	 *
	 * @param identifierString curie, primary external ID or MOD internal ID of the allele
	 * @return response holding the deleted allele
	 * @throws ApiErrorException when no allele matches or the allele is still referenced
	 */
	@Override
	@Transactional
	public ObjectResponse<Allele> deleteByIdentifier(String identifierString) {
		Allele allele = findByIdentifierString(identifierString);
		if (allele == null) {
			ObjectResponse<Allele> response = new ObjectResponse<>();
			response.setErrorMessage("Could not find Allele with identifier: " + identifierString);
			throw new ApiErrorException(response);
		}

		List<String> referencingReasons = getReferencingAnnotationAndAgmReasons(allele.getId());
		if (CollectionUtils.isNotEmpty(allele.getConstructGenomicEntityAssociations())) {
			referencingReasons.add("Allele is a component of construct(s)");
		}
		if (alleleDAO.hasReferencingGeneGeneticInteractions(allele.getId())) {
			referencingReasons.add("Allele is referenced by genetic interaction(s)");
		}
		if (CollectionUtils.isNotEmpty(referencingReasons)) {
			ObjectResponse<Allele> response = new ObjectResponse<>();
			response.setErrorMessage("Allele " + allele.getIdentifier() + " is in use and cannot be deleted: " + String.join("; ", referencingReasons));
			throw new ApiErrorException(response);
		}

		alleleDAO.remove(allele.getId());
		return new ObjectResponse<>(allele);
	}

	private List<String> getReferencingAnnotationAndAgmReasons(Long alleleId) {
		List<String> reasons = new ArrayList<>();
		if (alleleDAO.hasReferencingDiseaseAnnotations(alleleId)) {
			reasons.add("Allele is referenced by disease annotation(s)");
		}
		if (alleleDAO.hasReferencingPhenotypeAnnotations(alleleId)) {
			reasons.add("Allele is referenced by phenotype annotation(s)");
		}
		if (alleleDAO.hasReferencingHTPExpressionDatasetSampleAnnotation(alleleId)) {
			reasons.add("Allele is referenced by HTP expression dataset annotation(s)");
		}
		if (alleleDAO.hasReferencingAgmAlleleAssociations(alleleId)) {
			reasons.add("Allele has AGM association(s)");
		}
		return reasons;
	}

	@Override
	@Transactional
	public Allele deprecateOrDelete(Long id, Boolean throwApiError, String requestSource, Boolean forceDeprecate) {
		Allele allele = alleleDAO.find(id);
		List<String> deprecationReasons = new ArrayList<>();
		if (allele != null) {
			if (forceDeprecate) {
				deprecationReasons.add(ValidationConstants.DEPRECATION_INSTEAD_OF_DELETION_REASON);
			}
			deprecationReasons.addAll(getReferencingAnnotationAndAgmReasons(id));
			if (CollectionUtils.isNotEmpty(allele.getAlleleGeneAssociations())) {
				deprecationReasons.add("Allele has gene association(s)");
			}
			if (CollectionUtils.isNotEmpty(allele.getAlleleVariantAssociations())) {
				deprecationReasons.add("Allele has variant association(s)");
			}
			if (CollectionUtils.isNotEmpty(allele.getConstructGenomicEntityAssociations())) {
				deprecationReasons.add("Allele has construct association(s)");
			}
			if (CollectionUtils.isNotEmpty(deprecationReasons)) {
				if (!allele.getObsolete()) {
					allele.setUpdatedBy(personService.fetchByUniqueIdOrCreate(requestSource));
					allele.setDateUpdated(OffsetDateTime.now());
					allele.setObsolete(true);
					Note deprecationNote = noteService.createDeprecationNote(allele.getIdentifier(), requestSource, deprecationReasons);
					if (allele.getRelatedNotes() == null) {
						allele.setRelatedNotes(new ArrayList<>());
					}
					allele.getRelatedNotes().add(deprecationNote);

					return alleleDAO.persist(allele);
				} else {
					return allele;
				}
			} else {
				alleleDAO.remove(id);
			}
		} else {
			String errorMessage = "Could not find Allele with id: " + id;
			if (throwApiError) {
				ObjectResponse<Allele> response = new ObjectResponse<>();
				response.addErrorMessage("id", errorMessage);
				throw new ApiErrorException(response);
			}
			Log.error(errorMessage);
		}
		return null;
	}

	public List<Long> getIdsByDataProvider(String dataProvider) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.DATA_PROVIDER, dataProvider);
		List<Long> ids = alleleDAO.findIdsByParams(params);
		ids.removeIf(Objects::isNull);
		return ids;
	}

	@Override
	@Transactional
	public void updatePopularity(String curie, Double popularity) {
		SearchResponse<Allele> searchResponse = findByField("primaryExternalId", curie);

		if (searchResponse != null) {
			Allele allele = searchResponse.getSingleResult();
			allele.setPopularity(popularity);
		}
	}

	public List<Long> getAllAlleleSummaryIds() {
		return alleleDAO.getAllAlleleSummaryIds();
	}

	public SearchResponse<AlleleSummaryDocument> findAllelesForSummaryByIds(List<Long> ids) {
		SearchResponse<AlleleSummaryDocument> response = alleleDAO.findAllelesForSummaryByIds(ids);
		if (CollectionUtils.isNotEmpty(response.getResults())) {
			addModelsAndRelatedData(response.getResults());
			addConstructComponents(response.getResults());
		}
		return response;
	}

	/**
	 * Fills the construct component fields from the cassettes of each allele's constructs, one field for each relation a
	 * component has to its cassette. A gene is shown with its species.
	 */
	private void addConstructComponents(List<AlleleSummaryDocument> docs) {
		List<Long> alleleIds = docs.stream().map(doc -> doc.getAllele().getId()).toList();

		Map<String, Map<Long, Set<String>>> componentsByRelation = new HashMap<>();
		for (Object[] row : alleleDAO.findAlleleConstructComponents(alleleIds)) {
			Map<Long, Set<String>> alleleComponentsMap = componentsByRelation.computeIfAbsent((String) row[1], key -> new HashMap<>());
			SearchResultDocumentHelper.addIfNotNull(alleleComponentsMap, (Long) row[0], SearchResultDocumentHelper.composeWithSpecies((String) row[2], (String) row[3]));
		}

		for (AlleleSummaryDocument doc : docs) {
			Long alleleId = doc.getAllele().getId();
			doc.setConstructExpressedComponents(componentsByRelation.getOrDefault("expresses", Map.of()).get(alleleId));
			doc.setConstructRegulatoryRegions(componentsByRelation.getOrDefault("is_regulated_by", Map.of()).get(alleleId));
			doc.setConstructKnockdownComponents(componentsByRelation.getOrDefault(VocabularyConstants.TARGETS_RELATION_TERM, Map.of()).get(alleleId));
			doc.setConstructTaggedWithComponents(componentsByRelation.getOrDefault("tagged_with", Map.of()).get(alleleId));
			doc.setConstructOtherComponents(componentsByRelation.getOrDefault("contains", Map.of()).get(alleleId));
		}
	}

	/**
	 * Fills the models, modelIds and relatedData fields that the indexer copies into the allele search-result
	 * document. Each count is the number of target search-result documents whose alleleIds hold this allele's
	 * primaryExternalId: disease alleleIds, gene alleleIds and model alleleIds.
	 */
	private void addModelsAndRelatedData(List<AlleleSummaryDocument> docs) {
		List<Long> alleleIds = docs.stream().map(doc -> doc.getAllele().getId()).toList();

		Map<Long, Set<String>> alleleModelsMap = new HashMap<>();
		Map<Long, Set<String>> alleleModelIdsMap = new HashMap<>();
		Map<Long, Set<Long>> alleleModelEntityIdsMap = new HashMap<>();
		for (Object[] row : alleleDAO.findAlleleModels(alleleIds)) {
			Long alleleId = (Long) row[0];
			SearchResultDocumentHelper.addIfNotNull(alleleModelIdsMap, alleleId, (String) row[1]);
			SearchResultDocumentHelper.addIfNotNull(alleleModelsMap, alleleId, SearchResultDocumentHelper.composeWithSpecies((String) row[2], (String) row[3]));
			alleleModelEntityIdsMap.computeIfAbsent(alleleId, key -> new HashSet<>()).add((Long) row[4]);
		}
		Map<Long, Long> diseaseCounts = alleleDAO.getAlleleDiseaseCounts(alleleIds);
		Map<Long, Long> geneCounts = alleleDAO.getAlleleGeneCounts(alleleIds);

		for (AlleleSummaryDocument doc : docs) {
			Long alleleId = doc.getAllele().getId();
			String sourceName = doc.getAllele().getPrimaryExternalId();
			Set<Long> modelEntityIds = alleleModelEntityIdsMap.get(alleleId);
			doc.setModels(alleleModelsMap.get(alleleId));
			doc.setModelIds(alleleModelIdsMap.get(alleleId));

			List<RelatedDataLink> links = new ArrayList<>();
			SearchResultDocumentHelper.addRelatedDataLink(links, SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, sourceName, diseaseCounts.get(alleleId));
			SearchResultDocumentHelper.addRelatedDataLink(links, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, sourceName, geneCounts.get(alleleId));
			SearchResultDocumentHelper.addRelatedDataLink(links, SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, sourceName, modelEntityIds == null ? null : (long) modelEntityIds.size());
			doc.setRelatedData(links);
		}
	}

}
