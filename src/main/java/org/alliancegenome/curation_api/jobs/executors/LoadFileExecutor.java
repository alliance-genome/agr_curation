package org.alliancegenome.curation_api.jobs.executors;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;

import org.alliancegenome.curation_api.config.RestDefaultObjectMapper;
import org.alliancegenome.curation_api.dao.loads.BulkLoadFileDAO;
import org.alliancegenome.curation_api.dao.loads.BulkLoadFileExceptionDAO;
import org.alliancegenome.curation_api.dao.loads.BulkLoadFileHistoryDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.enums.JobStatus;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.KnownIssueValidationException;
import org.alliancegenome.curation_api.exceptions.ObjectUpdateException;
import org.alliancegenome.curation_api.exceptions.ObjectUpdateException.ObjectUpdateExceptionData;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.interfaces.crud.BaseUpsertServiceInterface;
import org.alliancegenome.curation_api.jobs.util.SlackNotifier;
import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileException;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileHistory;
import org.alliancegenome.curation_api.model.ingest.dto.IngestDTO;
import org.alliancegenome.curation_api.model.ingest.dto.base.BaseDTO;
import org.alliancegenome.curation_api.model.ingest.dto.base.SubmittedObjectDTO;
import org.alliancegenome.curation_api.response.APIResponse;
import org.alliancegenome.curation_api.response.LoadHistoryResponce;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.APIVersionInfoService;
import org.alliancegenome.curation_api.services.base.BaseEntityCrudService;
import org.alliancegenome.curation_api.services.helpers.SubmittedObjectIds;
import org.alliancegenome.curation_api.services.processing.LoadProcessDisplayService;
import org.alliancegenome.curation_api.util.ProcessDisplayHelper;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.logging.Log;
import jakarta.inject.Inject;

public class LoadFileExecutor {

	protected static ObjectMapper mapper = new RestDefaultObjectMapper().getMapper();

	@Inject
	protected LoadProcessDisplayService loadProcessDisplayService;
	@Inject
	protected BulkLoadFileDAO bulkLoadFileDAO;
	@Inject
	protected BulkLoadFileHistoryDAO bulkLoadFileHistoryDAO;
	@Inject
	BulkLoadFileExceptionDAO bulkLoadFileExceptionDAO;
	@Inject
	APIVersionInfoService apiVersionInfoService;
	@Inject
	SlackNotifier slackNotifier;

	record IdObject(long id) {
	}

	protected void updateHistory(BulkLoadFileHistory history) {
		bulkLoadFileHistoryDAO.merge(history);
	}

	protected void updateExceptions(BulkLoadFileHistory history) {
		// bulkLoadFileHistoryDAO.merge(history);
		for (BulkLoadFileException e : history.getExceptions()) {
			bulkLoadFileExceptionDAO.merge(e);
		}
	}

	protected void addException(BulkLoadFileHistory history, ObjectUpdateExceptionData objectUpdateExceptionData) {
		BulkLoadFileException exception = new BulkLoadFileException();
		exception.setException(objectUpdateExceptionData);
		exception.setBulkLoadFileHistory(history);
		// history.getExceptions().add(exception);
		bulkLoadFileExceptionDAO.persist(exception);
		// bulkLoadFileHistoryDAO.merge(history);
	}

	protected String getVersionNumber(String versionString) {
		if (StringUtils.isBlank(versionString)) {
			return null;
		}
		if (versionString.startsWith("v")) {
			return versionString.substring(1);
		}
		return versionString;
	}

	private List<Integer> getVersionParts(String version) {
		List<String> stringParts = new ArrayList<String>(Arrays.asList(version.split("\\.")));
		List<Integer> intParts = new ArrayList<Integer>();
		for (String part : stringParts) {
			try {
				Integer intPart = Integer.parseInt(part);
				intParts.add(intPart);
			} catch (NumberFormatException e) {
				return null;
			}
		}

		while (intParts.size() < 3) {
			intParts.add(0);
		}

		return intParts;
	}

