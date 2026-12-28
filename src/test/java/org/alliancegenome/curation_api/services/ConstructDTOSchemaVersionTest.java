package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.alliancegenome.curation_api.interfaces.AGRCurationSchemaVersion;
import org.alliancegenome.curation_api.model.ingest.dto.ConstructDTO;
import org.junit.jupiter.api.Test;

/**
 * The schema version range the construct load accepts, with its dependencies taken into account: the bulk upload
 * integration tests post records directly and never go through this check.
 */
class ConstructDTOSchemaVersionTest {

	private final APIVersionInfoService apiVersionInfoService = new APIVersionInfoService();
	private final AGRCurationSchemaVersion version = ConstructDTO.class.getAnnotation(AGRCurationSchemaVersion.class);

	@Test
	void acceptsFrom2190UpTo2220() {
		// ReagentDTO sets the maximum: it does not have reagent_availability_name, added in 2.23.0, yet
		assertEquals(List.of("2.19.0", "2.22.0"), apiVersionInfoService.getVersionRange(version));
	}

	@Test
	void isPartiallyImplemented() {
		// construct_sequence_dtos and construct_progenitor_clone_identifiers are not stored yet
		assertTrue(apiVersionInfoService.isPartiallyImplemented(ConstructDTO.class, version));
	}
}
