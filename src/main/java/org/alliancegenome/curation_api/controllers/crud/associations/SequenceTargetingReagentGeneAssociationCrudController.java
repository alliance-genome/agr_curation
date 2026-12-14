package org.alliancegenome.curation_api.controllers.crud.associations;

import java.util.List;

import org.alliancegenome.curation_api.controllers.base.BaseEntityCrudController;
import org.alliancegenome.curation_api.dao.associations.SequenceTargetingReagentGeneAssociationDAO;
import org.alliancegenome.curation_api.interfaces.crud.associations.SequenceTargetingReagentGeneAssociationCrudInterface;
import org.alliancegenome.curation_api.jobs.executors.associations.StrGeneAssociationExecutor;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.ingest.dto.associations.StrGeneAssociationDTO;
import org.alliancegenome.curation_api.response.APIResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.associations.SequenceTargetingReagentGeneAssociationService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

@RequestScoped
public class SequenceTargetingReagentGeneAssociationCrudController extends
	BaseEntityCrudController<SequenceTargetingReagentGeneAssociationService, SequenceTargetingReagentGeneAssociation, SequenceTargetingReagentGeneAssociationDAO> implements SequenceTargetingReagentGeneAssociationCrudInterface {

	@Inject SequenceTargetingReagentGeneAssociationService sequenceTargetingReagentGeneAssociationService;
	@Inject StrGeneAssociationExecutor strGeneAssociationExecutor;

	@Override
	@PostConstruct
	protected void init() {
		setService(sequenceTargetingReagentGeneAssociationService);
	}

	@Override
	public APIResponse updateStrGeneAssociations(String dataProvider, List<StrGeneAssociationDTO> associations) {
		return strGeneAssociationExecutor.runLoadApi(sequenceTargetingReagentGeneAssociationService, dataProvider, associations);
	}

	@Override
	public ObjectResponse<SequenceTargetingReagentGeneAssociation> getAssociation(Long sqtrId, String relationName, Long geneId) {
		return sequenceTargetingReagentGeneAssociationService.getAssociation(sqtrId, relationName, geneId);
	}
}