	protected boolean checkSchemaVersion(BulkLoadFileHistory bulkLoadFileHistory, Class<?> dtoClass) {
		if (bulkLoadFileHistory.getBulkLoadFile().getLinkMLSchemaVersion() == null) {
			bulkLoadFileHistory.setErrorMessage("Missing Schema Version");
			bulkLoadFileHistory.setBulkloadStatus(JobStatus.FAILED);
			bulkLoadFileHistoryDAO.merge(bulkLoadFileHistory);
			return false;
		}
		if (!validSchemaVersion(bulkLoadFileHistory.getBulkLoadFile().getLinkMLSchemaVersion(), dtoClass)) {
			bulkLoadFileHistory.setErrorMessage("Invalid Schema Version: " + bulkLoadFileHistory.getBulkLoadFile().getLinkMLSchemaVersion());
			bulkLoadFileHistory.setBulkloadStatus(JobStatus.FAILED);
			bulkLoadFileHistoryDAO.merge(bulkLoadFileHistory);
			return false;
		}
		return true;
	}

	/**
	 * Runs an ingest executor against the shared submission. An executor whose ingest set is
	 * absent or empty does nothing, and is never schema checked: a set the file does not carry
	 * cannot fail the load. Otherwise the schema version is checked here, against the executor's
	 * {@link #getIngestDtoClass()}, so no executor can skip it.
	 */
	public void execLoad(BulkLoadFileHistory bulkLoadFileHistory, IngestDTO ingestDto, Boolean cleanUp) {
		if (CollectionUtils.isEmpty(getIngestSet(ingestDto))) {
			return;
		}
		if (!checkSchemaVersion(bulkLoadFileHistory, getIngestDtoClass())) {
			return;
		}
		loadIngestSet(bulkLoadFileHistory, ingestDto, cleanUp);
	}

	/** The ingest set this executor loads from the submission. */
	protected List<?> getIngestSet(IngestDTO ingestDto) {
		throw new UnsupportedOperationException(getClass().getSimpleName() + " is not an ingest executor");
	}

	/** The DTO class whose schema version range an ingest executor accepts. */
	protected Class<?> getIngestDtoClass() {
		throw new UnsupportedOperationException(getClass().getSimpleName() + " is not an ingest executor");
	}

	/** Loads this executor's ingest set from the shared submission, after the schema check. */
	protected void loadIngestSet(BulkLoadFileHistory bulkLoadFileHistory, IngestDTO ingestDto, Boolean cleanUp) {
		throw new UnsupportedOperationException(getClass().getSimpleName() + " is not an ingest executor");
	}

	/**
	 * Parses the whole submission once; {@link #execLoad(BulkLoadFileHistory, IngestDTO, Boolean)}
	 * then checks the schema version for each executor.
	 */
	protected IngestDTO readIngestFile(BulkLoadFileHistory bulkLoadFileHistory) {
		try {
			IngestDTO ingestDto = mapper.readValue(new GZIPInputStream(new FileInputStream(bulkLoadFileHistory.getBulkLoadFile().getLocalFilePath())), IngestDTO.class);
			bulkLoadFileHistory.getBulkLoadFile().setLinkMLSchemaVersion(getVersionNumber(ingestDto.getLinkMLVersion()));
			if (StringUtils.isNotBlank(ingestDto.getAllianceMemberReleaseVersion())) {
				bulkLoadFileHistory.getBulkLoadFile().setAllianceMemberReleaseVersion(ingestDto.getAllianceMemberReleaseVersion());
			}

			bulkLoadFileDAO.merge(bulkLoadFileHistory.getBulkLoadFile());

			return ingestDto;
		} catch (Exception e) {
			failLoad(bulkLoadFileHistory, e);
			e.printStackTrace();
		}
		return null;
	}

	protected boolean validSchemaVersion(String submittedSchemaVersion, Class<?> dtoClass) {

		List<String> versionRange = apiVersionInfoService.getVersionRange(dtoClass.getAnnotation(AGRCurationSchemaVersion.class));
		List<Integer> minVersionParts = getVersionParts(versionRange.get(0));
		List<Integer> maxVersionParts = getVersionParts(versionRange.get(1));
		List<Integer> fileVersionParts = getVersionParts(submittedSchemaVersion);

		if (minVersionParts == null || maxVersionParts == null || fileVersionParts == null) {
			return false;
		}

		// check not lower than min version
		if (fileVersionParts.get(0) < minVersionParts.get(0)) {
			return false;
		}
		if (fileVersionParts.get(0).equals(minVersionParts.get(0))) {
			if (fileVersionParts.get(1) < minVersionParts.get(1)) {
				return false;
			}
			if (fileVersionParts.get(1).equals(minVersionParts.get(1))) {
				if (fileVersionParts.get(2) < minVersionParts.get(2)) {
					return false;
				}
			}
		}
		// check not higher than max version
		if (fileVersionParts.get(0) > maxVersionParts.get(0)) {
			return false;
		}
		if (fileVersionParts.get(0).equals(maxVersionParts.get(0))) {
			if (fileVersionParts.get(1) > maxVersionParts.get(1)) {
				return false;
			}
			if (fileVersionParts.get(1).equals(maxVersionParts.get(1))) {
				if (fileVersionParts.get(2) > maxVersionParts.get(2)) {
					return false;
				}
			}
		}

		return true;
	}

