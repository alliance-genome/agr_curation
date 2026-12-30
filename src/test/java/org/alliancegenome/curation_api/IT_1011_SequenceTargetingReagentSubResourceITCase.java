package org.alliancegenome.curation_api;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.Cassette;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptorPage;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteStrAssociation;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteSymbolSlotAnnotation;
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
 * Runs after IT_0609, which puts the targets relation into the str_gene_relation set of the test database: v0.56.0.13
 * builds the set over a term that the tests only create later.
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("1011 - Sequence targeting reagent detail update and list endpoints")
@Order(1011)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_1011_SequenceTargetingReagentSubResourceITCase extends BaseITCase {

	private static final String STR_ID = "STRSUBTEST:Str0001";
	private static final String CREATED_STR_ID = "STRSUBTEST:Str0002";
	private static final String DELETED_STR_ID = "STRSUBTEST:Str0003";
	private static final String AGM_ID = "STRSUBTEST:Agm0001";
	private static final String CASSETTE_ID = "STRSUBTEST:Cassette0001";
	private static final String CONSTRUCT_ID = "STRSUBTEST:Construct0001";
	private static final String OLIGO_ID = "STRSUBTEST:Oligo0001";
	private static final String GENE_ID = "STRSUBTEST:Gene0001";
	private static final String OTHER_GENE_ID = "STRSUBTEST:Gene0002";
	private static final String OBSOLETE_GENE_ID = "STRSUBTEST:Gene0003";
	private static final String EVIDENCE = "AGRKB:6704000001";
	private static final String OBSOLETE_EVIDENCE = "AGRKB:6704000002";
	private static final String TWO_XREF_EVIDENCE = "AGRKB:6704000003";
	private static final String TAXON = "NCBITaxon:7955";
	private static final String INVALID_TAXON = "NCBITaxon:Invalid";
	private static final String OBSOLETE_TAXON = "NCBITaxon:0000";
	private static final String STR_TYPE = "SO:6703001";
	private static final String OTHER_STR_TYPE = "SO:6703002";
	private static final String OBSOLETE_STR_TYPE = "SO:6703003";
	private static final String LATER_OBSOLETE_STR_TYPE = "SO:6703004";
	private static final String INVALID_STR_TYPE = "SO:Invalid";
	private static final String GENE_ASSOCIATIONS = "sequenceTargetingReagentGeneAssociations";
	private static final String GENE_FIELD = "sequenceTargetingReagentGeneAssociationObject";

	/**
	 * One of the STR's plain string lists.
	 *
	 * @param path the list's sub-resource path under the STR
	 * @param field the field the list's errors are keyed under, and its name on the STR
	 * @param entryField the field an entry's error is reported on
	 */
	private record StringList(String path, String field, String entryField) {
	}

	private static final List<StringList> STRING_LISTS = List.of(
		new StringList("synonyms", "synonyms", "synonym"),
		new StringList("secondaryids", "secondaryIdentifiers", "secondaryId")
	);

	private static final List<String> UPDATE_PATHS = List.of("/api/sqtr", "/api/sqtr/updateDetail");

	private Long strId;
	private Gene gene;
	private Gene otherGene;
	private Gene obsoleteGene;
	private Reference evidence;
	private Reference obsoleteEvidence;
	private Reference twoXrefEvidence;
	private VocabularyTerm targets;
	private VocabularyTerm commentNoteType;
	private ResourceDescriptorPage xrefPage;
	private Long firstAssociationId;
	private SOTerm strType;
	private SOTerm otherStrType;
	private SOTerm obsoleteStrType;

	private void loadRequiredEntities() {
		VocabularyTerm symbolNameType = getVocabularyTerm(getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY), "nomenclature_symbol");
		gene = createGene(GENE_ID, TAXON, symbolNameType, false);
		otherGene = createGene(OTHER_GENE_ID, TAXON, symbolNameType, false);
		obsoleteGene = createGene(OBSOLETE_GENE_ID, TAXON, symbolNameType, true);
		evidence = createReference(EVIDENCE, false);
		obsoleteEvidence = createReference(OBSOLETE_EVIDENCE, true);
		twoXrefEvidence = createReferenceWithTwoCrossReferences(TWO_XREF_EVIDENCE);
		targets = new VocabularyTerm();
		targets.setName("targets");
		commentNoteType = getVocabularyTerm(getVocabulary(VocabularyConstants.NOTE_TYPE_VOCABULARY), "comment");
		xrefPage = createResourceDescriptorPage("default", "http://test.org/strsub/[%s]", createResourceDescriptor("STRSUB"));
		strType = createSoTerm(STR_TYPE, "strsubtest type", false);
		otherStrType = createSoTerm(OTHER_STR_TYPE, "strsubtest other type", false);
		obsoleteStrType = createSoTerm(OBSOLETE_STR_TYPE, "strsubtest obsolete type", true);
		strId = createSequenceTargetingReagent(STR_ID, false, "strsubtest-str-1").getId();
	}

	@Test
	@Order(1)
	public void createKeepsFieldsAndLists() {
		loadRequiredEntities();

		SequenceTargetingReagent str = new SequenceTargetingReagent();
		str.setPrimaryExternalId(CREATED_STR_ID);
		str.setName("strsubtest-created");
		str.setStrType(strType);
		str.setTaxon(getNCBITaxonTerm(TAXON));
		str.setSynonyms(List.of("strsubtest created synonym"));
		str.setSecondaryIdentifiers(List.of("STRSUBTEST:Created2"));
		str.setReferences(List.of(evidence));
		str.setCrossReferences(List.of(crossReference("STRSUB:0002")));
		str.setRelatedNotes(List.of(note("STRSUBTEST created note", evidence)));

		RestAssured.given().contentType("application/json").body(str).when().post("/api/sqtr").then().
			statusCode(200).
			body("entity.id", notNullValue()).
			body("entity.name", is("strsubtest-created")).
			body("entity.strType.curie", is(STR_TYPE)).
			body("entity.taxon.curie", is(TAXON)).
			body("entity.synonyms", containsInAnyOrder("strsubtest created synonym")).
			body("entity.secondaryIdentifiers", containsInAnyOrder("STRSUBTEST:Created2")).
			body("entity.references[0].curie", is(EVIDENCE)).
			body("entity.references[0].crossReferences", hasSize(1)).
			body("entity.relatedNotes[0].references[0].curie", is(EVIDENCE)).
			body("entity.crossReferences[0].referencedCurie", is("STRSUB:0002"));
	}

	@Test
	@Order(2)
	public void createRequiresNameAndTaxon() {
		SequenceTargetingReagent str = new SequenceTargetingReagent();
		str.setName(" ");

		RestAssured.given().contentType("application/json").body(str).when().post("/api/sqtr").then().
			statusCode(400).
			body("errorMessages.name", is(ValidationConstants.REQUIRED_MESSAGE)).
			body("errorMessages.taxon", is(ValidationConstants.REQUIRED_MESSAGE));
	}

	@Test
	@Order(3)
	public void createRejectsInvalidAndObsoleteValues() {
		SequenceTargetingReagent str = new SequenceTargetingReagent();
		str.setName("strsubtest-rejected");
		str.setTaxon(taxon(INVALID_TAXON));
		str.setReferences(List.of(obsoleteEvidence));

		RestAssured.given().contentType("application/json").body(str).when().post("/api/sqtr").then().
			statusCode(400).
			body("errorMessages.taxon", is(ValidationConstants.INVALID_MESSAGE)).
			body("supplementalData.errorMap.references.'0'.curie", is(ValidationConstants.OBSOLETE_MESSAGE));

		str.setTaxon(taxon(OBSOLETE_TAXON));
		str.setReferences(null);

		RestAssured.given().contentType("application/json").body(str).when().post("/api/sqtr").then().
			statusCode(400).
			body("errorMessages.taxon", is(ValidationConstants.OBSOLETE_MESSAGE));
	}

	@Test
	@Order(4)
	public void createRejectsAnObsoleteOrRepeatedReferenceOnItsOwn() {
		SequenceTargetingReagent str = new SequenceTargetingReagent();
		str.setName("strsubtest-rejected");
		str.setTaxon(getNCBITaxonTerm(TAXON));
		str.setReferences(List.of(obsoleteEvidence));

		RestAssured.given().contentType("application/json").body(str).when().post("/api/sqtr").then().
			statusCode(400).
			body("errorMessages.references", notNullValue()).
			body("supplementalData.errorMap.references.'0'.curie", is(ValidationConstants.OBSOLETE_MESSAGE));

		str.setReferences(List.of(evidence, evidence));

		RestAssured.given().contentType("application/json").body(str).when().post("/api/sqtr").then().
			statusCode(400).
			body("errorMessages.references", notNullValue()).
			body("supplementalData.errorMap.references.'1'.curie", is(ValidationConstants.DUPLICATE_MESSAGE));
	}

	@Test
	@Order(5)
	public void stringListsReplaceAndClear() {
		for (StringList list : STRING_LISTS) {
			putStrings(strId, list, " STRSUBTEST value 1 ", "STRSUBTEST value 2").then().
				statusCode(200).
				body("entities", containsInAnyOrder("STRSUBTEST value 1", "STRSUBTEST value 2"));

			getList(strId, list.path()).then().
				statusCode(200).
				body("entities", containsInAnyOrder("STRSUBTEST value 1", "STRSUBTEST value 2"));
		}
	}

	@Test
	@Order(6)
	public void blankAndDuplicateStringsAreRejectedByIndex() {
		for (StringList list : STRING_LISTS) {
			String errors = "supplementalData.errorMap." + list.field();
			putStrings(strId, list, "STRSUBTEST value 1", " ", "STRSUBTEST value 1").then().
				statusCode(400).
				body(errors + ".'1'." + list.entryField(), is(ValidationConstants.REQUIRED_MESSAGE)).
				body(errors + ".'2'." + list.entryField(), is(ValidationConstants.DUPLICATE_MESSAGE));

			getList(strId, list.path()).then().
				statusCode(200).
				body("entities", hasSize(2));
		}
	}

	@Test
	@Order(7)
	public void referencesReplaceAndRejectObsolete() {
		putList(strId, "references", new Reference[] {evidence}).then().
			statusCode(200).
			body("entities", hasSize(1)).
			body("entities[0].curie", is(EVIDENCE));

		putList(strId, "references", new Reference[] {evidence, obsoleteEvidence}).then().
			statusCode(400).
			body("supplementalData.errorMap.references.'1'.curie", is(ValidationConstants.OBSOLETE_MESSAGE));

		getList(strId, "references").then().
			statusCode(200).
			body("entities", hasSize(1));
	}

	@Test
	@Order(8)
	public void relatedNotesReplace() {
		Note note = new Note();
		note.setNoteType(commentNoteType);
		note.setFreeText("STRSUBTEST note");
		note.setInternal(false);

		putList(strId, "relatednotes", List.of(note)).then().
			statusCode(200).
			body("entities", hasSize(1)).
			body("entities[0].freeText", is("STRSUBTEST note"));
	}

	@Test
	@Order(9)
	public void crossReferencesReplace() {
		putList(strId, "crossreferences", List.of(crossReference("STRSUB:0001"))).then().
			statusCode(200).
			body("entities", hasSize(1)).
			body("entities[0].referencedCurie", is("STRSUB:0001"));
	}

	@Test
	@Order(10)
	public void geneAssociationsAreCreated() {
		Response response = putList(strId, "geneassociations", List.of(association(null, gene, List.of(evidence)), association(null, otherGene, null))).then().
			statusCode(200).
			body("entities", hasSize(2)).
			body("entities." + GENE_FIELD + ".primaryExternalId", containsInAnyOrder(GENE_ID, OTHER_GENE_ID)).
			body(geneRow(GENE_ID) + ".relation.name", is("targets")).
			body(geneRow(GENE_ID) + ".evidence[0].curie", is(EVIDENCE)).
			body(geneRow(GENE_ID) + ".sequenceTargetingReagentAssociationSubject", nullValue()).
			extract().response();

		firstAssociationId = response.jsonPath().getLong(geneRow(GENE_ID) + ".id");
	}

	@Test
	@Order(11)
	public void geneAssociationIsUpdatedInPlaceAndOmittedOneDeleted() {
		putList(strId, "geneassociations", List.of(association(firstAssociationId, gene, null))).then().
			statusCode(200).
			body("entities", hasSize(1)).
			body("entities[0].id", is(firstAssociationId.intValue())).
			body("entities[0].evidence", nullValue());
	}

	/**
	 * A reference with two cross references, such as a PMID and a MOD ID, is listed once in the association's evidence,
	 * when read and after what was read is saved again.
	 */
	@Test
	@Order(12)
	public void evidenceWithTwoCrossReferencesIsListedOnce() {
		putList(strId, "geneassociations", List.of(association(firstAssociationId, gene, List.of(twoXrefEvidence)))).then().
			statusCode(200).
			body("entities[0].evidence", hasSize(1)).
			body("entities[0].evidence[0].crossReferences", hasSize(2));

		List<Map<String, Object>> storedRows = getList(strId, "geneassociations").then().
			statusCode(200).
			body("entities[0].evidence", hasSize(1)).
			body("entities[0].evidence[0].crossReferences", hasSize(2)).
			extract().jsonPath().getList("entities");

		putList(strId, "geneassociations", storedRows).then().
			statusCode(200).
			body("entities[0].evidence", hasSize(1));

		getList(strId, "geneassociations").then().
			statusCode(200).
			body("entities", hasSize(1)).
			body("entities[0].evidence", hasSize(1)).
			body("entities[0].evidence[0].curie", is(TWO_XREF_EVIDENCE));
	}

	@Test
	@Order(13)
	public void invalidGeneAssociationsAreRejectedByIndex() {
		VocabularyTerm unknownRelation = new VocabularyTerm();
		unknownRelation.setName("STRSUBTEST invalid relation");
		SequenceTargetingReagentGeneAssociation withUnknownRelation = association(null, otherGene, null);
		Gene unknownGene = new Gene();
		unknownGene.setCurie("AGRKB:6704999999");
		withUnknownRelation.setRelation(unknownRelation);

		List<SequenceTargetingReagentGeneAssociation> rows = new ArrayList<>();
		rows.add(association(firstAssociationId, gene, null));
		rows.add(association(null, null, null));
		rows.add(association(null, obsoleteGene, null));
		rows.add(withUnknownRelation);
		rows.add(association(null, gene, null));
		rows.add(association(null, unknownGene, null));
		rows.add(association(null, otherGene, List.of(obsoleteEvidence)));

		String errors = "supplementalData.errorMap." + GENE_ASSOCIATIONS;
		putList(strId, "geneassociations", rows).then().
			statusCode(400).
			body(errors + ".'1'." + GENE_FIELD, is(ValidationConstants.REQUIRED_MESSAGE)).
			body(errors + ".'2'." + GENE_FIELD, is(ValidationConstants.OBSOLETE_MESSAGE)).
			body(errors + ".'3'.relation", is(ValidationConstants.INVALID_MESSAGE)).
			body(errors + ".'4'." + GENE_FIELD, is(ValidationConstants.DUPLICATE_MESSAGE)).
			body(errors + ".'5'." + GENE_FIELD, is(ValidationConstants.INVALID_MESSAGE)).
			body(errors + ".'6'.evidence", is(ValidationConstants.OBSOLETE_MESSAGE));

		getList(strId, "geneassociations").then().
			statusCode(200).
			body("entities", hasSize(1));
	}

	@Test
	@Order(14)
	public void unknownGeneAssociationIdIsRejected() {
		putList(strId, "geneassociations", List.of(association(-1L, gene, null))).then().
			statusCode(400).
			body("supplementalData.errorMap." + GENE_ASSOCIATIONS + ".'0'.id", is(ValidationConstants.INVALID_MESSAGE));

		getList(strId, "geneassociations").then().
			statusCode(200).
			body("entities", hasSize(1)).
			body("entities[0].id", is(firstAssociationId.intValue()));
	}

	@Test
	@Order(15)
	public void strIsFoundByItsTargetedGene() {
		findByTargetedGene(GENE_ID).then().
			statusCode(200).
			body("returnedRecords", is(1)).
			body("results[0].primaryExternalId", is(STR_ID));
	}

	@Test
	@Order(16)
	public void strIsFoundByItsNewGeneAfterAnAssociationEdit() {
		putList(strId, "geneassociations", List.of(association(firstAssociationId, otherGene, null))).then().
			statusCode(200).
			body("entities[0].id", is(firstAssociationId.intValue())).
			body("entities[0]." + GENE_FIELD + ".primaryExternalId", is(OTHER_GENE_ID));

		findByTargetedGene(OTHER_GENE_ID).then().
			statusCode(200).
			body("returnedRecords", is(1)).
			body("results[0].primaryExternalId", is(STR_ID));
		findByTargetedGene(GENE_ID).then().
			statusCode(200).
			body("returnedRecords", is(0));
	}

	@Test
	@Order(17)
	public void detailUpdateChangesFieldsAndLeavesTheLists() {
		Map<String, Object> detail = storedStr();
		detail.put("name", "strsubtest-renamed");
		detail.put("internal", true);
		for (StringList list : STRING_LISTS) {
			detail.put(list.field(), List.of());
		}
		detail.put("references", List.of());
		detail.put("relatedNotes", List.of());
		detail.put(GENE_ASSOCIATIONS, List.of());

		RestAssured.given().contentType("application/json").body(detail).when().put("/api/sqtr/updateDetail").then().
			statusCode(200).
			body("entity.name", is("strsubtest-renamed")).
			body("entity.internal", is(true)).
			body("entity.relatedNotes", hasSize(1)).
			body("entity.targetedGenesPreview", hasSize(1)).
			body("entity." + GENE_ASSOCIATIONS, nullValue()).
			body("entity.agmSequenceTargetingReagentAssociations", nullValue());

		for (StringList list : STRING_LISTS) {
			getList(strId, list.path()).then().statusCode(200).body("entities", hasSize(2));
		}
		getList(strId, "references").then().statusCode(200).body("entities", hasSize(1));
		getList(strId, "relatednotes").then().statusCode(200).body("entities", hasSize(1));
		getList(strId, "crossreferences").then().statusCode(200).body("entities", hasSize(1));
		getList(strId, "geneassociations").then().statusCode(200).body("entities", hasSize(1));
	}

	@Test
	@Order(18)
	public void detailUpdateRequiresNameAndTaxon() {
		Map<String, Object> detail = storedStr();
		detail.put("name", null);
		detail.put("taxon", null);

		RestAssured.given().contentType("application/json").body(detail).when().put("/api/sqtr/updateDetail").then().
			statusCode(400).
			body("errorMessages.name", is(ValidationConstants.REQUIRED_MESSAGE)).
			body("errorMessages.taxon", is(ValidationConstants.REQUIRED_MESSAGE));
	}

	@Test
	@Order(19)
	public void updateRejectsInvalidAndObsoleteTaxons() {
		for (String curie : List.of(INVALID_TAXON, OBSOLETE_TAXON)) {
			Map<String, Object> row = storedStr();
			@SuppressWarnings("unchecked")
			Map<String, Object> taxon = new HashMap<>((Map<String, Object>) row.get("taxon"));
			taxon.remove("id");
			taxon.put("curie", curie);
			row.put("taxon", taxon);

			RestAssured.given().contentType("application/json").body(row).when().put("/api/sqtr").then().
				statusCode(400).
				body("errorMessages.taxon", is(curie.equals(INVALID_TAXON) ? ValidationConstants.INVALID_MESSAGE : ValidationConstants.OBSOLETE_MESSAGE));
		}
	}

	@Test
	@Order(20)
	public void updateRejectsAnObsoleteReferenceOnItsOwn() {
		Map<String, Object> row = storedStr();
		row.put("references", new Reference[] {obsoleteEvidence});

		RestAssured.given().contentType("application/json").body(row).when().put("/api/sqtr").then().
			statusCode(400).
			body("errorMessages.references", notNullValue()).
			body("supplementalData.errorMap.references.'0'.curie", is(ValidationConstants.OBSOLETE_MESSAGE));
	}

	@Test
	@Order(21)
	public void updateReplacesTheListsItsViewCarries() {
		Map<String, Object> row = storedStr();
		for (StringList list : STRING_LISTS) {
			row.put(list.field(), List.of());
		}
		row.put("references", List.of());
		row.put("relatedNotes", List.of());
		row.put("crossReferences", List.of());

		RestAssured.given().contentType("application/json").body(row).when().put("/api/sqtr").then().
			statusCode(200);

		for (StringList list : STRING_LISTS) {
			getList(strId, list.path()).then().statusCode(200).body("entities", nullValue());
		}
		getList(strId, "references").then().statusCode(200).body("entities", nullValue());
		getList(strId, "relatednotes").then().statusCode(200).body("entities", nullValue());
		getList(strId, "crossreferences").then().statusCode(200).body("entities", nullValue());
		getList(strId, "geneassociations").then().statusCode(200).body("entities", hasSize(1));
	}

	@Test
	@Order(22)
	public void createRejectsUnknownAndObsoleteStrTypes() {
		SequenceTargetingReagent str = new SequenceTargetingReagent();
		str.setName("strsubtest-rejected");
		str.setTaxon(getNCBITaxonTerm(TAXON));
		str.setStrType(soTerm(INVALID_STR_TYPE));

		RestAssured.given().contentType("application/json").body(str).when().post("/api/sqtr").then().
			statusCode(400).
			body("errorMessages.strType", is(ValidationConstants.INVALID_MESSAGE));

		str.setStrType(obsoleteStrType);

		RestAssured.given().contentType("application/json").body(str).when().post("/api/sqtr").then().
			statusCode(400).
			body("errorMessages.strType", is(ValidationConstants.OBSOLETE_MESSAGE));
	}

	@Test
	@Order(23)
	public void strTypeIsSetChangedAndClearedByBothUpdates() {
		for (String path : UPDATE_PATHS) {
			putStrType(path, strType).then().statusCode(200).body("entity.strType.curie", is(STR_TYPE));
			putStrType(path, soTerm(OTHER_STR_TYPE)).then().statusCode(200).body("entity.strType.curie", is(OTHER_STR_TYPE));
			assertThat(((Map<?, ?>) storedStr().get("strType")).get("curie"), is(otherStrType.getCurie()));
			putStrType(path, null).then().statusCode(200).body("entity.strType", nullValue());
			assertThat(storedStr().get("strType"), nullValue());
		}
	}

	@Test
	@Order(24)
	public void updatesRejectUnknownAndObsoleteStrTypesAndKeepTheStoredOne() {
		putStrType("/api/sqtr", strType).then().statusCode(200);

		for (String path : UPDATE_PATHS) {
			putStrType(path, soTerm(INVALID_STR_TYPE)).then().
				statusCode(400).
				body("errorMessages.strType", is(ValidationConstants.INVALID_MESSAGE));
			putStrType(path, obsoleteStrType).then().
				statusCode(400).
				body("errorMessages.strType", is(ValidationConstants.OBSOLETE_MESSAGE));
			assertThat(((Map<?, ?>) storedStr().get("strType")).get("curie"), is(STR_TYPE));
		}
	}

	@Test
	@Order(25)
	public void strTypeThatBecameObsoleteIsKept() {
		SOTerm laterObsoleteStrType = createSoTerm(LATER_OBSOLETE_STR_TYPE, "strsubtest later obsolete type", false);
		putStrType("/api/sqtr", laterObsoleteStrType).then().statusCode(200);

		laterObsoleteStrType.setObsolete(true);
		RestAssured.given().contentType("application/json").body(laterObsoleteStrType).when().put("/api/soterm").then().
			statusCode(200);

		for (String path : UPDATE_PATHS) {
			RestAssured.given().contentType("application/json").body(storedStr()).when().put(path).then().
				statusCode(200).
				body("entity.strType.curie", is(LATER_OBSOLETE_STR_TYPE));
		}
	}

	@Test
	@Order(26)
	public void rowSentBackUnchangedKeepsEverything() {
		for (StringList list : STRING_LISTS) {
			putStrings(strId, list, "STRSUBTEST kept, with a comma").then().statusCode(200);
		}
		putList(strId, "references", new Reference[] {evidence}).then().statusCode(200);
		putList(strId, "relatednotes", List.of(note("STRSUBTEST kept note", evidence))).then().statusCode(200);
		putList(strId, "crossreferences", List.of(crossReference("STRSUB:0003"))).then().statusCode(200);
		Map<String, Object> row = storedStr();

		RestAssured.given().contentType("application/json").body(row).when().put("/api/sqtr").then().
			statusCode(200).
			body("entity.name", is(row.get("name"))).
			body("entity.taxon.curie", is(TAXON)).
			body("entity.strType.curie", is(LATER_OBSOLETE_STR_TYPE)).
			body("entity.synonyms", containsInAnyOrder("STRSUBTEST kept, with a comma")).
			body("entity.secondaryIdentifiers", containsInAnyOrder("STRSUBTEST kept, with a comma")).
			body("entity.references.curie", containsInAnyOrder(EVIDENCE)).
			body("entity.relatedNotes.freeText", containsInAnyOrder("STRSUBTEST kept note")).
			body("entity.crossReferences.referencedCurie", containsInAnyOrder("STRSUB:0003")).
			body("entity.targetedGeneCount", is(1));
	}

	/** Deprecating an STR adds such a note, which a curator's save of the deprecated STR sends back. */
	@Test
	@Order(27)
	public void strWithADeprecationNoteCanBeSaved() {
		Note deprecationNote = note("STRSUBTEST deprecation reason", evidence);
		deprecationNote.setNoteType(getVocabularyTerm(getVocabulary(VocabularyConstants.NOTE_TYPE_VOCABULARY), VocabularyConstants.DEPRECATION_REASON_TERM));
		putList(strId, "relatednotes", List.of(deprecationNote)).then().statusCode(200);
		Map<String, Object> row = storedStr();
		row.put("name", "strsubtest-deprecated");

		RestAssured.given().contentType("application/json").body(row).when().put("/api/sqtr").then().
			statusCode(200).
			body("entity.name", is("strsubtest-deprecated")).
			body("entity.relatedNotes.noteType.name", containsInAnyOrder(VocabularyConstants.DEPRECATION_REASON_TERM));
	}

	@Test
	@Order(28)
	public void emptyListClearsGeneAssociations() {
		putList(strId, "geneassociations", List.of()).then().
			statusCode(200).
			body("entities", nullValue());
	}

	@Test
	@Order(29)
	public void missingBodyIsRejected() {
		for (StringList list : STRING_LISTS) {
			RestAssured.given().contentType("application/json").body("null").when().put(endpoint(strId, list.path())).then().
				statusCode(400).
				body("errorMessages." + list.field(), is(ValidationConstants.REQUIRED_MESSAGE));
		}
		RestAssured.given().contentType("application/json").body("null").when().put(endpoint(strId, "geneassociations")).then().
			statusCode(400).
			body("errorMessages." + GENE_ASSOCIATIONS, is(ValidationConstants.REQUIRED_MESSAGE));
	}

	@Test
	@Order(30)
	public void unknownStrIsRejected() {
		for (String path : List.of("synonyms", "secondaryids", "crossreferences", "relatednotes", "references", "geneassociations")) {
			getList(-1L, path).then().
				statusCode(400).
				body("errorMessages.id", is(ValidationConstants.INVALID_MESSAGE));
		}
		putStrings(-1L, STRING_LISTS.get(0), "STRSUBTEST value").then().
			statusCode(400).
			body("errorMessages.id", is(ValidationConstants.INVALID_MESSAGE));
	}

	@Test
	@Order(31)
	public void deleteRefusesAnStrAnAgmOrCassetteUses() {
		SequenceTargetingReagent str = new SequenceTargetingReagent();
		str.setId(strId);

		AffectedGenomicModel agm = createAffectedGenomicModel(AGM_ID, TAXON, "fish", false, getOrganization("ZFIN"));
		String agmList = "/api/agm/" + agm.getId() + "/strassociations";
		AgmSequenceTargetingReagentAssociation agmAssociation = new AgmSequenceTargetingReagentAssociation();
		agmAssociation.setRelation(getVocabularyTerm(getVocabulary(VocabularyConstants.AGM_RELATION_VOCABULARY), "contains"));
		agmAssociation.setAgmSequenceTargetingReagentAssociationObject(str);
		putRows(agmList, new AgmSequenceTargetingReagentAssociation[] {agmAssociation});

		Cassette cassette = createCassette();
		String cassetteList = "/api/cassette/" + cassette.getId() + "/str-associations";
		CassetteStrAssociation cassetteAssociation = new CassetteStrAssociation();
		cassetteAssociation.setRelation(getVocabularyTerm(getVocabulary("cassette_relation"), "expresses"));
		cassetteAssociation.setCassetteStrAssociationObject(str);
		putRows(cassetteList, new CassetteStrAssociation[] {cassetteAssociation});

		delete(STR_ID).then().
			statusCode(400).
			body("errorMessage", allOf(containsString("cannot be deleted"), containsString("used by AGM(s)"), containsString("used by cassette(s)")));

		putRows(cassetteList, new CassetteStrAssociation[0]);
		assertDeletionIsBlockedBy("AGM(s)");
		RestAssured.given().when().get(agmList).then().
			statusCode(200).
			body("entities", hasSize(1));

		putRows(agmList, new AgmSequenceTargetingReagentAssociation[0]);
		putRows(cassetteList, new CassetteStrAssociation[] {cassetteAssociation});
		assertDeletionIsBlockedBy("cassette(s)");
		RestAssured.given().when().get(cassetteList).then().
			statusCode(200).
			body("entities", hasSize(1));

		putRows(cassetteList, new CassetteStrAssociation[0]);
		RestAssured.given().when().delete("/api/agm/" + AGM_ID).then().statusCode(200);
		RestAssured.given().when().delete("/api/cassette/" + CASSETTE_ID).then().statusCode(200);
	}

	/** An STR is also a genomic entity, which constructs, cassettes and nucleic acid reagents can hold. */
	@Test
	@Order(32)
	public void deleteRefusesAnStrUsedAsAGenomicEntity() {
		VocabularyTerm symbolNameType = getVocabularyTerm(getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY), "nomenclature_symbol");
		Map<String, Object> str = Map.of("type", "SequenceTargetingReagent", "id", strId);

		Long constructId = createConstruct(CONSTRUCT_ID, false, symbolNameType).getId();
		assertBlocksDeletion("constructgenomicentityassociation", "construct(s)", Map.of(
			"constructAssociationSubject", Map.of("type", "Construct", "id", constructId),
			"relation", getVocabularyTerm(getVocabulary(VocabularyConstants.CONSTRUCT_RELATION_VOCABULARY), "is_regulated_by"),
			"constructGenomicEntityAssociationObject", str));
		RestAssured.given().when().delete("/api/construct/" + CONSTRUCT_ID).then().statusCode(200);

		Long oligoId = createdId("oligo", Map.of("type", "Oligo", "primaryExternalId", OLIGO_ID, "name", OLIGO_ID, "taxon", getNCBITaxonTerm(TAXON), "oligoSequence", "ACGTACGTACGT"));
		assertBlocksDeletion("nucleicacidreagentgenomicentityassociation", "nucleic acid reagent(s)", Map.of(
			"nucleicAcidReagentSubject", Map.of("type", "Oligo", "id", oligoId),
			"relation", getVocabularyTerm(getVocabulary("nucleic_acid_reagent_genomic_entity_association_relation"), "encodes"),
			"nucleicAcidReagentGenomicEntityAssociationObject", str));
		RestAssured.given().when().delete("/api/oligo/" + OLIGO_ID).then().statusCode(200);

		String cassetteList = "/api/cassette/" + createCassette().getId() + "/genomic-entity-associations";
		putRows(cassetteList, new Object[] {Map.of(
			"relation", getVocabularyTerm(getVocabulary("cassette_relation"), "expresses"),
			"cassetteGenomicEntityAssociationObject", str)});
		assertDeletionIsBlockedBy("cassette(s)");
		putRows(cassetteList, new Object[0]);
		RestAssured.given().when().delete("/api/cassette/" + CASSETTE_ID).then().statusCode(200);
	}

	@Test
	@Order(33)
	public void deleteRemovesAnUnusedStrWithItsListsAndLeavesItsGene() {
		Long deletedId = createSequenceTargetingReagent(DELETED_STR_ID, false, "strsubtest-deleted").getId();
		putList(deletedId, "geneassociations", List.of(association(null, gene, List.of(evidence)))).then().statusCode(200);
		putList(deletedId, "relatednotes", List.of(note("STRSUBTEST deleted note", evidence))).then().statusCode(200);
		putList(deletedId, "crossreferences", List.of(crossReference("STRSUB:0003"))).then().statusCode(200);
		putList(deletedId, "synonyms", List.of("strsubtest deleted synonym")).then().statusCode(200);

		delete(DELETED_STR_ID).then().
			statusCode(200).
			body("entity.id", is(deletedId.intValue()));

		RestAssured.given().when().get("/api/sqtr/" + DELETED_STR_ID).then().
			statusCode(200).
			body("entity", nullValue());
		getList(deletedId, "geneassociations").then().statusCode(400);
		RestAssured.given().when().get("/api/gene/" + GENE_ID).then().
			statusCode(200).
			body("entity.primaryExternalId", is(GENE_ID));
	}

	/** An STR created while no curie could be minted has no other identifier. */
	@Test
	@Order(34)
	public void deleteFindsAnStrByItsDatabaseId() {
		Long deletedId = createSequenceTargetingReagent(DELETED_STR_ID, false, "strsubtest-deleted-by-id").getId();

		delete(String.valueOf(deletedId)).then().
			statusCode(200).
			body("entity.id", is(deletedId.intValue()));

		RestAssured.given().when().get("/api/sqtr/" + DELETED_STR_ID).then().
			statusCode(200).
			body("entity", nullValue());
	}

	@Test
	@Order(35)
	public void deleteRefusesAnUnknownStr() {
		for (String identifier : List.of("STRSUBTEST:Unknown", "0", "99999999999999999999")) {
			delete(identifier).then().
				statusCode(400).
				body("errorMessage", is("Could not find STR with identifier: " + identifier));
		}
	}

	/** Deletes the STRs this test made, so later tests that count STRs don't find them. */
	@Test
	@Order(36)
	public void deleteTheStrs() {
		for (String identifier : List.of(STR_ID, CREATED_STR_ID)) {
			delete(identifier).then().
				statusCode(200);
			RestAssured.given().when().get("/api/sqtr/" + identifier).then().
				statusCode(200).
				body("entity", nullValue());
		}
	}

	private Response delete(String identifier) {
		return RestAssured.given().when().delete("/api/sqtr/" + identifier);
	}

	/** The rows are an array: the elements of a list would lose their type. */
	private void putRows(String path, Object[] rows) {
		RestAssured.given().contentType("application/json").body(rows).when().put(path).then().
			statusCode(200);
	}

	private Long createdId(String endpoint, Map<String, Object> body) {
		return RestAssured.given().contentType("application/json").body(body).when().post("/api/" + endpoint).then().
			statusCode(200).
			extract().jsonPath().getLong("entity.id");
	}

	/** Checks that the STR can't be deleted while the association exists, then deletes the association. */
	private void assertBlocksDeletion(String endpoint, String user, Map<String, Object> association) {
		Long associationId = createdId(endpoint, association);
		assertDeletionIsBlockedBy(user);
		RestAssured.given().when().delete("/api/" + endpoint + "/" + associationId).then().statusCode(200);
	}

	private void assertDeletionIsBlockedBy(String user) {
		delete(STR_ID).then().
			statusCode(400).
			body("errorMessage", is("STR " + STR_ID + " is in use and cannot be deleted: STR is used by " + user));
	}

	private Cassette createCassette() {
		CassetteSymbolSlotAnnotation symbol = new CassetteSymbolSlotAnnotation();
		symbol.setNameType(getVocabularyTerm(getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY), "nomenclature_symbol"));
		symbol.setDisplayText("strsubtest-cassette");
		symbol.setFormatText("strsubtest-cassette");

		Cassette cassette = new Cassette();
		cassette.setModInternalId(CASSETTE_ID);
		cassette.setCassetteSymbol(symbol);
		cassette.setPlaceholder(false);
		cassette.setInternal(false);
		RestAssured.given().contentType("application/json").body(cassette).when().post("/api/cassette").then().
			statusCode(200);
		return getCassette(CASSETTE_ID);
	}

	private SequenceTargetingReagentGeneAssociation association(Long id, Gene associationGene, List<Reference> associationEvidence) {
		SequenceTargetingReagentGeneAssociation row = new SequenceTargetingReagentGeneAssociation();
		row.setId(id);
		row.setRelation(targets);
		row.setSequenceTargetingReagentGeneAssociationObject(associationGene);
		row.setEvidence(associationEvidence);
		return row;
	}

	private Note note(String freeText, Reference noteReference) {
		Note note = new Note();
		note.setNoteType(commentNoteType);
		note.setFreeText(freeText);
		note.setInternal(false);
		note.setReferences(List.of(noteReference));
		return note;
	}

	private Response findByTargetedGene(String geneId) {
		return RestAssured.given().contentType("application/json").
			body(Map.of(GENE_ASSOCIATIONS + "." + GENE_FIELD + ".primaryExternalId", geneId)).
			when().post("/api/sqtr/find?limit=10&page=0");
	}

	private Reference createReferenceWithTwoCrossReferences(String curie) {
		Set<CrossReference> crossReferences = new HashSet<>();
		for (String referencedCurie : List.of("PMID:6704000003", "STRSUB:6704000003")) {
			CrossReference xref = new CrossReference();
			xref.setReferencedCurie(referencedCurie);
			xref.setDisplayName(referencedCurie);
			xref.setId(RestAssured.given().contentType("application/json").body(xref).when().post("/api/cross-reference").then().
				statusCode(200).
				extract().jsonPath().getLong("entity.id"));
			crossReferences.add(xref);
		}

		Reference reference = new Reference();
		reference.setCurie(curie);
		reference.setObsolete(false);
		reference.setCrossReferences(crossReferences);
		RestAssured.given().contentType("application/json").body(reference).when().post("/api/reference").then().
			statusCode(200);

		Reference evidenceReference = new Reference();
		evidenceReference.setCurie(curie);
		return evidenceReference;
	}

	private CrossReference crossReference(String referencedCurie) {
		CrossReference xref = new CrossReference();
		xref.setReferencedCurie(referencedCurie);
		xref.setDisplayName(referencedCurie);
		xref.setResourceDescriptorPage(xrefPage);
		xref.setInternal(false);
		xref.setObsolete(false);
		return xref;
	}

	private NCBITaxonTerm taxon(String curie) {
		NCBITaxonTerm taxon = new NCBITaxonTerm();
		taxon.setCurie(curie);
		return taxon;
	}

	private SOTerm soTerm(String curie) {
		SOTerm term = new SOTerm();
		term.setCurie(curie);
		return term;
	}

	private Response putStrType(String path, SOTerm newStrType) {
		Map<String, Object> row = storedStr();
		row.put("strType", newStrType);
		return RestAssured.given().contentType("application/json").body(row).when().put(path);
	}

	private String geneRow(String geneId) {
		return "entities.find { it." + GENE_FIELD + ".primaryExternalId == '" + geneId + "' }";
	}

	private String endpoint(Long id, String path) {
		return "/api/sqtr/" + id + "/" + path;
	}

	private Response getList(Long id, String path) {
		return RestAssured.given().when().get(endpoint(id, path));
	}

	/** Polymorphic entities, such as references, are sent as arrays: the elements of a list would lose their type. */
	private Response putList(Long id, String path, Object rows) {
		return RestAssured.given().contentType("application/json").body(rows).when().put(endpoint(id, path));
	}

	private Response putStrings(Long id, StringList list, String... values) {
		return putList(id, list.path(), List.of(values));
	}

	private Map<String, Object> storedStr() {
		Map<String, Object> str = RestAssured.given().when().get("/api/sqtr/" + STR_ID).then().
			statusCode(200).
			extract().jsonPath().getMap("entity");
		return new HashMap<>(str);
	}
}
