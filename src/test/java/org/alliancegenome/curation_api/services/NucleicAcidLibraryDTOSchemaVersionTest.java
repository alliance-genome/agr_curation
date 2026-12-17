package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-6944: the schema version range the nucleic acid library load accepts, with its dependencies taken into
 * account: the bulk upload integration tests post records directly and never go through this check.
 */
class NucleicAcidLibraryDTOSchemaVersionTest {

	private final APIVersionInfoService apiVersionInfoService = new APIVersionInfoService();
	private final AGRCurationSchemaVersion version = NucleicAcidLibraryDTO.class.getAnnotation(AGRCurationSchemaVersion.class);

	@Test
	void acceptsFrom2210UpToTheLatestRelease() {
		assertEquals(List.of("2.21.0", LinkMLSchemaConstants.LATEST_RELEASE), apiVersionInfoService.getVersionRange(version));
	}

	@Test
	void isSubmittedAndFullyImplemented() {
		assertTrue(version.submitted());
		assertFalse(apiVersionInfoService.isPartiallyImplemented(NucleicAcidLibraryDTO.class, version));
	}
}