	public <E extends AuditedObject, T extends BaseDTO> APIResponse runLoadApi(BaseUpsertServiceInterface<E, T> service, String dataProviderName, List<T> objectList) {
		List<Long> idsLoaded = new ArrayList<>();
		BulkLoadFileHistory history = new BulkLoadFileHistory(objectList.size());
		history = bulkLoadFileHistoryDAO.persist(history);
		BackendBulkDataProvider dataProvider = null;
		if (dataProviderName != null) {
			dataProvider = BackendBulkDataProvider.valueOf(dataProviderName);
		}
		runLoad(service, history, dataProvider, objectList, idsLoaded, true, "Records");
		history.finishLoad();
		return new LoadHistoryResponce(history);
	}

	/**
	 * The history count label for an ingest set: its name without "_ingest_set", underscores as
	 * spaces and each word capitalised, so cassette_genomic_entity_association_ingest_set counts as
	 * "Cassette Genomic Entity Association". Executors sharing one history count apart this way.
	 */
	protected static String countLabel(String ingestSetName) {
		return Arrays.stream(StringUtils.removeEnd(ingestSetName, "_ingest_set").split("_"))
			.map(StringUtils::capitalize)
			.collect(Collectors.joining(" "));
	}

	protected <E extends AuditedObject, T extends BaseDTO> boolean runLoad(BaseUpsertServiceInterface<E, T> service, BulkLoadFileHistory history, BackendBulkDataProvider dataProvider, List<T> objectList, List<Long> idsAdded) {
		return runLoad(service, history, dataProvider, objectList, idsAdded, true, "Records");
	}

	protected <E extends AuditedObject, T extends BaseDTO> boolean runLoad(BaseUpsertServiceInterface<E, T> service, BulkLoadFileHistory history, BackendBulkDataProvider dataProvider, List<T> objectList, List<Long> idsAdded, Boolean terminateFailing) {
		return runLoad(service, history, dataProvider, objectList, idsAdded, terminateFailing, "Records");
	}

	protected <E extends AuditedObject, T extends BaseDTO> boolean runLoad(BaseUpsertServiceInterface<E, T> service, BulkLoadFileHistory history, BackendBulkDataProvider dataProvider, List<T> objectList, List<Long> idsAdded, String countType) {
		return runLoad(service, history, dataProvider, objectList, idsAdded, true, countType);
	}

	protected <E extends AuditedObject, T extends BaseDTO> boolean runLoad(BaseUpsertServiceInterface<E, T> service, BulkLoadFileHistory history, BackendBulkDataProvider dataProvider, List<T> objectList, List<Long> idsAdded, Boolean terminateFailing, String countType) {
		String dataType = "";
		if (CollectionUtils.isNotEmpty(objectList)) {
			dataType = objectList.get(0).getClass().getSimpleName();
			dataType = dataType.replace("FmsDTO", "");
			dataType = dataType.replace("DTO", "");
		}
		return runLoad(service, history, dataProvider, objectList, idsAdded, terminateFailing, countType, dataType);
	}

