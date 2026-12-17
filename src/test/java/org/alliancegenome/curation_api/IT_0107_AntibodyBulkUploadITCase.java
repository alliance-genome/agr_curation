package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptor;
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
import io.restassured.path.json.JsonPath;

@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("107 - Antibody bulk upload")
@Order(107)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_0107_AntibodyBulkUploadITCase extends BaseITCase {

	@BeforeEach
	public void init() {
		RestAssured.config = RestAssuredConfig.config()
				.httpClient(HttpClientConfig.httpClientConfig()
					.setParam("http.socket.timeout", 60000)
					.setParam("http.connection.timeout", 60000));
	}

	private final String reference = "AGRKB:000000001";
	private final String referenceXref = "PMID:25920550";
	private final String dataProvider = "WB";

	private final String antibodyBulkPostEndpoint = "/api/antibody/bulk/WB/antibodies";
	private final String antibodyGetEndpoint = "/api/antibody/";
	private final String antibodyTestFilePath = "src/test/resources/bulk/07_antibody/";

	@Test
	@Order(1)
	public void antibodyBulkUploadCheckFields() throws Exception {
		checkSuccessfulBulkLoad(antibodyBulkPostEndpoint, antibodyTestFilePath + "AF_01_all_fields.json");

		RestAssured.given().
			when().
			get(antibodyGetEndpoint + "WB:AntibodyTest0001").
			then().
			statusCode(200).
			body("entity.primaryExternalId", is("WB:AntibodyTest0001")).
			body("entity.internal", is(true)).
			body("entity.obsolete", is(true)).
			body("entity.name", is("anti-WNT-4")).
			body("entity.clonality.name", is("monoclonal")).
			body("entity.heavyChainIsotype.name", is("IgG")).
			body("entity.lightChainIsotype.name", is("k")).
			body("entity.antigenTaxonTerm.name", is("NCBITaxon:6239")).
			body("entity.hostTaxonTerm.name", is("NCBITaxon:9606")).
			body("entity.references[0].curie", is(reference)).
			body("entity.references[0].crossReferences[0].referencedCurie", is(referenceXref)).
			body("entity.originalReference.curie", is(reference)).
			body("entity.secondaryIdentifiers[0]", is("WB:AntibodyTest-legacy-0001")).
			body("entity.dataProvider.abbreviation", is(dataProvider)).
			body("entity.dataProviderCrossReference.referencedCurie", is("TEST:0001"));
	}

	@Test
	@Order(2)
	public void antibodyBulkUploadMissingRequiredFields() throws Exception {
		checkFailedBulkLoad(antibodyBulkPostEndpoint, antibodyTestFilePath + "MR_01_no_name.json");
		checkFailedBulkLoad(antibodyBulkPostEndpoint, antibodyTestFilePath + "MR_02_no_clonality.json");
	}

	@Test
	@Order(3)
	public void antibodyBulkUploadInvalidFields() throws Exception {
		checkFailedBulkLoad(antibodyBulkPostEndpoint, antibodyTestFilePath + "IV_01_invalid_clonality.json");
	}

	@Test
	@Order(4)
	public void antibodyBulkUploadInvalidReferenceWarning() throws Exception {
		checkWarningBulkLoad(antibodyBulkPostEndpoint, antibodyTestFilePath + "IV_02_invalid_reference.json");
	}

	@Test
	@Order(5)
	public void antibodyBulkUploadDroppedCrossReferenceIsDeleted() throws Exception {
		// SCRUM-6823: a cross reference a reload drops is deleted; the one it keeps keeps its row
		ResourceDescriptor descriptor = createResourceDescriptor("ABXR");
		createResourceDescriptorPage("default", "http://test.org/abxr/[%s]", descriptor);

		checkBulkLoadRecordCounts(antibodyBulkPostEndpoint, antibodyTestFilePath + "XR_01_cross_references.json", "Records", 2, 0, 2, 0, 0);
		JsonPath loaded = RestAssured.given().
			when().
			get(antibodyGetEndpoint + "WB:AntibodyTest0002").
			then().
			statusCode(200).
			body("entity.crossReferences.referencedCurie", containsInAnyOrder("ABXR:0002a", "ABXR:0002b")).
			extract().jsonPath();
		int keptId = loaded.getInt("entity.crossReferences.find { it.referencedCurie == 'ABXR:0002a' }.id");
		int droppedId = loaded.getInt("entity.crossReferences.find { it.referencedCurie == 'ABXR:0002b' }.id");

		checkSuccessfulBulkLoad(antibodyBulkPostEndpoint, antibodyTestFilePath + "XR_02_dropped_cross_reference.json");
		RestAssured.given().
			when().
			get(antibodyGetEndpoint + "WB:AntibodyTest0002").
			then().
			statusCode(200).
			body("entity.crossReferences", hasSize(1)).
			body("entity.crossReferences[0].id", is(keptId));
		RestAssured.given().
			when().
			get("/api/cross-reference/" + droppedId).
			then().
			statusCode(200).
			body("entity", nullValue());
	}

	@Test
	@Order(6)
	public void antibodyUpdateRefusesAnotherAntibodysOrARepeatedCrossReference() {
		// SCRUM-6823: an update may only name this antibody's own cross references, each once. Another
		// antibody's row would otherwise be shared, and deleted when either antibody dropped it.
		Map<String, Object> other = RestAssured.given().when().get(antibodyGetEndpoint + "WB:AntibodyTest0003").
			then().statusCode(200).extract().path("entity");
		Map<String, Object> foreignXref = firstCrossReference(other);

		Map<String, Object> antibody = RestAssured.given().when().get(antibodyGetEndpoint + "WB:AntibodyTest0002").
			then().statusCode(200).extract().path("entity");
		Map<String, Object> ownXref = firstCrossReference(antibody);

		antibody.put("crossReferences", List.of(ownXref, foreignXref));
		RestAssured.given().contentType("application/json").body(antibody).when().put("/api/antibody").
			then().
			statusCode(400).
			body("supplementalData.errorMap.crossReferences.'1'.id", is(ValidationConstants.INVALID_MESSAGE));

		antibody.put("crossReferences", List.of(ownXref, ownXref));
		RestAssured.given().contentType("application/json").body(antibody).when().put("/api/antibody").
			then().
			statusCode(400).
			body("supplementalData.errorMap.crossReferences.'1'.id", is(ValidationConstants.DUPLICATE_MESSAGE));

		// Neither antibody's cross references changed
		RestAssured.given().when().get(antibodyGetEndpoint + "WB:AntibodyTest0002").
			then().statusCode(200).body("entity.crossReferences.id", contains(ownXref.get("id")));
		RestAssured.given().when().get(antibodyGetEndpoint + "WB:AntibodyTest0003").
			then().statusCode(200).body("entity.crossReferences.id", contains(foreignXref.get("id")));
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> firstCrossReference(Map<String, Object> entity) {
		return ((List<Map<String, Object>>) entity.get("crossReferences")).get(0);
	}
}
