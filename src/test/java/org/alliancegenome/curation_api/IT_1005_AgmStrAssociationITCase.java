package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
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
import io.restassured.response.Response;

/**
 * AGM STR associations as the curation UI validates and writes them, through /api/agmstrassociation. Runs on its own
 * AGM and STRs.
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("1005 - AffectedGenomicModel SequenceTargetingReagent Associations from the curation UI")
@Order(1005)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_1005_AgmStrAssociationITCase extends BaseITCase {

	private static final String ASSOCIATION_ENDPOINT = "/api/agmstrassociation";
	private static final String VALIDATE_ENDPOINT = ASSOCIATION_ENDPOINT + "/validate";
	private static final String AGM_ID = "AGMSTRTEST:Agm0001";
	private static final String AGM_ENDPOINT = "/api/agm/" + AGM_ID;
	private static final String STR_FIELD = "agmSequenceTargetingReagentAssociationObject";

	private AffectedGenomicModel agm;
	private SequenceTargetingReagent str;
	private SequenceTargetingReagent otherStr;
	private SequenceTargetingReagent obsoleteStr;
	private VocabularyTerm contains;
	private VocabularyTerm notAnAgmStrRelation;

	private void loadRequiredEntities() {
		agm = createAffectedGenomicModel(AGM_ID, "NCBITaxon:7955", "fish", false, getOrganization("ZFIN"));
		str = createSequenceTargetingReagent("AGMSTRTEST:Str0001", false, "agm-str-test-str-1");
		obsoleteStr = createSequenceTargetingReagent("AGMSTRTEST:Str0002", true, "agm-str-test-str-2");
		otherStr = createSequenceTargetingReagent("AGMSTRTEST:Str0003", false, "agm-str-test-str-3");
		contains = getVocabularyTerm(getVocabulary("agm_relation"), "contains");
		// a cassette relation, not in the AGM STR relation term set
		notAnAgmStrRelation = getVocabularyTerm(getVocabulary("cassette_relation"), "expresses");
	}

	@Test
	@Order(1)
	public void validateAcceptsCompleteAssociation() {
		loadRequiredEntities();

		post(VALIDATE_ENDPOINT, association(null, str, contains)).then().
			statusCode(200).
			body("entity.relation.name", is("contains")).
			body("entity." + STR_FIELD + ".primaryExternalId", is("AGMSTRTEST:Str0001")).
			body("entity.internal", is(false)).
			body("entity.obsolete", is(false));
	}

	@Test
	@Order(2)
	public void validateRejectsMissingOrInvalidFields() {
		post(VALIDATE_ENDPOINT, association(null, str, null)).then().
			statusCode(400).
			body("errorMessages.relation", is(ValidationConstants.REQUIRED_MESSAGE));

		post(VALIDATE_ENDPOINT, association(null, str, notAnAgmStrRelation)).then().
			statusCode(400).
			body("errorMessages.relation", is(ValidationConstants.INVALID_MESSAGE));

		post(VALIDATE_ENDPOINT, association(null, null, contains)).then().
			statusCode(400).
			body("errorMessages." + STR_FIELD, is(ValidationConstants.REQUIRED_MESSAGE));

		SequenceTargetingReagent unknownStr = new SequenceTargetingReagent();
		unknownStr.setId(-1L);
		post(VALIDATE_ENDPOINT, association(null, unknownStr, contains)).then().
			statusCode(400).
			body("errorMessages." + STR_FIELD, is(ValidationConstants.INVALID_MESSAGE));

		post(VALIDATE_ENDPOINT, association(null, obsoleteStr, contains)).then().
			statusCode(400).
			body("errorMessages." + STR_FIELD, is(ValidationConstants.OBSOLETE_MESSAGE));
	}

	@Test
	@Order(3)
	public void createStoresValidAssociationOnTheAgm() {
		post(ASSOCIATION_ENDPOINT, association(agm, str, contains)).then().
			statusCode(200).
			body("entity.id", notNullValue());

		RestAssured.given().when().get(AGM_ENDPOINT).then().
			statusCode(200).
			body("entity.agmSequenceTargetingReagentAssociations", hasSize(1)).
			body("entity.agmSequenceTargetingReagentAssociations[0]." + STR_FIELD + ".primaryExternalId", is("AGMSTRTEST:Str0001"));
	}

	@Test
	@Order(4)
	public void createRejectsInvalidOrDuplicateAssociation() {
		post(ASSOCIATION_ENDPOINT, association(agm, str, null)).then().
			statusCode(400).
			body("errorMessages.relation", is(ValidationConstants.REQUIRED_MESSAGE));

		post(ASSOCIATION_ENDPOINT, association(null, str, contains)).then().
			statusCode(400).
			body("errorMessages.agmAssociationSubject", is(ValidationConstants.REQUIRED_MESSAGE));

		post(ASSOCIATION_ENDPOINT, association(agm, str, contains)).then().
			statusCode(400).
			body("errorMessages." + STR_FIELD, is(ValidationConstants.DUPLICATE_MESSAGE));

		RestAssured.given().when().get(AGM_ENDPOINT).then().
			statusCode(200).
			body("entity.agmSequenceTargetingReagentAssociations", hasSize(1));
	}

	@Test
	@Order(5)
	public void updateRejectsInvalidAssociation() {
		Long storedId = storedAssociationId(0);

		put(ASSOCIATION_ENDPOINT, association(storedId, agm, str, notAnAgmStrRelation)).then().
			statusCode(400).
			body("errorMessages.relation", is(ValidationConstants.INVALID_MESSAGE));

		RestAssured.given().when().get(AGM_ENDPOINT).then().
			statusCode(200).
			body("entity.agmSequenceTargetingReagentAssociations[0].relation.name", is("contains"));
	}

	@Test
	@Order(6)
	public void updateStoresValidAssociation() {
		Long storedId = storedAssociationId(0);
		AgmSequenceTargetingReagentAssociation internalUpdate = association(storedId, agm, str, contains);
		internalUpdate.setInternal(true);

		put(ASSOCIATION_ENDPOINT, internalUpdate).then().
			statusCode(200).
			body("entity.id", is(storedId.intValue())).
			body("entity.internal", is(true));

		RestAssured.given().when().get(AGM_ENDPOINT).then().
			statusCode(200).
			body("entity.agmSequenceTargetingReagentAssociations", hasSize(1)).
			body("entity.agmSequenceTargetingReagentAssociations[0].internal", is(true));
	}

	@Test
	@Order(7)
	public void updateRejectsDuplicateOfAnotherAssociation() {
		post(ASSOCIATION_ENDPOINT, association(agm, otherStr, contains)).then().
			statusCode(200);
		Long otherId = RestAssured.given().when().get(AGM_ENDPOINT).then().
			statusCode(200).
			body("entity.agmSequenceTargetingReagentAssociations", hasSize(2)).
			extract().jsonPath().getLong("entity.agmSequenceTargetingReagentAssociations.find { it." + STR_FIELD + ".primaryExternalId == 'AGMSTRTEST:Str0003' }.id");

		put(ASSOCIATION_ENDPOINT, association(otherId, agm, str, contains)).then().
			statusCode(400).
			body("errorMessages." + STR_FIELD, is(ValidationConstants.DUPLICATE_MESSAGE));
	}

	private Long storedAssociationId(int index) {
		return RestAssured.given().when().get(AGM_ENDPOINT).then().
			statusCode(200).
			extract().jsonPath().getLong("entity.agmSequenceTargetingReagentAssociations[" + index + "].id");
	}

	private AgmSequenceTargetingReagentAssociation association(AffectedGenomicModel subject, SequenceTargetingReagent object, VocabularyTerm relation) {
		return association(null, subject, object, relation);
	}

	private AgmSequenceTargetingReagentAssociation association(Long id, AffectedGenomicModel subject, SequenceTargetingReagent object, VocabularyTerm relation) {
		AgmSequenceTargetingReagentAssociation association = new AgmSequenceTargetingReagentAssociation();
		association.setId(id);
		association.setAgmAssociationSubject(subject);
		association.setAgmSequenceTargetingReagentAssociationObject(object);
		association.setRelation(relation);
		return association;
	}

	private Response post(String endpoint, Object body) {
		return RestAssured.given().contentType("application/json").body(body).when().post(endpoint);
	}

	private Response put(String endpoint, Object body) {
		return RestAssured.given().contentType("application/json").body(body).when().put(endpoint);
	}
}