	protected <E extends AuditedObject, T extends BaseDTO> boolean runLoad(BaseUpsertServiceInterface<E, T> service, BulkLoadFileHistory history, BackendBulkDataProvider dataProvider, List<T> objectList, List<Long> idsAdded, Boolean terminateFailing, String countType, String dataType) {
		if (Thread.currentThread().isInterrupted()) {
			history.setErrorMessage(ApiErrorException.INTERRUPTED_MESSAGE);
			throw new RuntimeException(ApiErrorException.INTERRUPTED_MESSAGE);
		}
		ProcessDisplayHelper ph = new ProcessDisplayHelper();
		ph.addDisplayHandler(loadProcessDisplayService);
		if (CollectionUtils.isNotEmpty(objectList)) {
			String loadMessage = dataType + " update";
			if (dataProvider != null) {
				loadMessage = loadMessage + " for " + dataProvider.name();
			}
			ph.startProcess(loadMessage, objectList.size());

			history.setCount(countType, objectList.size());
			updateHistory(history);
			for (T dtoObject : objectList) {
				try {
					ObjectResponse<E> dbObject = service.upsert(dtoObject, dataProvider);
					if (dbObject.hasWarnings()) {
						for (Entry<String, String> entry : dbObject.getWarningMessages().entrySet()) {
							history.incrementWarnings(countType);
						}
						addException(history, new ObjectUpdateExceptionData(dtoObject, dbObject.warningMessagesString(), null));
					}
					history.incrementCompleted(countType);
					if (idsAdded != null) {
						idsAdded.add(dbObject.getEntity().getId());
					}
				} catch (ObjectUpdateException e) {
					history.incrementFailed(countType);
					addException(history, e.getData());
				} catch (KnownIssueValidationException e) {
					Log.debug(e.getMessage());
					history.incrementSkipped(countType);
				} catch (Exception e) {
					e.printStackTrace();
					history.incrementFailed(countType);
					// SCRUM-6219: e is typically Quarkus' ArcUndeclaredThrowableException, whose own
					// getMessage() is the opaque "Error invoking subclass method". Record the unwrapped
					// cause-chain message so the real underlying error is captured, not the wrapper.
					addException(history, new ObjectUpdateExceptionData(dtoObject, unwrapExceptionMessage(e), e.getStackTrace()));
				}
				if (terminateFailing && history.getErrorRate(countType) > 0.25) {
					Log.error("Failure Rate > 25% aborting load");
					updateHistory(history);
					updateExceptions(history);
					failLoadAboveErrorRateCutoff(history);
					return false;
				}
				ph.progressProcess();
				if (Thread.currentThread().isInterrupted()) {
					history.setErrorMessage(ApiErrorException.INTERRUPTED_MESSAGE);
					throw new RuntimeException(ApiErrorException.INTERRUPTED_MESSAGE);
				}
			}
			updateHistory(history);
			updateExceptions(history);
			ph.finishProcess();
			return terminateFailing || isSafeToCleanUp(history, countType);
		}
		Log.warn("No records to load, skipping cleanup");
		return false;
	}

	/**
	 * Whether a load that counts its own records went well enough to run the cleanup. Failed records are
	 * not in the list of loaded ids, so the cleanup would delete what they were meant to update.
	 */
	protected boolean isSafeToCleanUp(BulkLoadFileHistory history) {
		return isSafeToCleanUp(history, "Records");
	}

	/** The same check for a load that counts its records under other names. Every one of them has to pass. */
	protected boolean isSafeToCleanUp(BulkLoadFileHistory history, String... countTypes) {
		for (String countType : countTypes) {
			long failed = history.getCount(countType).getFailed();
			long attempted = failed + history.getCount(countType).getCompleted();
			if (attempted == 0) {
				Log.warn("No " + countType + " were loaded, skipping cleanup");
				return false;
			}
			if ((double) failed / attempted > 0.25) {
				Log.error(countType + " failure rate > 25% skipping cleanup");
				failLoadAboveErrorRateCutoff(history);
				return false;
			}
		}
		return true;
	}

	/**
	 * SCRUM-7009 (safe cleanup): the ids of the existing records that a file names, whether or not they load.
	 *
	 * runLoad adds only the records that loaded to its ids, so a record that is still in the file but now fails
	 * validation would otherwise be deleted by runCleanup. Adding these ids to the loaded ones keeps it. Records
	 * are matched as the direct loads identify them: by primary external id, otherwise by MOD internal id,
	 * against {@code existing}, the provider's records as they were before the load.
	 */
	protected static List<Long> idsOfSubmittedRecords(List<? extends SubmittedObjectDTO> dtos, List<SubmittedObjectIds> existing) {
		Map<String, List<Long>> idsByPrimaryExternalId = new HashMap<>();
		Map<String, List<Long>> idsByModInternalId = new HashMap<>();
		for (SubmittedObjectIds record : existing) {
			if (StringUtils.isNotBlank(record.primaryExternalId())) {
				idsByPrimaryExternalId.computeIfAbsent(record.primaryExternalId(), identifier -> new ArrayList<>()).add(record.id());
			}
			if (StringUtils.isNotBlank(record.modInternalId())) {
				idsByModInternalId.computeIfAbsent(record.modInternalId(), identifier -> new ArrayList<>()).add(record.id());
			}
		}

		List<Long> ids = new ArrayList<>();
		for (SubmittedObjectDTO dto : dtos) {
			List<Long> matches = null;
			if (StringUtils.isNotBlank(dto.getPrimaryExternalId())) {
				matches = idsByPrimaryExternalId.get(dto.getPrimaryExternalId());
			} else if (StringUtils.isNotBlank(dto.getModInternalId())) {
				matches = idsByModInternalId.get(dto.getModInternalId());
			}
			if (matches != null) {
				ids.addAll(matches);
			}
		}
		return ids;
	}

