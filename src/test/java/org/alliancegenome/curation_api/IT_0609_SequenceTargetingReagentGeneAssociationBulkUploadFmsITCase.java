package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

import java.util.List;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.Vocabulary;
import org.alliancegenome.curation_api.resources.TestContainerResource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;
import io.restassured.RestAssured;

@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("609 - Sequence Targeting Reagent Gene Associations bulk upload")
@Order(609)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_0609_SequenceTargetingReagentGeneAssociationBulkUploadFmsITCase extends BaseITCase {
	
	private Gene gene;
	private SequenceTargetingReagent sqtr;
	private String relationName = "targets";
	private String geneCurie = "GENETEST:Gene0001";
	private String sqtrPrimaryExternalId = "ZFIN:ZDB-TALEN-180503-1";
	
	private final String sqtrGeneAssociationGetEndpoint = "/api/sqtrgeneassociation/findBy";
	private final String sqtrGeneAssociationFindEndpoint = "/api/sqtrgeneassociation/find?limit=10&page=0";
	private final String sqtrGeneAssociationTestFilePath = "src/test/resources/bulk/fms/SA01_sequencetargetingreagent_gene_association/";
	private final String sqtrGetEndpoint = "/api/sqtr/";

	private final String sqtrBulkPostEndpoint = "/api/sqtr/bulk/ZFIN/sqtrfile";

	private void loadRequiredEntities() throws Exception {
		// v0.56.0.13 builds str_gene_relation over construct_relation's targets term, but in the test
		// database IT_0105 creates that vocabulary after the migrations ran, so the set is made here.
		Vocabulary relationVocabulary = getVocabulary(VocabularyConstants.CONSTRUCT_RELATION_VOCABULARY);
		createVocabularyTermSet(VocabularyConstants.STR_GENE_RELATION_VOCABULARY_TERM_SET, relationVocabulary, List.of(getVocabularyTerm(relationVocabulary, relationName)));
		gene = getGene(geneCurie);
		sqtr = getSequenceTargetingReagent(sqtrPrimaryExternalId);
	}

	@Test
	@Order(1)
	public void sqtrGeneAssociationBulkUploadCheckFields() throws Exception {
		loadRequiredEntities();
		
		checkSuccessfulBulkLoad(sqtrBulkPostEndpoint, sqtrGeneAssociationTestFilePath + "AF_01_all_fields.json", 2);
	
		RestAssured.given().
			when().
			get(sqtrGeneAssociationGetEndpoint + "?sqtrId=" + sqtr.getId() + "&relationName=" + relationName + "&geneId=" + gene.getId()).
			then().
			statusCode(200).
			body("entity.relation.name", is(relationName)).
			body("entity.sequenceTargetingReagentGeneAssociationObject.primaryExternalId", is(geneCurie)).
			body("entity.sequenceTargetingReagentAssociationSubject.primaryExternalId", is(sqtrPrimaryExternalId));
		
		RestAssured.given().
			when().
			get(sqtrGetEndpoint + sqtrPrimaryExternalId).
			then().
			statusCode(200).
			body("entity.sequenceTargetingReagentGeneAssociations", hasSize(1)).
			body("entity.sequenceTargetingReagentGeneAssociations[0].relation.name", is(relationName)).
			body("entity.sequenceTargetingReagentGeneAssociations[0].sequenceTargetingReagentGeneAssociationObject.primaryExternalId", is(geneCurie)).
			// the STR of the STR's own associations is the STR itself, so it is not repeated
			body("entity.sequenceTargetingReagentGeneAssociations[0]", not(hasKey("sequenceTargetingReagentAssociationSubject")));
		
		// The gene's endpoints omit its STR associations, so they are found by the gene as their object.
		RestAssured.given().
			contentType("application/json").
			body("{\"sequenceTargetingReagentGeneAssociationObject.primaryExternalId\": \"" + geneCurie + "\"}").
			when().
			post(sqtrGeneAssociationFindEndpoint).
			then().
			statusCode(200).
			body("results", hasSize(1)).
			body("results[0].relation.name", is(relationName));
	}

	@Test
	@Order(2)
	public void sqtrGeneAssociationBulkUploadInvalidGenes() throws Exception {
		checkBulkLoadRecordCounts(sqtrBulkPostEndpoint, sqtrGeneAssociationTestFilePath + "IV_01_invalid_gene_ids.json", "Records", 2, 1, 1, 0, 0);
	}
	
	@Test
	@Order(3)
	public void sqtrGeneAssociationBulkUploadMissingGenes() throws Exception {
		checkBulkLoadRecordCounts(sqtrBulkPostEndpoint, sqtrGeneAssociationTestFilePath + "UE_01_update_empty_gene_ids.json", "Records", 2, 0, 2, 0, 0);
	}
	

}
