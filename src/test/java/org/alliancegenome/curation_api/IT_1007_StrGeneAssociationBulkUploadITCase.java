package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.OffsetDateTime;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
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

/**
 * SCRUM-6718: direct (LinkML) load of STR-gene associations (str_gene_association_ingest_set).
 * Mirrors IT_1003_CassetteStrAssociationBulkUploadITCase.
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("1007 - STR Gene Associations bulk upload")
@Order(1007)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_1007_StrGeneAssociationBulkUploadITCase extends BaseITCase {

	private String sqtrId = "ZFIN:ZDB-TALEN-180503-1";
	private String relationName = "targets";
	private String geneId = "GENETEST:Gene0001";
	private String newGeneId = "STRGENETEST:Gene0001";
	private String reference = "AGRKB:000000001";
	private SequenceTargetingReagent sqtr;
	private Gene gene;
	private Integer fmsAssociationId;

	@BeforeEach
	public void init() {
		RestAssured.config = RestAssuredConfig.config()
				.httpClient(HttpClientConfig.httpClientConfig()
					.setParam("http.socket.timeout", 60000)
					.setParam("http.connection.timeout", 60000));
	}

	private final String bulkPostEndpoint = "/api/sqtrgeneassociation/bulk/ZFIN/associationFile";
	private final String fbBulkPostEndpoint = "/api/sqtrgeneassociation/bulk/FB/associationFile";
	private final String findByEndpoint = "/api/sqtrgeneassociation/findBy";
	private final String testFilePath = "src/test/resources/bulk/STRA01_str_gene_association/";
	private final String fmsBulkPostEndpoint = "/api/sqtr/bulk/ZFIN/sqtrfile";
	private final String fmsTestFile = "src/test/resources/bulk/fms/SA01_sequencetargetingreagent_gene_association/AF_01_all_fields.json";

	private String findByUrl() {
		return findByEndpoint + "?sqtrId=" + sqtr.getId() + "&relationName=" + relationName + "&geneId=" + gene.getId();
	}

	@Test
	@Order(1)
	public void fmsLoadedAssociationIsMatched() throws Exception {
		// The str_gene_relation set is created by IT_0609, ahead of the FMS load that needs it.
		// The association as the FMS SQTR load creates it, from the STR's targetGeneIds
		checkSuccessfulBulkLoad(fmsBulkPostEndpoint, fmsTestFile, 2);
		sqtr = getSequenceTargetingReagent(sqtrId);
		gene = getGene(geneId);

		fmsAssociationId = RestAssured.given().
			when().
			get(findByUrl()).
			then().
			statusCode(200).
			extract().path("entity.id");

		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "AF_01_all_fields.json");

		RestAssured.given().
			when().
			get(findByUrl()).
			then().
			statusCode(200).
			body("entity.id", is(fmsAssociationId)).
			body("entity.relation.name", is(relationName)).
			body("entity.sequenceTargetingReagentAssociationSubject.primaryExternalId", is(sqtrId)).
			body("entity.sequenceTargetingReagentGeneAssociationObject.primaryExternalId", is(geneId)).
			body("entity.evidence", hasSize(1)).
			body("entity.evidence[0].curie", is(reference)).
			body("entity.internal", is(true)).
			body("entity.obsolete", is(true)).
			body("entity.createdBy.uniqueId", is("ALLELETEST:Person0001")).
			body("entity.updatedBy.uniqueId", is("ALLELETEST:Person0002")).
			body("entity.dateCreated", is(OffsetDateTime.parse("2022-03-09T22:10:12Z").toString())).
			body("entity.dateUpdated", is(OffsetDateTime.parse("2022-03-10T22:10:12Z").toString()));

		// One association for the STR and gene, not a second one beside the FMS-loaded record
		RestAssured.given().
			contentType("application/json").
			body("{\"sequenceTargetingReagentAssociationSubject.id\": " + sqtr.getId() + ", \"sequenceTargetingReagentGeneAssociationObject.id\": " + gene.getId() + "}").
			when().
			post("/api/sqtrgeneassociation/find?limit=10&page=0").
			then().
			statusCode(200).
			body("results", hasSize(1));
	}

	@Test
	@Order(2)
	public void associationBulkUploadUpdate() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "UD_01_update_all_except_default_fields.json");

		RestAssured.given().
			when().
			get(findByUrl()).
			then().
			statusCode(200).
			body("entity.id", is(fmsAssociationId)).
			body("entity.evidence", nullValue()).
			body("entity.internal", is(false)).
			body("entity.obsolete", is(false)).
			body("entity.createdBy.uniqueId", is("ALLELETEST:Person0002")).
			body("entity.updatedBy.uniqueId", is("ALLELETEST:Person0001")).
			body("entity.dateCreated", is(OffsetDateTime.parse("2022-03-19T22:10:12Z").toString())).
			body("entity.dateUpdated", is(OffsetDateTime.parse("2022-03-20T22:10:12Z").toString()));
	}

	@Test
	@Order(3)
	public void associationBulkUploadMissingRequiredFields() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_01_no_sequence_targeting_reagent_identifier.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_02_no_relation_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_03_no_gene_identifier.json");
	}

	@Test
	@Order(4)
	public void associationBulkUploadEmptyRequiredFields() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "ER_01_empty_sequence_targeting_reagent_identifier.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "ER_02_empty_relation_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "ER_03_empty_gene_identifier.json");
	}

	@Test
	@Order(5)
	public void associationBulkUploadInvalidFields() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_01_invalid_sequence_targeting_reagent_identifier.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_02_invalid_relation_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_03_invalid_gene_identifier.json");
	}

	@Test
	@Order(6)
	public void associationBulkUploadStrOfAnotherProvider() throws Exception {
		// A ZFIN STR in an FB submission
		checkFailedBulkLoad(fbBulkPostEndpoint, testFilePath + "AF_01_all_fields.json");
	}

	@Test
	@Order(7)
	public void associationBulkUploadNewAssociation() throws Exception {
		// A gene the STR has no association with yet, so the load creates one
		VocabularyTerm symbolTerm = getVocabularyTerm(getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY), "nomenclature_symbol");
		Gene newGene = createGene(newGeneId, "NCBITaxon:6239", symbolTerm, false);

		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "AF_02_new_association.json");

		Integer newAssociationId = RestAssured.given().
			when().
			get(findByEndpoint + "?sqtrId=" + sqtr.getId() + "&relationName=" + relationName + "&geneId=" + newGene.getId()).
			then().
			statusCode(200).
			body("entity.relation.name", is(relationName)).
			body("entity.sequenceTargetingReagentAssociationSubject.primaryExternalId", is(sqtrId)).
			body("entity.sequenceTargetingReagentGeneAssociationObject.primaryExternalId", is(newGeneId)).
			body("entity.evidence", hasSize(1)).
			body("entity.evidence[0].curie", is(reference)).
			extract().path("entity.id");
		assertNotEquals(fmsAssociationId, newAssociationId);

		// The STR now has both associations, and the gene has the new one
		RestAssured.given().
			contentType("application/json").
			body("{\"sequenceTargetingReagentAssociationSubject.id\": " + sqtr.getId() + "}").
			when().
			post("/api/sqtrgeneassociation/find?limit=10&page=0").
			then().
			statusCode(200).
			body("results", hasSize(2));

		RestAssured.given().
			contentType("application/json").
			body("{\"sequenceTargetingReagentGeneAssociationObject.id\": " + newGene.getId() + "}").
			when().
			post("/api/sqtrgeneassociation/find?limit=10&page=0").
			then().
			statusCode(200).
			body("results", hasSize(1)).
			body("results[0].id", is(newAssociationId));
	}
}
