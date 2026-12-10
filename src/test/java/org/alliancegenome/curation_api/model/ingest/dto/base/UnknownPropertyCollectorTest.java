package org.alliancegenome.curation_api.model.ingest.dto.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.alliancegenome.curation_api.config.RestDefaultObjectMapper;
import org.alliancegenome.curation_api.interfaces.RejectUnknownProperties;
import org.alliancegenome.curation_api.model.ingest.dto.HTPExpressionDatasetAnnotationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.HTPExpressionDatasetSampleAnnotationDTO;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

class UnknownPropertyCollectorTest {

	// The ingest mapper itself (FAIL_ON_UNKNOWN_PROPERTIES = false), so this exercises the real path.
	private final ObjectMapper mapper = new RestDefaultObjectMapper().getMapper();

	@Test
	void linkMLNamesAreRecognised() throws Exception {
		String json = """
			{
				"where_expressed_statement": "whole organism",
				"htp_expression_sample_age_dto": { "stage_dto": { "stage_uberon_slim_term_names": ["UBERON:0000113"], "temporal_qualifier_names": [] } },
				"htp_expression_sample_location_dtos": [ { "anatomical_substructure_uberon_term_other": true } ],
				"genomic_information_dto": { "agm_identifier": "ZFIN:ZDB-FISH-1", "allele_identifier": "A:1", "biosample_agm_type_name": "fish" },
				"db_date_created": "2024-01-01T00:00:00Z"
			}
			""";
		HTPExpressionDatasetSampleAnnotationDTO dto = mapper.readValue(json, HTPExpressionDatasetSampleAnnotationDTO.class);

		assertEquals(List.of(), UnknownPropertyCollector.collect(dto));
		assertEquals("whole organism", dto.getWhereExpressedStatement());
		assertEquals("ZFIN:ZDB-FISH-1", dto.getGenomicInformationDto().getAgmIdentifier());
		assertEquals("A:1", dto.getGenomicInformationDto().getAlleleIdentifier());
		assertEquals("fish", dto.getGenomicInformationDto().getBioSampleAgmTypeName());
		assertEquals(List.of("UBERON:0000113"), dto.getHtpExpressionSampleAgeDto().getStageDto().getStageUberonSlimTermNames());
		assertTrue(dto.getHtpExpressionSampleLocationDtos().get(0).getAnatomicalSubstructureUberonTermOther());
	}

	@Test
	void unknownPropertiesAreReportedWithTheirPath() throws Exception {
		String json = """
			{
				"sample_bogus": 1,
				"htp_expression_sample_age_dto": { "stage_dto": { "stage_uberon_slim_terms": ["UBERON:0000113"] } },
				"htp_expression_sample_location_dtos": [ {}, { "anatomical_sub_structure_uberon_term_other": true } ],
				"genomic_information_dto": { "biosample_agm_curie": "ZFIN:ZDB-FISH-1" }
			}
			""";
		HTPExpressionDatasetSampleAnnotationDTO dto = mapper.readValue(json, HTPExpressionDatasetSampleAnnotationDTO.class);

		assertEquals(List.of(
			"sample_bogus",
			"htp_expression_sample_age_dto.stage_dto.stage_uberon_slim_terms",
			"htp_expression_sample_location_dtos[1].anatomical_sub_structure_uberon_term_other",
			"genomic_information_dto.biosample_agm_curie"),
			UnknownPropertyCollector.collect(dto).stream().sorted((a, b) -> order(a) - order(b)).toList());
	}

	@Test
	void unknownPropertiesAreNotSerialisedBack() throws Exception {
		HTPExpressionDatasetAnnotationDTO dto = mapper.readValue("{\"related_note\": {\"free_text\": \"x\"}}", HTPExpressionDatasetAnnotationDTO.class);

		assertEquals(List.of("related_note"), UnknownPropertyCollector.collect(dto));
		assertFalse(mapper.writeValueAsString(dto).contains("related_note"));
		assertFalse(mapper.writeValueAsString(dto).contains("unknownProperties"));
	}

	@Test
	void htpDtosRejectUnknownProperties() {
		assertTrue(HTPExpressionDatasetAnnotationDTO.class.isAnnotationPresent(RejectUnknownProperties.class));
		assertTrue(HTPExpressionDatasetSampleAnnotationDTO.class.isAnnotationPresent(RejectUnknownProperties.class));
	}

	// Field declaration order isn't guaranteed by reflection, so compare in a fixed order.
	private static int order(String path) {
		List<String> expected = List.of("sample_bogus", "htp_expression_sample_age_dto", "htp_expression_sample_location_dtos", "genomic_information_dto");
		for (int i = 0; i < expected.size(); i++) {
			if (path.startsWith(expected.get(i))) {
				return i;
			}
		}
		return expected.size();
	}
}
