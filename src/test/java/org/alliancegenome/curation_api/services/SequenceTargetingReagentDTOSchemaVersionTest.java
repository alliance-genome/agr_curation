package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.SequenceTargetingReagentDTO;
import org.junit.jupiter.api.Test;

/**
 * The schema version range the STR load accepts, with its dependencies taken into account: the bulk upload
 * integration tests post records directly and never go through this check.
 */
class SequenceTargetingReagentDTOSchemaVersionTest {

	private final APIVersionInfoService apiVersionInfoService = new APIVersionInfoService();
	private final AGRCurationSchemaVersion version = SequenceTargetingReagentDTO.class.getAnnotation(AGRCurationSchemaVersion.class);

	@Test
	void acceptsFrom2140UpToTheLatestRelease() {
		assertEquals(List.of("2.14.0", LinkMLSchemaConstants.LATEST_RELEASE), apiVersionInfoService.getVersionRange(version));
	}
}
