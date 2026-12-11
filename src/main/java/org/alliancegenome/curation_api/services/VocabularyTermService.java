package org.alliancegenome.curation_api.services;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.dao.VocabularyTermDAO;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.base.BaseEntityCrudService;
import org.alliancegenome.curation_api.services.validation.VocabularyTermValidator;

import io.quarkus.logging.Log;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class VocabularyTermService extends BaseEntityCrudService<VocabularyTerm, VocabularyTermDAO> {

	@Inject VocabularyTermDAO vocabularyTermDAO;
	@Inject VocabularyTermValidator vocabularyTermValidator;

	HashMap<String, Date> termRequestMap = new HashMap<>();
	HashMap<String, HashMap<String, VocabularyTerm>> vocabTermCacheMap = new HashMap<>();

	HashMap<String, Date> termSetRequestMap = new HashMap<>();
	HashMap<String, HashMap<String, VocabularyTerm>> vocabTermSetCacheMap = new HashMap<>();

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(vocabularyTermDAO);
	}

	public ObjectResponse<VocabularyTerm> getTermInVocabulary(String vocabularyLabel, String termName) {

		VocabularyTerm term = null;

		if (termRequestMap.containsKey(vocabularyLabel)) {
			HashMap<String, VocabularyTerm> termMap = vocabTermCacheMap.get(vocabularyLabel);

			if (termMap == null) {
				Log.debug("Vocab not cached, caching vocab: " + vocabularyLabel);
				termMap = new HashMap<>();
				vocabTermCacheMap.put(vocabularyLabel, termMap);
			}

			if (termMap.containsKey(termName)) {
				term = termMap.get(termName);
			} else {
				Log.debug("Term not cached, caching term: " + vocabularyLabel + "(" + termName + ")");
				term = getTermInVocabularyFromDB(vocabularyLabel, termName);
				if (term != null) {
					term.getSynonyms().size();
				}
				termMap.put(termName, term);
			}
		} else {
			term = getTermInVocabularyFromDB(vocabularyLabel, termName);
			termRequestMap.put(vocabularyLabel, new Date());
		}

		ObjectResponse<VocabularyTerm> response = new ObjectResponse<>();
		response.setEntity(term);
		return response;

	}

	public ObjectResponse<VocabularyTerm> getTermInVocabularyTermSet(String vocabularyTermSetLabel, String termName) {

		VocabularyTerm term = null;

		if (termSetRequestMap.containsKey(vocabularyTermSetLabel)) {
			HashMap<String, VocabularyTerm> termMap = vocabTermSetCacheMap.get(vocabularyTermSetLabel);

			if (termMap == null) {
				Log.debug("Vocab not cached, caching vocab: " + vocabularyTermSetLabel);
				termMap = new HashMap<>();
				vocabTermSetCacheMap.put(vocabularyTermSetLabel, termMap);
			}

			if (termMap.containsKey(termName)) {
				term = termMap.get(termName);
			} else {
				Log.debug("Term not cached, caching term: " + vocabularyTermSetLabel + "(" + termName + ")");
				term = getTermInVocabularyTermSetFromDB(vocabularyTermSetLabel, termName);
				if (term != null) {
					term.getSynonyms().size();
				}
				termMap.put(termName, term);
			}
		} else {
			term = getTermInVocabularyTermSetFromDB(vocabularyTermSetLabel, termName);
			termSetRequestMap.put(vocabularyTermSetLabel, new Date());
		}

		ObjectResponse<VocabularyTerm> response = new ObjectResponse<VocabularyTerm>();
		response.setEntity(term);
		return response;

	}

	private VocabularyTerm getTermInVocabularyFromDB(String vocabularyLabel, String termName) {
		return findTermByNameOrSynonym("vocabulary.vocabularyLabel", vocabularyLabel, termName);
	}

	private VocabularyTerm getTermInVocabularyTermSetFromDB(String vocabularyTermSetLabel, String termName) {
		return findTermByNameOrSynonym("vocabularyTermSets.vocabularyLabel", vocabularyTermSetLabel, termName);
	}

	// Submitters may use a synonym of a term rather than its name (e.g. FlyBase's genetic_sex
	// "pooled", or "unknown" for "unknown sex"). An exact name match always wins; otherwise the term
	// whose synonyms include termName is used, provided exactly one term in the vocabulary has it.
	private VocabularyTerm findTermByNameOrSynonym(String labelField, String label, String termName) {
		VocabularyTerm term = findTerms(labelField, label, "name", termName).getSingleResult();
		if (term != null) {
			return term;
		}

		SearchResponse<VocabularyTerm> synonymMatches = findTerms(labelField, label, "synonyms", termName);
		if (synonymMatches.getResults() == null) {
			return null;
		}
		List<VocabularyTerm> distinctMatches = synonymMatches.getResults().stream().distinct().toList();
		if (distinctMatches.size() > 1) {
			Log.warn("Synonym " + termName + " matches " + distinctMatches.size() + " terms in " + label + ", not using it");
			return null;
		}
		return distinctMatches.isEmpty() ? null : distinctMatches.get(0);
	}

	private SearchResponse<VocabularyTerm> findTerms(String labelField, String label, String matchField, String termName) {
		Map<String, Object> params = new HashMap<>();
		params.put(matchField, termName);
		if (label != null) {
			params.put(labelField, label);
		}
		return vocabularyTermDAO.findByParams(params);
	}

	@Override
	@Transactional
	public ObjectResponse<VocabularyTerm> create(VocabularyTerm uiEntity) {
		VocabularyTerm dbEntity = vocabularyTermValidator.validateVocabularyTermCreate(uiEntity);
		return new ObjectResponse<>(vocabularyTermDAO.persist(dbEntity));
	}

	@Override
	@Transactional
	public ObjectResponse<VocabularyTerm> update(VocabularyTerm uiEntity) {
		VocabularyTerm dbEntity = vocabularyTermValidator.validateVocabularyTermUpdate(uiEntity);
		return new ObjectResponse<>(vocabularyTermDAO.persist(dbEntity));
	}

}
