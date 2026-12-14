package org.alliancegenome.curation_api.services;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.ConditionRelationDAO;
import org.alliancegenome.curation_api.dao.ontology.ZecoTermDAO;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.ConditionRelation;
import org.alliancegenome.curation_api.model.entities.ExperimentalCondition;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.base.BaseEntityCrudService;
import org.alliancegenome.curation_api.services.validation.ConditionRelationValidator;
import org.alliancegenome.curation_api.util.ProcessDisplayHelper;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.Hibernate;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class ConditionRelationService extends BaseEntityCrudService<ConditionRelation, ConditionRelationDAO> {

	@Inject ConditionRelationDAO conditionRelationDAO;
	@Inject ConditionRelationValidator conditionRelationValidator;
	@Inject VocabularyTermService vocabularyTermService;
	@Inject ZecoTermDAO zecoTermDAO;
	@Inject ReferenceService referenceService;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(conditionRelationDAO);
	}

	@Override
	@Transactional
	public ObjectResponse<ConditionRelation> update(ConditionRelation uiEntity) {
		ConditionRelation dbEntity = conditionRelationValidator.validateConditionRelationUpdate(uiEntity, true, true);
		return new ObjectResponse<>(conditionRelationDAO.persist(dbEntity));
	}

	@Override
	@Transactional
	public ObjectResponse<ConditionRelation> create(ConditionRelation uiEntity) {
		ConditionRelation dbEntity = conditionRelationValidator.validateConditionRelationCreate(uiEntity, true, true);
		return new ObjectResponse<>(conditionRelationDAO.persist(dbEntity));
	}

	@Override
	@Transactional
	public ObjectResponse<ConditionRelation> deleteById(Long id) {
		ConditionRelation conditionRelation = conditionRelationDAO.find(id);
		if (conditionRelation != null && conditionRelation.getSingleReference() != null) {
			Hibernate.initialize(conditionRelation.getSingleReference().getCrossReferences());
		}
		conditionRelationDAO.remove(id);
		return new ObjectResponse<>(conditionRelation);
	}

	public ObjectResponse<ConditionRelation> validate(ConditionRelation uiEntity) {
		ConditionRelation conditionRelation;
		if (uiEntity.getId() == null) {
			conditionRelation = conditionRelationValidator.validateConditionRelationCreate(uiEntity, true, false);
		} else {
			conditionRelation = conditionRelationValidator.validateConditionRelationUpdate(uiEntity, true, false);
		}
		return new ObjectResponse<>(conditionRelation);
	}

	public ConditionRelation getStandardExperiment(String experimentName, Reference reference) {
		ConditionRelation conditionRelation = new ConditionRelation();
		conditionRelation.setHandle(experimentName);
		conditionRelation.setSingleReference(reference);
		conditionRelation.setConditionRelationType(vocabularyTermService.getTermInVocabulary(VocabularyConstants.CONDITION_RELATION_TYPE_VOCABULARY, "has_condition").getEntity());
		ExperimentalCondition condition = new ExperimentalCondition();
		condition.setUniqueId("ZECO:0000103");
		HashMap<String, Object> params = new HashMap<>();
		params.put("curie", "ZECO:0000103");
		condition.setConditionClass(zecoTermDAO.findByParams(params).getSingleResult());
		conditionRelation.setConditions(List.of(condition));
		return conditionRelation;
	}

	public SearchResponse<ConditionRelation> getConditionRelationSearchResponse(HashMap<String, Object> params) {
		String key = "singleReference.curie";
		String referenceID = (String) params.get(key);
		if (StringUtils.isEmpty(referenceID)) {
			ObjectResponse<ConditionRelation> response = new ObjectResponse<>();
			response.addErrorMessage(key, "Cannot find any reference ID under map key: " + key);
			throw new ApiErrorException(response);
		}
		Reference reference = referenceService.retrieveFromDbOrLiteratureService(referenceID);
		if (ObjectUtils.isEmpty(reference)) {
			ObjectResponse<ConditionRelation> response = new ObjectResponse<>();
			response.addErrorMessage(key, "Cannot find reference for given reference ID: " + referenceID);
			throw new ApiErrorException(response);
		}
		SearchResponse<ConditionRelation> conditionRelationSearchResponse = conditionRelationDAO.findByField(key, referenceID);
		Optional<ConditionRelation> standardOptional = Optional.empty();
		Optional<ConditionRelation> genericOptional = Optional.empty();
		// add standard experiments (standard, generic_control) if not present as per
		// ZFIN requirement
		if (conditionRelationSearchResponse != null) {
			standardOptional = conditionRelationSearchResponse.getResults().stream().filter(conditionRelation -> conditionRelation.getHandle().equals(ConditionRelation.Constant.HANDLE_STANDARD)).findFirst();
			genericOptional = conditionRelationSearchResponse.getResults().stream().filter(conditionRelation -> conditionRelation.getHandle().equals(ConditionRelation.Constant.HANDLE_GENERIC_CONTROL)).findFirst();
		} else {
			conditionRelationSearchResponse = new SearchResponse<>();
		}
		if (standardOptional.isEmpty()) {
			conditionRelationSearchResponse.getResults().add(getStandardExperiment(ConditionRelation.Constant.HANDLE_STANDARD, reference));
		}
		if (genericOptional.isEmpty()) {
			conditionRelationSearchResponse.getResults().add(getStandardExperiment(ConditionRelation.Constant.HANDLE_GENERIC_CONTROL, reference));
		}
		if (genericOptional.isEmpty() || standardOptional.isEmpty()) {
			conditionRelationSearchResponse.setTotalResults(conditionRelationSearchResponse.getTotalResults());
			conditionRelationSearchResponse.setReturnedRecords(conditionRelationSearchResponse.getReturnedRecords());
		}
		return conditionRelationSearchResponse;
	}

	public void deleteUnusedConditions(List<Long> inUseCrIds) {
		ProcessDisplayHelper pdh = new ProcessDisplayHelper();

		List<Long> crIds = conditionRelationDAO.findAllIds().getResults();
		pdh.startProcess("Delete unused Conditions", crIds.size());
		crIds.forEach(crId -> {
			if (!inUseCrIds.contains(crId)) {
				ConditionRelation cr = conditionRelationDAO.find(crId);
				cr.setConditions(null);
				conditionRelationDAO.remove(cr.getId());
			}
			pdh.progressProcess();
		});
		pdh.finishProcess();
	}
}
