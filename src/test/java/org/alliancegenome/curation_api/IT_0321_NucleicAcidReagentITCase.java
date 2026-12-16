package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.model.entities.Vocabulary;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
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

/**
 * SCRUM-6942: the nucleic-acid reagent CRUD endpoints, as a curator client uses them. The requests are plain
 * JSON maps, so they show what a client sends: a nested Reagent needs its "type", and a PUT carries the whole
 * object as GET returned it.
 *
 * Covers:
 * - create and read of the 6 submitted-object types and the reagent - genomic entity association, with the
 *   vocabulary terms the v0.56.0.4 migration installs
 * - a GET -> PUT round trip that changes nothing keeps every list, including the inherited ones
 *   (secondaryIdentifiers, relatedNotes) that the NucleicAcidReagentView did not include before
 * - orphan removal of the inline objects (synonyms, sources, sequences, PCR primer uses)
 * - the association's single subject: none or two give a 400 naming the field, not a 500 from the CHECK
 * - /find on every endpoint, delete, and no /upsert endpoint until the load tickets
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("321 - NucleicAcidReagentITCase")
@Order(321)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_0321_NucleicAcidReagentITCase extends BaseITCase {

	private static final String FORWARD_OLIGO = "IT0321:Oligo0001";
	private static final String REVERSE_OLIGO = "IT0321:Oligo0002";
	private static final String PRIMER_PAIR = "IT0321:PrimerPair0001";
	private static final String CLONE = "IT0321:Clone0001";
	private static final String PCR_PRODUCT = "IT0321:PCRProduct0001";
	private static final String SEQUENCE_RECORD = "IT0321:SequenceRecord0001";
	private static final String LIBRARY = "IT0321:Library0001";
	private static final String GENE = "IT0321:Gene0001";

	private static final List<String> ENDPOINTS = List.of("oligo", "primer-pair", "dna-clone", "pcr-product", "nucleic-acid-sequence-record", "nucleic-acid-library", "nucleicacidreagentgenomicentityassociation");

	private NCBITaxonTerm taxon;
	private Gene gene;
	private VocabularyTerm noteType;
	private VocabularyTerm synonymNameType;
	private Long forwardOligoId;
	private Long reverseOligoId;
	private Long primerPairId;
	private Long cloneId;
	private Long sequenceRecordId;
	private Long associationId;

	private VocabularyTerm term(String vocabularyLabel, String name) {
		return getVocabularyTerm(getVocabulary(vocabularyLabel), name);
	}

	private static Map<String, Object> ref(String type, Long id) {
		Map<String, Object> ref = new HashMap<>();
		ref.put("type", type);
		ref.put("id", id);
		return ref;
	}

	private static Map<String, Object> idRef(Long id) {
		Map<String, Object> ref = new HashMap<>();
		ref.put("id", id);
		return ref;
	}

	private Long create(String endpoint, Map<String, Object> body) {
		Number id = RestAssured.given().
			contentType("application/json").
			body(body).
			when().
			post("/api/" + endpoint).
			then().
			log().ifValidationFails().
			statusCode(200).
			body("entity.id", notNullValue()).
			extract().path("entity.id");
		return id.longValue();
	}

	private Map<String, Object> get(String endpoint, String identifier) {
		return RestAssured.given().
			when().
			get("/api/" + endpoint + "/" + identifier).
			then().
			statusCode(200).
			extract().path("entity");
	}

	private void put(String endpoint, Map<String, Object> entity) {
		RestAssured.given().
			contentType("application/json").
			body(entity).
			when().
			put("/api/" + endpoint).
			then().
			log().ifValidationFails().
			statusCode(200);
	}

	private Map<String, Object> association(Map<String, Object> subjects) {
		Map<String, Object> association = new HashMap<>(subjects);
		association.put("nucleicAcidReagentGenomicEntityAssociationObject", ref("Gene", gene.getId()));
		association.put("relation", term("nucleic_acid_reagent_genomic_entity_association_relation", "encodes"));
		association.put("supportingTranscriptIdentifiers", List.of("IT0321:Transcript0001"));
		return association;
	}

	@Test
	@Order(1)
	public void createOligosAndPrimerPair() {
		taxon = getNCBITaxonTerm("NCBITaxon:6239");
		Vocabulary nameTypes = getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY);
		gene = createGene(GENE, "NCBITaxon:6239", getVocabularyTerm(nameTypes, "nomenclature_symbol"), false);
		synonymNameType = getVocabularyTerm(nameTypes, "nomenclature_symbol");
		noteType = createVocabularyTerm(getVocabulary(VocabularyConstants.NOTE_TYPE_VOCABULARY), "it_0321_note", false);

		for (String oligo : List.of(FORWARD_OLIGO, REVERSE_OLIGO)) {
			Map<String, Object> body = new HashMap<>();
			body.put("type", "Oligo");
			body.put("primaryExternalId", oligo);
			body.put("name", oligo);
			body.put("taxon", taxon);
			body.put("oligoSequence", "ACGTACGTACGT");
			body.put("oligoSequenceContext", term("oligo_sequence_context", "insert"));
			body.put("oligoModifications", List.of(term("oligo_modification", "biotin")));
			Long id = create("oligo", body);
			if (oligo.equals(FORWARD_OLIGO)) {
				forwardOligoId = id;
			} else {
				reverseOligoId = id;
			}
		}

		Map<String, Object> pair = new HashMap<>();
		pair.put("primaryExternalId", PRIMER_PAIR);
		pair.put("name", "it0321 primer pair");
		pair.put("taxon", taxon);
		pair.put("forwardOligo", ref("Oligo", forwardOligoId));
		pair.put("reverseOligo", ref("Oligo", reverseOligoId));
		pair.put("relatedNotes", List.of(createNote(noteType, "primer pair note", false, false, null)));
		primerPairId = create("primer-pair", pair);

		RestAssured.given().
			when().
			get("/api/oligo/" + FORWARD_OLIGO).
			then().
			statusCode(200).
			body("entity.type", is("Oligo")).
			body("entity.oligoSequenceContext.name", is("insert")).
			body("entity.oligoModifications[0].name", is("biotin"));

		RestAssured.given().
			when().
			get("/api/primer-pair/" + PRIMER_PAIR).
			then().
			statusCode(200).
			body("entity.forwardOligo.primaryExternalId", is(FORWARD_OLIGO)).
			body("entity.reverseOligo.primaryExternalId", is(REVERSE_OLIGO)).
			body("entity.relatedNotes", hasSize(1)).
			body("entity.relatedNotes[0].freeText", is("primer pair note"));
	}

	@Test
	@Order(2)
	public void createCloneWithItsInlineObjects() {
		Map<String, Object> synonym = new HashMap<>();
		synonym.put("displayText", "it0321-clone-synonym");
		synonym.put("formatText", "it0321-clone-synonym");
		synonym.put("nameType", synonymNameType);

		Map<String, Object> source = new HashMap<>();
		source.put("sourceLibraryName", "DGC1");
		source.put("sourceLibraryType", term("library_type", "reagent collection"));
		source.put("sourceCloningSites", List.of("EcoRI", "XhoI"));

		Map<String, Object> sequence = new HashMap<>();
		sequence.put("reagentSequenceSourceIdentifier", "IT0321:Seq-5prime");
		sequence.put("reagentSequenceAccessions", List.of("AA123456.1"));
		sequence.put("reagentSequenceRole", term("reagent_sequence_role", "5-prime EST"));

		Map<String, Object> clone = new HashMap<>();
		clone.put("type", "DNAClone");
		clone.put("primaryExternalId", CLONE);
		clone.put("name", "it0321 clone");
		clone.put("taxon", taxon);
		clone.put("secondaryIdentifiers", List.of("IT0321:CloneSecondary"));
		clone.put("cloneInsertOrigin", term("clone_insert_origin", "cDNA"));
		clone.put("cloneVectorType", term("clone_vector_type", "plasmid"));
		clone.put("cloneVectorName", "pOT2");
		clone.put("cloneInsertLength", 1500);
		clone.put("reagentAvailability", term("reagent_availability", "available"));
		clone.put("nucleicAcidReagentSynonyms", List.of(synonym));
		clone.put("nucleicAcidSources", List.of(source));
		clone.put("reagentSequences", List.of(sequence));
		cloneId = create("dna-clone", clone);

		RestAssured.given().
			when().
			get("/api/dna-clone/" + CLONE).
			then().
			statusCode(200).
			body("entity.type", is("DNAClone")).
			body("entity.cloneInsertOrigin.name", is("cDNA")).
			body("entity.cloneVectorName", is("pOT2")).
			body("entity.secondaryIdentifiers", is(List.of("IT0321:CloneSecondary"))).
			body("entity.nucleicAcidReagentSynonyms[0].displayText", is("it0321-clone-synonym")).
			body("entity.nucleicAcidSources[0].sourceLibraryName", is("DGC1")).
			body("entity.nucleicAcidSources[0].sourceCloningSites", containsInAnyOrder("EcoRI", "XhoI")).
			body("entity.reagentSequences[0].reagentSequenceAccessions", is(List.of("AA123456.1"))).
			body("entity.reagentSequences[0].reagentSequenceRole.name", is("5-prime EST"));
	}

	@Test
	@Order(3)
	public void createPcrProductSequenceRecordAndLibrary() {
		Map<String, Object> productUse = new HashMap<>();
		productUse.put("primerOligo", ref("Oligo", forwardOligoId));
		productUse.put("primerUse", term("primer_use", "product"));
		productUse.put("primerOrientation", term("primer_orientation", "forward"));
		Map<String, Object> confirmationUse = new HashMap<>();
		confirmationUse.put("primerSequence", "TTTTGGGGCCCC");
		confirmationUse.put("primerUse", term("primer_use", "confirmation"));

		Map<String, Object> product = new HashMap<>();
		product.put("type", "PCRProduct");
		product.put("primaryExternalId", PCR_PRODUCT);
		product.put("name", "it0321 pcr product");
		product.put("taxon", taxon);
		product.put("pcrPrimerPair", idRef(primerPairId));
		product.put("pcrAssayMethod", term("pcr_assay_method", "PCR"));
		product.put("pcrPrimerUses", List.of(productUse, confirmationUse));
		create("pcr-product", product);

		Map<String, Object> source = new HashMap<>();
		source.put("sourceLibraryName", "SequenceRecordLibrary");
		Map<String, Object> record = new HashMap<>();
		record.put("primaryExternalId", SEQUENCE_RECORD);
		record.put("name", "it0321 sequence record");
		record.put("taxon", taxon);
		record.put("sequenceRecordType", term("sequence_record_type", "sequence record"));
		record.put("nucleicAcidSources", List.of(source));
		sequenceRecordId = create("nucleic-acid-sequence-record", record);

		Map<String, Object> library = new HashMap<>();
		library.put("primaryExternalId", LIBRARY);
		library.put("name", "it0321 library");
		library.put("taxon", taxon);
		library.put("sourceLibraryType", term("library_type", "reagent collection"));
		library.put("sourceVectorName", "pBluescript");
		library.put("sourceAge", "adult");
		create("nucleic-acid-library", library);

		RestAssured.given().
			when().
			get("/api/pcr-product/" + PCR_PRODUCT).
			then().
			statusCode(200).
			body("entity.pcrPrimerPair.primaryExternalId", is(PRIMER_PAIR)).
			body("entity.pcrPrimerUses", hasSize(2)).
			body("entity.pcrPrimerUses.primerUse.name", containsInAnyOrder("product", "confirmation"));

		RestAssured.given().
			when().
			get("/api/nucleic-acid-sequence-record/" + SEQUENCE_RECORD).
			then().
			statusCode(200).
			body("entity.sequenceRecordType.name", is("sequence record")).
			body("entity.nucleicAcidSources[0].sourceLibraryName", is("SequenceRecordLibrary"));

		RestAssured.given().
			when().
			get("/api/nucleic-acid-library/" + LIBRARY).
			then().
			statusCode(200).
			body("entity.sourceVectorName", is("pBluescript")).
			body("entity.sourceAge", is("adult"));
	}

	@Test
	@Order(4)
	public void unchangedGetPutRoundTripKeepsEveryList() {
		put("dna-clone", get("dna-clone", CLONE));
		put("primer-pair", get("primer-pair", PRIMER_PAIR));
		put("pcr-product", get("pcr-product", PCR_PRODUCT));

		RestAssured.given().
			when().
			get("/api/dna-clone/" + CLONE).
			then().
			statusCode(200).
			body("entity.secondaryIdentifiers", is(List.of("IT0321:CloneSecondary"))).
			body("entity.nucleicAcidReagentSynonyms", hasSize(1)).
			body("entity.nucleicAcidSources", hasSize(1)).
			body("entity.reagentSequences", hasSize(1));

		RestAssured.given().
			when().
			get("/api/primer-pair/" + PRIMER_PAIR).
			then().
			statusCode(200).
			body("entity.relatedNotes", hasSize(1));

		RestAssured.given().
			when().
			get("/api/pcr-product/" + PCR_PRODUCT).
			then().
			statusCode(200).
			body("entity.pcrPrimerUses", hasSize(2));
	}

	@Test
	@Order(5)
	public void removedInlineObjectsAreDeleted() {
		Map<String, Object> clone = get("dna-clone", CLONE);
		clone.put("nucleicAcidReagentSynonyms", new ArrayList<>());
		clone.put("nucleicAcidSources", new ArrayList<>());
		clone.put("cloneVectorName", "pOT2-edited");
		put("dna-clone", clone);

		Map<String, Object> product = get("pcr-product", PCR_PRODUCT);
		// keep the "product" use: the list has no defined order
		List<?> uses = (List<?>) product.get("pcrPrimerUses");
		Object productUse = uses.stream()
			.filter(use -> "product".equals(((Map<?, ?>) ((Map<?, ?>) use).get("primerUse")).get("name")))
			.findFirst().orElseThrow();
		product.put("pcrPrimerUses", List.of(productUse));
		put("pcr-product", product);

		RestAssured.given().
			when().
			get("/api/dna-clone/" + CLONE).
			then().
			statusCode(200).
			body("entity.cloneVectorName", is("pOT2-edited")).
			body("entity.nucleicAcidReagentSynonyms", nullValue()).
			body("entity.nucleicAcidSources", nullValue()).
			body("entity.reagentSequences", hasSize(1));

		RestAssured.given().
			when().
			get("/api/pcr-product/" + PCR_PRODUCT).
			then().
			statusCode(200).
			body("entity.pcrPrimerUses", hasSize(1)).
			body("entity.pcrPrimerUses.primerUse.name", contains("product"));
	}

	@Test
	@Order(6)
	public void associationTakesAnyOneSubjectType() {
		associationId = create("nucleicacidreagentgenomicentityassociation", association(Map.of("nucleicAcidReagentSubject", ref("DNAClone", cloneId))));
		Long pairAssociationId = create("nucleicacidreagentgenomicentityassociation", association(Map.of("primerPairSubject", idRef(primerPairId))));
		Long recordAssociationId = create("nucleicacidreagentgenomicentityassociation", association(Map.of("sequenceRecordSubject", idRef(sequenceRecordId))));

		RestAssured.given().
			when().
			get("/api/nucleicacidreagentgenomicentityassociation/" + associationId).
			then().
			statusCode(200).
			body("entity.nucleicAcidReagentSubject.primaryExternalId", is(CLONE)).
			body("entity.nucleicAcidReagentGenomicEntityAssociationObject.primaryExternalId", is(GENE)).
			body("entity.relation.name", is("encodes")).
			body("entity.supportingTranscriptIdentifiers", is(List.of("IT0321:Transcript0001")));

		RestAssured.given().
			when().
			get("/api/nucleicacidreagentgenomicentityassociation/" + pairAssociationId).
			then().
			statusCode(200).
			body("entity.primerPairSubject.primaryExternalId", is(PRIMER_PAIR)).
			body("entity.nucleicAcidReagentSubject", nullValue());

		RestAssured.given().
			when().
			get("/api/nucleicacidreagentgenomicentityassociation/" + recordAssociationId).
			then().
			statusCode(200).
			body("entity.sequenceRecordSubject.primaryExternalId", is(SEQUENCE_RECORD));
	}

	@Test
	@Order(7)
	public void associationWithNoneOrSeveralSubjectsIsRefused() {
		RestAssured.given().
			contentType("application/json").
			body(association(Map.of())).
			when().
			post("/api/nucleicacidreagentgenomicentityassociation").
			then().
			statusCode(400).
			body("errorMessages.subject", is("Required field is empty"));

		RestAssured.given().
			contentType("application/json").
			body(association(Map.of("nucleicAcidReagentSubject", ref("DNAClone", cloneId), "primerPairSubject", idRef(primerPairId)))).
			when().
			post("/api/nucleicacidreagentgenomicentityassociation").
			then().
			statusCode(400).
			body("errorMessages.subject", notNullValue());

		Map<String, Object> stored = RestAssured.given().
			when().
			get("/api/nucleicacidreagentgenomicentityassociation/" + associationId).
			then().
			statusCode(200).
			extract().path("entity");
		stored.put("primerPairSubject", idRef(primerPairId));
		RestAssured.given().
			contentType("application/json").
			body(stored).
			when().
			put("/api/nucleicacidreagentgenomicentityassociation").
			then().
			statusCode(400).
			body("errorMessages.subject", notNullValue());
	}

	@Test
	@Order(8)
	public void findOnEveryEndpoint() {
		for (String endpoint : ENDPOINTS) {
			RestAssured.given().
				contentType("application/json").
				body("{}").
				when().
				post("/api/" + endpoint + "/find?limit=10&page=0").
				then().
				statusCode(200).
				body("results.size()", greaterThanOrEqualTo(1));
		}
	}

	@Test
	@Order(9)
	public void noUpsertEndpointYet() {
		for (String endpoint : List.of("oligo", "primer-pair", "dna-clone", "pcr-product", "nucleic-acid-sequence-record", "nucleic-acid-library")) {
			RestAssured.given().
				contentType("application/json").
				body("{}").
				when().
				post("/api/" + endpoint + "/upsert").
				then().
				statusCode(anyOf(is(404), is(405)));
		}
	}

	@Test
	@Order(10)
	public void deleteAssociationAndLibrary() {
		RestAssured.given().
			when().
			delete("/api/nucleicacidreagentgenomicentityassociation/" + associationId).
			then().
			statusCode(200);

		RestAssured.given().
			when().
			get("/api/nucleicacidreagentgenomicentityassociation/" + associationId).
			then().
			statusCode(200).
			body("entity", nullValue());

		RestAssured.given().
			when().
			delete("/api/nucleic-acid-library/" + LIBRARY).
			then().
			statusCode(200);
	}

	@Test
	@Order(11)
	public void droppedCrossReferenceIsDeleted() {
		// SCRUM-6823: the cross reference lists are orphanRemoval, so a cross reference an update drops is
		// deleted rather than left behind unreferenced. One entity per join table still present here.
		Map<String, String> entities = Map.of("dna-clone", CLONE, "primer-pair", PRIMER_PAIR, "nucleic-acid-sequence-record", SEQUENCE_RECORD);
		for (Map.Entry<String, String> entry : entities.entrySet()) {
			String endpoint = entry.getKey();
			String identifier = entry.getValue();
			Long keptId = createCrossReference("IT0321:" + endpoint + "-kept");
			Long droppedId = createCrossReference("IT0321:" + endpoint + "-dropped");

			Map<String, Object> entity = get(endpoint, identifier);
			entity.put("crossReferences", List.of(idRef(keptId), idRef(droppedId)));
			put(endpoint, entity);
			RestAssured.given().
				when().
				get("/api/" + endpoint + "/" + identifier).
				then().
				statusCode(200).
				body("entity.crossReferences.id", containsInAnyOrder(keptId.intValue(), droppedId.intValue()));

			entity = get(endpoint, identifier);
			entity.put("crossReferences", List.of(idRef(keptId)));
			put(endpoint, entity);
			RestAssured.given().
				when().
				get("/api/" + endpoint + "/" + identifier).
				then().
				statusCode(200).
				body("entity.crossReferences.id", contains(keptId.intValue()));

			RestAssured.given().
				when().
				get("/api/cross-reference/" + droppedId).
				then().
				statusCode(200).
				body("entity", nullValue());
			RestAssured.given().
				when().
				get("/api/cross-reference/" + keptId).
				then().
				statusCode(200).
				body("entity.id", is(keptId.intValue()));
		}
	}

	private Long createCrossReference(String curie) {
		Map<String, Object> xref = new HashMap<>();
		xref.put("referencedCurie", curie);
		xref.put("displayName", curie);
		Number id = RestAssured.given().
			contentType("application/json").
			body(xref).
			when().
			post("/api/cross-reference").
			then().
			statusCode(200).
			extract().path("entity.id");
		return id.longValue();
	}
}
