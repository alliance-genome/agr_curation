package org.alliancegenome.curation_api;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.GeneDiseaseAnnotation;
import org.alliancegenome.curation_api.model.entities.Organization;
import org.alliancegenome.curation_api.model.entities.Person;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptor;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptorPage;
import org.alliancegenome.curation_api.model.entities.Vocabulary;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.ontology.DOTerm;
import org.alliancegenome.curation_api.model.entities.ontology.ECOTerm;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneFullNameSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSystematicNameSlotAnnotation;
import org.alliancegenome.curation_api.resources.TestContainerResource;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;
import io.restassured.RestAssured;
import io.restassured.common.mapper.TypeRef;
import io.restassured.response.ValidatableResponse;


@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("301 - GeneITCase")
@Order(301)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_0301_GeneITCase extends BaseITCase {

	private static final String GENE = "GENE:0001";
	private static final String DETAIL_GENE = "GENE:DETAIL0001";
	private static final String REFERENCED_GENE = "GENE:REFERENCED0001";
	private static final String REFERENCING_DISEASE_ANNOTATION = "GENE:REFERENCINGDA0001";
	private Vocabulary nameType;
	private Vocabulary synonymScope;
	private VocabularyTerm exactSynonymScope;
	private VocabularyTerm broadSynonymScope;
	private VocabularyTerm obsoleteSynonymScope;
	private VocabularyTerm symbolNameType;
	private VocabularyTerm systematicNameType;
	private VocabularyTerm fullNameType;
	private VocabularyTerm obsoleteNameType;
	private VocabularyTerm obsoleteSymbolNameType;
	private VocabularyTerm obsoleteFullNameType;
	private VocabularyTerm obsoleteSystematicNameType;
	private SOTerm soTerm;
	private SOTerm soTerm2;
	private SOTerm obsoleteSoTerm;
	private NCBITaxonTerm taxon;
	private NCBITaxonTerm taxon2;
	private NCBITaxonTerm obsoleteTaxon;
	private OffsetDateTime datetime;
	private OffsetDateTime datetime2;
	private Reference reference;
	private Reference reference2;
	private Reference obsoleteReference;
	private Person person;
	private GeneSymbolSlotAnnotation geneSymbol;
	private GeneFullNameSlotAnnotation geneFullName;
	private GeneSynonymSlotAnnotation geneSynonym;
	private GeneSystematicNameSlotAnnotation geneSystematicName;
	private GeneSecondaryIdSlotAnnotation geneSecondaryId;
	private Organization dataProvider;
	private Organization dataProvider2;
	private Organization obsoleteDataProvider;
	private Organization nonPersistedOrganization;
	
	private void loadRequiredEntities() {

		soTerm = createSoTerm("SO:0001", "test1", false);
		soTerm2 = createSoTerm("SO:0002", "test2", false);
		obsoleteSoTerm = createSoTerm("SO:0000", "testObsolete", true);
		nameType = getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY);
		synonymScope = getVocabulary(VocabularyConstants.SYNONYM_SCOPE_VOCABULARY);
		symbolNameType = getVocabularyTerm(nameType, "nomenclature_symbol");
		systematicNameType = getVocabularyTerm(nameType, "systematic_name");
		fullNameType = getVocabularyTerm(nameType, "full_name");
		obsoleteNameType = createVocabularyTerm(nameType, "obsolete_name", true);
		obsoleteFullNameType = addVocabularyTermToSet(VocabularyConstants.FULL_NAME_TYPE_TERM_SET, "obsolete_full_name", nameType, true);
		obsoleteSymbolNameType = addVocabularyTermToSet(VocabularyConstants.SYMBOL_NAME_TYPE_TERM_SET, "obsolete_symbol_name", nameType, true);
		obsoleteSystematicNameType = addVocabularyTermToSet(VocabularyConstants.SYSTEMATIC_NAME_TYPE_TERM_SET, "obsolete_systematic_name", nameType, true);
		exactSynonymScope = getVocabularyTerm(synonymScope, "exact");
		broadSynonymScope = getVocabularyTerm(synonymScope, "broad");
		obsoleteSynonymScope = createVocabularyTerm(synonymScope, "obsolete", true);
		taxon = getNCBITaxonTerm("NCBITaxon:10090");
		taxon2 = getNCBITaxonTerm("NCBITaxon:9606");
		obsoleteTaxon = createNCBITaxonTerm("NCBITaxon:0000", "Homo sapiens obsolete", true);
		reference = createReference("AGRKB:000010003", false);
		reference2 = createReference("AGRKB:000010005", false);
		obsoleteReference = createReference("AGRKB:000010007", true);
		person = createPerson("TEST:GenePerson0001");
		datetime = OffsetDateTime.parse("2022-03-09T22:10:12+00:00");
		datetime2 = OffsetDateTime.parse("2022-04-10T22:10:11+00:00");
		geneSymbol = createGeneSymbolSlotAnnotation(List.of(reference), "GT1", symbolNameType, exactSynonymScope, "https://test.org");
		geneFullName = createGeneFullNameSlotAnnotation(List.of(reference), "Gene test 1", fullNameType, exactSynonymScope, "https://test.org");
		geneSynonym = createGeneSynonymSlotAnnotation(List.of(reference), "Gene test synonym 1", symbolNameType, exactSynonymScope, "https://test.org");
		geneSystematicName = createGeneSystematicNameSlotAnnotation(List.of(reference), "GT.1", systematicNameType, exactSynonymScope, "https://test.org");
		geneSecondaryId = createGeneSecondaryIdSlotAnnotation(List.of(reference), "SecondaryTest");
		dataProvider = createOrganization("TEST", false);
		dataProvider2 = createOrganization("TEST2", false);
		obsoleteDataProvider = createOrganization("ODP", true);
		nonPersistedOrganization = new Organization();
		nonPersistedOrganization.setAbbreviation("INV");
		
	}
	
	@Test
	@Order(1)
	public void createValidGene() {
		loadRequiredEntities();
		
		Gene gene = new Gene();
		gene.setPrimaryExternalId(GENE);
		gene.setDateCreated(datetime);
		gene.setTaxon(taxon);
		gene.setGeneType(soTerm);
		gene.setGeneSymbol(geneSymbol);
		gene.setGeneFullName(geneFullName);
		gene.setGeneSynonyms(List.of(geneSynonym));
		gene.setGeneSystematicName(geneSystematicName);
		gene.setGeneSecondaryIds(List.of(geneSecondaryId));
		gene.setDataProvider(dataProvider);
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(200);
		
		RestAssured.given().
			when().
			get("/api/gene/" + GENE).
			then().
			statusCode(200).
			body("entity.primaryExternalId", is(GENE)).
			body("entity.taxon.curie", is(taxon.getCurie())).
			body("entity.geneType.curie", is(soTerm.getCurie())).
			body("entity.internal", is(false)).
			body("entity.obsolete", is(false)).
			body("entity.dateCreated", is(datetime.toString())).
			body("entity.createdBy.uniqueId", is("Local|Dev User|test@alliancegenome.org")).
			body("entity.updatedBy.uniqueId", is("Local|Dev User|test@alliancegenome.org")).
			body("entity.geneSymbol.displayText", is(geneSymbol.getDisplayText())).
			body("entity.geneSymbol.formatText", is(geneSymbol.getFormatText())).
			body("entity.geneSymbol.nameType.name", is(geneSymbol.getNameType().getName())).
			body("entity.geneSymbol.synonymScope.name", is(geneSymbol.getSynonymScope().getName())).
			body("entity.geneSymbol.synonymUrl", is(geneSymbol.getSynonymUrl())).
			body("entity.geneSymbol.evidence[0].curie", is(geneSymbol.getEvidence().get(0).getCurie())).
			body("entity.geneFullName.displayText", is(geneFullName.getDisplayText())).
			body("entity.geneFullName.formatText", is(geneFullName.getFormatText())).
			body("entity.geneFullName.nameType.name", is(geneFullName.getNameType().getName())).
			body("entity.geneFullName.synonymScope.name", is(geneFullName.getSynonymScope().getName())).
			body("entity.geneFullName.synonymUrl", is(geneFullName.getSynonymUrl())).
			body("entity.geneFullName.evidence[0].curie", is(geneFullName.getEvidence().get(0).getCurie())).
			body("entity.geneSystematicName.displayText", is(geneSystematicName.getDisplayText())).
			body("entity.geneSystematicName.formatText", is(geneSystematicName.getFormatText())).
			body("entity.geneSystematicName.nameType.name", is(geneSystematicName.getNameType().getName())).
			body("entity.geneSystematicName.synonymScope.name", is(geneSystematicName.getSynonymScope().getName())).
			body("entity.geneSystematicName.synonymUrl", is(geneSystematicName.getSynonymUrl())).
			body("entity.geneSystematicName.evidence[0].curie", is(geneSystematicName.getEvidence().get(0).getCurie())).
			body("entity.dataProvider.abbreviation", is(dataProvider.getAbbreviation()));

		findGeneResponse(GENE).
			body("results[0].geneSynonyms[0].displayText", is(geneSynonym.getDisplayText())).
			body("results[0].geneSynonyms[0].formatText", is(geneSynonym.getFormatText())).
			body("results[0].geneSynonyms[0].nameType.name", is(geneSynonym.getNameType().getName())).
			body("results[0].geneSynonyms[0].synonymScope.name", is(geneSynonym.getSynonymScope().getName())).
			body("results[0].geneSynonyms[0].synonymUrl", is(geneSynonym.getSynonymUrl())).
			body("results[0].geneSynonyms[0].evidence[0].curie", is(geneSynonym.getEvidence().get(0).getCurie())).
			body("results[0].geneSecondaryIds[0].secondaryId", is(geneSecondaryId.getSecondaryId())).
			body("results[0].geneSecondaryIds[0].evidence[0].curie", is(geneSecondaryId.getEvidence().get(0).getCurie()));
	}

	@Test
	@Order(2)
	public void editGene() {
		Gene gene = findGene(GENE);
		gene.setTaxon(taxon2);
		gene.setGeneType(soTerm2);
		gene.setInternal(true);
		gene.setObsolete(true);
		gene.setDateCreated(datetime2);
		gene.setCreatedBy(person);
		gene.setDataProvider(dataProvider2);
		
		GeneSymbolSlotAnnotation editedSymbol = gene.getGeneSymbol();
		editedSymbol.setNameType(systematicNameType);
		editedSymbol.setDisplayText("GT2 display");
		editedSymbol.setFormatText("GT2 format");
		editedSymbol.setSynonymScope(broadSynonymScope);
		editedSymbol.setSynonymUrl("https://test2.org");
		editedSymbol.setEvidence(List.of(reference2));
		gene.setGeneSymbol(editedSymbol);
		
		GeneFullNameSlotAnnotation editedFullName = gene.getGeneFullName();
		editedFullName.setDisplayText("Gene test 2 display");
		editedFullName.setFormatText("Gene test 2 format");
		editedFullName.setSynonymScope(broadSynonymScope);
		editedFullName.setSynonymUrl("https://test2.org");
		editedFullName.setEvidence(List.of(reference2));
		gene.setGeneFullName(editedFullName);
		
		GeneSynonymSlotAnnotation editedSynonym = gene.getGeneSynonyms().get(0);
		editedSynonym.setNameType(systematicNameType);
		editedSynonym.setDisplayText("Gene test synonym 2 display");
		editedSynonym.setFormatText("Gene test synonym 2 format");
		editedSynonym.setSynonymScope(broadSynonymScope);
		editedSynonym.setSynonymUrl("https://test2.org");
		editedSynonym.setEvidence(List.of(reference2));
		gene.setGeneSynonyms(List.of(editedSynonym));
		
		GeneSystematicNameSlotAnnotation editedSystematicName = gene.getGeneSystematicName();
		editedSystematicName.setDisplayText("GT.2 display");
		editedSystematicName.setFormatText("GT.2 format");
		editedSystematicName.setSynonymScope(broadSynonymScope);
		editedSystematicName.setSynonymUrl("https://test2.org");
		editedSystematicName.setEvidence(List.of(reference2));
		gene.setGeneSystematicName(editedSystematicName);
		
		GeneSecondaryIdSlotAnnotation editedSecondaryId = gene.getGeneSecondaryIds().get(0);
		editedSecondaryId.setSecondaryId("SecondaryTest2");
		editedSecondaryId.setEvidence(List.of(reference2));

		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(200);

		RestAssured.given().
			when().
			get("/api/gene/" + GENE).
			then().
			statusCode(200).
			body("entity.primaryExternalId", is(GENE)).
			body("entity.taxon.curie", is(taxon2.getCurie())).
			body("entity.geneType.curie", is(soTerm2.getCurie())).
			body("entity.internal", is(true)).
			body("entity.obsolete", is(true)).
			body("entity.dateCreated", is(datetime2.toString())).
			body("entity.createdBy.uniqueId", is(person.getUniqueId())).
			body("entity.updatedBy.uniqueId", is("Local|Dev User|test@alliancegenome.org")).
			body("entity.geneSymbol.displayText", is(editedSymbol.getDisplayText())).
			body("entity.geneSymbol.formatText", is(editedSymbol.getFormatText())).
			body("entity.geneSymbol.nameType.name", is(editedSymbol.getNameType().getName())).
			body("entity.geneSymbol.synonymScope.name", is(editedSymbol.getSynonymScope().getName())).
			body("entity.geneSymbol.synonymUrl", is(editedSymbol.getSynonymUrl())).
			body("entity.geneSymbol.evidence[0].curie", is(editedSymbol.getEvidence().get(0).getCurie())).
			body("entity.geneFullName.displayText", is(editedFullName.getDisplayText())).
			body("entity.geneFullName.formatText", is(editedFullName.getFormatText())).
			body("entity.geneFullName.nameType.name", is(editedFullName.getNameType().getName())).
			body("entity.geneFullName.synonymScope.name", is(editedFullName.getSynonymScope().getName())).
			body("entity.geneFullName.synonymUrl", is(editedFullName.getSynonymUrl())).
			body("entity.geneFullName.evidence[0].curie", is(editedFullName.getEvidence().get(0).getCurie())).
			body("entity.geneSystematicName.displayText", is(editedSystematicName.getDisplayText())).
			body("entity.geneSystematicName.formatText", is(editedSystematicName.getFormatText())).
			body("entity.geneSystematicName.nameType.name", is(editedSystematicName.getNameType().getName())).
			body("entity.geneSystematicName.synonymScope.name", is(editedSystematicName.getSynonymScope().getName())).
			body("entity.geneSystematicName.synonymUrl", is(editedSystematicName.getSynonymUrl())).
			body("entity.geneSystematicName.evidence[0].curie", is(editedSystematicName.getEvidence().get(0).getCurie())).
			body("entity.dataProvider.abbreviation", is(dataProvider2.getAbbreviation()));

		findGeneResponse(GENE).
			body("results[0].geneSynonyms[0].displayText", is(editedSynonym.getDisplayText())).
			body("results[0].geneSynonyms[0].formatText", is(editedSynonym.getFormatText())).
			body("results[0].geneSynonyms[0].nameType.name", is(editedSynonym.getNameType().getName())).
			body("results[0].geneSynonyms[0].synonymScope.name", is(editedSynonym.getSynonymScope().getName())).
			body("results[0].geneSynonyms[0].synonymUrl", is(editedSynonym.getSynonymUrl())).
			body("results[0].geneSynonyms[0].evidence[0].curie", is(editedSynonym.getEvidence().get(0).getCurie())).
			body("results[0].geneSecondaryIds[0].secondaryId", is(editedSecondaryId.getSecondaryId())).
			body("results[0].geneSecondaryIds[0].evidence[0].curie", is(editedSecondaryId.getEvidence().get(0).getCurie()));
	}
	
	@Test
	@Order(3)
	public void createGeneWithMissingRequiredFieldsLevel1() {

		Gene gene = new Gene();
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(3))).
			body("errorMessages.taxon", is(ValidationConstants.REQUIRED_MESSAGE)).
			body("errorMessages.geneSymbol", is(ValidationConstants.REQUIRED_MESSAGE)).
			body("errorMessages.geneType", is(ValidationConstants.REQUIRED_MESSAGE));
	}
	
	@Test
	@Order(4)
	public void editGeneWithMissingPrimaryExternalId() {
		Gene gene = findGene(GENE);
		gene.setPrimaryExternalId(null);

		// A gene is identified by its AGRKB curie, so neither MOD identifier is required.
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(200);

		// Restore the identifier the ordered tests that follow look this fixture up by.
		gene.setPrimaryExternalId(GENE);
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(200);
	}

	@Test
	@Order(5)
	public void editGeneWithMissingRequiredFieldsLevel1() {
		Gene gene = findGene(GENE);
		gene.setTaxon(null);
		gene.setGeneSymbol(null);
		gene.setDataProvider(null);
		gene.setGeneType(null);
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(4))).
			body("errorMessages.taxon", is(ValidationConstants.REQUIRED_MESSAGE)).
			body("errorMessages.geneSymbol", is(ValidationConstants.REQUIRED_MESSAGE)).
			body("errorMessages.dataProvider", is(ValidationConstants.REQUIRED_MESSAGE)).
			body("errorMessages.geneType", is(ValidationConstants.REQUIRED_MESSAGE));
	}
	
	@Test
	@Order(6)
	public void createGeneWithEmptyRequiredFieldsLevel1() {

		Gene gene = new Gene();
		gene.setPrimaryExternalId("");
		gene.setTaxon(taxon);
		gene.setGeneSymbol(createGeneSymbolSlotAnnotation(null, "GT empty identifier", symbolNameType, null, null));
		gene.setGeneType(soTerm);
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(200);
	}
	
	@Test
	@Order(7)
	public void editGeneWithEmptyPrimaryExternalId() {
		Gene gene = findGene(GENE);
		gene.setPrimaryExternalId("");

		// A gene is identified by its AGRKB curie, so neither MOD identifier is required.
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(200);

		// Restore the identifier the ordered tests that follow look this fixture up by.
		gene.setPrimaryExternalId(GENE);
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(200);
	}
	
	@Test
	@Order(8)
	public void createGeneWithMissingRequiredFieldsLevel2() {

		Gene gene = new Gene();
		gene.setPrimaryExternalId("GENE:0008");
		gene.setTaxon(taxon);
		gene.setGeneType(soTerm);
		
		GeneSymbolSlotAnnotation invalidSymbol = new GeneSymbolSlotAnnotation();
		GeneFullNameSlotAnnotation invalidFullName = new GeneFullNameSlotAnnotation();
		GeneSynonymSlotAnnotation invalidSynonym = new GeneSynonymSlotAnnotation();
		GeneSystematicNameSlotAnnotation invalidSystematicName = new GeneSystematicNameSlotAnnotation();
		GeneSecondaryIdSlotAnnotation invalidSecondaryId = new GeneSecondaryIdSlotAnnotation();
		
		gene.setGeneSymbol(invalidSymbol);
		gene.setGeneFullName(invalidFullName);
		gene.setGeneSynonyms(List.of(invalidSynonym));
		gene.setGeneSystematicName(invalidSystematicName);
		gene.setGeneSecondaryIds(List.of(invalidSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(5))).
			body("errorMessages.geneSymbol", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE,
					"nameType - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneFullName", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE,
					"nameType - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSynonyms", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE,
					"nameType - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSystematicName", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE,
					"nameType - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSecondaryIds", is("secondaryId - " + ValidationConstants.REQUIRED_MESSAGE));
	}
	
	@Test
	@Order(9)
	public void editGeneWithMissingRequiredFieldsLevel2() {

		Gene gene = findGene(GENE);
		
		GeneSymbolSlotAnnotation invalidSymbol = gene.getGeneSymbol();
		invalidSymbol.setDisplayText(null);
		invalidSymbol.setFormatText(null);
		invalidSymbol.setNameType(null);
		GeneFullNameSlotAnnotation invalidFullName = gene.getGeneFullName();
		invalidFullName.setDisplayText(null);
		invalidFullName.setFormatText(null);
		invalidFullName.setNameType(null);
		GeneSynonymSlotAnnotation invalidSynonym = gene.getGeneSynonyms().get(0);
		invalidSynonym.setDisplayText(null);
		invalidSynonym.setFormatText(null);
		invalidSynonym.setNameType(null);
		GeneSystematicNameSlotAnnotation invalidSystematicName = gene.getGeneSystematicName();
		invalidSystematicName.setDisplayText(null);
		invalidSystematicName.setFormatText(null);
		invalidSystematicName.setNameType(null);
		GeneSecondaryIdSlotAnnotation invalidSecondaryId = gene.getGeneSecondaryIds().get(0);
		invalidSecondaryId.setSecondaryId(null);
		
		gene.setGeneSymbol(invalidSymbol);
		gene.setGeneFullName(invalidFullName);
		gene.setGeneSynonyms(List.of(invalidSynonym));
		gene.setGeneSystematicName(invalidSystematicName);
		gene.setGeneSecondaryIds(List.of(invalidSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(5))).
			body("errorMessages.geneSymbol", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE,
					"nameType - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneFullName", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE,
					"nameType - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSynonyms", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE,
					"nameType - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSystematicName", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE,
					"nameType - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSecondaryIds", is("secondaryId - " + ValidationConstants.REQUIRED_MESSAGE));
	}
	
	@Test
	@Order(10)
	public void createGeneWithEmptyRequiredFieldsLevel2() {

		Gene gene = new Gene();
		gene.setPrimaryExternalId("GENE:0010");
		gene.setTaxon(taxon);
		gene.setGeneType(soTerm);
		
		GeneSymbolSlotAnnotation invalidSymbol = createGeneSymbolSlotAnnotation(null, "", symbolNameType, null, null);
		GeneFullNameSlotAnnotation invalidFullName = createGeneFullNameSlotAnnotation(null, "", fullNameType, null, null);
		GeneSynonymSlotAnnotation invalidSynonym = createGeneSynonymSlotAnnotation(null, "", symbolNameType, null, null);
		GeneSystematicNameSlotAnnotation invalidSystematicName = createGeneSystematicNameSlotAnnotation(null, "", systematicNameType, null, null);
		GeneSecondaryIdSlotAnnotation invalidSecondaryId = createGeneSecondaryIdSlotAnnotation(null, "");
		
		gene.setGeneSymbol(invalidSymbol);
		gene.setGeneFullName(invalidFullName);
		gene.setGeneSynonyms(List.of(invalidSynonym));
		gene.setGeneSystematicName(invalidSystematicName);
		gene.setGeneSecondaryIds(List.of(invalidSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(5))).
			body("errorMessages.geneSymbol", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneFullName", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSynonyms", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSystematicName", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSecondaryIds", is("secondaryId - " + ValidationConstants.REQUIRED_MESSAGE));
	}
	
	@Test
	@Order(11)
	public void editGeneWithEmptyRequiredFieldsLevel2() {

		Gene gene = findGene(GENE);
		
		GeneSymbolSlotAnnotation invalidSymbol = gene.getGeneSymbol();
		invalidSymbol.setDisplayText("");
		invalidSymbol.setFormatText("");
		GeneFullNameSlotAnnotation invalidFullName = gene.getGeneFullName();
		invalidFullName.setDisplayText("");
		invalidFullName.setFormatText("");
		GeneSynonymSlotAnnotation invalidSynonym = gene.getGeneSynonyms().get(0);
		invalidSynonym.setDisplayText("");
		invalidSynonym.setFormatText("");
		GeneSystematicNameSlotAnnotation invalidSystematicName = gene.getGeneSystematicName();
		invalidSystematicName.setDisplayText("");
		invalidSystematicName.setFormatText("");
		GeneSecondaryIdSlotAnnotation invalidSecondaryId = gene.getGeneSecondaryIds().get(0);
		invalidSecondaryId.setSecondaryId("");
		
		gene.setGeneSymbol(invalidSymbol);
		gene.setGeneFullName(invalidFullName);
		gene.setGeneSynonyms(List.of(invalidSynonym));
		gene.setGeneSystematicName(invalidSystematicName);
		gene.setGeneSecondaryIds(List.of(invalidSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(5))).
			body("errorMessages.geneSymbol", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneFullName", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSynonyms", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSystematicName", is(String.join(" | ", List.of(
					"displayText - " + ValidationConstants.REQUIRED_MESSAGE,
					"formatText - " + ValidationConstants.REQUIRED_MESSAGE)))).
			body("errorMessages.geneSecondaryIds", is("secondaryId - " + ValidationConstants.REQUIRED_MESSAGE));
	}
	
	@Test
	@Order(12)
	public void createGeneWithInvalidFields() {
		NCBITaxonTerm nonPersistedTaxon = new NCBITaxonTerm();
		nonPersistedTaxon.setCurie("NCBITaxon:Invalid");
		Reference nonPersistedReference = new Reference();
		nonPersistedReference.setCurie("AGRKB:Invalid");
		SOTerm nonPersistedSoTerm = new SOTerm();
		nonPersistedSoTerm.setCurie("SO:Invalid");
		
		Gene gene = new Gene();
		gene.setPrimaryExternalId("GENE:0012");
		gene.setTaxon(nonPersistedTaxon);
		gene.setGeneType(nonPersistedSoTerm);
		gene.setDataProvider(nonPersistedOrganization);
		
		GeneSymbolSlotAnnotation invalidSymbol = createGeneSymbolSlotAnnotation(List.of(nonPersistedReference), "Test symbol", fullNameType, fullNameType, "https://test.org");
		GeneFullNameSlotAnnotation invalidFullName = createGeneFullNameSlotAnnotation(List.of(nonPersistedReference), "Test name", symbolNameType, fullNameType, "https://test.org");
		GeneSynonymSlotAnnotation invalidSynonym = createGeneSynonymSlotAnnotation(List.of(nonPersistedReference), "Test synonym", exactSynonymScope, fullNameType, "https://test.org");
		GeneSystematicNameSlotAnnotation invalidSystematicName = createGeneSystematicNameSlotAnnotation(List.of(nonPersistedReference), "Test name", symbolNameType, fullNameType, "https://test.org");
		GeneSecondaryIdSlotAnnotation invalidSecondaryId = createGeneSecondaryIdSlotAnnotation(List.of(nonPersistedReference), "SecondaryTest");
		
		gene.setGeneSymbol(invalidSymbol);
		gene.setGeneFullName(invalidFullName);
		gene.setGeneSynonyms(List.of(invalidSynonym));
		gene.setGeneSystematicName(invalidSystematicName);
		gene.setGeneSecondaryIds(List.of(invalidSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(8))).
			body("errorMessages.taxon", is(ValidationConstants.INVALID_MESSAGE)).
			body("errorMessages.geneType", is(ValidationConstants.INVALID_MESSAGE)).
			body("errorMessages.geneSymbol", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.INVALID_MESSAGE,
					"nameType - " + ValidationConstants.INVALID_MESSAGE,
					"synonymScope - " + ValidationConstants.INVALID_MESSAGE)))).
			body("errorMessages.geneFullName", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.INVALID_MESSAGE,
					"nameType - " + ValidationConstants.INVALID_MESSAGE,
					"synonymScope - " + ValidationConstants.INVALID_MESSAGE)))).
			body("errorMessages.geneSynonyms", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.INVALID_MESSAGE,
					"nameType - " + ValidationConstants.INVALID_MESSAGE,
					"synonymScope - " + ValidationConstants.INVALID_MESSAGE)))).
			body("errorMessages.geneSystematicName", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.INVALID_MESSAGE,
					"nameType - " + ValidationConstants.INVALID_MESSAGE,
					"synonymScope - " + ValidationConstants.INVALID_MESSAGE)))).
			body("errorMessages.geneSecondaryIds", is("evidence - " + ValidationConstants.INVALID_MESSAGE)).
			body("errorMessages.dataProvider", is(ValidationConstants.INVALID_MESSAGE));
	}
	
	@Test
	@Order(13)
	public void editGeneWithInvalidFields() {
		NCBITaxonTerm nonPersistedTaxon = new NCBITaxonTerm();
		nonPersistedTaxon.setCurie("NCBITaxon:Invalid");
		Reference nonPersistedReference = new Reference();
		nonPersistedReference.setCurie("AGRKB:Invalid");
		SOTerm nonPersistedSoTerm = new SOTerm();
		nonPersistedSoTerm.setCurie("SO:Invalid");
		
		Gene gene = findGene(GENE);
		gene.setTaxon(nonPersistedTaxon);
		gene.setGeneType(nonPersistedSoTerm);
		gene.setDataProvider(nonPersistedOrganization);
		
		GeneSymbolSlotAnnotation invalidSymbol = gene.getGeneSymbol();
		invalidSymbol.setEvidence(List.of(nonPersistedReference));
		invalidSymbol.setNameType(fullNameType);
		invalidSymbol.setSynonymScope(fullNameType);
		GeneFullNameSlotAnnotation invalidFullName = gene.getGeneFullName();
		invalidFullName.setEvidence(List.of(nonPersistedReference));
		invalidFullName.setNameType(symbolNameType);
		invalidFullName.setSynonymScope(fullNameType);
		GeneSynonymSlotAnnotation invalidSynonym = gene.getGeneSynonyms().get(0);
		invalidSynonym.setEvidence(List.of(nonPersistedReference));
		invalidSynonym.setNameType(broadSynonymScope);
		invalidSynonym.setSynonymScope(fullNameType);
		GeneSystematicNameSlotAnnotation invalidSystematicName = gene.getGeneSystematicName();
		invalidSystematicName.setEvidence(List.of(nonPersistedReference));
		invalidSystematicName.setNameType(symbolNameType);
		invalidSystematicName.setSynonymScope(fullNameType);
		GeneSecondaryIdSlotAnnotation invalidSecondaryId = gene.getGeneSecondaryIds().get(0);
		invalidSecondaryId.setEvidence(List.of(nonPersistedReference));

		gene.setGeneSymbol(invalidSymbol);
		gene.setGeneFullName(invalidFullName);
		gene.setGeneSynonyms(List.of(invalidSynonym));
		gene.setGeneSystematicName(invalidSystematicName);
		gene.setGeneSecondaryIds(List.of(invalidSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(8))).
			body("errorMessages.taxon", is(ValidationConstants.INVALID_MESSAGE)).
			body("errorMessages.geneType", is(ValidationConstants.INVALID_MESSAGE)).
			body("errorMessages.geneSymbol", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.INVALID_MESSAGE,
					"nameType - " + ValidationConstants.INVALID_MESSAGE,
					"synonymScope - " + ValidationConstants.INVALID_MESSAGE)))).
			body("errorMessages.geneFullName", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.INVALID_MESSAGE,
					"nameType - " + ValidationConstants.INVALID_MESSAGE,
					"synonymScope - " + ValidationConstants.INVALID_MESSAGE)))).
			body("errorMessages.geneSynonyms", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.INVALID_MESSAGE,
					"nameType - " + ValidationConstants.INVALID_MESSAGE,
					"synonymScope - " + ValidationConstants.INVALID_MESSAGE)))).
			body("errorMessages.geneSystematicName", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.INVALID_MESSAGE,
					"nameType - " + ValidationConstants.INVALID_MESSAGE,
					"synonymScope - " + ValidationConstants.INVALID_MESSAGE)))).
			body("errorMessages.geneSecondaryIds", is("evidence - " + ValidationConstants.INVALID_MESSAGE)).
			body("errorMessages.dataProvider", is(ValidationConstants.INVALID_MESSAGE));
	}
	
	@Test
	@Order(14)
	public void createGeneWithObsoleteFields() {
		Gene gene = new Gene();
		gene.setPrimaryExternalId("GENE:0014");
		gene.setTaxon(obsoleteTaxon);
		gene.setGeneType(obsoleteSoTerm);
		gene.setDataProvider(obsoleteDataProvider);
		
		GeneSymbolSlotAnnotation obsoleteSymbol = createGeneSymbolSlotAnnotation(List.of(obsoleteReference), "Test symbol", obsoleteSymbolNameType, obsoleteSynonymScope, "https://test.org");
		GeneFullNameSlotAnnotation obsoleteFullName = createGeneFullNameSlotAnnotation(List.of(obsoleteReference), "Test name", obsoleteFullNameType, obsoleteSynonymScope, "https://test.org");
		GeneSynonymSlotAnnotation obsoleteSynonym = createGeneSynonymSlotAnnotation(List.of(obsoleteReference), "Test synonym", obsoleteNameType, obsoleteSynonymScope, "https://test.org");
		GeneSystematicNameSlotAnnotation obsoleteSystematicName = createGeneSystematicNameSlotAnnotation(List.of(obsoleteReference), "Test name", obsoleteSystematicNameType, obsoleteSynonymScope, "https://test.org");
		GeneSecondaryIdSlotAnnotation obsoleteSecondaryId = createGeneSecondaryIdSlotAnnotation(List.of(obsoleteReference), "SecondaryTest");

		gene.setGeneSymbol(obsoleteSymbol);
		gene.setGeneFullName(obsoleteFullName);
		gene.setGeneSynonyms(List.of(obsoleteSynonym));
		gene.setGeneSystematicName(obsoleteSystematicName);
		gene.setGeneSecondaryIds(List.of(obsoleteSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(8))).
			body("errorMessages.taxon", is(ValidationConstants.OBSOLETE_MESSAGE)).
			body("errorMessages.geneType", is(ValidationConstants.OBSOLETE_MESSAGE)).
			body("errorMessages.geneSymbol", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.OBSOLETE_MESSAGE,
					"nameType - " + ValidationConstants.OBSOLETE_MESSAGE,
					"synonymScope - " + ValidationConstants.OBSOLETE_MESSAGE)))).
			body("errorMessages.geneFullName", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.OBSOLETE_MESSAGE,
					"nameType - " + ValidationConstants.OBSOLETE_MESSAGE,
					"synonymScope - " + ValidationConstants.OBSOLETE_MESSAGE)))).
			body("errorMessages.geneSynonyms", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.OBSOLETE_MESSAGE,
					"nameType - " + ValidationConstants.OBSOLETE_MESSAGE,
					"synonymScope - " + ValidationConstants.OBSOLETE_MESSAGE)))).
			body("errorMessages.geneSystematicName", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.OBSOLETE_MESSAGE,
					"nameType - " + ValidationConstants.OBSOLETE_MESSAGE,
					"synonymScope - " + ValidationConstants.OBSOLETE_MESSAGE)))).
			body("errorMessages.geneSecondaryIds", is("evidence - " + ValidationConstants.OBSOLETE_MESSAGE)).
			body("errorMessages.dataProvider", is(ValidationConstants.OBSOLETE_MESSAGE));
	}
	
	@Test
	@Order(15)
	public void editGeneWithObsoleteFields() {
		Gene gene = findGene(GENE);
		gene.setTaxon(obsoleteTaxon);
		gene.setGeneType(obsoleteSoTerm);
		gene.setDataProvider(obsoleteDataProvider);
		
		GeneSymbolSlotAnnotation obsoleteSymbol = gene.getGeneSymbol();
		obsoleteSymbol.setEvidence(List.of(obsoleteReference));
		obsoleteSymbol.setNameType(obsoleteSymbolNameType);
		obsoleteSymbol.setSynonymScope(obsoleteSynonymScope);
		GeneFullNameSlotAnnotation obsoleteFullName = gene.getGeneFullName();
		obsoleteFullName.setEvidence(List.of(obsoleteReference));
		obsoleteFullName.setNameType(obsoleteFullNameType);
		obsoleteFullName.setSynonymScope(obsoleteSynonymScope);
		GeneSynonymSlotAnnotation obsoleteSynonym = gene.getGeneSynonyms().get(0);
		obsoleteSynonym.setEvidence(List.of(obsoleteReference));
		obsoleteSynonym.setNameType(obsoleteNameType);
		obsoleteSynonym.setSynonymScope(obsoleteSynonymScope);
		GeneSystematicNameSlotAnnotation obsoleteSystematicName = gene.getGeneSystematicName();
		obsoleteSystematicName.setEvidence(List.of(obsoleteReference));
		obsoleteSystematicName.setNameType(obsoleteSystematicNameType);
		obsoleteSystematicName.setSynonymScope(obsoleteSynonymScope);
		GeneSecondaryIdSlotAnnotation obsoleteSecondaryId = gene.getGeneSecondaryIds().get(0);
		obsoleteSecondaryId.setEvidence(List.of(obsoleteReference));
		
		gene.setGeneSymbol(obsoleteSymbol);
		gene.setGeneFullName(obsoleteFullName);
		gene.setGeneSynonyms(List.of(obsoleteSynonym));
		gene.setGeneSystematicName(obsoleteSystematicName);
		gene.setGeneSecondaryIds(List.of(obsoleteSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(8))).
			body("errorMessages.taxon", is(ValidationConstants.OBSOLETE_MESSAGE)).
			body("errorMessages.geneType", is(ValidationConstants.OBSOLETE_MESSAGE)).
			body("errorMessages.geneSymbol", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.OBSOLETE_MESSAGE,
					"nameType - " + ValidationConstants.OBSOLETE_MESSAGE,
					"synonymScope - " + ValidationConstants.OBSOLETE_MESSAGE)))).
			body("errorMessages.geneFullName", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.OBSOLETE_MESSAGE,
					"nameType - " + ValidationConstants.OBSOLETE_MESSAGE,
					"synonymScope - " + ValidationConstants.OBSOLETE_MESSAGE)))).
			body("errorMessages.geneSynonyms", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.OBSOLETE_MESSAGE,
					"nameType - " + ValidationConstants.OBSOLETE_MESSAGE,
					"synonymScope - " + ValidationConstants.OBSOLETE_MESSAGE)))).
			body("errorMessages.geneSystematicName", is(String.join(" | ", List.of(
					"evidence - " + ValidationConstants.OBSOLETE_MESSAGE,
					"nameType - " + ValidationConstants.OBSOLETE_MESSAGE,
					"synonymScope - " + ValidationConstants.OBSOLETE_MESSAGE)))).
			body("errorMessages.geneSecondaryIds", is("evidence - " + ValidationConstants.OBSOLETE_MESSAGE)).
			body("errorMessages.dataProvider", is(ValidationConstants.OBSOLETE_MESSAGE));
	}
	
	@Test
	@Order(16)
	public void editGeneWithNullNonRequiredFieldsLevel2() {
		// Level 2 done before 1 to avoid having to restore nulled fields
		Gene gene = findGene(GENE);
		
		GeneSymbolSlotAnnotation editedSymbol = gene.getGeneSymbol();
		editedSymbol.setEvidence(null);
		editedSymbol.setSynonymScope(null);
		editedSymbol.setSynonymUrl(null);
		
		GeneFullNameSlotAnnotation editedFullName = gene.getGeneFullName();
		editedFullName.setEvidence(null);
		editedFullName.setSynonymScope(null);
		editedFullName.setSynonymUrl(null);
		
		GeneSynonymSlotAnnotation editedSynonym = gene.getGeneSynonyms().get(0);
		editedSynonym.setEvidence(null);
		editedSynonym.setSynonymScope(null);
		editedSynonym.setSynonymUrl(null);
		
		GeneSystematicNameSlotAnnotation editedSystematicName = gene.getGeneSystematicName();
		editedSystematicName.setEvidence(null);
		editedSystematicName.setSynonymScope(null);
		editedSystematicName.setSynonymUrl(null);
		
		GeneSecondaryIdSlotAnnotation editedSecondaryId = gene.getGeneSecondaryIds().get(0);
		editedSecondaryId.setEvidence(null);
		
		gene.setGeneSymbol(editedSymbol);
		gene.setGeneFullName(editedFullName);
		gene.setGeneSynonyms(List.of(editedSynonym));
		gene.setGeneSystematicName(editedSystematicName);
		gene.setGeneSecondaryIds(List.of(editedSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(200);
	
		RestAssured.given().
			when().
			get("/api/gene/" + GENE).
			then().
			statusCode(200).
			body("entity", hasKey("geneSymbol")).
			body("entity", hasKey("geneFullName")).
			body("entity", hasKey("geneSystematicName")).
			body("entity.geneSymbol", not(hasKey("evidence"))).
			body("entity.geneSymbol", not(hasKey("synonymScope"))).
			body("entity.geneSymbol", not(hasKey("synonymUrl"))).
			body("entity.geneFullName", not(hasKey("evidence"))).
			body("entity.geneFullName", not(hasKey("synonymScope"))).
			body("entity.geneFullName", not(hasKey("synonymUrl"))).
			body("entity.geneSystematicName", not(hasKey("evidence"))).
			body("entity.geneSystematicName", not(hasKey("synonymScope"))).
			body("entity.geneSystematicName", not(hasKey("synonymUrl")));

		findGeneResponse(GENE).
			body("results[0]", hasKey("geneSynonyms")).
			body("results[0].geneSynonyms[0]", not(hasKey("evidence"))).
			body("results[0].geneSynonyms[0]", not(hasKey("synonymScope"))).
			body("results[0].geneSynonyms[0]", not(hasKey("synonymUrl"))).
			body("results[0].geneSecondaryIds[0]", not(hasKey("evidence")));
	}
	
	@Test
	@Order(17)
	public void editGeneWithNullNonRequiredFieldsLevel1() {
		Gene gene = findGene(GENE);
		
		gene.setGeneFullName(null);
		gene.setGeneSynonyms(null);
		gene.setGeneSystematicName(null);
		gene.setGeneSecondaryIds(null);
		gene.setDataProviderCrossReference(null);
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			put("/api/gene").
			then().
			statusCode(200);
		
		RestAssured.given().
			when().
			get("/api/gene/" + GENE).
			then().
			statusCode(200).
			body("entity", not(hasKey("geneFullName"))).
			body("entity", not(hasKey("geneSystematicName"))).
			body("entity", not(hasKey("dataProviderCrossReference")));

		findGeneResponse(GENE).
			body("results[0]", not(hasKey("geneSynonyms"))).
			body("results[0]", not(hasKey("geneSecondaryIds")));
	}
	
	@Test
	@Order(18)
	public void createGeneWithOnlyRequiredFields() {
		Gene gene = new Gene();
		gene.setPrimaryExternalId("GENE:0020");
		gene.setTaxon(taxon);
		gene.setGeneSymbol(geneSymbol);
		gene.setGeneType(soTerm);
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(200);
	}
	
	@Test
	@Order(19)
	public void createGeneWithOnlyRequiredFieldsLevel2() {
		Gene gene = new Gene();
		gene.setPrimaryExternalId("GENE:0021");
		gene.setTaxon(taxon);
		gene.setGeneType(soTerm);

		GeneSymbolSlotAnnotation minimalGeneSymbol = createGeneSymbolSlotAnnotation(null, "Test symbol", symbolNameType, null, null);
		GeneFullNameSlotAnnotation minimalGeneFullName = createGeneFullNameSlotAnnotation(null, "Test name", fullNameType, null, null);
		GeneSystematicNameSlotAnnotation minimalGeneSystematicName = createGeneSystematicNameSlotAnnotation(null, "Test name", systematicNameType, null, null);
		GeneSynonymSlotAnnotation minimalGeneSynonym = createGeneSynonymSlotAnnotation(null, "Test synonym", systematicNameType, null, null);
		GeneSecondaryIdSlotAnnotation minimalGeneSecondaryId = createGeneSecondaryIdSlotAnnotation(null, "SecondaryMinimal");
		
		gene.setGeneSymbol(minimalGeneSymbol);
		gene.setGeneFullName(minimalGeneFullName);
		gene.setGeneSystematicName(minimalGeneSystematicName);
		gene.setGeneSynonyms(List.of(minimalGeneSynonym));
		gene.setGeneSecondaryIds(List.of(minimalGeneSecondaryId));
		
		RestAssured.given().
			contentType("application/json").
			body(gene).
			when().
			post("/api/gene").
			then().
			statusCode(200);
	}
	
	@Test
	@Order(20)
	public void deleteGene() {

		RestAssured.given().
				when().
				delete("/api/gene/" + "GENE:0001").
				then().
				statusCode(200);
	}

	@Test
	@Order(21)
	public void geneDetailViewExposesOnlyExpectedTopLevelFields() {
		createDetailGene();

		// GeneDetailView is an explicit opt-in list. The gene's lists are read through find, and its associations
		// through their own endpoints.
		Set<String> allowed = Set.of(
				"type", "id", "curie", "primaryExternalId", "modInternalId", "taxon", "dataProvider", "dataProviderCrossReference",
				"geneSymbol", "geneFullName", "geneSystematicName", "geneType", "gcrpCrossReference",
				"createdBy", "updatedBy", "dateCreated", "dateUpdated", "dbDateCreated", "dbDateUpdated",
				"internal", "obsolete");

		Map<String, Object> entity = RestAssured.given().
				when().
				get("/api/gene/" + DETAIL_GENE).
				then().
				statusCode(200).
				body("entity.geneSymbol.displayText", is("GDT1")).
				body("entity.geneFullName.displayText", is("Gene detail test 1")).
				body("entity.geneSystematicName.displayText", is("GDT.1")).
				body("entity.geneType.curie", is(soTerm.getCurie())).
				body("entity.taxon.curie", is(taxon.getCurie())).
				body("entity.dataProvider.abbreviation", is(dataProvider.getAbbreviation())).
				body("entity.gcrpCrossReference.referencedCurie", is("GENEXRTEST:GCRP0001")).
				extract().jsonPath().getMap("entity");

		Set<String> unexpected = new HashSet<>(entity.keySet());
		unexpected.removeAll(allowed);
		assertTrue(unexpected.isEmpty(), "unexpected fields in GeneDetailView: " + unexpected);
	}

	@Test
	@Order(22)
	public void updateDetailLeavesListsAsStored() {
		// GeneDetailView omits the synonyms, secondary IDs, cross references and related notes, so the detail
		// endpoint must leave the stored lists alone rather than read their absence as a deletion.
		Gene gene = getGene(DETAIL_GENE);
		gene.getGeneFullName().setDisplayText("Gene detail test renamed");
		gene.getGeneFullName().setFormatText("Gene detail test renamed");
		gene.setGeneType(soTerm2);

		RestAssured.given().
				contentType("application/json").
				body(gene).
				when().
				put("/api/gene/updateDetail").
				then().
				statusCode(200).
				body("entity.geneFullName.displayText", is("Gene detail test renamed")).
				body("entity.geneType.curie", is(soTerm2.getCurie())).
				body("entity", not(hasKey("geneSynonyms"))).
				body("entity", not(hasKey("crossReferences")));

		findGeneResponse(DETAIL_GENE).
				body("results[0].geneSynonyms", hasSize(1)).
				body("results[0].geneSynonyms[0].displayText", is("Gene detail synonym 1")).
				body("results[0].geneSecondaryIds", hasSize(1)).
				body("results[0].geneSecondaryIds[0].secondaryId", is("GENE:DETAILSECONDARY")).
				body("results[0].crossReferences", hasSize(1)).
				body("results[0].crossReferences[0].referencedCurie", is("GENEXRTEST:0001")).
				body("results[0].relatedNotes", hasSize(1)).
				body("results[0].relatedNotes[0].freeText", is("Gene detail note"));
	}

	@Test
	@Order(23)
	public void updateDetailRoundTripKeepsDetailFields() {
		// The detail page PUTs back what it received, so every field the update reads must be in GeneDetailView;
		// one missing from it would come back empty and be cleared.
		Gene before = getGene(DETAIL_GENE);

		RestAssured.given().
				contentType("application/json").
				body(before).
				when().
				put("/api/gene/updateDetail").
				then().
				statusCode(200);

		Gene after = getGene(DETAIL_GENE);
		assertEquals(before.getCurie(), after.getCurie());
		assertEquals(before.getPrimaryExternalId(), after.getPrimaryExternalId());
		assertEquals(before.getModInternalId(), after.getModInternalId());
		assertEquals(before.getTaxon().getCurie(), after.getTaxon().getCurie());
		assertEquals(before.getDataProvider().getAbbreviation(), after.getDataProvider().getAbbreviation());
		assertEquals(before.getGeneSymbol().getDisplayText(), after.getGeneSymbol().getDisplayText());
		assertEquals(before.getGeneFullName().getDisplayText(), after.getGeneFullName().getDisplayText());
		assertEquals(before.getGeneSystematicName().getDisplayText(), after.getGeneSystematicName().getDisplayText());
		assertEquals(before.getGeneType().getCurie(), after.getGeneType().getCurie());
		assertEquals(before.getGcrpCrossReference().getReferencedCurie(), after.getGcrpCrossReference().getReferencedCurie());

		findGeneResponse(DETAIL_GENE).
				body("results[0].geneSynonyms", hasSize(1)).
				body("results[0].geneSecondaryIds", hasSize(1)).
				body("results[0].crossReferences", hasSize(1)).
				body("results[0].relatedNotes", hasSize(1));
	}

	@Test
	@Order(24)
	public void createOrEditGeneWithDuplicateSymbolInTaxon() {
		// createGeneWithOnlyRequiredFields left a "GT1" gene in taxon
		Gene duplicate = new Gene();
		duplicate.setPrimaryExternalId("GENE:0024");
		duplicate.setTaxon(taxon);
		duplicate.setGeneType(soTerm);
		duplicate.setGeneSymbol(createGeneSymbolSlotAnnotation(null, "GT1", symbolNameType, null, null));

		RestAssured.given().
			contentType("application/json").
			body(duplicate).
			when().
			post("/api/gene").
			then().
			statusCode(400).
			body("errorMessages", is(aMapWithSize(2))).
			body("errorMessages.geneSymbol", is("displayText - " + ValidationConstants.GENE_SYMBOL_NOT_UNIQUE_IN_TAXON_MESSAGE)).
			body("errorMessages.taxon", is(ValidationConstants.GENE_SYMBOL_NOT_UNIQUE_IN_TAXON_MESSAGE)).
			body("supplementalData.errorMap.geneSymbol.displayText", is(ValidationConstants.GENE_SYMBOL_NOT_UNIQUE_IN_TAXON_MESSAGE));

		duplicate.setTaxon(taxon2);

		RestAssured.given().
			contentType("application/json").
			body(duplicate).
			when().
			post("/api/gene").
			then().
			statusCode(200);

		// A symbol changed to one the taxon already holds
		Gene renamedGene = findGene("GENE:0021");
		renamedGene.getGeneSymbol().setDisplayText("GT1");

		RestAssured.given().
			contentType("application/json").
			body(renamedGene).
			when().
			put("/api/gene").
			then().
			statusCode(400).
			body("errorMessages.geneSymbol", is("displayText - " + ValidationConstants.GENE_SYMBOL_NOT_UNIQUE_IN_TAXON_MESSAGE)).
			body("errorMessages.taxon", is(ValidationConstants.GENE_SYMBOL_NOT_UNIQUE_IN_TAXON_MESSAGE));

		// A taxon changed to one where the symbol is already held
		Gene movedGene = findGene("GENE:0024");
		movedGene.setTaxon(taxon);

		RestAssured.given().
			contentType("application/json").
			body(movedGene).
			when().
			put("/api/gene").
			then().
			statusCode(400).
			body("errorMessages.geneSymbol", is("displayText - " + ValidationConstants.GENE_SYMBOL_NOT_UNIQUE_IN_TAXON_MESSAGE)).
			body("errorMessages.taxon", is(ValidationConstants.GENE_SYMBOL_NOT_UNIQUE_IN_TAXON_MESSAGE));
	}

	@Test
	@Order(25)
	public void obsoleteGeneDoesNotHoldItsSymbolInTaxon() {
		Gene obsoleteGene = new Gene();
		obsoleteGene.setPrimaryExternalId("GENE:0025");
		obsoleteGene.setTaxon(taxon);
		obsoleteGene.setGeneType(soTerm);
		obsoleteGene.setObsolete(true);
		obsoleteGene.setGeneSymbol(createGeneSymbolSlotAnnotation(null, "GT shared", symbolNameType, null, null));

		RestAssured.given().
			contentType("application/json").
			body(obsoleteGene).
			when().
			post("/api/gene").
			then().
			statusCode(200);

		Gene currentGene = new Gene();
		currentGene.setPrimaryExternalId("GENE:0026");
		currentGene.setTaxon(taxon);
		currentGene.setGeneType(soTerm);
		currentGene.setGeneSymbol(createGeneSymbolSlotAnnotation(null, "GT shared", symbolNameType, null, null));

		RestAssured.given().
			contentType("application/json").
			body(currentGene).
			when().
			post("/api/gene").
			then().
			statusCode(200);

		// An edit that leaves the symbol and taxon as stored is not checked, so a gene already sharing them stays
		// editable.
		Gene storedGene = findGene("GENE:0025");
		storedGene.setObsolete(false);

		RestAssured.given().
			contentType("application/json").
			body(storedGene).
			when().
			put("/api/gene").
			then().
			statusCode(200);
	}

	@Test
	@Order(26)
	public void otherNamesDoNotHoldASymbolInTaxon() {
		Gene namedGene = new Gene();
		namedGene.setPrimaryExternalId("GENE:0027");
		namedGene.setTaxon(taxon);
		namedGene.setGeneType(soTerm);
		namedGene.setGeneSymbol(createGeneSymbolSlotAnnotation(null, "GT named", symbolNameType, null, null));
		namedGene.setGeneFullName(createGeneFullNameSlotAnnotation(null, "GT full name", fullNameType, null, null));
		namedGene.setGeneSynonyms(List.of(createGeneSynonymSlotAnnotation(null, "GT synonym", symbolNameType, null, null)));

		RestAssured.given().
			contentType("application/json").
			body(namedGene).
			when().
			post("/api/gene").
			then().
			statusCode(200);

		// Another gene's synonym or full name is not its symbol, so a gene of the same taxon may take either as its own
		Map<String, String> symbolsByGene = Map.of("GENE:0028", "GT synonym", "GENE:0029", "GT full name");
		for (Map.Entry<String, String> geneSymbol : symbolsByGene.entrySet()) {
			Gene gene = new Gene();
			gene.setPrimaryExternalId(geneSymbol.getKey());
			gene.setTaxon(taxon);
			gene.setGeneType(soTerm);
			gene.setGeneSymbol(createGeneSymbolSlotAnnotation(null, geneSymbol.getValue(), symbolNameType, null, null));

			RestAssured.given().
				contentType("application/json").
				body(gene).
				when().
				post("/api/gene").
				then().
				statusCode(200);
		}
	}

	@Test
	@Order(27)
	public void deleteGeneReferencedByDiseaseAnnotation() {
		Gene referencedGene = new Gene();
		referencedGene.setPrimaryExternalId(REFERENCED_GENE);
		referencedGene.setTaxon(taxon);
		referencedGene.setGeneType(soTerm);
		referencedGene.setGeneSymbol(createGeneSymbolSlotAnnotation(null, "GT referenced", symbolNameType, null, null));

		Gene gene = RestAssured.given().
			contentType("application/json").
			body(referencedGene).
			when().
			post("/api/gene").
			then().
			statusCode(200).
			extract().body().as(new TypeRef<ObjectResponse<Gene>>() { }).getEntity();

		DOTerm doTerm = createDoTerm("DOID:GeneDeleteReferenced0001", false);
		ECOTerm ecoTerm = createEcoTerm("ECO:GeneDeleteReferenced0001", "Test evidence code", false, true);
		Vocabulary diseaseRelationVocabulary = getVocabulary(VocabularyConstants.DISEASE_RELATION_VOCABULARY);

		GeneDiseaseAnnotation diseaseAnnotation = new GeneDiseaseAnnotation();
		diseaseAnnotation.setPrimaryExternalId(REFERENCING_DISEASE_ANNOTATION);
		diseaseAnnotation.setDiseaseAnnotationSubject(gene);
		diseaseAnnotation.setRelation(getVocabularyTerm(diseaseRelationVocabulary, "is_implicated_in"));
		diseaseAnnotation.setNegated(false);
		diseaseAnnotation.setDiseaseAnnotationObject(doTerm);
		diseaseAnnotation.setEvidenceCodes(List.of(ecoTerm));
		diseaseAnnotation.setEvidenceItem(reference);

		RestAssured.given().
			contentType("application/json").
			body(diseaseAnnotation).
			when().
			post("/api/gene-disease-annotation").
			then().
			statusCode(200);

		RestAssured.given().
			when().
			delete("/api/gene/" + REFERENCED_GENE).
			then().
			statusCode(400).
			body("errorMessage", containsString("Gene is referenced by disease annotation(s)"));

		RestAssured.given().
			when().
			get("/api/gene/" + REFERENCED_GENE).
			then().
			statusCode(200).
			body("entity.primaryExternalId", is(REFERENCED_GENE));
	}

	@Test
	@Order(28)
	public void deleteUnknownGene() {
		RestAssured.given().
			when().
			delete("/api/gene/GENE:DOESNOTEXIST").
			then().
			statusCode(400).
			body("errorMessage", is("Could not find Gene with identifier: GENE:DOESNOTEXIST"));
	}

	@Test
	@Order(29)
	public void createOrEditGeneWithBlankTaxonCurie() {
		for (String blankCurie : List.of("", " ")) {
			NCBITaxonTerm blankTaxon = new NCBITaxonTerm();
			blankTaxon.setCurie(blankCurie);

			Gene newGene = new Gene();
			newGene.setTaxon(blankTaxon);
			newGene.setGeneSymbol(createGeneSymbolSlotAnnotation(null, "GT blank taxon", symbolNameType, null, null));
			newGene.setGeneType(soTerm);

			RestAssured.given().
				contentType("application/json").
				body(newGene).
				when().
				post("/api/gene").
				then().
				statusCode(400).
				body("errorMessages", is(aMapWithSize(1))).
				body("errorMessages.taxon", is(ValidationConstants.REQUIRED_MESSAGE));

			Gene existingGene = getGene(DETAIL_GENE);
			String savedTaxonCurie = existingGene.getTaxon().getCurie();
			existingGene.setTaxon(blankTaxon);

			RestAssured.given().
				contentType("application/json").
				body(existingGene).
				when().
				put("/api/gene").
				then().
				statusCode(400).
				body("errorMessages", is(aMapWithSize(1))).
				body("errorMessages.taxon", is(ValidationConstants.REQUIRED_MESSAGE));

			assertEquals(savedTaxonCurie, getGene(DETAIL_GENE).getTaxon().getCurie());
		}
	}

	// Creates a gene carrying every list GeneDetailView omits, through POST /api/gene, which manages them.
	private void createDetailGene() {
		ResourceDescriptor resourceDescriptor = createResourceDescriptor("GENEXRTEST");
		ResourceDescriptorPage page = createResourceDescriptorPage("default", "http://test.org/[%s]", resourceDescriptor);
		VocabularyTerm noteType = getVocabularyTerm(getVocabulary(VocabularyConstants.NOTE_TYPE_VOCABULARY), "comment");

		Gene gene = new Gene();
		gene.setPrimaryExternalId(DETAIL_GENE);
		gene.setTaxon(taxon);
		gene.setGeneType(soTerm);
		gene.setDataProvider(dataProvider);
		gene.setGeneSymbol(createGeneSymbolSlotAnnotation(List.of(reference), "GDT1", symbolNameType, exactSynonymScope, "https://test.org"));
		gene.setGeneFullName(createGeneFullNameSlotAnnotation(List.of(reference), "Gene detail test 1", fullNameType, exactSynonymScope, "https://test.org"));
		gene.setGeneSystematicName(createGeneSystematicNameSlotAnnotation(List.of(reference), "GDT.1", systematicNameType, exactSynonymScope, "https://test.org"));
		gene.setGeneSynonyms(List.of(createGeneSynonymSlotAnnotation(List.of(reference), "Gene detail synonym 1", symbolNameType, exactSynonymScope, "https://test.org")));
		gene.setGeneSecondaryIds(List.of(createGeneSecondaryIdSlotAnnotation(List.of(reference), "GENE:DETAILSECONDARY")));
		gene.setCrossReferences(List.of(buildCrossReference("GENEXRTEST:0001", page)));
		gene.setGcrpCrossReference(buildCrossReference("GENEXRTEST:GCRP0001", page));
		gene.setRelatedNotes(List.of(createNote(noteType, "Gene detail note", false, false, null)));

		RestAssured.given().
				contentType("application/json").
				body(gene).
				when().
				post("/api/gene").
				then().
				statusCode(200);
	}

	private CrossReference buildCrossReference(String referencedCurie, ResourceDescriptorPage page) {
		CrossReference crossReference = new CrossReference();
		crossReference.setReferencedCurie(referencedCurie);
		crossReference.setDisplayName(referencedCurie);
		crossReference.setResourceDescriptorPage(page);
		return crossReference;
	}
	
	private GeneSymbolSlotAnnotation createGeneSymbolSlotAnnotation(List<Reference> evidence, String name, VocabularyTerm nameType, VocabularyTerm synonymScope, String synonymUrl) {
		GeneSymbolSlotAnnotation symbol = new GeneSymbolSlotAnnotation();
		symbol.setEvidence(evidence);
		symbol.setDisplayText(name);
		symbol.setFormatText(name);
		symbol.setNameType(nameType);
		symbol.setSynonymScope(synonymScope);
		symbol.setSynonymUrl(synonymUrl);
		
		return symbol;
	}

	private GeneFullNameSlotAnnotation createGeneFullNameSlotAnnotation(List<Reference> evidence, String name, VocabularyTerm nameType, VocabularyTerm synonymScope, String synonymUrl) {
		GeneFullNameSlotAnnotation fullName = new GeneFullNameSlotAnnotation();
		fullName.setEvidence(evidence);
		fullName.setDisplayText(name);
		fullName.setFormatText(name);
		fullName.setNameType(nameType);
		fullName.setSynonymScope(synonymScope);
		fullName.setSynonymUrl(synonymUrl);
		
		return fullName;
	}

	private GeneSynonymSlotAnnotation createGeneSynonymSlotAnnotation(List<Reference> evidence, String name, VocabularyTerm nameType, VocabularyTerm synonymScope, String synonymUrl) {
		GeneSynonymSlotAnnotation synonym = new GeneSynonymSlotAnnotation();
		synonym.setEvidence(evidence);
		synonym.setDisplayText(name);
		synonym.setFormatText(name);
		synonym.setNameType(nameType);
		synonym.setSynonymScope(synonymScope);
		synonym.setSynonymUrl(synonymUrl);
		
		return synonym;
	}

	private GeneSystematicNameSlotAnnotation createGeneSystematicNameSlotAnnotation(List<Reference> evidence, String name, VocabularyTerm nameType, VocabularyTerm synonymScope, String synonymUrl) {
		GeneSystematicNameSlotAnnotation systematicName = new GeneSystematicNameSlotAnnotation();
		systematicName.setEvidence(evidence);
		systematicName.setDisplayText(name);
		systematicName.setFormatText(name);
		systematicName.setNameType(nameType);
		systematicName.setSynonymScope(synonymScope);
		systematicName.setSynonymUrl(synonymUrl);
		
		return systematicName;
	}
	
	private GeneSecondaryIdSlotAnnotation createGeneSecondaryIdSlotAnnotation(List<Reference> evidence, String secondaryId) {
		GeneSecondaryIdSlotAnnotation secondaryIdAnnotation = new GeneSecondaryIdSlotAnnotation();
		secondaryIdAnnotation.setEvidence(evidence);
		secondaryIdAnnotation.setSecondaryId(secondaryId);
		
		return secondaryIdAnnotation;
	}

	// GET /api/gene/{id} serializes GeneDetailView, which omits the gene's synonyms and secondary IDs, so the gene
	// with them is read through find, which serializes GeneView. PUT /api/gene replaces those lists with the
	// payload's, so a gene that is edited and saved is read the same way.
	private ValidatableResponse findGeneResponse(String primaryExternalId) {
		return RestAssured.given().
			contentType("application/json").
			body("{\"primaryExternalId\": \"" + primaryExternalId + "\"}").
			when().
			post("/api/gene/find?limit=1&page=0").
			then().
			statusCode(200);
	}

	private Gene findGene(String primaryExternalId) {
		return findGeneResponse(primaryExternalId).extract().body().as(new TypeRef<SearchResponse<Gene>>() { }).getResults().get(0);
	}
}
