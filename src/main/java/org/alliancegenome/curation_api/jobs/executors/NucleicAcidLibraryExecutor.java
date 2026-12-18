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
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
import org.alliancegenome.curation_api.services.NucleicAcidLibraryService;
import org.alliancegenome.curation_api.services.ReferenceService;
import org.alliancegenome.curation_api.services.helpers.SubmittedObjectIds;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6944: direct (LinkML) load of nucleic-acid libraries from nucleic_acid_library_ingest_set, for the
 * NUCLEIC_ACID_LIBRARY load type. Mirrors SequenceTargetingReagentExecutor.
 *
 * Cleanup follows SCRUM-7009: a library still in the file is kept even when it fails validation, and only those
 * left out of the file are removed (NucleicAcidLibraryService.deprecateOrDelete). A file without the ingest set,
 * or with an empty one, loads and removes nothing (LoadFileExecutor.execLoad).
 */
@ApplicationScoped
public class NucleicAcidLibraryExecutor extends LoadFileExecutor {

	private static final String COUNT_LABEL = "Nucleic Acid Library";

	@Inject NucleicAcidLibraryService nucleicAcidLibraryService;
	@Inject ReferenceService referenceService;

	@Override
	protected List<?> getIngestSet(IngestDTO ingestDto) {
		return ingestDto.getNucleicAcidLibraryIngestSet();
	}

	@Override
	protected Class<?> getIngestDtoClass() {
		return NucleicAcidLibraryDTO.class;
	}

	@Override
	protected void loadIngestSet(BulkLoadFileHistory bulkLoadFileHistory, IngestDTO ingestDto, Boolean cleanUp) {

		BulkManualLoad manual = (BulkManualLoad) bulkLoadFileHistory.getBulkLoad();
		BackendBulkDataProvider dataProvider = manual.getDataProvider();
		Log.info("Running with: " + dataProvider.name());

		List<NucleicAcidLibraryDTO> libraryDTOs = ingestDto.getNucleicAcidLibraryIngestSet();

		List<Long> idsLoaded = new ArrayList<>();
		List<Long> idsBefore = new ArrayList<>();
		List<Long> idsInFile = new ArrayList<>();
		if (cleanUp) {
			List<SubmittedObjectIds> existing = nucleicAcidLibraryService.getSubmittedObjectIdsByDataProvider(dataProvider.sourceOrganization);
			existing.forEach(record -> idsBefore.add(record.id()));
			idsInFile.addAll(idsOfSubmittedRecords(libraryDTOs, existing));
			Log.debug("runLoad: Before: total " + idsBefore.size());
		}

		bulkLoadFileHistory.getBulkLoadFile().setRecordCount(libraryDTOs.size() + bulkLoadFileHistory.getBulkLoadFile().getRecordCount());
		bulkLoadFileDAO.merge(bulkLoadFileHistory.getBulkLoadFile());

		updateHistory(bulkLoadFileHistory);

		Set<String> referenceCuries = libraryDTOs.stream()
			.flatMap(libraryDTO -> Stream.ofNullable(libraryDTO.getReferenceCuries()).flatMap(List::stream))
			.collect(Collectors.toSet());

		referenceService.preLoadReferences(referenceCuries);

		boolean success = runLoad(nucleicAcidLibraryService, bulkLoadFileHistory, dataProvider, libraryDTOs, idsLoaded, COUNT_LABEL);
		// runLoad stops a failing load only after 250 records, so a small file of failing records is checked here
		if (success && cleanUp && isSafeToCleanUp(bulkLoadFileHistory, COUNT_LABEL)) {
			idsLoaded.addAll(idsInFile);
			runCleanup(nucleicAcidLibraryService, bulkLoadFileHistory, dataProvider.name(), idsBefore, idsLoaded, COUNT_LABEL);
		}
		bulkLoadFileHistory.finishLoad();
		updateHistory(bulkLoadFileHistory);
		updateExceptions(bulkLoadFileHistory);
	}

}
