package org.alliancegenome.curation_api.jobs.executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
import org.alliancegenome.curation_api.services.helpers.SubmittedObjectIds;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-7009 (safe cleanup), first used by SCRUM-6944: every existing record a file names is kept by cleanup,
 * whether or not it loads, and is matched the way the direct loads identify records.
 */
class LoadFileExecutorSubmittedRecordsTest {

	private final List<SubmittedObjectIds> existing = List.of(
		new SubmittedObjectIds(1L, "ZFIN:LIB-1", null),
		new SubmittedObjectIds(2L, null, "lib-2"),
		new SubmittedObjectIds(3L, "ZFIN:LIB-3", null),
		new SubmittedObjectIds(4L, null, "lib-4"));

	@Test
	void keepsTheRecordsTheFileNamesByEitherIdentifier() {
		List<NucleicAcidLibraryDTO> dtos = List.of(library("ZFIN:LIB-1", null), library(null, "lib-2"));

		assertEquals(List.of(1L, 2L), LoadFileExecutor.idsOfSubmittedRecords(dtos, existing));
	}

	@Test
	void ignoresNewRecordsAndRecordsWithoutAnIdentifier() {
		List<NucleicAcidLibraryDTO> dtos = List.of(library("ZFIN:LIB-NEW", null), library(null, "lib-new"), library(null, null));

		assertTrue(LoadFileExecutor.idsOfSubmittedRecords(dtos, existing).isEmpty());
	}

	/** The primary external id identifies the record, as in the validator: a MOD internal id beside it is not looked up. */
	@Test
	void matchesByPrimaryExternalIdFirst() {
		List<NucleicAcidLibraryDTO> dtos = List.of(library("ZFIN:LIB-3", "lib-4"));

		assertEquals(List.of(3L), LoadFileExecutor.idsOfSubmittedRecords(dtos, existing));
	}

	/** The identifiers are matched exactly: a primary external id is not looked up among the MOD internal ids. */
	@Test
	void doesNotMixTheTwoIdentifiers() {
		List<NucleicAcidLibraryDTO> dtos = List.of(library("lib-2", null), library(null, "ZFIN:LIB-1"));

		assertTrue(LoadFileExecutor.idsOfSubmittedRecords(dtos, existing).isEmpty());
	}

	private static NucleicAcidLibraryDTO library(String primaryExternalId, String modInternalId) {
		NucleicAcidLibraryDTO dto = new NucleicAcidLibraryDTO();
		dto.setPrimaryExternalId(primaryExternalId);
		dto.setModInternalId(modInternalId);
		return dto;
	}
}
