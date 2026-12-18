package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.Vocabulary;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.SlotAnnotation;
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

@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("0324 - AGM synonyms and secondary IDs as list endpoints")
@Order(324)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_0324_AgmSubResourceITCase extends BaseITCase {

	private static final String AGM_ID = "AGMSUBTEST:Agm0001";
	private static final String OTHER_AGM_ID = "AGMSUBTEST:Agm0002";
	private static final String EVIDENCE = "AGRKB:7114000001";
	private static final String EVIDENCE_XREF = "PMID:7114000001";
	private static final String OBSOLETE_EVIDENCE = "AGRKB:7114000002";

	/**
	 * One of the AGM's slot annotation lists.
	 *
	 * @param path the list's sub-resource path under the AGM
	 * @param field the field the list's errors are keyed under, and its name on the AGM
	 * @param requiredField the entry field a missing entry is reported against
	 * @param valueKey the JSON key, within a row, that tells the two sample rows apart
	 * @param values each sample row's value under valueKey
	 * @param build builds sample row 0 or 1
	 * @param blank builds a row with none of its fields set
	 */
	private record SlotList(String path, String field, String requiredField, String valueKey, List<String> values, IntFunction<SlotAnnotation> build, Supplier<SlotAnnotation> blank) {
	}

	private Long agmId;
	private Long otherAgmId;
	private Reference evidence;
	private Reference obsoleteEvidence;
	private VocabularyTerm systematicNameType;
	private VocabularyTerm obsoleteNameType;
	private List<SlotList> slotLists;
	private final Map<String, Long> firstIds = new HashMap<>();
	private final Map<String, Long> secondIds = new HashMap<>();

	private void loadRequiredEntities() {
		Vocabulary nameTypes = getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY);
		systematicNameType = getVocabularyTerm(nameTypes, "systematic_name");
		obsoleteNameType = getVocabularyTerm(nameTypes, "obsolete_name");
		evidence = createReference(EVIDENCE, EVIDENCE_XREF, false);
		obsoleteEvidence = createReference(OBSOLETE_EVIDENCE, true);
		agmId = createAffectedGenomicModel(AGM_ID, "NCBITaxon:7955", "fish", false, getOrganization("ZFIN")).getId();
		otherAgmId = createAffectedGenomicModel(OTHER_AGM_ID, "NCBITaxon:7955", "fish", false, getOrganization("ZFIN")).getId();

		List<String> synonyms = List.of("7114 synonym 1", "7114 synonym 2");
		List<String> secondaryIds = List.of("TEST:7114Secondary1", "TEST:7114Secondary2");

		slotLists = List.of(
			new SlotList("synonyms", "agmSynonyms", "displayText", "displayText", synonyms, variant -> {
				AgmSynonymSlotAnnotation synonym = new AgmSynonymSlotAnnotation();
				synonym.setDisplayText(synonyms.get(variant));
				synonym.setFormatText(synonyms.get(variant));
				synonym.setNameType(systematicNameType);
				return synonym;
			}, AgmSynonymSlotAnnotation::new),
			new SlotList("secondaryids", "agmSecondaryIds", "secondaryId", "secondaryId", secondaryIds, variant -> {
				AgmSecondaryIdSlotAnnotation secondaryId = new AgmSecondaryIdSlotAnnotation();
				secondaryId.setSecondaryId(secondaryIds.get(variant));
				return secondaryId;
			}, AgmSecondaryIdSlotAnnotation::new)
		);
	}

	@Test
	@Order(1)
	public void replaceCreatesRows() {
		loadRequiredEntities();
		for (SlotList slotList : slotLists) {
			// createAffectedGenomicModel leaves the AGM with none, and NON_EMPTY drops the key rather than sending [].
			getList(agmId, slotList).then().
				statusCode(200).
				body("entities", nullValue());

			SlotAnnotation withEvidence = slotList.build().apply(0);
			withEvidence.setEvidence(List.<Reference>of(evidence));

			Response response = put(agmId, slotList, withEvidence, slotList.build().apply(1)).then().
				statusCode(200).
				body("entities", hasSize(2)).
				body("entities.collect { it." + slotList.valueKey() + " }", containsInAnyOrder(slotList.values().toArray())).
				extract().response();

			assertEvidence(response, slotList);
			firstIds.put(slotList.path(), idOf(response, slotList, 0));
			secondIds.put(slotList.path(), idOf(response, slotList, 1));

			assertEvidence(getList(agmId, slotList).then().statusCode(200).body("entities", hasSize(2)).extract().response(), slotList);
		}
	}

	@Test
	@Order(2)
	public void replaceUpdatesRowInPlace() {
		for (SlotList slotList : slotLists) {
			put(agmId, slotList, row(slotList, 0, firstId(slotList)), row(slotList, 1, secondId(slotList))).then().
				statusCode(200).
				body("entities", hasSize(2)).
				body(rowPath(slotList, 0) + ".id", is(firstId(slotList).intValue())).
				body(rowPath(slotList, 0) + ".evidence", nullValue()).
				body(rowPath(slotList, 1) + ".id", is(secondId(slotList).intValue()));
		}
	}

	@Test
	@Order(3)
	public void replaceDeletesOmittedRow() {
		for (SlotList slotList : slotLists) {
			put(agmId, slotList, row(slotList, 0, firstId(slotList))).then().
				statusCode(200).
				body("entities", hasSize(1)).
				body("entities[0].id", is(firstId(slotList).intValue()));

			assertHoldsOnly(agmId, slotList, firstId(slotList));
		}
	}

	@Test
	@Order(4)
	public void missingEntryAndFieldAreRejectedByIndex() {
		for (SlotList slotList : slotLists) {
			String errors = "supplementalData.errorMap." + slotList.field();
			put(agmId, slotList, row(slotList, 0, firstId(slotList)), slotList.blank().get(), null).then().
				statusCode(400).
				body("errorMessages." + slotList.field(), notNullValue()).
				body(errors + ".'1'." + slotList.requiredField(), is(ValidationConstants.REQUIRED_MESSAGE)).
				body(errors + ".'2'." + slotList.requiredField(), is(ValidationConstants.REQUIRED_MESSAGE));

			assertHoldsOnly(agmId, slotList, firstId(slotList));
		}
	}

	@Test
	@Order(5)
	public void unknownIdIsRejectedByIndex() {
		for (SlotList slotList : slotLists) {
			put(agmId, slotList, row(slotList, 0, firstId(slotList)), row(slotList, 1, -1L)).then().
				statusCode(400).
				body("supplementalData.errorMap." + slotList.field() + ".'1'.id", is(ValidationConstants.INVALID_MESSAGE));

			assertHoldsOnly(agmId, slotList, firstId(slotList));
		}
	}

	@Test
	@Order(6)
	public void heldIdNamedTwiceIsRejected() {
		for (SlotList slotList : slotLists) {
			put(agmId, slotList, row(slotList, 0, firstId(slotList)), row(slotList, 1, firstId(slotList))).then().
				statusCode(400).
				body("supplementalData.errorMap." + slotList.field() + ".'1'.id", is(ValidationConstants.DUPLICATE_MESSAGE));

			assertHoldsOnly(agmId, slotList, firstId(slotList));
		}
	}

	@Test
	@Order(7)
	public void anotherAgmsRowIsRejected() {
		for (SlotList slotList : slotLists) {
			Long otherRowId = idOf(put(otherAgmId, slotList, slotList.build().apply(1)).then().statusCode(200).extract().response(), slotList, 1);

			put(agmId, slotList, row(slotList, 0, firstId(slotList)), row(slotList, 1, otherRowId)).then().
				statusCode(400).
				body("supplementalData.errorMap." + slotList.field() + ".'1'.id", is(ValidationConstants.INVALID_MESSAGE));

			assertHoldsOnly(agmId, slotList, firstId(slotList));
			assertHoldsOnly(otherAgmId, slotList, otherRowId);
		}
	}

	@Test
	@Order(8)
	public void detailUpdateLeavesTheLists() {
		Map<String, Object> detail = storedAgm();
		for (SlotList slotList : slotLists) {
			detail.put(slotList.field(), List.of());
		}

		RestAssured.given().contentType("application/json").body(detail).when().put("/api/agm/updateDetail").then().
			statusCode(200);

		for (SlotList slotList : slotLists) {
			assertHoldsOnly(agmId, slotList, firstId(slotList));
		}
	}

	@Test
	@Order(9)
	public void agmUpdateReplacesTheLists() {
		Map<String, Object> row = storedAgm();
		for (SlotList slotList : slotLists) {
			row.put(slotList.field(), List.of());
		}

		RestAssured.given().contentType("application/json").body(row).when().put("/api/agm").then().
			statusCode(200);

		for (SlotList slotList : slotLists) {
			getList(agmId, slotList).then().
				statusCode(200).
				body("entities", nullValue());
		}
	}

	@Test
	@Order(10)
	public void emptyListClearsRows() {
		for (SlotList slotList : slotLists) {
			put(otherAgmId, slotList).then().
				statusCode(200).
				body("entities", nullValue());

			getList(otherAgmId, slotList).then().
				statusCode(200).
				body("entities", nullValue());
		}
	}

	@Test
	@Order(11)
	public void missingBodyIsRejected() {
		for (SlotList slotList : slotLists) {
			RestAssured.given().
				contentType("application/json").
				body("null").
				when().
				put(endpoint(agmId, slotList)).
				then().
				statusCode(400).
				body("errorMessages." + slotList.field(), is(ValidationConstants.REQUIRED_MESSAGE));
		}
	}

	@Test
	@Order(12)
	public void unknownAgmIsRejected() {
		for (SlotList slotList : slotLists) {
			getList(-1L, slotList).then().
				statusCode(400).
				body("errorMessages.id", is(ValidationConstants.INVALID_MESSAGE));

			put(-1L, slotList, slotList.build().apply(0)).then().
				statusCode(400).
				body("errorMessages.id", is(ValidationConstants.INVALID_MESSAGE));
		}
	}

	@Test
	@Order(13)
	public void invalidAndObsoleteSynonymValuesAreRejectedByIndex() {
		SlotList synonyms = slotLists.get(0);
		VocabularyTerm unknownNameType = new VocabularyTerm();
		unknownNameType.setName("AGMSUBTEST invalid name type");
		Reference unknownEvidence = new Reference();
		unknownEvidence.setCurie("AGRKB:7114Invalid");

		AgmSynonymSlotAnnotation invalid = (AgmSynonymSlotAnnotation) synonyms.build().apply(0);
		invalid.setNameType(unknownNameType);
		invalid.setEvidence(List.of(unknownEvidence));
		AgmSynonymSlotAnnotation obsolete = (AgmSynonymSlotAnnotation) synonyms.build().apply(1);
		obsolete.setNameType(obsoleteNameType);
		obsolete.setEvidence(List.of(obsoleteEvidence));

		String errors = "supplementalData.errorMap.agmSynonyms";
		put(agmId, synonyms, invalid, obsolete).then().
			statusCode(400).
			body(errors + ".'0'.nameType", is(ValidationConstants.INVALID_MESSAGE)).
			body(errors + ".'0'.evidence", is(ValidationConstants.INVALID_MESSAGE)).
			body(errors + ".'1'.nameType", is(ValidationConstants.OBSOLETE_MESSAGE)).
			body(errors + ".'1'.evidence", is(ValidationConstants.OBSOLETE_MESSAGE));

		getList(agmId, synonyms).then().
			statusCode(200).
			body("entities", nullValue());
	}

	@Test
	@Order(14)
	public void invalidAndObsoleteSecondaryIdEvidenceIsRejectedByIndex() {
		SlotList secondaryIds = slotLists.get(1);
		Reference unknownEvidence = new Reference();
		unknownEvidence.setCurie("AGRKB:7114Invalid");

		SlotAnnotation invalid = secondaryIds.build().apply(0);
		invalid.setEvidence(List.of(unknownEvidence));
		SlotAnnotation obsolete = secondaryIds.build().apply(1);
		obsolete.setEvidence(List.of(obsoleteEvidence));

		String errors = "supplementalData.errorMap.agmSecondaryIds";
		put(agmId, secondaryIds, invalid, obsolete).then().
			statusCode(400).
			body(errors + ".'0'.evidence", is(ValidationConstants.INVALID_MESSAGE)).
			body(errors + ".'1'.evidence", is(ValidationConstants.OBSOLETE_MESSAGE));

		getList(agmId, secondaryIds).then().
			statusCode(200).
			body("entities", nullValue());
	}

	private String endpoint(Long id, SlotList slotList) {
		return "/api/agm/" + id + "/" + slotList.path();
	}

	private Response getList(Long id, SlotList slotList) {
		return RestAssured.given().when().get(endpoint(id, slotList));
	}

	private Response put(Long id, SlotList slotList, SlotAnnotation... rows) {
		return RestAssured.given().contentType("application/json").body(rows).when().put(endpoint(id, slotList));
	}

	private Map<String, Object> storedAgm() {
		return RestAssured.given().when().get("/api/agm/" + AGM_ID).then().
			statusCode(200).
			extract().jsonPath().getMap("entity");
	}

	private SlotAnnotation row(SlotList slotList, int variant, Long id) {
		SlotAnnotation row = slotList.build().apply(variant);
		row.setId(id);
		return row;
	}

	private Long firstId(SlotList slotList) {
		return firstIds.get(slotList.path());
	}

	private Long secondId(SlotList slotList) {
		return secondIds.get(slotList.path());
	}

	private String rowPath(SlotList slotList, int variant) {
		return "entities.find { it." + slotList.valueKey() + " == '" + slotList.values().get(variant) + "' }";
	}

	private Long idOf(Response response, SlotList slotList, int variant) {
		return response.jsonPath().getLong(rowPath(slotList, variant) + ".id");
	}

	private void assertEvidence(Response response, SlotList slotList) {
		String row = rowPath(slotList, 0);
		response.then().
			body(row + ".id", notNullValue()).
			body(row + ".evidence[0].curie", is(EVIDENCE)).
			body(row + ".evidence[0].crossReferences[0].referencedCurie", is(EVIDENCE_XREF)).
			body(rowPath(slotList, 1) + ".evidence", nullValue());
	}

	private void assertHoldsOnly(Long id, SlotList slotList, Long rowId) {
		getList(id, slotList).then().
			statusCode(200).
			body("entities", hasSize(1)).
			body("entities[0].id", is(rowId.intValue()));
	}
}
