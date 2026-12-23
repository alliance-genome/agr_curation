package org.alliancegenome.curation_api;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.Cassette;
import org.alliancegenome.curation_api.model.entities.Construct;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Organization;
import org.alliancegenome.curation_api.model.entities.TransgenicTool;
import org.alliancegenome.curation_api.model.entities.Vocabulary;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.VocabularyTermSet;
import org.alliancegenome.curation_api.model.entities.associations.AlleleConstructAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteStrAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteTransgenicToolAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteComponentSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.TransgenicToolSymbolSlotAnnotation;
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
import io.restassured.response.ValidatableResponse;

/**
 * SCRUM-6759: the transgenic allele document (POST /api/allele/document/transgenic) with the construct - cassette
 * model, end to end: the construct's cassettes and their components in the construct model itself, loaded lazily
 * from the database while the document serializes, with internal and obsolete links, components and notes left
 * out. Also checks the views the curation tables use: a construct row has its cassettes without their component
 * lists, a cassette row keeps them.
 *
 * Builds its own allele, constructs, cassettes, gene and transgenic tool. STRs are only created by loads, so the STR
 * (ZFIN:ZDB-TALEN-180503-1) is the one the STR bulk load ITs created.
 *
 * Also the document's shape (one per allele, with the constructs of all its associations, paged by allele), its
 * filters, the construct's own public notes, and notes sent without an obsolete flag, as the curation UI sends them.
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("1005 - TransgenicAlleleDocumentITCase")
@Order(1005)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_1005_TransgenicAlleleDocumentITCase extends BaseITCase {

	private static final String ALLELE = "TAD:Allele0001";
	private static final String OTHER_ALLELE = "TAD:Allele0002";
	private static final String THIRD_ALLELE = "TAD:Allele0003";
	private static final String CONSTRUCT = "TAD:Construct0001";
	private static final String SECOND_CONSTRUCT = "TAD:Construct0002";
	private static final String OBSOLETE_LINK_CONSTRUCT = "TAD:Construct0003";
	private static final String UNIT_CASSETTE = "TAD:Cassette0001";
	private static final String MARKER_CASSETTE = "TAD:Cassette0002";
	private static final String HIDDEN_CASSETTE = "TAD:Cassette0003";
	private static final String GENE = "TAD:Gene0001";
	private static final String TOOL = "TAD:TransgenicTool0001";
	private static final String STR = "ZFIN:ZDB-TALEN-180503-1";

	private static final String DOCUMENT_ENDPOINT = "/api/allele/document/transgenic";

	private VocabularyTerm symbolNameType;
	private VocabularyTerm summary;
	private VocabularyTerm comment;
	private VocabularyTerm internalNote;
	private Vocabulary cassetteRelations;
	private Vocabulary constructCassetteRelations;
	private Organization dataProvider;
	private SOTerm codingRegion;
	private Allele allele;
	private Construct construct;

	private void loadRequiredEntities() {
		symbolNameType = getVocabularyTerm(getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY), "nomenclature_symbol");
		// The note types alpha has in these sets. The migration (v0.54.0.7) only adds terms that already exist, and
		// the test database has no 'summary' or 'internal_note' note type.
		Vocabulary noteTypes = getVocabulary(VocabularyConstants.NOTE_TYPE_VOCABULARY);
		summary = noteTypeInSets(noteTypes, "summary", VocabularyConstants.CASSETTE_AND_TRANSGENIC_TOOL_NOTE_TYPES_VOCABULARY_TERM_SET,
			VocabularyConstants.CASSETTE_GENOMIC_ENTITY_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET, VocabularyConstants.CASSETTE_TRANSGENIC_TOOL_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET,
			VocabularyConstants.CASSETTE_STR_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET);
		comment = noteTypeInSets(noteTypes, "comment", VocabularyConstants.CASSETTE_AND_TRANSGENIC_TOOL_NOTE_TYPES_VOCABULARY_TERM_SET, VocabularyConstants.CONSTRUCT_NOTE_TYPES_VOCABULARY_TERM_SET);
		internalNote = noteTypeInSets(noteTypes, VocabularyConstants.INTERNAL_NOTE_TYPE, VocabularyConstants.CASSETTE_AND_TRANSGENIC_TOOL_NOTE_TYPES_VOCABULARY_TERM_SET,
			VocabularyConstants.CONSTRUCT_NOTE_TYPES_VOCABULARY_TERM_SET);
		cassetteRelations = getVocabulary("cassette_relation");
		constructCassetteRelations = getVocabulary(VocabularyConstants.CONSTRUCT_CASSETTE_RELATION_VOCABULARY_TERM_SET);
		dataProvider = createOrganization("TAD6759", false);
		codingRegion = createSoTerm("SO:TAD0001", "tad_coding_region", false);
		allele = createAllele(ALLELE, "NCBITaxon:6239", symbolNameType, false);
		construct = createConstruct(CONSTRUCT, false, symbolNameType);
		createGene(GENE, "NCBITaxon:6239", symbolNameType, false);
		createTransgenicTool();
	}

	@Test
	@Order(1)
	public void buildConstructWithCassettes() {
		loadRequiredEntities();

		// The transcriptional unit: notes of every kind, and one component of each kind plus an internal one
		Cassette unit = createCassette(UNIT_CASSETTE, "TAD unit", List.of(
			note(summary, "TAD cassette summary", false),
			note(comment, "TAD cassette internal comment", true),
			note(internalNote, "TAD cassette internal_note", false)));
		putComponents(unit, freeTextComponent("TAD SV40 polyA"));

		CassetteGenomicEntityAssociation gene = new CassetteGenomicEntityAssociation();
		gene.setCassetteGenomicEntityAssociationObject(getGene(GENE));
		gene.setRelation(cassetteRelation("expresses"));
		gene.setComponentTypes(List.of(codingRegion));
		gene.setRelatedNotes(List.of(note(summary, "TAD gene component note", false), note(summary, "TAD gene component internal note", true)));
		CassetteGenomicEntityAssociation internalGene = new CassetteGenomicEntityAssociation();
		internalGene.setCassetteGenomicEntityAssociationObject(getGene(GENE));
		internalGene.setRelation(cassetteRelation("is_regulated_by"));
		internalGene.setInternal(true);
		put(unit, "genomic-entity-associations", gene, internalGene).then().statusCode(200).body("entities", hasSize(2));

		CassetteTransgenicToolAssociation tool = new CassetteTransgenicToolAssociation();
		tool.setCassetteTransgenicToolAssociationObject(getTransgenicTool(TOOL));
		tool.setRelation(cassetteRelation("tagged_with"));
		tool.setRelatedNotes(List.of(curatorNote(summary, "TAD tool component note")));
		put(unit, "transgenic-tool-associations", tool).then().statusCode(200).body("entities", hasSize(1));

		CassetteStrAssociation str = new CassetteStrAssociation();
		str.setCassetteStrAssociationObject(getSequenceTargetingReagent(STR));
		str.setRelation(cassetteRelation("expresses"));
		str.setRelatedNotes(List.of(curatorNote(summary, "TAD str component note")));
		put(unit, "str-associations", str).then().statusCode(200).body("entities", hasSize(1));

		// A selectable marker (kept on the document) and a cassette linked internally (left out)
		Cassette marker = createCassette(MARKER_CASSETTE, "TAD marker", List.of());
		putComponents(marker, freeTextComponent("TAD marker gene"));
		Cassette hidden = createCassette(HIDDEN_CASSETTE, "TAD hidden", List.of());
		putComponents(hidden, freeTextComponent("TAD hidden component"));

		ConstructCassetteAssociation hiddenLink = cassetteLink(hidden, "has_component");
		hiddenLink.setInternal(true);
		RestAssured.given().
			contentType("application/json").
			body(new Object[] { cassetteLink(unit, "has_transcriptional_unit"), cassetteLink(marker, "has_selectable_marker"), hiddenLink }).
			when().
			put("/api/construct/" + construct.getId() + "/cassetteassociations").
			then().
			log().ifValidationFails().
			statusCode(200).
			body("entities", hasSize(3));

		// The construct's own notes: a public comment, as the curation UI sends it, an internal one and an internal_note
		RestAssured.given().
			contentType("application/json").
			body(new Note[] {
				curatorNote(comment, "TAD construct comment"),
				note(comment, "TAD construct internal comment", true),
				note(internalNote, "TAD construct internal_note", false) }).
			when().
			put("/api/construct/" + construct.getId() + "/relatednotes").
			then().
			log().ifValidationFails().
			statusCode(200);

		// The allele has three constructs: the one above, a second, and one linked by an obsolete association
		linkAllele(allele, construct, false);
		linkAllele(allele, createConstruct(SECOND_CONSTRUCT, false, symbolNameType), false);
		linkAllele(allele, createConstruct(OBSOLETE_LINK_CONSTRUCT, false, symbolNameType), true);
	}

	@Test
	@Order(2)
	public void documentHasThePublicCassettesUnderTheConstruct() {
		String constructs = "results[0].constructList";
		String links = constructs + "[0].constructCassetteAssociations";
		String unit = links + ".find { it.relation.name == 'has_transcriptional_unit' }.constructCassetteAssociationObject";

		document().
			body("results", hasSize(1)).
			body("results[0].allele.primaryExternalId", is(ALLELE)).
			// one entry for the allele, with its constructs in the order they were linked; the obsolete link is filtered out
			body("totalResults", is(1)).
			body(constructs + ".primaryExternalId", contains(CONSTRUCT, SECOND_CONSTRUCT)).
			// the construct's own public notes, sent without an obsolete flag; the allele's notes are not written
			body(constructs + "[0].relatedNotes.freeText", contains("TAD construct comment")).
			body("results[0].allele.relatedNotes", nullValue()).
			body("results[0].constructList[0].constructGenomicEntityAssociations", nullValue()).
			body("results[0].constructList[0].constructComponents", nullValue()).
			// the internal link is gone, the selectable marker stays
			body(links + ".relation.name", containsInAnyOrder("has_transcriptional_unit", "has_selectable_marker")).
			body(links + ".constructCassetteAssociationObject.primaryExternalId", not(hasItem(HIDDEN_CASSETTE))).
			// the cassette: symbol and its public, non internal_note notes
			body(unit + ".primaryExternalId", is(UNIT_CASSETTE)).
			body(unit + ".cassetteSymbol.displayText", is("TAD unit")).
			body(unit + ".internal", nullValue()).
			body(unit + ".relatedNotes.freeText", contains("TAD cassette summary")).
			body(unit + ".relatedNotes[0].noteType.name", is("summary")).
			// genomic entity: the internal association is gone; the gene, its component types and the association's public notes
			body(unit + ".cassetteGenomicEntityAssociations", hasSize(1)).
			body(unit + ".cassetteGenomicEntityAssociations[0].relation.name", is("expresses")).
			body(unit + ".cassetteGenomicEntityAssociations[0].cassetteGenomicEntityAssociationObject.type", is("Gene")).
			body(unit + ".cassetteGenomicEntityAssociations[0].cassetteGenomicEntityAssociationObject.primaryExternalId", is(GENE)).
			body(unit + ".cassetteGenomicEntityAssociations[0].cassetteGenomicEntityAssociationObject.geneSymbol.displayText", is(GENE)).
			body(unit + ".cassetteGenomicEntityAssociations[0].cassetteGenomicEntityAssociationObject.relatedNotes", nullValue()).
			body(unit + ".cassetteGenomicEntityAssociations[0].componentTypes.name", contains("tad_coding_region")).
			body(unit + ".cassetteGenomicEntityAssociations[0].relatedNotes.freeText", contains("TAD gene component note")).
			// transgenic tool: symbol, data provider cross reference, the association's note, never the tool's own notes
			body(unit + ".cassetteTransgenicToolAssociations[0].relation.name", is("tagged_with")).
			body(unit + ".cassetteTransgenicToolAssociations[0].cassetteTransgenicToolAssociationObject.primaryExternalId", is(TOOL)).
			body(unit + ".cassetteTransgenicToolAssociations[0].cassetteTransgenicToolAssociationObject.transgenicToolSymbol.displayText", is("TAD tool")).
			body(unit + ".cassetteTransgenicToolAssociations[0].cassetteTransgenicToolAssociationObject.relatedNotes", nullValue()).
			body(unit + ".cassetteTransgenicToolAssociations[0].relatedNotes.freeText", contains("TAD tool component note")).
			// STR and free text
			body(unit + ".cassetteStrAssociations[0].cassetteStrAssociationObject.primaryExternalId", is(STR)).
			body(unit + ".cassetteStrAssociations[0].cassetteStrAssociationObject.name", notNullValue()).
			body(unit + ".cassetteStrAssociations[0].cassetteStrAssociationObject.relatedNotes", nullValue()).
			body(unit + ".cassetteStrAssociations[0].relatedNotes.freeText", contains("TAD str component note")).
			body(unit + ".cassetteComponents.componentSymbol", contains("TAD SV40 polyA")).
			body(unit + ".cassetteComponents[0].relation.name", is("contains")).
			// a gene in a cassette: the flags are computed (no annotations here)
			body("results[0].hasDiseaseAnnotations", is(false)).
			body("results[0].hasPhenotypeAnnotations", is(false)).
			body(not(containsString("TAD TOOL RECORD NOTE")));
	}

	@Test
	@Order(3)
	public void documentLeavesTheStoredListsAsTheyWere() {
		// building the document filters copies; the construct and cassettes keep everything
		RestAssured.given().
			when().
			get("/api/construct/" + construct.getId() + "/cassetteassociations").
			then().
			statusCode(200).
			body("entities", hasSize(3));
		RestAssured.given().
			when().
			get("/api/cassette/" + getCassette(UNIT_CASSETTE).getId() + "/genomic-entity-associations").
			then().
			statusCode(200).
			body("entities", hasSize(2));
		RestAssured.given().
			when().
			get("/api/cassette/" + UNIT_CASSETTE).
			then().
			statusCode(200).
			body("entity.relatedNotes", hasSize(3));
	}

	@Test
	@Order(4)
	public void constructRowHasCassettesWithoutTheirComponents() {
		String cassette = "results[0].constructCassetteAssociations.find { it.relation.name == 'has_transcriptional_unit' }.constructCassetteAssociationObject";

		RestAssured.given().
			contentType("application/json").
			body(Map.of("primaryExternalId", CONSTRUCT)).
			when().
			post("/api/construct/find?limit=10&page=0").
			then().
			statusCode(200).
			body("results", hasSize(1)).
			body(cassette + ".cassetteSymbol.displayText", is("TAD unit")).
			body(cassette + ".cassetteGenomicEntityAssociations", nullValue()).
			body(cassette + ".cassetteTransgenicToolAssociations", nullValue()).
			body(cassette + ".cassetteStrAssociations", nullValue()).
			body(cassette + ".cassetteComponents", nullValue());
	}

	@Test
	@Order(5)
	public void cassetteRowKeepsItsComponents() {
		RestAssured.given().
			contentType("application/json").
			body(Map.of("primaryExternalId", UNIT_CASSETTE)).
			when().
			post("/api/cassette/find?limit=10&page=0").
			then().
			statusCode(200).
			body("results", hasSize(1)).
			body("results[0].cassetteGenomicEntityAssociations", hasSize(2)).
			body("results[0].cassetteTransgenicToolAssociations", hasSize(1)).
			body("results[0].cassetteStrAssociations", hasSize(1)).
			body("results[0].cassetteComponents", hasSize(1)).
			body("results[0].relatedNotes", hasSize(3));
	}

	@Test
	@Order(6)
	public void documentWithoutAssociationFiltersHasEveryConstruct() {
		RestAssured.given().
			contentType("application/json").
			body(Map.of("alleleAssociationSubject.primaryExternalId", ALLELE)).
			when().
			post(DOCUMENT_ENDPOINT + "?page=0&limit=10").
			then().
			statusCode(200).
			body("results", hasSize(1)).
			body("results[0].constructList.primaryExternalId", contains(CONSTRUCT, SECOND_CONSTRUCT, OBSOLETE_LINK_CONSTRUCT));
	}

	@Test
	@Order(7)
	public void pagesAndTotalCountAlleles() {
		// two more alleles with a construct each, so there are at least three pages of one and two of two
		for (String otherAllele : List.of(OTHER_ALLELE, THIRD_ALLELE)) {
			linkAllele(createAllele(otherAllele, "NCBITaxon:6239", symbolNameType, false), construct, false);
		}
		Map<String, Object> params = Map.of("internal", false, "obsolete", false);
		Response all = documents(params, 0, 10000);
		List<String> allAlleles = all.jsonPath().getList("results.allele.primaryExternalId");
		long totalResults = all.jsonPath().getLong("totalResults");

		assertThat(allAlleles, hasItems(ALLELE, OTHER_ALLELE, THIRD_ALLELE));
		assertThat(allAlleles.stream().distinct().count(), is((long) allAlleles.size()));
		assertThat((long) allAlleles.size(), is(totalResults));

		Response firstPage = documents(params, 0, 2);
		Response secondPage = documents(params, 1, 2);
		assertThat(firstPage.jsonPath().getLong("totalResults"), is(totalResults));
		assertThat(firstPage.jsonPath().getList("results.allele.primaryExternalId"), is(allAlleles.subList(0, 2)));
		assertThat(secondPage.jsonPath().getList("results.allele.primaryExternalId"), is(allAlleles.subList(2, Math.min(4, allAlleles.size()))));
		assertThat(secondPage.jsonPath().getLong("totalResults"), is(totalResults));
	}

	@Test
	@Order(8)
	public void unknownFiltersAndWrongValuesAreRejected() {
		RestAssured.given().
			contentType("application/json").
			body(Map.of("alleleAssociationSubject.curie", ALLELE)).
			when().
			post(DOCUMENT_ENDPOINT + "?page=0&limit=10").
			then().
			statusCode(400).
			body("errorMessages.'alleleAssociationSubject.curie'", containsString(ValidationConstants.INVALID_MESSAGE));
		RestAssured.given().
			contentType("application/json").
			body(Map.of("obsolete", "maybe")).
			when().
			post(DOCUMENT_ENDPOINT + "?page=0&limit=10").
			then().
			statusCode(400).
			body("errorMessages.obsolete", is(ValidationConstants.INVALID_MESSAGE));
	}

	// --- helpers ---

	private ValidatableResponse document() {
		Map<String, Object> params = new HashMap<>();
		params.put("alleleAssociationSubject.primaryExternalId", ALLELE);
		params.put("internal", false);
		params.put("obsolete", false);
		return RestAssured.given().
			contentType("application/json").
			body(params).
			when().
			post(DOCUMENT_ENDPOINT + "?page=0&limit=10").
			then().
			log().ifValidationFails().
			statusCode(200);
	}

	private Response documents(Map<String, Object> params, int page, int limit) {
		Response response = RestAssured.given().
			contentType("application/json").
			body(params).
			when().
			post(DOCUMENT_ENDPOINT + "?page=" + page + "&limit=" + limit);
		response.then().statusCode(200);
		return response;
	}

	private void linkAllele(Allele linkedAllele, Construct linkedConstruct, boolean obsolete) {
		AlleleConstructAssociation alleleConstruct = new AlleleConstructAssociation();
		alleleConstruct.setAlleleAssociationSubject(linkedAllele);
		alleleConstruct.setAlleleConstructAssociationObject(linkedConstruct);
		alleleConstruct.setRelation(getVocabularyTerm(getVocabulary(VocabularyConstants.ALLELE_RELATION_VOCABULARY), "contains"));
		alleleConstruct.setObsolete(obsolete);
		RestAssured.given().
			contentType("application/json").
			body(alleleConstruct).
			when().
			post("/api/alleleconstructassociation").
			then().
			log().ifValidationFails().
			statusCode(200);
	}

	/** A public note as the curation UI's notes dialog sends it: with no obsolete flag. */
	private Note curatorNote(VocabularyTerm type, String text) {
		return createNote(type, text, false, null, null);
	}

	// The note type, created if missing, as a member of each of the sets (added only where it is not one yet).
	private VocabularyTerm noteTypeInSets(Vocabulary noteTypes, String name, String... setLabels) {
		VocabularyTerm term = null;
		for (String setLabel : setLabels) {
			VocabularyTermSet set = getVocabularyTermSet(setLabel);
			boolean member = set.getMemberTerms() != null && set.getMemberTerms().stream().anyMatch(t -> name.equals(t.getName()));
			term = member ? getVocabularyTerm(noteTypes, name) : addVocabularyTermToSet(setLabel, name, noteTypes, false);
		}
		return term;
	}

	private VocabularyTerm cassetteRelation(String name) {
		return getVocabularyTerm(cassetteRelations, name);
	}

	private Note note(VocabularyTerm type, String text, boolean internal) {
		return createNote(type, text, internal, false, null);
	}

	private CassetteComponentSlotAnnotation freeTextComponent(String symbol) {
		CassetteComponentSlotAnnotation component = new CassetteComponentSlotAnnotation();
		component.setComponentSymbol(symbol);
		component.setRelation(cassetteRelation("contains"));
		component.setTaxonText("Simian virus 40");
		return component;
	}

	private ConstructCassetteAssociation cassetteLink(Cassette cassette, String relation) {
		ConstructCassetteAssociation link = new ConstructCassetteAssociation();
		link.setConstructCassetteAssociationObject(cassette);
		link.setRelation(getVocabularyTerm(constructCassetteRelations, relation));
		return link;
	}

	// The tool carries a note of its own, which the document must leave out.
	private void createTransgenicTool() {
		TransgenicToolSymbolSlotAnnotation symbol = new TransgenicToolSymbolSlotAnnotation();
		symbol.setDisplayText("TAD tool");
		symbol.setFormatText("TAD tool");
		symbol.setNameType(symbolNameType);

		TransgenicTool tool = new TransgenicTool();
		tool.setPrimaryExternalId(TOOL);
		tool.setTransgenicToolSymbol(symbol);
		tool.setDataProvider(dataProvider);
		tool.setRelatedNotes(List.of(note(summary, "TAD TOOL RECORD NOTE", false)));

		RestAssured.given().
			contentType("application/json").
			body(tool).
			when().
			post("/api/transgenic-tool").
			then().
			log().ifValidationFails().
			statusCode(200);
	}

	private Cassette createCassette(String id, String symbolText, List<Note> notes) {
		CassetteSymbolSlotAnnotation symbol = new CassetteSymbolSlotAnnotation();
		symbol.setDisplayText(symbolText);
		symbol.setFormatText(symbolText);
		symbol.setNameType(symbolNameType);

		Cassette cassette = new Cassette();
		cassette.setPrimaryExternalId(id);
		cassette.setCassetteSymbol(symbol);
		cassette.setDataProvider(dataProvider);
		cassette.setRelatedNotes(notes);

		RestAssured.given().
			contentType("application/json").
			body(cassette).
			when().
			post("/api/cassette").
			then().
			log().ifValidationFails().
			statusCode(200);
		return getCassette(id);
	}

	private void putComponents(Cassette cassette, CassetteComponentSlotAnnotation... components) {
		put(cassette, "components", (Object[]) components).then().statusCode(200).body("entities", hasSize(components.length));
	}

	private Response put(Cassette cassette, String list, Object... rows) {
		return RestAssured.given().
			contentType("application/json").
			body(rows).
			when().
			put("/api/cassette/" + cassette.getId() + "/" + list);
	}
}
