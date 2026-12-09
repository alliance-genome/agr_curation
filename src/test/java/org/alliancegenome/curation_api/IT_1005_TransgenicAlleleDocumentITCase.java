package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.base.BaseITCase;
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
 * Builds its own allele, construct, cassettes, gene and transgenic tool. STRs are only created by loads, so the STR
 * (ZFIN:ZDB-TALEN-180503-1) is the one the STR bulk load ITs created.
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
	private static final String CONSTRUCT = "TAD:Construct0001";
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
			VocabularyConstants.CASSETTE_GENOMIC_ENTITY_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET, VocabularyConstants.CASSETTE_TRANSGENIC_TOOL_ASSOCIATION_NOTE_TYPES_VOCABULARY_TERM_SET);
		comment = noteTypeInSets(noteTypes, "comment", VocabularyConstants.CASSETTE_AND_TRANSGENIC_TOOL_NOTE_TYPES_VOCABULARY_TERM_SET);
		internalNote = noteTypeInSets(noteTypes, VocabularyConstants.INTERNAL_NOTE_TYPE, VocabularyConstants.CASSETTE_AND_TRANSGENIC_TOOL_NOTE_TYPES_VOCABULARY_TERM_SET);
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
		tool.setRelatedNotes(List.of(note(summary, "TAD tool component note", false)));
		put(unit, "transgenic-tool-associations", tool).then().statusCode(200).body("entities", hasSize(1));

		CassetteStrAssociation str = new CassetteStrAssociation();
		str.setCassetteStrAssociationObject(getSequenceTargetingReagent(STR));
		str.setRelation(cassetteRelation("expresses"));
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

		AlleleConstructAssociation alleleConstruct = new AlleleConstructAssociation();
		alleleConstruct.setAlleleAssociationSubject(allele);
		alleleConstruct.setAlleleConstructAssociationObject(construct);
		alleleConstruct.setRelation(getVocabularyTerm(getVocabulary(VocabularyConstants.ALLELE_RELATION_VOCABULARY), "contains"));
		RestAssured.given().
			contentType("application/json").
			body(alleleConstruct).
			when().
			post("/api/alleleconstructassociation").
			then().
			log().ifValidationFails().
			statusCode(200);
	}

	@Test
	@Order(2)
	public void documentHasThePublicCassettesUnderTheConstruct() {
		String links = "results[0].constructList[0].constructCassetteAssociations";
		String unit = links + ".find { it.relation.name == 'has_transcriptional_unit' }.constructCassetteAssociationObject";

		document().
			body("results", hasSize(1)).
			body("results[0].allele.primaryExternalId", is(ALLELE)).
			body("results[0].constructList", hasSize(1)).
			body("results[0].constructList[0].primaryExternalId", is(CONSTRUCT)).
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

	// --- helpers ---

	private ValidatableResponse document() {
		Map<String, Object> params = new HashMap<>();
		params.put("alleleAssociationSubject.primaryExternalId", ALLELE);
		return RestAssured.given().
			contentType("application/json").
			body(params).
			when().
			post(DOCUMENT_ENDPOINT + "?page=0&limit=10").
			then().
			log().ifValidationFails().
			statusCode(200);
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
