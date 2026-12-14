package org.alliancegenome.curation_api.jobs.executors;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileHistory;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkManualLoad;
import org.alliancegenome.curation_api.model.ingest.dto.IngestDTO;
import org.alliancegenome.curation_api.model.ingest.dto.SequenceTargetingReagentDTO;
import org.alliancegenome.curation_api.services.ReferenceService;
import org.alliancegenome.curation_api.services.SequenceTargetingReagentService;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6713: direct (LinkML) load of sequence targeting reagents from str_ingest_set. Mirrors
 * TransgenicToolExecutor. The FMS SQTR load is SequenceTargetingReagentFmsExecutor.
 *
 * Cleanup covers the STRs only. Their targeted genes (str_gene_association_ingest_set) are not
 * loaded yet: the FMS SQTR load still creates them.
 */
@ApplicationScoped
public class SequenceTargetingReagentExecutor extends LoadFileExecutor {

	@Inject ReferenceService referenceService;

	// "STR", not countLabel("str_ingest_set"), which would give "Str" in the load's counts
	private static final String COUNT_LABEL = "STR";

	@Inject SequenceTargetingReagentService sqtrService;

	@Override
	protected List<?> getIngestSet(IngestDTO ingestDto) {
		return ingestDto.getStrIngestSet();
	}

	@Override
	protected Class<?> getIngestDtoClass() {
		return SequenceTargetingReagentDTO.class;
	}

	@Override
	protected void loadIngestSet(BulkLoadFileHistory bulkLoadFileHistory, IngestDTO ingestDto, Boolean cleanUp) {

		BulkManualLoad manual = (BulkManualLoad) bulkLoadFileHistory.getBulkLoad();
		Log.info("Running with: " + manual.getDataProvider().name());

		List<SequenceTargetingReagentDTO> sqtrs = ingestDto.getStrIngestSet();

		BackendBulkDataProvider dataProvider = manual.getDataProvider();

		List<Long> idsLoaded = new ArrayList<>();
		List<Long> idsBefore = new ArrayList<>();
		if (cleanUp) {
			idsBefore.addAll(sqtrService.getIdsByDataProvider(dataProvider.sourceOrganization));
			Log.debug("runLoad: Before: total " + idsBefore.size());
		}

		bulkLoadFileHistory.getBulkLoadFile().setRecordCount(sqtrs.size() + bulkLoadFileHistory.getBulkLoadFile().getRecordCount());
		bulkLoadFileDAO.merge(bulkLoadFileHistory.getBulkLoadFile());

		updateHistory(bulkLoadFileHistory);

		Set<String> refList = sqtrs.stream()
			.flatMap(obj -> Stream.ofNullable(obj.getReferenceCuries()).flatMap(List::stream))
			.collect(Collectors.toSet());

		referenceService.preLoadReferences(refList);

		boolean success = runLoad(sqtrService, bulkLoadFileHistory, dataProvider, sqtrs, idsLoaded, COUNT_LABEL);
		if (success && cleanUp) {
			runCleanup(sqtrService, bulkLoadFileHistory, dataProvider.name(), idsBefore, idsLoaded, COUNT_LABEL);
		}
		bulkLoadFileHistory.finishLoad();
		updateHistory(bulkLoadFileHistory);
		updateExceptions(bulkLoadFileHistory);
	}

}
