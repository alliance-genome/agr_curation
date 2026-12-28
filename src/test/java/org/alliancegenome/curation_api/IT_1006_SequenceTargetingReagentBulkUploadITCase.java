package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.resources.TestContainerResource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;
import io.restassured.RestAssured;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.response.Response;

/**
 * SCRUM-6713: direct (LinkML) submission of sequence targeting reagents.
 *
 * Runs after every case that uses the STR the FMS case (605) loads, ZFIN:ZDB-TALEN-180503-1, and starts by
 * loading that same STR directly, the way the MODs move over: the record must be updated in place,
 * keeping its id and AGRKB curie.
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("1006 - Sequence Targeting Reagent bulk upload")
@Order(1006)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_1006_SequenceTargetingReagentBulkUploadITCase extends BaseITCase {

	@BeforeEach
	public void init() {
		RestAssured.config = RestAssuredConfig.config()
				.httpClient(HttpClientConfig.httpClientConfig()
					.setParam("http.socket.timeout", 60000)
					.setParam("http.connection.timeout", 60000));
	}

	private final String strId = "ZFIN:ZDB-TALEN-180503-1";
	private final String newStrId = "ZFIN:ZDB-CRISPR-STRTEST-1";
	private final String reference = "AGRKB:000000001";
	private final String reference2 = "AGRKB:000000021";

	private final String strType = "SO:0000059";
	private final String strTypeName = "nuclease_binding_site";
	private final String strType2 = "SO:0001429";
	private final String strType2Name = "DNA_binding_site";
	private final String obsoleteStrType = "SO:7174000";

	private final String bulkPostEndpoint = "/api/sqtr/bulk/ZFIN/strs";
	private final String getEndpoint = "/api/sqtr/";
	private final String testFilePath = "src/test/resources/bulk/13_sequence_targeting_reagent/";

	@Test
	@Order(1)
	public void sqtrBulkUploadCheckFields() throws Exception {
		createSoTerm(strType, strTypeName, false);
		createSoTerm(strType2, strType2Name, false);
		createSoTerm(obsoleteStrType, "obsolete_str_type", true);

		SequenceTargetingReagent fmsStr = getSequenceTargetingReagent(strId);

		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "AF_01_all_fields.json", 2);

		RestAssured.given().
			when().
			get(getEndpoint + strId).
			then().
			statusCode(200).
			body("entity.id", is(fmsStr.getId().intValue())).
			body("entity.curie", is(fmsStr.getCurie())).
			body("entity.primaryExternalId", is(strId)).
			body("entity.internal", is(true)).
			body("entity.obsolete", is(true)).
			body("entity.createdBy.uniqueId", is("STRTEST:Person0001")).
			body("entity.updatedBy.uniqueId", is("STRTEST:Person0002")).
			body("entity.dateCreated", is(OffsetDateTime.parse("2022-03-09T22:10:12Z").toString())).
			body("entity.dateUpdated", is(OffsetDateTime.parse("2022-03-10T22:10:12Z").toString())).
			body("entity.name", is("TALEN-inhbaa")).
			body("entity.strType.curie", is(strType)).
			body("entity.strType.name", is(strTypeName)).
			body("entity.taxon.curie", is("NCBITaxon:7955")).
			body("entity.references", hasSize(1)).
			body("entity.references[0].curie", is(reference)).
			body("entity.synonyms", containsInAnyOrder("#4")).
			body("entity.secondaryIdentifiers", containsInAnyOrder("ZFIN:ZDB-MRKRSEQ-100429-7")).
			body("entity.crossReferences", hasSize(1)).
			body("entity.crossReferences[0].referencedCurie", is("STRTEST:xref0001")).
			body("entity.dataProvider.abbreviation", is("ZFIN")).
			body("entity.dataProviderCrossReference.referencedCurie", is(strId)).
			body("entity.relatedNotes", hasSize(1)).
			body("entity.relatedNotes[0].freeText", is("Test STR note")).
			body("entity.relatedNotes[0].noteType.name", is("comment")).
			body("entity.relatedNotes[0].internal", is(false)).
			body("entity.relatedNotes[0].obsolete", is(true)).
			body("entity.relatedNotes[0].references[0].curie", is(reference));

		RestAssured.given().
			when().
			get(getEndpoint + newStrId).
			then().
			statusCode(200).
			body("entity.primaryExternalId", is(newStrId)).
			body("entity.name", is("CRISPR1-strtest")).
			body("entity", not(hasKey("strType"))).
			body("entity.taxon.curie", is("NCBITaxon:7955"));
	}

	@Test
	@Order(2)
	public void sqtrBulkUploadUpdateFields() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "UD_01_update_all_except_default_fields.json");

		RestAssured.given().
			when().
			get(getEndpoint + strId).
			then().
			statusCode(200).
			body("entity.internal", is(false)).
			body("entity.obsolete", is(false)).
			body("entity.createdBy.uniqueId", is("STRTEST:Person0002")).
			body("entity.updatedBy.uniqueId", is("STRTEST:Person0001")).
			body("entity.dateCreated", is(OffsetDateTime.parse("2022-03-19T22:10:12Z").toString())).
			body("entity.dateUpdated", is(OffsetDateTime.parse("2022-03-20T22:10:12Z").toString())).
			body("entity.name", is("TALEN-inhbaa-update")).
			body("entity.strType.curie", is(strType2)).
			body("entity.references", hasSize(1)).
			body("entity.references[0].curie", is(reference2)).
			body("entity.synonyms", containsInAnyOrder("#4a", "#4b")).
			body("entity.secondaryIdentifiers", containsInAnyOrder("ZFIN:ZDB-MRKRSEQ-100429-8")).
			body("entity.crossReferences", hasSize(1)).
			body("entity.crossReferences[0].referencedCurie", is("STRTEST:xref0002")).
			body("entity.relatedNotes", hasSize(1)).
			body("entity.relatedNotes[0].freeText", is("Test STR note update")).
			body("entity.relatedNotes[0].noteType.name", is("comment")).
			body("entity.relatedNotes[0].internal", is(true)).
			body("entity.relatedNotes[0].obsolete", is(false));
	}

	@Test
	@Order(3)
	public void strTypeIsSearchableAndSortable() throws Exception {
		searchByStrTypeOnceIndexed("strType.name", strType2Name).then().
			statusCode(200).
			body("totalResults", is(1)).
			body("results[0].primaryExternalId", is(strId)).
			body("results[0].strType.curie", is(strType2)).
			body("results[0].strType.name", is(strType2Name));

		searchByStrTypeOnceIndexed("strType.curie", strType2).then().
			statusCode(200).
			body("totalResults", is(1)).
			body("results[0].primaryExternalId", is(strId));
	}

	@Test
	@Order(4)
	public void sqtrBulkUploadMissingNonRequiredFields() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "MN_01_no_non_required_fields.json");

		RestAssured.given().
			when().
			get(getEndpoint + strId).
			then().
			statusCode(200).
			body("entity.name", is("TALEN-inhbaa")).
			body("entity", not(hasKey("strType"))).
			body("entity", not(hasKey("references"))).
			body("entity", not(hasKey("synonyms"))).
			body("entity", not(hasKey("secondaryIdentifiers"))).
			body("entity", not(hasKey("crossReferences"))).
			body("entity", not(hasKey("relatedNotes")));
	}

	@Test
	@Order(5)
	public void sqtrBulkUploadEmptyNonRequiredFields() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "UD_01_update_all_except_default_fields.json");
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "EN_01_empty_non_required_fields.json");

		RestAssured.given().
			when().
			get(getEndpoint + strId).
			then().
			statusCode(200).
			body("entity.name", is("TALEN-inhbaa")).
			body("entity", not(hasKey("strType"))).
			body("entity", not(hasKey("references"))).
			body("entity", not(hasKey("synonyms"))).
			body("entity", not(hasKey("secondaryIdentifiers"))).
			body("entity", not(hasKey("crossReferences"))).
			body("entity", not(hasKey("relatedNotes")));
	}

	@Test
	@Order(6)
	public void sqtrBulkUploadMissingRequiredFields() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_01_no_primary_external_id.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_02_no_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_03_no_taxon_curie.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_04_no_data_provider_dto.json");
	}

	@Test
	@Order(7)
	public void sqtrBulkUploadEmptyRequiredFields() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "ER_01_empty_primary_external_id.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "ER_02_empty_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "ER_03_empty_taxon_curie.json");
	}

	@Test
	@Order(8)
	public void sqtrBulkUploadInvalidFields() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_01_invalid_taxon_curie.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_02_invalid_note_type_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_03_invalid_data_provider.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_04_invalid_cross_reference_page_area.json");
		checkStrTypeRejected("IV_06_invalid_str_type_curie.json", ValidationConstants.INVALID_MESSAGE + " (SO:Invalid)");
		checkStrTypeRejected("IV_07_obsolete_str_type_curie.json", ValidationConstants.OBSOLETE_MESSAGE + " (" + obsoleteStrType + ")");

		// None of the failed loads, which all carry every field, changed the EN_01 state
		RestAssured.given().
			when().
			get(getEndpoint + strId).
			then().
			statusCode(200).
			body("entity.name", is("TALEN-inhbaa")).
			body("entity", not(hasKey("strType"))).
			body("entity", not(hasKey("synonyms"))).
			body("entity", not(hasKey("crossReferences"))).
			body("entity", not(hasKey("relatedNotes")));
	}

	@Test
	@Order(9)
	public void sqtrBulkUploadInvalidReferenceWarning() throws Exception {
		checkWarningBulkLoad(bulkPostEndpoint, testFilePath + "IV_05_invalid_reference.json");

		// The record loads without the unknown reference
		RestAssured.given().
			when().
			get(getEndpoint + strId).
			then().
			statusCode(200).
			body("entity", not(hasKey("references"))).
			body("entity.synonyms", containsInAnyOrder("#4")).
			body("entity.relatedNotes", hasSize(1));
	}

	/** Loads a file whose only record must fail, with the message reported on str_type_curie. */
	private void checkStrTypeRejected(String fileName, String message) throws Exception {
		int historyId = RestAssured.given().
			contentType("application/json").
			body(Files.readString(Path.of(testFilePath + fileName))).
			when().
			post(bulkPostEndpoint).
			then().
			statusCode(200).
			body("history.counts.Records.failed", is(1)).
			extract().path("history.id");

		RestAssured.given().
			contentType("application/json").
			body(Map.of("bulkLoadFileHistory.id", historyId)).
			when().
			post("/api/bulkloadfileexception/find?limit=10&page=0").
			then().
			statusCode(200).
			body("results", hasSize(1)).
			body("results[0].exception.message", containsString("str_type_curie")).
			body("results[0].exception.message", containsString(message));
	}

	private Response searchByStrType(String field, String value) {
		Map<String, Object> searchOptions = Map.of(
			"searchFilters", Map.of("strTypeFilter", Map.of(field, Map.of("queryString", value, "tokenOperator", "AND"))),
			"sortOrders", List.of(Map.of("field", "strType.name", "order", 1)));
		return RestAssured.given().contentType("application/json").body(searchOptions).
			when().post("/api/sqtr/search?limit=10&page=0");
	}

	/**
	 * Searches until an STR is found, or ten seconds pass. A change is indexed when the load commits, but OpenSearch
	 * only shows it to searches after the index's next refresh, about a second later.
	 */
	private Response searchByStrTypeOnceIndexed(String field, String value) throws InterruptedException {
		Response searchResponse = null;
		for (int attempt = 0; attempt < 20; attempt++) {
			searchResponse = searchByStrType(field, value);
			if (searchResponse.statusCode() != 200 || searchResponse.jsonPath().getInt("totalResults") > 0) {
				break;
			}
			Thread.sleep(500);
		}
		return searchResponse;
	}
}
