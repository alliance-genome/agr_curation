package org.alliancegenome.curation_api.jobs.executors;

import java.util.ArrayList;
import java.util.List;

import org.alliancegenome.curation_api.dao.ExternalDataBaseEntityDAO;
import org.alliancegenome.curation_api.dao.HTPExpressionDatasetSampleAnnotationDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileHistory;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkManualLoad;
import org.alliancegenome.curation_api.model.ingest.dto.HTPExpressionDatasetSampleAnnotationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.IngestDTO;
import org.alliancegenome.curation_api.services.ExternalDataBaseEntityService;
import org.alliancegenome.curation_api.services.HTPExpressionDatasetSampleAnnotationService;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class HTPExpressionDatasetSampleAnnotationExecutor extends LoadFileExecutor {

	private static final String INGEST_SET = "high_throughput_expression_dataset_sample_annotation_ingest_set";

	@Inject ExternalDataBaseEntityService externalDataBaseEntityService;
	@Inject ExternalDataBaseEntityDAO externalDataBaseEntityDAO;
	@Inject HTPExpressionDatasetSampleAnnotationService htpExpressionDatasetSampleAnnotationService;
	@Inject HTPExpressionDatasetSampleAnnotationDAO htpExpressionDatasetSampleAnnotationDAO;

	// SCRUM-6715: direct LinkML DQM submission path.
	@Override
	protected List<?> getIngestSet(IngestDTO ingestDto) {
		return ingestDto.getHighThroughputExpressionDatasetSampleAnnotationIngestSet();
	}

	@Override
	protected Class<?> getIngestDtoClass() {
		return HTPExpressionDatasetSampleAnnotationDTO.class;
	}

	@Override
	protected void loadIngestSet(BulkLoadFileHistory bulkLoadFileHistory, IngestDTO ingestDto, Boolean cleanUp) {
		BulkManualLoad manual = (BulkManualLoad) bulkLoadFileHistory.getBulkLoad();
		BackendBulkDataProvider dataProvider = manual.getDataProvider();

		List<HTPExpressionDatasetSampleAnnotationDTO> htpSampleAnnotations = ingestDto.getHighThroughputExpressionDatasetSampleAnnotationIngestSet();

		List<Long> htpSampleAnnotationIdsLoaded = new ArrayList<>();
		List<Long> htpSampleAnnotationIdsBefore = new ArrayList<>();
		if (cleanUp) {
			htpSampleAnnotationIdsBefore.addAll(htpExpressionDatasetSampleAnnotationService.getAnnotationIdsByDataProvider(dataProvider.name()));
		}

		bulkLoadFileHistory.getBulkLoadFile().setRecordCount(htpSampleAnnotations.size() + bulkLoadFileHistory.getBulkLoadFile().getRecordCount());
		bulkLoadFileDAO.merge(bulkLoadFileHistory.getBulkLoadFile());

		updateHistory(bulkLoadFileHistory);

		boolean success = runLoad(htpExpressionDatasetSampleAnnotationService::upsert, bulkLoadFileHistory, dataProvider, htpSampleAnnotations, htpSampleAnnotationIdsLoaded, countLabel(INGEST_SET));
		if (success && cleanUp) {
			runCleanup(htpExpressionDatasetSampleAnnotationService, bulkLoadFileHistory, dataProvider.name(), htpSampleAnnotationIdsBefore, htpSampleAnnotationIdsLoaded, countLabel(INGEST_SET));
		}
		bulkLoadFileHistory.finishLoad();
		updateHistory(bulkLoadFileHistory);
		updateExceptions(bulkLoadFileHistory);
	}
}
