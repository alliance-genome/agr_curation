package org.alliancegenome.curation_api.jobs.executors;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileHistory;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkManualLoad;
import org.alliancegenome.curation_api.model.ingest.dto.AntibodyDTO;
import org.alliancegenome.curation_api.model.ingest.dto.IngestDTO;
import org.alliancegenome.curation_api.services.AntibodyService;
import org.alliancegenome.curation_api.services.ReferenceService;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class AntibodyExecutor extends LoadFileExecutor {

	@Inject ReferenceService referenceService;

	@Inject
	AntibodyService antibodyService;

	@Override
	protected List<?> getIngestSet(IngestDTO ingestDto) {
		return ingestDto.getAntibodyIngestSet();
	}

	@Override
	protected Class<?> getIngestDtoClass() {
		return AntibodyDTO.class;
	}

	@Override
	protected void loadIngestSet(BulkLoadFileHistory bulkLoadFileHistory, IngestDTO ingestDto, Boolean cleanUp) {

		BulkManualLoad manual = (BulkManualLoad) bulkLoadFileHistory.getBulkLoad();
		Log.info("Running with: " + manual.getDataProvider().name());

		List<AntibodyDTO> antibodies = ingestDto.getAntibodyIngestSet();

		BackendBulkDataProvider dataProvider = manual.getDataProvider();

		List<Long> antibodyIdsLoaded = new ArrayList<>();
		List<Long> antibodyIdsBefore = new ArrayList<>();
		if (cleanUp) {
			antibodyIdsBefore.addAll(antibodyService.getAntibodyIdsByDataProvider(dataProvider));
			Log.debug("runLoad: Before: total " + antibodyIdsBefore.size());
		}

		bulkLoadFileHistory.getBulkLoadFile().setRecordCount(antibodies.size() + bulkLoadFileHistory.getBulkLoadFile().getRecordCount());
		bulkLoadFileDAO.merge(bulkLoadFileHistory.getBulkLoadFile());

		bulkLoadFileHistory.setCount("Deleted", antibodies.size());

		updateHistory(bulkLoadFileHistory);

		Set<String> refList = antibodies.stream()
			.flatMap(obj -> Stream.concat(
				Stream.ofNullable(obj.getReferenceCuries()).flatMap(List::stream),
				Stream.ofNullable(obj.getOriginalReferenceCurie())))
			.collect(Collectors.toSet());

		referenceService.preLoadReferences(refList);

		boolean success = runLoad(antibodyService, bulkLoadFileHistory, dataProvider, antibodies, antibodyIdsLoaded);
		if (success && cleanUp) {
			runCleanup(antibodyService, bulkLoadFileHistory, dataProvider.name(), antibodyIdsBefore, antibodyIdsLoaded, "antibody");
		}
		bulkLoadFileHistory.finishLoad();
		updateHistory(bulkLoadFileHistory);
		updateExceptions(bulkLoadFileHistory);
	}

}