	protected <S extends BaseEntityCrudService<?, ?>> void runCleanup(S service, BulkLoadFileHistory history, String dataProviderName, List<Long> annotationIdsBefore, List<Long> annotationIdsAfter, String loadTypeString) {
		runCleanup(service, history, dataProviderName, annotationIdsBefore, annotationIdsAfter, loadTypeString, false);
	}

	// The following methods are for bulk validation
	protected <S extends BaseEntityCrudService<?, ?>> void runCleanup(S service, BulkLoadFileHistory history, String dataProviderName, List<Long> annotationIdsBefore, List<Long> annotationIdsAfter, String loadTypeString, Boolean deprecate) {
		if (Thread.currentThread().isInterrupted()) {
			history.setErrorMessage(ApiErrorException.INTERRUPTED_MESSAGE);
			throw new RuntimeException(ApiErrorException.INTERRUPTED_MESSAGE);
		}
		Log.debug("runCleanup: After: " + dataProviderName + " " + annotationIdsAfter.size());

		Set<Long> distinctAfter = new LinkedHashSet<>(annotationIdsAfter);
		Log.debug("runCleanup: Distinct: " + dataProviderName + " " + distinctAfter.size());

		List<Long> idsToRemove = new ArrayList<>();
		for (Long id : annotationIdsBefore) {
			if (!distinctAfter.contains(id)) {
				idsToRemove.add(id);
			}
		}
		Log.debug("runCleanup: Remove: " + dataProviderName + " " + idsToRemove.size());

		String countType = loadTypeString + " Deleted";

		long existingDeletes = history.getCount(countType).getTotal() == null ? 0 : history.getCount(countType).getTotal();
		history.setCount(countType, idsToRemove.size() + existingDeletes);

		String loadDescription = dataProviderName + " " + loadTypeString + " bulk load (" + history.getBulkLoadFile().getMd5Sum() + ")";

		updateHistory(history);
		Log.info("Updated history ready to delete");
		
		if (!deprecate) {
			// Batch delete path — bulk JPQL DELETE, fall back to per-row on FK errors
			int batchSize = 3000;
			ProcessDisplayHelper ph = new ProcessDisplayHelper(10000);
			ph.startProcess("Deletion/deprecation in batches: " + dataProviderName + " " + loadTypeString, idsToRemove.size() / batchSize);

			for (int i = 0; i < idsToRemove.size(); i += batchSize) {
				int end = Math.min(i + batchSize, idsToRemove.size());
				List<Long> batch = idsToRemove.subList(i, end);
				try {
					service.removeByIds(batch);
					for (int j = 0; j < batch.size(); j++) {
						history.incrementCompleted(countType);
					}
				} catch (Exception batchEx) {
					// FK constraint or other error — fall back to per-row for this batch
					Log.warn("Batch delete failed, falling back to per-row: " + unwrapExceptionMessage(batchEx), batchEx);
					for (Long id : batch) {
						try {
							service.deprecateOrDelete(id, false, loadDescription, false);
							history.incrementCompleted(countType);
						} catch (Exception e) {
							e.printStackTrace();
							history.incrementFailed(countType);
							addException(history, new ObjectUpdateExceptionData(new IdObject(id), unwrapExceptionMessage(e), e.getStackTrace()));
						}
					}
				}
				if (history.getErrorRate(countType) > 0.25) {
					Log.error(countType + " failure rate > 25% aborting load");
					failLoadAboveErrorRateCutoff(history);
					break;
				}
				if (Thread.currentThread().isInterrupted()) {
					history.setErrorMessage("Thread isInterrupted");
					throw new RuntimeException("Thread isInterrupted");
				}
				ph.progressProcess();
			}
			ph.finishProcess();
		} else {
			// Deprecate path — per-row update (sets obsolete=true)
			ProcessDisplayHelper ph = new ProcessDisplayHelper(10000);
			ph.startProcess("Deletion/deprecation of: " + dataProviderName + " " + loadTypeString, idsToRemove.size());

			for (Long id : idsToRemove) {
				try {
					service.deprecateOrDelete(id, false, loadDescription, deprecate);
					history.incrementCompleted(countType);
				} catch (Exception e) {
					e.printStackTrace();
					history.incrementFailed(countType);
					addException(history, new ObjectUpdateExceptionData(new IdObject(id), unwrapExceptionMessage(e), e.getStackTrace()));
				}
				if (history.getErrorRate(countType) > 0.25) {
					Log.error(countType + " failure rate > 25% aborting load");
					failLoadAboveErrorRateCutoff(history);
					break;
				}
				ph.progressProcess();
				if (Thread.currentThread().isInterrupted()) {
					history.setErrorMessage(ApiErrorException.INTERRUPTED_MESSAGE);
					throw new RuntimeException(ApiErrorException.INTERRUPTED_MESSAGE);
				}
			}
			ph.finishProcess();
		}
		Log.info("Saving history");
		updateHistory(history);
		updateExceptions(history);
		Log.info("Finished cleanup");
	}

