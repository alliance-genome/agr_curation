package org.alliancegenome.curation_api.controllers.crud;

import java.util.List;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.SequenceTargetingReagentDAO;
import org.alliancegenome.curation_api.interfaces.crud.SequenceTargetingReagentCrudInterface;
import org.alliancegenome.curation_api.jobs.executors.SequenceTargetingReagentExecutor;
import org.alliancegenome.curation_api.jobs.executors.SequenceTargetingReagentFmsExecutor;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.ingest.dto.SequenceTargetingReagentDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.SequenceTargetingReagentIngestFmsDTO;
import org.alliancegenome.curation_api.response.APIResponse;
import org.alliancegenome.curation_api.response.ObjectListResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.SequenceTargetingReagentService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

@RequestScoped
public class SequenceTargetingReagentCrudController extends SubmittedObjectCrudController<SequenceTargetingReagentService, SequenceTargetingReagent, SequenceTargetingReagentDTO, SequenceTargetingReagentDAO> implements SequenceTargetingReagentCrudInterface {

	@Inject
	SequenceTargetingReagentService sqtrService;

	@Inject
	SequenceTargetingReagentExecutor sqtrExecutor;

	@Inject
	SequenceTargetingReagentFmsExecutor sqtrFmsExecutor;

	@Override
	@PostConstruct
	protected void init() {
		setService(sqtrService);
	}

	/**
	 * Create, update and updateDetail answer with a fresh read made after the save's transaction, as the STR views
	 * carry related notes whose references are loaded lazily.
	 */
	@Override
	public ObjectResponse<SequenceTargetingReagent> create(SequenceTargetingReagent entity) {
		return sqtrService.getById(sqtrService.create(entity).getEntity().getId());
	}

	@Override
	public ObjectResponse<SequenceTargetingReagent> update(SequenceTargetingReagent entity) {
		return sqtrService.getById(sqtrService.update(entity).getEntity().getId());
	}

	@Override
	public ObjectResponse<SequenceTargetingReagent> updateDetail(SequenceTargetingReagent entity) {
		return sqtrService.getById(sqtrService.updateDetail(entity).getEntity().getId());
	}

	@Override
	public ObjectListResponse<String> getSynonyms(Long id) {
		return sqtrService.getSynonyms(id);
	}

	@Override
	public ObjectListResponse<String> updateSynonyms(Long id, List<String> synonyms) {
		return sqtrService.updateSynonyms(id, synonyms);
	}

	@Override
	public ObjectListResponse<String> getSecondaryIds(Long id) {
		return sqtrService.getSecondaryIds(id);
	}

	@Override
	public ObjectListResponse<String> updateSecondaryIds(Long id, List<String> secondaryIds) {
		return sqtrService.updateSecondaryIds(id, secondaryIds);
	}

	@Override
	public ObjectListResponse<CrossReference> getCrossReferences(Long id) {
		return sqtrService.getCrossReferences(id);
	}

	@Override
	public ObjectListResponse<CrossReference> updateCrossReferences(Long id, List<CrossReference> crossReferences) {
		return sqtrService.updateCrossReferences(id, crossReferences);
	}

	@Override
	public ObjectListResponse<Note> getRelatedNotes(Long id) {
		return sqtrService.getRelatedNotes(id);
	}

	@Override
	public ObjectListResponse<Note> updateRelatedNotes(Long id, List<Note> relatedNotes) {
		return sqtrService.updateRelatedNotes(id, relatedNotes);
	}

	@Override
	public ObjectListResponse<Reference> getReferences(Long id) {
		return sqtrService.getReferences(id);
	}

	@Override
	public ObjectListResponse<Reference> updateReferences(Long id, List<Reference> references) {
		return sqtrService.updateReferences(id, references);
	}

	@Override
	public ObjectListResponse<SequenceTargetingReagentGeneAssociation> getGeneAssociations(Long id) {
		return sqtrService.getGeneAssociations(id);
	}

	/** The response is a fresh read made after the replacement's transaction. */
	@Override
	public ObjectListResponse<SequenceTargetingReagentGeneAssociation> updateGeneAssociations(Long id, List<SequenceTargetingReagentGeneAssociation> geneAssociations) {
		sqtrService.replaceGeneAssociations(id, geneAssociations);
		return sqtrService.getGeneAssociations(id);
	}

	@Override
	public APIResponse updateSequenceTargetingReagent(String dataProvider, SequenceTargetingReagentIngestFmsDTO sqtrFmsDTO) {
		return sqtrFmsExecutor.runLoadApi(dataProvider, sqtrFmsDTO.getData());
	}

	@Override
	public APIResponse updateSequenceTargetingReagents(String dataProvider, List<SequenceTargetingReagentDTO> data) {
		return sqtrExecutor.runLoadApi(sqtrService, dataProvider, data);
	}
	
	@Override
	public ObjectResponse<SequenceTargetingReagent> getByIdentifier(String identifierString) {
		return sqtrService.getByIdentifier(identifierString);
	}

}
