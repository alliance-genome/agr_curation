package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import java.util.List;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Organization;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptor;
import org.alliancegenome.curation_api.model.entities.Vocabulary;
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
import io.restassured.path.json.JsonPath;

/**
 * SCRUM-6715: direct LinkML DQM submission for HTPExpressionDatasetSampleAnnotation. Test files
 * were originally derived from the FMS bulk-upload suite's scenarios (since retired, SCRUM-6981),
 * translated to the direct-submission DTO shape. Mirrors
 * IT_0111_HTPExpressionDatasetAnnotationBulkUploadITCase's structure for the sibling entity.
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("112 - HTPExpressionDatasetSampleAnnotation bulk upload - direct submission")
@Order(112)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_0112_HTPExpressionDatasetSampleAnnotationBulkUploadITCase extends BaseITCase {

	@BeforeEach
	public void init() {
		RestAssured.config = RestAssuredConfig.config()
				.httpClient(HttpClientConfig.httpClientConfig()
					.setParam("http.socket.timeout", 60000)
					.setParam("http.connection.timeout", 60000));
	}

	private final String htpDatasetBulkPostEndpoint = "/api/htpexpressiondatasetannotation/bulk/FB/htpexpressiondatasetannotations";
	private final String htpDatasetSampleBulkPostEndpointFb = "/api/htpexpressiondatasetsampleannotation/bulk/FB/htpexpressiondatasetsampleannotations";
	private final String htpDatasetSampleBulkPostEndpointMgi = "/api/htpexpressiondatasetsampleannotation/bulk/MGI/htpexpressiondatasetsampleannotations";
	private final String testFilePath = "src/test/resources/bulk/12_htp_dataset_sample/";
	private final String htpDatasetSampleFindEndpoint = "/api/htpexpressiondatasetsampleannotation/find?limit=100&page=0";

	private void loadRequiredEntities() throws Exception {
		// Dependency for dataset_ids - a real HTPExpressionDatasetAnnotation must already exist, per
		// the stricter validation this direct path adds (see IV_01/IV_02 below).
		checkSuccessfulBulkLoad(htpDatasetBulkPostEndpoint, testFilePath + "dataset_dependency.json");

		createFbcvTerm("HTPSAMPLETEST:Fbcv0001", "test scRNA-seq analysis type", false);
		createObiTerm("HTPSAMPLETEST:Obi0001", "test sample type");
		createMmoTerm("HTPSAMPLETEST:Mmo0001", "test assay");

		// AnatomicalSite - full field-by-field coverage of every AnatomicalSiteDTO field (structure,
		// substructure, cellular component, ribbon terms, qualifiers, UBERON terms).
		createAnatomicalTerm("HTPSAMPLETEST:Anat0001", "test anatomical structure");
		createAnatomicalTerm("HTPSAMPLETEST:Anat0002", "test anatomical substructure");
		createGoTerm("HTPSAMPLETEST:Go0001", "test cellular component", false);
		createGoTerm("HTPSAMPLETEST:Go0002", "test cellular component ribbon term", false);
		createOntologyTerm("HTPSAMPLETEST:Ont0001", "test qualifier", false);
		createUberonTerm("HTPSAMPLETEST:Uberon0001", "test anatomical structure uberon term");
		createUberonTerm("HTPSAMPLETEST:Uberon0002", "test anatomical substructure uberon term");

		// TemporalContext (via BioSampleAge.stage) - developmental_stage_start/stop (StageTerm) plus
		// stage_uberon_slim_term_names, which - unlike AnatomicalSite's own UBERON fields - resolves against
		// the "stage_uberon_slim_terms" VocabularyTerm set, not real ontology terms; UBERON:0000113 is
		// one of its migration-seeded members (v0.36.0.7__expression_pattern.sql), so it's used as-is
		// rather than creating a term.
		createStageTerm("HTPSAMPLETEST:Stage0001", "test developmental stage start");
		createStageTerm("HTPSAMPLETEST:Stage0002", "test developmental stage stop");

		// BioSampleGenomicInformation - AF_01 below exercises the Allele branch directly, and AF_02
		// exercises the AGM fallback branch (findByIdentifierString fails for Allele, succeeds for
		// AGM) - both need their own backing entity.
		createAffectedGenomicModel("HTPSAMPLETEST:Agm0001", "NCBITaxon:7227", "fish", false);

		ResourceDescriptor rd = createResourceDescriptor("HTPSAMPLETEST");
		createResourceDescriptorPage("homepage", "http://htpsampletest.org", rd);

		Vocabulary nameTypeVocabulary = getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY);
		VocabularyTerm symbolTerm = getVocabularyTerm(nameTypeVocabulary, "nomenclature_symbol");
		Organization dataProvider = getOrganization("FB");
		createAllele("HTPSAMPLETEST:Allele0001", "TestAllele", "NCBITaxon:7227", symbolTerm, false, dataProvider);

		// A genetic_sex term only reachable through its synonym, as FlyBase submits "pooled".
		createVocabularyTerm(getVocabulary(VocabularyConstants.GENETIC_SEX_VOCABULARY), "HTPSAMPLETEST pooled sex", List.of("pooled"), false);
	}

	@Test
	@Order(1)
	public void htpDatasetSampleBulkUploadCheckFields() throws Exception {
		loadRequiredEntities();

		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "AF_01_all_fields.json");

		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(1)).body("results", hasSize(1))
			.body("results[0].htpExpressionSample.curie", is("HTPSAMPLETEST:Sample0001"))
			.body("results[0].htpExpressionSample.secondaryIdentifiers", hasSize(1))
			.body("results[0].htpExpressionSampleTitle", is("TEST SAMPLE TITLE"))
			.body("results[0].htpExpressionSampleType.curie", is("HTPSAMPLETEST:Obi0001"))
			.body("results[0].expressionAssayUsed.curie", is("HTPSAMPLETEST:Mmo0001"))
			.body("results[0].htpExpressionSampleAge.age", is("P14D"))
			.body("results[0].htpExpressionSampleAge.whenExpressedStageName", is("test stage"))
			.body("results[0].htpExpressionSampleAge.stage.developmentalStageStart.curie", is("HTPSAMPLETEST:Stage0001"))
			.body("results[0].htpExpressionSampleAge.stage.developmentalStageStop.curie", is("HTPSAMPLETEST:Stage0002"))
			.body("results[0].htpExpressionSampleAge.stage.stageUberonSlimTerms[0].name", is("UBERON:0000113"))
			.body("results[0].htpExpressionSampleLocations", hasSize(1))
			.body("results[0].htpExpressionSampleLocations[0].anatomicalStructure.curie", is("HTPSAMPLETEST:Anat0001"))
			.body("results[0].htpExpressionSampleLocations[0].anatomicalSubstructure.curie", is("HTPSAMPLETEST:Anat0002"))
			.body("results[0].htpExpressionSampleLocations[0].cellularComponentTerm.curie", is("HTPSAMPLETEST:Go0001"))
			.body("results[0].htpExpressionSampleLocations[0].cellularComponentRibbonTerms[0].curie", is("HTPSAMPLETEST:Go0002"))
			.body("results[0].htpExpressionSampleLocations[0].anatomicalStructureQualifiers[0].curie", is("HTPSAMPLETEST:Ont0001"))
			.body("results[0].htpExpressionSampleLocations[0].anatomicalSubstructureQualifiers[0].curie", is("HTPSAMPLETEST:Ont0001"))
			.body("results[0].htpExpressionSampleLocations[0].cellularComponentQualifiers[0].curie", is("HTPSAMPLETEST:Ont0001"))
			.body("results[0].htpExpressionSampleLocations[0].anatomicalStructureUberonTerms[0].curie", is("HTPSAMPLETEST:Uberon0001"))
			.body("results[0].htpExpressionSampleLocations[0].anatomicalSubstructureUberonTerms[0].curie", is("HTPSAMPLETEST:Uberon0002"))
			.body("results[0].htpExpressionSampleLocations[0].anatomicalStructureUberonTermOther", is(true))
			.body("results[0].htpExpressionSampleLocations[0].anatomicalSubStructureUberonTermOther", is(true))
			.body("results[0].htpExpressionSampleLocations[0].cellularComponentOther", is(true))
			.body("results[0].whereExpressedStatement", is("test where expressed statement"))
			.body("results[0].abundance", is("test abundance"))
			.body("results[0].genomicInformation.bioSampleAllele.primaryExternalId", is("HTPSAMPLETEST:Allele0001"))
			.body("results[0].taxon.curie", is("NCBITaxon:7227"))
			.body("results[0].geneticSex.name", is("male"))
			.body("results[0].sequencingFormat.name", is("single"))
			.body("results[0].assemblyVersions", hasSize(1))
			.body("results[0].relatedNotes", hasSize(1))
			.body("results[0].relatedNotes[0].freeText", is("Test sample note"))
			.body("results[0].datasetIds", hasSize(1))
			.body("results[0].datasetIds[0].curie", is("HTPDATASETTEST:SampleTestDataset0001"))
			.body("results[0].microarraySampleDetails.channelId", is("TEST:channel1"))
			.body("results[0].microarraySampleDetails.channelNumber", is(1))
			.body("results[0].dataProvider.abbreviation", is("FB"))
			.body("results[0].dataProviderCrossReference.referencedCurie", is("HTPSAMPLETEST:0001"))
			.body("results[0].symbol", is("htp-sample-test-symbol"))
			.body("results[0].analysis.analysisType.curie", is("HTPSAMPLETEST:Fbcv0001"))
			.body("results[0].analysis.dataProvider.abbreviation", is("FB"))
			.body("results[0].analysis.relatedNotes", hasSize(1))
			.body("results[0].biologicalReference.curie", is("HTPSAMPLETEST:BioRef0001"))
			.body("results[0].internal", is(true)).body("results[0].obsolete", is(true));
	}

	@Test
	@Order(2)
	public void htpDatasetSampleBulkUploadMissingRequiredFields() throws Exception {
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "MR_01_no_sample_id_or_title.json");
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "MR_02_no_sample_type.json");
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "MR_03_no_assay_used.json");
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "MR_04_no_dataset_ids.json");
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "MR_05_no_data_provider.json");
	}

	@Test
	@Order(3)
	public void htpDatasetSampleBulkUploadEmptyRequiredFields() throws Exception {
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "ER_01_empty_dataset_ids.json");
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "ER_02_empty_data_provider.json");
	}

	@Test
	@Order(4)
	public void htpDatasetSampleBulkUploadInvalidFields() throws Exception {
		// IV_01: the dataset_ids curie doesn't resolve to any ExternalDataBaseEntity at all.
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "IV_01_unknown_dataset_id.json");
		// IV_02: the curie resolves to a real ExternalDataBaseEntity (the sample's own id from test 1)
		// but isn't backed by any HTPExpressionDatasetAnnotation.
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "IV_02_dataset_id_without_dataset_annotation.json");
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "IV_03_data_provider_mismatch.json");
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "IV_04_invalid_sample_type.json");
		// IV_05: the genomic information identifier resolves as neither an Allele nor an AGM.
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "IV_05_invalid_genomic_information_biosample_id.json");
		// IV_06: "unknown" is neither the name nor a synonym of a genetic_sex term here - the test
		// vocabulary only has "male"/"female" (seeded by IT_0104_DiseaseAnnotationBulkUploadITCase,
		// which runs earlier in the suite; genetic_sex is a single global vocabulary, shared with
		// disease annotations - see IT_0304's own getVocabulary for the same precedent) and the
		// "pooled"-synonym term added in loadRequiredEntities.
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "IV_06_invalid_genetic_sex.json");
		checkFailedBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "IV_07_invalid_taxon.json");
	}

	@Test
	@Order(5)
	public void htpDatasetSampleBulkUploadUpdateOmittingOptionalFields() throws Exception {
		// AF_03 shares AF_01's biological_reference_dto.curie (HTPSAMPLETEST:BioRef0001) - both rows
		// reference the same ExternalDataBaseEntity before UM_01 clears it from AF_01 below. Now 2
		// rows, so filter by sample curie rather than relying on results[0].
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "AF_03_shares_biological_reference.json");

		// Same htp_expression_sample_dto.curie as AF_01 - must update that same record (matched by
		// sample id), not create a second one.
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "UM_01_update_no_optional_fields.json");

		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(2))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("symbol")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("analysis")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("biologicalReference")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("genomicInformation")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("microarraySampleDetails")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("dataProviderCrossReference")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("htpExpressionSampleAge")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("htpExpressionSampleLocations")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("assemblyVersions")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("taxon")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("geneticSex")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("sequencingFormat")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("abundance")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("whereExpressedStatement")))
			// AF_03's own row still references the same, shared ExternalDataBaseEntity row - it must
			// not have been deleted (orphanRemoval) or hit its FK constraint when AF_01 dropped it.
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0003' }.biologicalReference.curie", is("HTPSAMPLETEST:BioRef0001"));
	}

	@Test
	@Order(6)
	public void htpDatasetSampleBulkUploadUpdateEmptyOptionalFields() throws Exception {
		// Re-load AF_01 in full (test 5's UM_01 already cleared most of its optional fields), then
		// submit the same sample id with optional fields present but empty (not omitted) - these must
		// clear the same way omitted fields do in test 5.
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "AF_01_all_fields.json");
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "UE_01_update_empty_optional_fields.json");

		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200)
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("symbol")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("abundance")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("taxon")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("geneticSex")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("sequencingFormat")))
			.body("results.find { it.htpExpressionSample.curie == 'HTPSAMPLETEST:Sample0001' }", not(hasKey("assemblyVersions")));
	}

	@Test
	@Order(7)
	public void htpDatasetSampleBulkUploadMatchBySampleTitle() throws Exception {
		// SCRUM-6585 (ported from the now-retired FMS validator): no sample id submitted - matched
		// instead by (dataProvider, title, dataset_ids set, anatomical structure set). Submitting the
		// identical payload twice must update the same row, not create a second one. Also covers the
		// AGM branch of genomic_information_dto (the originating FMS fixture's AGA:Allele0001/"fish"
		// pair actually resolved through this same AGM fallback, not the Allele branch AF_01 exercises).
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointMgi, testFilePath + "AF_02_sample_title_match.json");
		int af02Id = RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(3))
			.body("results.find { it.htpExpressionSampleTitle == 'TEST TITLE MATCH SAMPLE' }.genomicInformation.bioSampleAgm.primaryExternalId", is("HTPSAMPLETEST:Agm0001"))
			.body("results.find { it.htpExpressionSampleTitle == 'TEST TITLE MATCH SAMPLE' }.genomicInformation.bioSampleAgmType.name", is("fish"))
			.extract().jsonPath().getInt("results.find { it.htpExpressionSampleTitle == 'TEST TITLE MATCH SAMPLE' }.id");

		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointMgi, testFilePath + "AF_02_sample_title_match.json");
		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(3));

		// Same title/provider/dataset but a different anatomical structure is a different identity, so
		// this must create a new row, not match the above.
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointMgi, testFilePath + "AF_02b_sample_title_different_structure.json");
		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(4));

		// Resubmitting the exact match key with a changed abundance and a changed UBERON structure
		// term must update the AF_02 row in place, not create a new one - proves UBERON terms are
		// excluded from the structure match key and that non-key fields can actually change (not just
		// idempotency, which the identical resubmission above already covers).
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointMgi, testFilePath + "AF_02_update_abundance_and_uberon.json");
		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(4))
			.body("results.find { it.id == " + af02Id + " }.abundance", is("updated abundance"))
			.body("results.find { it.id == " + af02Id + " }.htpExpressionSampleLocations[0].anatomicalStructureUberonTerms[0].curie", is("HTPSAMPLETEST:Uberon0002"));

		// Same title/structure/provider under a different dataset is a separate record.
		checkSuccessfulBulkLoad(htpDatasetBulkPostEndpoint, testFilePath + "dataset_dependency_02.json");
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointMgi, testFilePath + "AF_02c_sample_title_other_dataset.json");
		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(5));

		// The match is scoped to the data provider: the same title/dataset/structure from another MOD
		// is a separate record, and the original MGI row is untouched.
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "AF_02d_sample_title_other_data_provider.json");
		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(6))
			.body("results.find { it.id == " + af02Id + " }.dataProvider.abbreviation", is("MGI"))
			.body("results.find { it.htpExpressionSampleTitle == 'TEST TITLE MATCH SAMPLE' && it.dataProvider.abbreviation == 'FB' }", not(hasKey("genomicInformation")));
	}

	@Test
	@Order(8)
	public void htpDatasetSampleBulkUploadAgmIdentifierOnlyAndUberonOther() throws Exception {
		// SCRUM-7071, the ZFIN case: genomic information is only an AGM id (no allele, no
		// biosample_text, no biosample_agm_type_name). Under the old biosample_agm_curie name,
		// agm_identifier was silently ignored and the sample failed "biosample_text required". With no
		// biosample_agm_type_name no type is stored; the AGM's own subtype is reachable through the
		// AGM. Also covers where_expressed_statement and a literal
		// "Other" in the UBERON curie lists, which maps to the *_uberon_term_other flag (as the FMS
		// path did) rather than failing the UBERON lookup.
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "AF_04_agm_identifier_only.json");

		// Null-safe: the title-matched rows from test 7 have no htpExpressionSample.
		String sample = "results.find { it.htpExpressionSample?.curie == 'HTPSAMPLETEST:Sample0004' }";
		int sampleId = RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(7))
			.body(sample + ".genomicInformation.bioSampleAgm.primaryExternalId", is("HTPSAMPLETEST:Agm0001"))
			.body(sample + ".genomicInformation", not(hasKey("bioSampleAgmType")))
			.body(sample + ".genomicInformation", not(hasKey("bioSampleText")))
			.body(sample + ".whereExpressedStatement", is("whole organism"))
			.body(sample + ".htpExpressionSampleLocations[0].anatomicalStructureUberonTermOther", is(true))
			.body(sample + ".htpExpressionSampleLocations[0]", not(hasKey("anatomicalStructureUberonTerms")))
			.body(sample + ".htpExpressionSampleLocations[0].anatomicalSubStructureUberonTermOther", is(true))
			.body(sample + ".htpExpressionSampleLocations[0].anatomicalSubstructureUberonTerms", hasSize(1))
			.body(sample + ".htpExpressionSampleLocations[0].anatomicalSubstructureUberonTerms[0].curie", is("HTPSAMPLETEST:Uberon0002"))
			.extract().jsonPath().getInt(sample + ".id");

		// Re-loading the identical file must update the same record in place: no new row, same id
		// (so the same AGRKB curie, which is only minted when absent), same values.
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "AF_04_agm_identifier_only.json");
		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(7))
			.body(sample + ".id", is(sampleId))
			.body(sample + ".genomicInformation.bioSampleAgm.primaryExternalId", is("HTPSAMPLETEST:Agm0001"))
			.body(sample + ".genomicInformation", not(hasKey("bioSampleAgmType")))
			.body(sample + ".whereExpressedStatement", is("whole organism"))
			.body(sample + ".htpExpressionSampleLocations", hasSize(1))
			.body(sample + ".htpExpressionSampleLocations[0].anatomicalStructureUberonTermOther", is(true))
			.body(sample + ".htpExpressionSampleLocations[0].anatomicalSubStructureUberonTermOther", is(true));
	}

	@Test
	@Order(9)
	public void htpDatasetSampleBulkUploadReloadWithNotes() throws Exception {
		// SCRUM-7060 (ported from the now-retired FMS IT): re-loading an existing record that has a
		// note (and a sample location, whose replacement flushes the session) must replace the note
		// in place, not fail on the orphan-removal relatedNotes collection.
		String noteRecord = "results.find { it.htpExpressionSampleTitle == 'NOTE RELOAD SAMPLE' }";

		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "NT_01_notes.json");
		int id = RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(8))
			.body(noteRecord + ".relatedNotes", hasSize(1))
			.body(noteRecord + ".relatedNotes[0].freeText", is("first note"))
			.extract().jsonPath().getInt(noteRecord + ".id");

		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "NT_02_notes_update.json");
		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(8))
			.body(noteRecord + ".id", is(id))
			.body(noteRecord + ".relatedNotes", hasSize(1))
			.body(noteRecord + ".relatedNotes[0].freeText", is("second note"))
			.body(noteRecord + ".htpExpressionSampleLocations", hasSize(1));
	}

	@Test
	@Order(10)
	public void htpDatasetSampleBulkUploadGeneticSexSynonym() throws Exception {
		// A vocabulary term synonym is accepted in place of the term name: FlyBase submits genetic_sex
		// "pooled", a synonym rather than the name of its genetic_sex term.
		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "AF_05_genetic_sex_synonym.json");
		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(9))
			.body("results.find { it.htpExpressionSample?.curie == 'HTPSAMPLETEST:Sample0005' }.geneticSex.name", is("HTPSAMPLETEST pooled sex"));
	}

	@Test
	@Order(11)
	public void htpDatasetSampleDeleteDeletesItsCrossReferences() throws Exception {
		// SCRUM-6823: deleting a sample annotation cascades to its ExternalDataBaseEntity, which must take its
		// preferred and list cross references with it. Load cleanup deletes dropped samples the same way
		// (removeByIds / deprecateOrDelete -> EntityManager.remove), so this covers a cleanup load as well.
		String sampleRecord = "results.find { it.htpExpressionSample?.curie == 'HTPSAMPLETEST:Sample0006' }";

		checkSuccessfulBulkLoad(htpDatasetSampleBulkPostEndpointFb, testFilePath + "DL_01_sample_to_delete.json");
		JsonPath loaded = RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(10))
			.body(sampleRecord + ".htpExpressionSample.crossReferences", hasSize(1))
			.extract().jsonPath();
		long annotationId = loaded.getLong(sampleRecord + ".id");
		long preferredXrefId = loaded.getLong(sampleRecord + ".htpExpressionSample.preferredCrossReference.id");
		long xrefId = loaded.getLong(sampleRecord + ".htpExpressionSample.crossReferences[0].id");

		RestAssured.given().when().delete("/api/htpexpressiondatasetsampleannotation/" + annotationId).then().statusCode(200);

		RestAssured.given().when().header("Content-Type", "application/json").body("{}").post(htpDatasetSampleFindEndpoint)
			.then().statusCode(200).body("returnedRecords", is(9));
		for (long deletedXrefId : List.of(preferredXrefId, xrefId)) {
			RestAssured.given().when().get("/api/cross-reference/" + deletedXrefId)
				.then().statusCode(200).body("entity", nullValue());
		}
	}
}
