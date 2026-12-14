package org.alliancegenome.curation_api.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verifyNoInteractions;

import org.alliancegenome.curation_api.model.output.APIVersionInfo;
import org.alliancegenome.curation_api.services.APIVersionInfoService;
import org.junit.jupiter.api.Test;

class APIVersionInfoControllerTest {

	@Test
	void repeatedRequestsReuseSchemaMetadataButReturnIndependentMaps() {
		APIVersionInfoController controller = new APIVersionInfoController();
		controller.apiVersionInfoService = spy(new APIVersionInfoService());
		controller.esHost = "first,second";
		controller.name = "agr_curation_api";
		controller.version = "1.2.3";
		controller.env = "test";
		controller.matiURL = "https://mati.example.org";
		controller.buildSchemaMaps();
		clearInvocations(controller.apiVersionInfoService);

		APIVersionInfo first = controller.get();
		APIVersionInfo second = controller.get();
		verifyNoInteractions(controller.apiVersionInfoService);
		assertEquals(first, second);
		assertEquals("first", second.getEsHost());
		assertEquals(controller.name, second.getName());
		assertEquals(controller.version, second.getVersion());
		assertEquals(controller.env, second.getEnv());
		assertEquals(controller.matiURL, second.getMatiHost());

		first.getAgrCurationSchemaVersions().clear();
		first.getSubmittedClassSchemaVersions().clear();
		assertTrue(second.getSubmittedClassSchemaVersions().containsKey("VariantDTO"));
		assertTrue(second.getAgrCurationSchemaVersions().entrySet().containsAll(second.getSubmittedClassSchemaVersions().entrySet()));
		assertTrue(second.getAgrCurationSchemaVersions().get("SequenceTargetingReagent").endsWith(" (partial)"));
		assertFalse(second.getSubmittedClassSchemaVersions().containsKey("SequenceTargetingReagent"));
	}
}
