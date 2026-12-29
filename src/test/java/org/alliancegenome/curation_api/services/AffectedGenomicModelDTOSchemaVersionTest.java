package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.AffectedGenomicModelDTO;
import org.junit.jupiter.api.Test;

/**
 * The schema version range the AGM load accepts, with its dependencies taken into account: the bulk upload
 * integration tests post records directly and never go through this check.
 */
class AffectedGenomicModelDTOSchemaVersionTest {

	private final APIVersionInfoService apiVersionInfoService = new APIVersionInfoService();
	private final AGRCurationSchemaVersion version = AffectedGenomicModelDTO.class.getAnnotation(AGRCurationSchemaVersion.class);

	@Test
	void acceptsFrom2120UpToTheLatestRelease() {
		assertEquals(List.of("2.12.0", LinkMLSchemaConstants.LATEST_RELEASE), apiVersionInfoService.getVersionRange(version));
	}

	@Test
	void isPartiallyImplemented() {
		// reagent_availability_name is not stored yet
		assertTrue(apiVersionInfoService.isPartiallyImplemented(AffectedGenomicModelDTO.class, version));
	}
}
