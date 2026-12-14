package org.alliancegenome.curation_api.controllers.crud;

import java.util.List;

import org.alliancegenome.curation_api.controllers.base.SubmittedObjectCrudController;
import org.alliancegenome.curation_api.dao.SequenceTargetingReagentDAO;
import org.alliancegenome.curation_api.interfaces.crud.SequenceTargetingReagentCrudInterface;
import org.alliancegenome.curation_api.jobs.executors.SequenceTargetingReagentExecutor;
import org.alliancegenome.curation_api.jobs.executors.SequenceTargetingReagentFmsExecutor;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.ingest.dto.SequenceTargetingReagentDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.SequenceTargetingReagentIngestFmsDTO;
import org.alliancegenome.curation_api.response.APIResponse;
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
