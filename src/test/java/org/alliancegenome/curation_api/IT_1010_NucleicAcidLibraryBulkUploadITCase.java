package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

import java.time.OffsetDateTime;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Organization;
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
 * SCRUM-6944: direct (LinkML) submission of nucleic-acid libraries.
 *
 * The bulk endpoint loads without cleanup, so the cleanup rules (a record left out of the file is removed, a record
 * still in the file is kept even when it fails) are covered by LoadFileExecutorSubmittedRecordsTest.
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("1010 - Nucleic Acid Library bulk upload")
@Order(1010)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_1010_NucleicAcidLibraryBulkUploadITCase extends BaseITCase {

	@BeforeEach
	public void init() {
		RestAssured.config = RestAssuredConfig.config()
				.httpClient(HttpClientConfig.httpClientConfig()
					.setParam("http.socket.timeout", 60000)
					.setParam("http.connection.timeout", 60000));
	}

	private final String libraryId = "NALTEST:Library0001";
	private final String modInternalId = "nal-0002";
	private final String reference = "AGRKB:000000001";
	private final String reference2 = "AGRKB:000000021";

	private final String bulkPostEndpoint = "/api/nucleic-acid-library/bulk/ZFIN/libraries";
	private final String fbBulkPostEndpoint = "/api/nucleic-acid-library/bulk/FB/libraries";
	private final String getEndpoint = "/api/nucleic-acid-library/";
	private final String testFilePath = "src/test/resources/bulk/NAL01_nucleic_acid_library/";

	private void loadRequiredEntities() throws Exception {
		VocabularyTerm symbolNameType = getVocabularyTerm(getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY), "nomenclature_symbol");
		createConstruct("NALTEST:Construct0001", false, symbolNameType);
		createConstruct("NALTEST:Construct0002", false, symbolNameType);
		Organization zfin = getOrganization("ZFIN");
		createAffectedGenomicModel("NALTEST:AGM0001", "NCBITaxon:7955", "fish", false, zfin);
		createAffectedGenomicModel("NALTEST:AGM0002", "NCBITaxon:7955", "fish", false, zfin);
		createAnatomicalTerm("NALTEST:Anatomy0001", "Test library anatomy");
		createAnatomicalTerm("NALTEST:Anatomy0002", "Test library anatomy 2");
		createStageTerm("NALTEST:Stage0001", "Test library stage");
		createStageTerm("NALTEST:Stage0002", "Test library stage 2");
	}

	@Test
	@Order(1)
	public void libraryBulkUploadCheckFields() throws Exception {
		loadRequiredEntities();

		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "AF_01_all_fields.json", 2);

		RestAssured.given().
			when().
			get(getEndpoint + libraryId).
			then().
			statusCode(200).
			body("entity.primaryExternalId", is(libraryId)).
			body("entity", not(hasKey("curie"))).
			body("entity.internal", is(true)).
			body("entity.obsolete", is(true)).
			body("entity.createdBy.uniqueId", is("NALTEST:Person0001")).
			body("entity.updatedBy.uniqueId", is("NALTEST:Person0002")).
			body("entity.dateCreated", is(OffsetDateTime.parse("2022-03-09T22:10:12Z").toString())).
			body("entity.dateUpdated", is(OffsetDateTime.parse("2022-03-10T22:10:12Z").toString())).
			body("entity.name", is("NALTEST cDNA library")).
			body("entity.taxon.curie", is("NCBITaxon:7955")).
			body("entity.sourceLibraryType.name", is("reagent collection")).
			body("entity.sourceVector.primaryExternalId", is("NALTEST:Construct0001")).
			body("entity.sourceVectorName", is("pBluescript SK-")).
			body("entity.sourceVectorType.name", is("plasmid")).
			body("entity.sourceTissue.curie", is("NALTEST:Anatomy0001")).
			body("entity.sourceStage.curie", is("NALTEST:Stage0001")).
			body("entity.sourceTissueFreeText", is("whole embryo")).
			body("entity.sourceStageFreeText", is("mixed stages")).
			body("entity.sourceAge", is("24 hpf")).
			body("entity.sourceGeneticBackground.primaryExternalId", is("NALTEST:AGM0001")).
			body("entity.sourceCloningSites", containsInAnyOrder("EcoRI", "XhoI")).
			body("entity.references", hasSize(1)).
			body("entity.references[0].curie", is(reference)).
			body("entity.crossReferences", hasSize(1)).
			body("entity.crossReferences[0].referencedCurie", is("NALTEST:xref0001")).
			body("entity.dataProvider.abbreviation", is("ZFIN")).
			body("entity.dataProviderCrossReference.referencedCurie", is(libraryId)).
			body("entity.relatedNotes", hasSize(1)).
			body("entity.relatedNotes[0].freeText", is("Test library note")).
			body("entity.relatedNotes[0].noteType.name", is("reagent_note")).
			body("entity.relatedNotes[0].internal", is(false)).
			body("entity.relatedNotes[0].obsolete", is(true)).
			body("entity.relatedNotes[0].references[0].curie", is(reference));

		// Only an identifier and the data provider are required: name and taxon are optional in LinkML
		RestAssured.given().
			when().
			get(getEndpoint + modInternalId).
			then().
			statusCode(200).
			body("entity.modInternalId", is(modInternalId)).
			body("entity", not(hasKey("primaryExternalId"))).
			body("entity", not(hasKey("name"))).
			body("entity", not(hasKey("taxon"))).
			body("entity.dataProvider.abbreviation", is("ZFIN"));
	}

	@Test
	@Order(2)
	public void libraryBulkUploadUpdateFields() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "UD_01_update_all_except_default_fields.json");

		RestAssured.given().
			when().
			get(getEndpoint + libraryId).
			then().
			statusCode(200).
			body("entity.internal", is(false)).
			body("entity.obsolete", is(false)).
			body("entity.createdBy.uniqueId", is("NALTEST:Person0002")).
			body("entity.updatedBy.uniqueId", is("NALTEST:Person0001")).
			body("entity.dateCreated", is(OffsetDateTime.parse("2022-03-19T22:10:12Z").toString())).
			body("entity.dateUpdated", is(OffsetDateTime.parse("2022-03-20T22:10:12Z").toString())).
			body("entity.name", is("NALTEST cDNA library update")).
			body("entity.taxon.curie", is("NCBITaxon:6239")).
			body("entity.sourceLibraryType.name", is("assay dataset")).
			body("entity.sourceVector.primaryExternalId", is("NALTEST:Construct0002")).
			body("entity.sourceVectorName", is("pCMV-SPORT6")).
			body("entity.sourceVectorType.name", is("phagemid")).
			body("entity.sourceTissue.curie", is("NALTEST:Anatomy0002")).
			body("entity.sourceStage.curie", is("NALTEST:Stage0002")).
			body("entity.sourceTissueFreeText", is("adult fin")).
			body("entity.sourceStageFreeText", is("adult")).
			body("entity.sourceAge", is("3 months")).
			body("entity.sourceGeneticBackground.primaryExternalId", is("NALTEST:AGM0002")).
			body("entity.sourceCloningSites", containsInAnyOrder("NotI")).
			body("entity.references", hasSize(1)).
			body("entity.references[0].curie", is(reference2)).
			body("entity.crossReferences", hasSize(1)).
			body("entity.crossReferences[0].referencedCurie", is("NALTEST:xref0002")).
			body("entity.relatedNotes", hasSize(1)).
			body("entity.relatedNotes[0].freeText", is("Test library note update")).
			body("entity.relatedNotes[0].noteType.name", is("reagent_source_metadata")).
			body("entity.relatedNotes[0].internal", is(true)).
			body("entity.relatedNotes[0].obsolete", is(false));
	}

	@Test
	@Order(3)
	public void libraryBulkUploadUpdateMissingNonRequiredFields() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "UM_01_update_no_non_required_fields.json");

		checkNonRequiredFieldsAbsent(libraryId);
	}

	/** The library loaded with its identifier and data provider only: every optional field is empty. */
	private void checkNonRequiredFieldsAbsent(String identifier) {
		RestAssured.given().
			when().
			get(getEndpoint + identifier).
			then().
			statusCode(200).
			body("entity.primaryExternalId", is(identifier)).
			body("entity.dataProvider.abbreviation", is("ZFIN")).
			body("entity", not(hasKey("createdBy"))).
			body("entity", not(hasKey("updatedBy"))).
			body("entity", not(hasKey("dateCreated"))).
			body("entity", not(hasKey("dateUpdated"))).
			body("entity", not(hasKey("name"))).
			body("entity", not(hasKey("taxon"))).
			body("entity", not(hasKey("sourceLibraryType"))).
			body("entity", not(hasKey("sourceVector"))).
			body("entity", not(hasKey("sourceVectorName"))).
			body("entity", not(hasKey("sourceVectorType"))).
			body("entity", not(hasKey("sourceTissue"))).
			body("entity", not(hasKey("sourceStage"))).
			body("entity", not(hasKey("sourceTissueFreeText"))).
			body("entity", not(hasKey("sourceStageFreeText"))).
			body("entity", not(hasKey("sourceAge"))).
			body("entity", not(hasKey("sourceGeneticBackground"))).
			body("entity", not(hasKey("sourceCloningSites"))).
			body("entity", not(hasKey("references"))).
			body("entity", not(hasKey("crossReferences"))).
			body("entity", not(hasKey("relatedNotes")));
	}

	@Test
	@Order(4)
	public void libraryBulkUploadByModInternalIdUpdatesInPlace() throws Exception {
		Integer id = RestAssured.given().when().get(getEndpoint + modInternalId).then().statusCode(200).extract().path("entity.id");

		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "UD_02_update_mod_internal_id_record.json");

		RestAssured.given().
			when().
			get(getEndpoint + modInternalId).
			then().
			statusCode(200).
			body("entity.id", is(id)).
			body("entity.name", is("NALTEST library by MOD internal id")).
			body("entity.sourceLibraryType.name", is("assay dataset"));
	}

	@Test
	@Order(5)
	public void libraryBulkUploadMissingRequiredFields() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_01_no_identifier.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "MR_02_no_data_provider_dto.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "ER_02_empty_source_organization_abbreviation.json");
	}

	@Test
	@Order(6)
	public void libraryBulkUploadInvalidIdentifiers() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_13_both_identifiers.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "ER_01_empty_primary_external_id.json");
	}

	@Test
	@Order(7)
	public void libraryBulkUploadInvalidFields() throws Exception {
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_01_invalid_taxon_curie.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_02_invalid_source_library_type_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_03_invalid_source_vector_identifier.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_04_invalid_source_vector_type_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_05_invalid_source_tissue_curie.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_06_invalid_source_stage_curie.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_07_invalid_source_genetic_background_identifier.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_08_invalid_note_type_name.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_09_invalid_data_provider.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_10_invalid_cross_reference_page_area.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "IV_11_data_provider_not_the_loads.json");

		// None of the failed loads, which all carry every other field, changed the UM_01 state
		RestAssured.given().
			when().
			get(getEndpoint + libraryId).
			then().
			statusCode(200).
			body("entity.dataProvider.abbreviation", is("ZFIN")).
			body("entity", not(hasKey("name"))).
			body("entity", not(hasKey("sourceVector"))).
			body("entity", not(hasKey("crossReferences"))).
			body("entity", not(hasKey("relatedNotes")));
	}

	@Test
	@Order(8)
	public void libraryBulkUploadInvalidReferenceWarning() throws Exception {
		checkWarningBulkLoad(bulkPostEndpoint, testFilePath + "IV_12_invalid_reference.json");

		// The record loads without the unknown reference
		RestAssured.given().
			when().
			get(getEndpoint + libraryId).
			then().
			statusCode(200).
			body("entity", not(hasKey("references"))).
			body("entity.name", is("NALTEST cDNA library")).
			body("entity.relatedNotes", hasSize(1));
	}

	@Test
	@Order(9)
	public void libraryBulkUploadUpdateEmptyNonRequiredFields() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "UE_01_update_empty_non_required_fields.json");

		checkNonRequiredFieldsAbsent(libraryId);
	}

	@Test
	@Order(10)
	public void libraryBulkUploadNoNonRequiredFields() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "MN_01_no_non_required_fields.json");

		checkNonRequiredFieldsAbsent("NALTEST:Library0003");
	}

	@Test
	@Order(11)
	public void libraryBulkUploadEmptyNonRequiredFields() throws Exception {
		checkSuccessfulBulkLoad(bulkPostEndpoint, testFilePath + "EN_01_empty_non_required_fields.json");

		checkNonRequiredFieldsAbsent("NALTEST:Library0004");
	}

	@Test
	@Order(12)
	public void libraryBulkUploadLibraryOfAnotherProvider() throws Exception {
		checkSuccessfulBulkLoad(fbBulkPostEndpoint, testFilePath + "VS_01_library_of_another_provider.json");
		checkFailedBulkLoad(bulkPostEndpoint, testFilePath + "VS_02_library_of_another_provider_as_zfin.json");

		// ZFIN can't take over or change the FB library
		RestAssured.given().
			when().
			get(getEndpoint + "NALTEST:Library0005").
			then().
			statusCode(200).
			body("entity.dataProvider.abbreviation", is("FB")).
			body("entity", not(hasKey("name"))).
			body("entity", not(hasKey("crossReferences"))).
			body("entity", not(hasKey("relatedNotes")));
	}
}
