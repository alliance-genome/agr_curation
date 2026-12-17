package org.alliancegenome.curation_api.jobs.executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import org.alliancegenome.curation_api.dao.loads.BulkLoadFileHistoryDAO;
import org.alliancegenome.curation_api.enums.JobStatus;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileHistory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoadFileExecutorTest {

	private LoadFileExecutor executor;

	@BeforeEach
	void setUp() {
		executor = new LoadFileExecutor();
		executor.bulkLoadFileHistoryDAO = mock(BulkLoadFileHistoryDAO.class);
	}

	private static BulkLoadFileHistory history(int completed, int failed) {
		BulkLoadFileHistory history = new BulkLoadFileHistory(completed + failed);
		for (int i = 0; i < completed; i++) {
			history.incrementCompleted();
		}
		for (int i = 0; i < failed; i++) {
			history.incrementFailed();
		}
		return history;
	}

	@Test
	void cleansUpWhenAtMostAQuarterOfTheRecordsFailed() {
		assertTrue(executor.isSafeToCleanUp(history(4, 0)));
		assertTrue(executor.isSafeToCleanUp(history(3, 1)));
	}

	@Test
	void failsTheLoadAndSkipsTheCleanupWhenMoreFailed() {
		BulkLoadFileHistory history = history(2, 1);
		assertFalse(executor.isSafeToCleanUp(history));
		assertEquals(JobStatus.FAILED, history.getBulkloadStatus());
	}

	@Test
	void checksEveryCountType() {
		BulkLoadFileHistory history = new BulkLoadFileHistory();
		history.incrementCompleted("Entities");
		assertFalse(executor.isSafeToCleanUp(history, "Entities", "Locations"));
		history.incrementCompleted("Locations");
		assertTrue(executor.isSafeToCleanUp(history, "Entities", "Locations"));
		history.incrementFailed("Locations");
		assertFalse(executor.isSafeToCleanUp(history, "Entities", "Locations"));
		assertEquals(JobStatus.FAILED, history.getBulkloadStatus());
	}

	@Test
	void skipsTheCleanupWhenNothingWasLoaded() {
		assertFalse(executor.isSafeToCleanUp(history(0, 0)));
	}
}
