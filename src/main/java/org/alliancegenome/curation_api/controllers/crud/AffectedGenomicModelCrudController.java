package org.alliancegenome.curation_api.controllers.crud;

import java.util.List;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.AffectedGenomicModelDAO;
import org.alliancegenome.curation_api.interfaces.crud.AffectedGenomicModelCrudInterface;
import org.alliancegenome.curation_api.jobs.executors.AgmExecutor;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.ingest.dto.AffectedGenomicModelDTO;
import org.alliancegenome.curation_api.response.APIResponse;
import org.alliancegenome.curation_api.response.ObjectListResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.AffectedGenomicModelService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

@RequestScoped
public class AffectedGenomicModelCrudController extends SubmittedObjectCrudController<AffectedGenomicModelService, AffectedGenomicModel, AffectedGenomicModelDTO, AffectedGenomicModelDAO> implements AffectedGenomicModelCrudInterface {

	@Inject
	AffectedGenomicModelService affectedGenomicModelService;

	@Inject
	AgmExecutor agmExecutor;

	@Override
	@PostConstruct
	protected void init() {
		setService(affectedGenomicModelService);
	}

	// The responses are fresh reads made after the write's transaction: the written AGM's lazy collections, such as
	// its STR associations' STRs' related notes, would otherwise be serialized after its session has closed.
	@Override
	public ObjectResponse<AffectedGenomicModel> create(AffectedGenomicModel entity) {
		ObjectResponse<AffectedGenomicModel> response = affectedGenomicModelService.create(entity);
		return affectedGenomicModelService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<AffectedGenomicModel> update(AffectedGenomicModel entity) {
		ObjectResponse<AffectedGenomicModel> response = affectedGenomicModelService.update(entity);
		return affectedGenomicModelService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<AffectedGenomicModel> updateDetail(AffectedGenomicModel entity) {
		ObjectResponse<AffectedGenomicModel> response = affectedGenomicModelService.updateDetail(entity);
		return affectedGenomicModelService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectListResponse<AgmSynonymSlotAnnotation> getSynonyms(Long id) {
		return affectedGenomicModelService.getSynonyms(id);
	}

	@Override
	public ObjectListResponse<AgmSynonymSlotAnnotation> updateSynonyms(Long id, List<AgmSynonymSlotAnnotation> synonyms) {
		return affectedGenomicModelService.updateSynonyms(id, synonyms);
	}

	@Override
	public ObjectListResponse<AgmSecondaryIdSlotAnnotation> getSecondaryIds(Long id) {
		return affectedGenomicModelService.getSecondaryIds(id);
	}

	@Override
	public ObjectListResponse<AgmSecondaryIdSlotAnnotation> updateSecondaryIds(Long id, List<AgmSecondaryIdSlotAnnotation> secondaryIds) {
		return affectedGenomicModelService.updateSecondaryIds(id, secondaryIds);
	}

	@Override
	public ObjectListResponse<AgmSequenceTargetingReagentAssociation> getStrAssociations(Long id) {
		return affectedGenomicModelService.getStrAssociations(id);
	}

	// The response is a fresh read made after the replacement's transaction.
	@Override
	public ObjectListResponse<AgmSequenceTargetingReagentAssociation> updateStrAssociations(Long id, List<AgmSequenceTargetingReagentAssociation> rows) {
		affectedGenomicModelService.replaceStrAssociations(id, rows);
		return affectedGenomicModelService.getStrAssociations(id);
	}

	@Override
	public APIResponse updateAGMs(String dataProvider, List<AffectedGenomicModelDTO> agmData) {
		return agmExecutor.runLoadApi(affectedGenomicModelService, dataProvider, agmData);
	}

}