	protected void failLoad(BulkLoadFileHistory bulkLoadFileHistory, Exception e) {
		Set<String> errorMessages = new LinkedHashSet<String>();
		errorMessages.add(e.getMessage());
		errorMessages.add(e.getLocalizedMessage());
		// ObjectUpdateException carries its message in its data payload rather than in the
		// Throwable, so getMessage()/getLocalizedMessage() above are null for it. Pull the
		// real message(s) from the data so the failure isn't recorded as "null".
		if (e instanceof ObjectUpdateException oue && oue.getData() != null) {
			errorMessages.add(oue.getData().getMessage());
			if (oue.getData().getMessages() != null) {
				errorMessages.addAll(oue.getData().getMessages());
			}
		}
		Throwable cause = e.getCause();
		while (cause != null) {
			errorMessages.add(cause.getMessage());
			cause = cause.getCause();
		}
		errorMessages.removeIf(msg -> msg == null);
		String errorMessage = String.join("|", errorMessages);
		bulkLoadFileHistory.setErrorMessage(errorMessage);
		bulkLoadFileHistory.setBulkloadStatus(JobStatus.FAILED);
		updateHistory(bulkLoadFileHistory);

		// Also surface the failure in the exception list (bulkloadfileexception), not only
		// as the errorMessage banner.
		ObjectUpdateExceptionData exceptionData = (e instanceof ObjectUpdateException oueData && oueData.getData() != null)
			? oueData.getData()
			: new ObjectUpdateExceptionData(null, errorMessage, e.getStackTrace());
		addException(bulkLoadFileHistory, exceptionData);
	}

	/**
	 * SCRUM-6219: builds a meaningful message from an exception whose own getMessage() may be an
	 * opaque wrapper (e.g. Quarkus' ArcUndeclaredThrowableException -> "Error invoking subclass
	 * method", thrown when an exception escapes an intercepted @Transactional/CDI subclass method).
	 * Walks the full cause chain and joins the distinct non-null messages so the real underlying
	 * error (FK violation, Hibernate Search failure, etc.) is recorded rather than the wrapper.
	 * Also extracts ObjectUpdateException data messages (which live in the payload, not the
	 * Throwable) at every level of the chain. Mirrors the unwrapping already done in failLoad().
	 */
	public static String unwrapExceptionMessage(Throwable e) {
		Set<String> messages = new LinkedHashSet<>();
		Throwable cause = e;
		while (cause != null) {
			messages.add(cause.getMessage());
			messages.add(cause.getLocalizedMessage());
			if (cause instanceof ObjectUpdateException oue && oue.getData() != null) {
				messages.add(oue.getData().getMessage());
				if (oue.getData().getMessages() != null) {
					messages.addAll(oue.getData().getMessages());
				}
			}
			cause = cause.getCause();
		}
		messages.removeIf(msg -> msg == null);
		return messages.isEmpty() ? e.toString() : String.join("|", messages);
	}

	protected void failLoadAboveErrorRateCutoff(BulkLoadFileHistory bulkLoadFileHistory) {
		bulkLoadFileHistory.setBulkloadStatus(JobStatus.FAILED);
		bulkLoadFileHistory.setErrorMessage("Failure rate exceeded cutoff");
		updateHistory(bulkLoadFileHistory);
	}
}
