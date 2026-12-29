package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.alliancegenome.curation_api.constants.LinkMLSchemaConstants;
import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.AntibodyDTO;
import org.junit.jupiter.api.Test;

/**
 * The schema version range the antibody load accepts, with its dependencies taken into account: the bulk upload
 * integration tests post records directly and never go through this check.
 */
class AntibodyDTOSchemaVersionTest {

	private final APIVersionInfoService apiVersionInfoService = new APIVersionInfoService();
	private final AGRCurationSchemaVersion version = AntibodyDTO.class.getAnnotation(AGRCurationSchemaVersion.class);

	@Test
	void acceptsFrom2180UpToTheLatestRelease() {
		assertEquals(List.of("2.18.0", LinkMLSchemaConstants.LATEST_RELEASE), apiVersionInfoService.getVersionRange(version));
	}

	@Test
	void isPartiallyImplemented() {
		// antibody_synonym_dtos and reagent_availability_name are not stored yet
		assertTrue(apiVersionInfoService.isPartiallyImplemented(AntibodyDTO.class, version));
	}
}
