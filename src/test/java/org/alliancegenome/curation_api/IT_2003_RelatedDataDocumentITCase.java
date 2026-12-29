package org.alliancegenome.curation_api;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.base.BaseITCase;
import org.alliancegenome.curation_api.constants.OntologyConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.AGMDiseaseAnnotation;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.AlleleDiseaseAnnotation;
import org.alliancegenome.curation_api.model.entities.DiseaseAnnotation;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.GeneDiseaseAnnotation;
import org.alliancegenome.curation_api.model.entities.Organization;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptor;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptorPage;
import org.alliancegenome.curation_api.model.entities.Vocabulary;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AgmAlleleAssociation;
import org.alliancegenome.curation_api.model.entities.associations.AlleleGeneAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.DOTerm;
import org.alliancegenome.curation_api.model.entities.ontology.ECOTerm;
import org.alliancegenome.curation_api.model.entities.ontology.GOTerm;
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

/**
 * SCRUM-7175: the identifier lists and relatedData links on the search-result documents that the agr_java_software
 * indexer reads (gene, disease, GO term, model and allele summary documents).
 *
 * Builds a small dataset: two genes, an obsolete gene, two alleles of the first gene (one through an obsolete
 * association), a model containing the first allele, an obsolete model containing it too, disease annotations of the
 * gene, allele and model to a DO term that has a parent only through ontologytermclosure, an obsolete gene disease
 * annotation, and a subcellular expression of the first gene in a GO cellular component that has a parent only through
 * the closure. GO annotations can't be created through the API, so the GO annotated-gene lists and links stay empty.
 *
 * Besides the fixed values, each link's count is checked against the documents themselves: it must equal the number
 * of target documents whose identifier list holds the source document's id, which is what a click on the link returns.
 *
 * The IT database has no species rows, and the documents only include entities of a species, so the test makes sure
 * the C. elegans species exists. The expression load uses the gene expression vocabulary that IT_0606 creates.
 */
@QuarkusIntegrationTest
@QuarkusTestResource(TestContainerResource.Initializer.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("2003 - RelatedDataDocumentITCase")
@Order(2003)
@SuppressWarnings("checkstyle:TypeNameCheck")
public class IT_2003_RelatedDataDocumentITCase extends BaseITCase {

	private static final String TAXON = "NCBITaxon:6239";
	private static final String SPECIES_FULL_NAME = "Caenorhabditis elegans";
	private static final String SPECIES_ABBREVIATION = "Cel";

	private static final String GENE = "RDL:Gene0001";
	private static final String SECOND_GENE = "RDL:Gene0002";
	private static final String OBSOLETE_GENE = "RDL:Gene0003";
	private static final String ALLELE = "RDL:Allele0001";
	private static final String OBSOLETE_LINK_ALLELE = "RDL:Allele0002";
	private static final String MODEL = "RDL:Model0001";
	private static final String OBSOLETE_MODEL = "RDL:Model0002";
	private static final String MODEL_NAME = "rdl model";

	private static final String DO_PARENT = "DOID:RDL0001";
	private static final String DO_CHILD = "DOID:RDL0002";
	private static final String DO_OBSOLETE_ANNOTATION_TERM = "DOID:RDL0003";
	private static final String GO_PARENT = "GO:RDL0001";
	private static final String GO_CHILD = "GO:RDL0002";

	private static final String GENE_IDS_ENDPOINT = "/api/gene/document/ids";
	private static final String GENE_DOCUMENT_ENDPOINT = "/api/gene/document/searchresult/byids";
	private static final String DISEASE_DOCUMENT_ENDPOINT = "/api/disease/document/all";
	private static final String GO_DOCUMENT_ENDPOINT = "/api/goterm/document/byids";
	private static final String MODEL_IDS_ENDPOINT = "/api/model/document/ids";
	private static final String MODEL_DOCUMENT_ENDPOINT = "/api/model/document/summary/byids";
	private static final String ALLELE_IDS_ENDPOINT = "/api/allele/document/ids";
	private static final String ALLELE_DOCUMENT_ENDPOINT = "/api/allele/document/summary/byids";
	private static final String EXPRESSION_LOAD_ENDPOINT = "/api/gene-expression-annotation/bulk/RGD/annotationFile";
	private static final String EXPRESSION_FILE = "src/test/resources/document/related_data/subcellular_expression.json";

	/** The links each kind of source document can have: target category and the target's identifier list. */
	private static final List<List<String>> GENE_LINKS = List.of(
		List.of(SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD),
		List.of(SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD),
		List.of(SearchResultConstants.GO_CATEGORY, SearchResultConstants.GENE_IDS_FIELD),
		List.of(SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.GENE_IDS_FIELD));
	private static final List<List<String>> DISEASE_LINKS = List.of(
		List.of(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD),
		List.of(SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD),
		List.of(SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD));
	private static final List<List<String>> ALLELE_LINKS = List.of(
		List.of(SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD),
		List.of(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD),
		List.of(SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD));
	private static final List<List<String>> MODEL_LINKS = List.of(
		List.of(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD),
		List.of(SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD),
		List.of(SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD));
	private static final List<List<String>> GO_CELLULAR_COMPONENT_LINKS = List.of(
		List.of(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.CELLULAR_COMPONENT_IDS_WITH_PARENTS_FIELD),
		List.of(SearchResultConstants.GENE_CATEGORY, SearchResultConstants.SUBCELLULAR_EXPRESSION_IDS_WITH_PARENTS_FIELD));

	private VocabularyTerm symbolNameType;
	private VocabularyTerm fullNameType;
	private Organization dataProvider;
	private ResourceDescriptorPage resourceDescriptorPage;
	private Reference reference;
	private ECOTerm ecoTerm;

	private Long geneId;
	private Long secondGeneId;
	private Long obsoleteGeneId;
	private Long alleleId;
	private Long obsoleteLinkAlleleId;
	private Long modelId;
	private Long obsoleteModelId;
	private Long goParentId;
	private Long goChildId;

	private List<Map<String, Object>> geneDocs;
	private List<Map<String, Object>> diseaseDocs;
	private List<Map<String, Object>> goDocs;
	private List<Map<String, Object>> modelDocs;
	private List<Map<String, Object>> alleleDocs;

	@Test
	@Order(1)
	public void createDataset() throws Exception {
		Vocabulary nameTypeVocabulary = getVocabulary(VocabularyConstants.NAME_TYPE_VOCABULARY);
		symbolNameType = getVocabularyTerm(nameTypeVocabulary, "nomenclature_symbol");
		fullNameType = getVocabularyTerm(nameTypeVocabulary, "full_name");
		dataProvider = getOrganization("WB");
		ResourceDescriptor resourceDescriptor = createResourceDescriptor("RDLTEST");
		resourceDescriptorPage = createResourceDescriptorPage("homepage", "http://example.com/rdl/[%s]", resourceDescriptor);
		// The GO document builds its href from this page, and the IT database has no GO resource descriptor
		createResourceDescriptorPage("gene/interactions", "http://example.com/go/[%s]", createResourceDescriptor("GO"));
		reference = createReference("AGRKB:RDL0001", "PMID:RDL0001");
		ecoTerm = createEcoTerm("ECO:RDL0001", "RDL evidence code", false, true);
		createMmoTerm("MMO:RDL0001", "rdl assay");
		findOrCreateSpecies(TAXON, SPECIES_FULL_NAME, SPECIES_ABBREVIATION, "WB", 60);

		DOTerm doParent = createDoTerm(DO_PARENT, "rdl parent disease");
		DOTerm doChild = createDoTerm(DO_CHILD, "rdl child disease");
		DOTerm doObsoleteAnnotationTerm = createDoTerm(DO_OBSOLETE_ANNOTATION_TERM, "rdl obsolete annotation disease");
		createClosure(doChild, doParent, List.of("is_a"));

		GOTerm goParent = createCellularComponentTerm(GO_PARENT, "rdl parent component");
		GOTerm goChild = createCellularComponentTerm(GO_CHILD, "rdl child component");
		createClosure(goChild, goParent, List.of("is_a"));
		goParentId = goParent.getId();
		goChildId = goChild.getId();

		Gene gene = createGene(GENE, TAXON, symbolNameType, false, dataProvider);
		Gene secondGene = createGene(SECOND_GENE, TAXON, symbolNameType, false, dataProvider);
		Gene obsoleteGene = createGene(OBSOLETE_GENE, TAXON, symbolNameType, true, dataProvider);
		geneId = gene.getId();
		secondGeneId = secondGene.getId();
		obsoleteGeneId = obsoleteGene.getId();

		Allele allele = createAllele(ALLELE, ALLELE, TAXON, symbolNameType, false, dataProvider, resourceDescriptorPage);
		Allele obsoleteLinkAllele = createAllele(OBSOLETE_LINK_ALLELE, OBSOLETE_LINK_ALLELE, TAXON, symbolNameType, false, dataProvider, resourceDescriptorPage);
		alleleId = allele.getId();
		obsoleteLinkAlleleId = obsoleteLinkAllele.getId();
		VocabularyTerm isAlleleOf = getVocabularyTerm(getVocabulary(VocabularyConstants.ALLELE_RELATION_VOCABULARY), VocabularyConstants.ALLELE_OF_VOCABULARY_TERM);
		createAlleleGeneAssociation(allele, gene, isAlleleOf, false);
		createAlleleGeneAssociation(obsoleteLinkAllele, gene, isAlleleOf, true);

		AffectedGenomicModel model = createAffectedGenomicModel(MODEL, MODEL_NAME, fullNameType, TAXON, "genotype", false, dataProvider, resourceDescriptorPage);
		AffectedGenomicModel obsoleteModel = createAffectedGenomicModel(OBSOLETE_MODEL, MODEL_NAME, fullNameType, TAXON, "genotype", true, dataProvider, resourceDescriptorPage);
		modelId = model.getId();
		obsoleteModelId = obsoleteModel.getId();
		VocabularyTerm contains = getVocabularyTerm(getVocabulary(VocabularyConstants.AGM_RELATION_VOCABULARY), "contains");
		createAgmAlleleAssociation(model, allele, contains);
		createAgmAlleleAssociation(obsoleteModel, allele, contains);

		Vocabulary diseaseRelations = getVocabulary(VocabularyConstants.DISEASE_RELATION_VOCABULARY);
		VocabularyTerm isImplicatedIn = getVocabularyTerm(diseaseRelations, "is_implicated_in");
		VocabularyTerm isModelOf = getVocabularyTerm(diseaseRelations, "is_model_of");

		GeneDiseaseAnnotation geneAnnotation = new GeneDiseaseAnnotation();
		geneAnnotation.setDiseaseAnnotationSubject(gene);
		geneAnnotation.setRelation(isImplicatedIn);
		createDiseaseAnnotation(geneAnnotation, doChild, false, "/api/gene-disease-annotation");

		GeneDiseaseAnnotation obsoleteGeneAnnotation = new GeneDiseaseAnnotation();
		obsoleteGeneAnnotation.setDiseaseAnnotationSubject(secondGene);
		obsoleteGeneAnnotation.setRelation(isImplicatedIn);
		createDiseaseAnnotation(obsoleteGeneAnnotation, doObsoleteAnnotationTerm, true, "/api/gene-disease-annotation");

		AlleleDiseaseAnnotation alleleAnnotation = new AlleleDiseaseAnnotation();
		alleleAnnotation.setDiseaseAnnotationSubject(allele);
		alleleAnnotation.setRelation(isImplicatedIn);
		createDiseaseAnnotation(alleleAnnotation, doChild, false, "/api/allele-disease-annotation");

		AGMDiseaseAnnotation modelAnnotation = new AGMDiseaseAnnotation();
		modelAnnotation.setDiseaseAnnotationSubject(model);
		modelAnnotation.setRelation(isModelOf);
		createDiseaseAnnotation(modelAnnotation, doChild, false, "/api/agm-disease-annotation");

		HashMap<String, HashMap<String, Integer>> expressionCounts = new HashMap<>();
		expressionCounts.put("Annotations", createCountParams(1, 0, 1, 0));
		checkBulkLoadRecordCounts(EXPRESSION_LOAD_ENDPOINT, EXPRESSION_FILE, expressionCounts);
	}

	@Test
	@Order(2)
	public void geneDocuments() {
		List<Long> indexedGeneIds = getIds(GENE_IDS_ENDPOINT);
		assertThat(indexedGeneIds, hasItems(geneId, secondGeneId));
		assertThat(indexedGeneIds, not(hasItem(obsoleteGeneId)));

		geneDocs = postDocuments(GENE_DOCUMENT_ENDPOINT, List.of(geneId, secondGeneId, obsoleteGeneId));
		assertThat(ids(geneDocs, this::geneSourceId), containsInAnyOrder(GENE, SECOND_GENE));

		Map<String, Object> gene = findDocument(geneDocs, this::geneSourceId, GENE);
		assertThat(list(gene, SearchResultConstants.ALLELE_IDS_FIELD), containsInAnyOrder(ALLELE));
		// Gene modelIds has no obsolete filter on the model itself, so only check that the indexed model is there
		assertThat(list(gene, SearchResultConstants.MODEL_IDS_FIELD), hasItem(MODEL));
		assertThat(list(gene, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD), containsInAnyOrder(DO_CHILD, DO_PARENT));
		assertThat(list(gene, SearchResultConstants.SUBCELLULAR_EXPRESSION_IDS_WITH_PARENTS_FIELD), containsInAnyOrder(GO_CHILD, GO_PARENT));
		assertThat(list(gene, SearchResultConstants.CELLULAR_COMPONENT_IDS_WITH_PARENTS_FIELD), empty());

		assertLink(gene, SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, GENE, 1L);
		assertLink(gene, SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, GENE, 1L);
		assertLink(gene, SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, GENE, 1L);
		assertNoLink(gene, SearchResultConstants.GO_CATEGORY, SearchResultConstants.GENE_IDS_FIELD);

		// Only an obsolete disease annotation, so no link to the disease page
		Map<String, Object> secondGene = findDocument(geneDocs, this::geneSourceId, SECOND_GENE);
		assertThat(list(secondGene, SearchResultConstants.ALLELE_IDS_FIELD), empty());
		assertNoLink(secondGene, SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD);
	}

	@Test
	@Order(3)
	public void diseaseDocuments() {
		List<Map<String, Object>> allDiseaseDocs = RestAssured.given().
			when().
			get(DISEASE_DOCUMENT_ENDPOINT).
			then().
			statusCode(200).
			extract().jsonPath().getList("results");
		Set<String> testTerms = Set.of(DO_PARENT, DO_CHILD, DO_OBSOLETE_ANNOTATION_TERM);
		diseaseDocs = allDiseaseDocs.stream().filter(doc -> testTerms.contains((String) doc.get("curie"))).toList();
		assertThat(ids(diseaseDocs, this::curie), containsInAnyOrder(DO_PARENT, DO_CHILD, DO_OBSOLETE_ANNOTATION_TERM));

		Map<String, Object> child = findDocument(diseaseDocs, this::curie, DO_CHILD);
		assertThat(list(child, SearchResultConstants.GENE_IDS_FIELD), containsInAnyOrder(GENE));
		assertThat(list(child, SearchResultConstants.ALLELE_IDS_FIELD), containsInAnyOrder(ALLELE));
		assertThat(list(child, SearchResultConstants.MODEL_IDS_FIELD), containsInAnyOrder(MODEL));

		/*
		 * The parent is reached only through ontologytermclosure: no direct annotations, but the WithParents counts
		 * include it.
		 */
		Map<String, Object> parent = findDocument(diseaseDocs, this::curie, DO_PARENT);
		assertThat(list(parent, SearchResultConstants.GENE_IDS_FIELD), empty());
		assertThat(list(parent, SearchResultConstants.ALLELE_IDS_FIELD), empty());
		assertThat(list(parent, SearchResultConstants.MODEL_IDS_FIELD), empty());
		for (Map<String, Object> term : List.of(child, parent)) {
			String curie = curie(term);
			assertLink(term, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD, curie, 1L);
			assertLink(term, SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD, curie, 1L);
			assertLink(term, SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD, curie, 1L);
		}

		// The obsolete gene annotation leaves the gene off the disease document
		Map<String, Object> obsoleteAnnotationTerm = findDocument(diseaseDocs, this::curie, DO_OBSOLETE_ANNOTATION_TERM);
		assertThat(list(obsoleteAnnotationTerm, SearchResultConstants.GENE_IDS_FIELD), not(hasItem(SECOND_GENE)));
	}

	@Test
	@Order(4)
	public void goTermDocuments() {
		goDocs = postDocuments(GO_DOCUMENT_ENDPOINT, List.of(goParentId, goChildId));
		assertThat(ids(goDocs, this::curie), containsInAnyOrder(GO_PARENT, GO_CHILD));
		for (Map<String, Object> term : goDocs) {
			String curie = curie(term);
			assertThat(list(term, SearchResultConstants.GENE_IDS_FIELD), empty());
			assertNoLink(term, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.CELLULAR_COMPONENT_IDS_WITH_PARENTS_FIELD);
			// GO_PARENT is reached only through ontologytermclosure
			assertLink(term, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.SUBCELLULAR_EXPRESSION_IDS_WITH_PARENTS_FIELD, curie, 1L);
		}
	}

	@Test
	@Order(5)
	public void modelDocuments() {
		List<Long> indexedModelIds = getIds(MODEL_IDS_ENDPOINT);
		assertThat(indexedModelIds, hasItem(modelId));
		assertThat(indexedModelIds, not(hasItem(obsoleteModelId)));

		modelDocs = postDocuments(MODEL_DOCUMENT_ENDPOINT, List.of(modelId));
		Map<String, Object> model = findDocument(modelDocs, this::modelSourceId, MODEL);
		assertThat(list(model, SearchResultConstants.GENE_IDS_FIELD), containsInAnyOrder(GENE));
		assertThat(list(model, SearchResultConstants.ALLELE_IDS_FIELD), containsInAnyOrder(ALLELE));
		assertThat(list(model, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD), containsInAnyOrder(DO_CHILD, DO_PARENT));

		assertLink(model, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, MODEL, 1L);
		assertLink(model, SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, MODEL, 1L);
		assertLink(model, SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.MODEL_IDS_FIELD, MODEL, 1L);
	}

	@Test
	@Order(6)
	public void alleleDocuments() {
		List<Long> indexedAlleleIds = getIds(ALLELE_IDS_ENDPOINT);
		assertThat(indexedAlleleIds, hasItems(alleleId, obsoleteLinkAlleleId));

		alleleDocs = postDocuments(ALLELE_DOCUMENT_ENDPOINT, List.of(alleleId, obsoleteLinkAlleleId));
		assertThat(ids(alleleDocs, this::alleleSourceId), containsInAnyOrder(ALLELE, OBSOLETE_LINK_ALLELE));

		Map<String, Object> allele = findDocument(alleleDocs, this::alleleSourceId, ALLELE);
		// The obsolete model contains this allele too, but has no document
		assertThat(list(allele, SearchResultConstants.MODEL_IDS_FIELD), containsInAnyOrder(MODEL));
		assertThat(list(allele, "models"), containsInAnyOrder(MODEL_NAME + " (" + SPECIES_ABBREVIATION + ")"));
		assertThat(list(allele, SearchResultConstants.DISEASE_IDS_WITH_PARENTS_FIELD), containsInAnyOrder(DO_CHILD, DO_PARENT));
		assertThat(list(allele, SearchResultConstants.GENE_IDS_FIELD), containsInAnyOrder(GENE));

		assertLink(allele, SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, ALLELE, 1L);
		assertLink(allele, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, ALLELE, 1L);
		assertLink(allele, SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD, ALLELE, 1L);

		// Its only gene association is obsolete
		Map<String, Object> obsoleteLinkAllele = findDocument(alleleDocs, this::alleleSourceId, OBSOLETE_LINK_ALLELE);
		assertThat(obsoleteLinkAllele.get("alleleOfGene"), is(nullValue()));
		assertNoLink(obsoleteLinkAllele, SearchResultConstants.GENE_CATEGORY, SearchResultConstants.ALLELE_IDS_FIELD);
		assertThat(relatedData(obsoleteLinkAllele), empty());
	}

	@Test
	@Order(7)
	public void countsMatchTargetDocuments() {
		Map<String, List<Map<String, Object>>> docsByCategory = Map.of(
			SearchResultConstants.GENE_CATEGORY, geneDocs,
			SearchResultConstants.DISEASE_CATEGORY, diseaseDocs,
			SearchResultConstants.GO_CATEGORY, goDocs,
			SearchResultConstants.MODEL_CATEGORY, modelDocs,
			SearchResultConstants.ALLELE_CATEGORY, alleleDocs);

		assertCountsMatchTargets(geneDocs, this::geneSourceId, GENE_LINKS, docsByCategory);
		assertCountsMatchTargets(diseaseDocs, this::curie, DISEASE_LINKS, docsByCategory);
		assertCountsMatchTargets(goDocs, this::curie, GO_CELLULAR_COMPONENT_LINKS, docsByCategory);
		assertCountsMatchTargets(modelDocs, this::modelSourceId, MODEL_LINKS, docsByCategory);
		assertCountsMatchTargets(alleleDocs, this::alleleSourceId, ALLELE_LINKS, docsByCategory);
	}

	/**
	 * For every source document and every link it can have, the link's count (0 when the link is left out) must equal
	 * the number of target documents whose list in the link's target field holds the source document's id. The source
	 * documents must have no other links.
	 */
	private void assertCountsMatchTargets(List<Map<String, Object>> sourceDocs, SourceIdReader sourceIdReader, List<List<String>> possibleLinks, Map<String, List<Map<String, Object>>> docsByCategory) {
		for (Map<String, Object> sourceDoc : sourceDocs) {
			String sourceId = sourceIdReader.read(sourceDoc);
			for (Map<String, Object> link : relatedData(sourceDoc)) {
				assertThat("unexpected link on " + sourceId + ": " + link, possibleLinks, hasItem(List.of((String) link.get("category"), (String) link.get("targetField"))));
				assertThat(link.get("sourceName"), is(sourceId));
			}
			for (List<String> possibleLink : possibleLinks) {
				String category = possibleLink.get(0);
				String targetField = possibleLink.get(1);
				long expected = docsByCategory.get(category).stream().filter(targetDoc -> list(targetDoc, targetField).contains(sourceId)).count();
				Map<String, Object> link = findLink(sourceDoc, category, targetField);
				long actual = link == null ? 0L : ((Number) link.get("count")).longValue();
				assertThat(sourceId + " -> " + category + "." + targetField, actual, is(expected));
			}
		}
	}

	private void assertLink(Map<String, Object> doc, String category, String targetField, String sourceName, Long count) {
		Map<String, Object> link = findLink(doc, category, targetField);
		assertThat(category + "." + targetField, link, is(notNullValue()));
		assertThat(link.get("sourceName"), is(sourceName));
		assertThat(((Number) link.get("count")).longValue(), is(count));
	}

	private void assertNoLink(Map<String, Object> doc, String category, String targetField) {
		assertThat(category + "." + targetField, findLink(doc, category, targetField), is(nullValue()));
	}

	private Map<String, Object> findLink(Map<String, Object> doc, String category, String targetField) {
		List<Map<String, Object>> links = relatedData(doc).stream()
			.filter(link -> category.equals(link.get("category")) && targetField.equals(link.get("targetField")))
			.toList();
		assertThat(links.size() <= 1, is(true));
		return links.isEmpty() ? null : links.get(0);
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> relatedData(Map<String, Object> doc) {
		Object links = doc.get("relatedData");
		return links == null ? List.of() : (List<Map<String, Object>>) links;
	}

	/**
	 * The identifier list of a document, empty when the field is left out of the JSON. The allele summary document has
	 * no geneIds list: the indexer takes the allele's gene from alleleOfGene.
	 */
	@SuppressWarnings("unchecked")
	private List<String> list(Map<String, Object> doc, String field) {
		if (SearchResultConstants.GENE_IDS_FIELD.equals(field) && doc.containsKey("allele")) {
			Map<String, Object> alleleOfGene = (Map<String, Object>) doc.get("alleleOfGene");
			return alleleOfGene == null ? List.of() : List.of((String) alleleOfGene.get("primaryExternalId"));
		}
		Object values = doc.get(field);
		return values == null ? List.of() : new ArrayList<>((Collection<String>) values);
	}

	private Map<String, Object> findDocument(List<Map<String, Object>> docs, SourceIdReader sourceIdReader, String sourceId) {
		List<Map<String, Object>> matches = docs.stream().filter(doc -> sourceId.equals(sourceIdReader.read(doc))).toList();
		assertThat(matches, hasSize(1));
		return matches.get(0);
	}

	private List<String> ids(List<Map<String, Object>> docs, SourceIdReader sourceIdReader) {
		return docs.stream().map(sourceIdReader::read).toList();
	}

	private String geneSourceId(Map<String, Object> doc) {
		return (String) doc.get("curie");
	}

	private String curie(Map<String, Object> doc) {
		return (String) doc.get("curie");
	}

	private String modelSourceId(Map<String, Object> doc) {
		return (String) doc.get("primaryKey");
	}

	@SuppressWarnings("unchecked")
	private String alleleSourceId(Map<String, Object> doc) {
		return (String) ((Map<String, Object>) doc.get("allele")).get("primaryExternalId");
	}

	private List<Long> getIds(String endpoint) {
		SearchResponse<Long> response = RestAssured.given().
			when().
			get(endpoint).
			then().
			statusCode(200).
			extract().body().as(new TypeRef<SearchResponse<Long>>() { });
		return response.getResults();
	}

	private List<Map<String, Object>> postDocuments(String endpoint, List<Long> ids) {
		return RestAssured.given().
			contentType("application/json").
			body(ids).
			when().
			post(endpoint).
			then().
			statusCode(200).
			extract().jsonPath().getList("results");
	}

	private GOTerm createCellularComponentTerm(String curie, String name) {
		GOTerm goTerm = new GOTerm();
		goTerm.setCurie(curie);
		goTerm.setName(name);
		goTerm.setNamespace(OntologyConstants.GO_CELLULAR_COMPONENT_NAMESPACE);
		goTerm.setObsolete(false);
		ObjectResponse<GOTerm> response = RestAssured.given().
			contentType("application/json").
			body(goTerm).
			when().
			post("/api/goterm").
			then().
			statusCode(200).
			extract().body().as(new TypeRef<ObjectResponse<GOTerm>>() { });
		return response.getEntity();
	}

	private void createAlleleGeneAssociation(Allele allele, Gene gene, VocabularyTerm relation, Boolean obsolete) {
		AlleleGeneAssociation association = new AlleleGeneAssociation();
		association.setAlleleAssociationSubject(allele);
		association.setAlleleGeneAssociationObject(gene);
		association.setRelation(relation);
		association.setInternal(false);
		association.setObsolete(obsolete);
		RestAssured.given().
			contentType("application/json").
			body(association).
			when().
			post("/api/allelegeneassociation").
			then().
			statusCode(200);
	}

	private void createAgmAlleleAssociation(AffectedGenomicModel model, Allele allele, VocabularyTerm relation) {
		AgmAlleleAssociation association = new AgmAlleleAssociation();
		association.setAgmAssociationSubject(model);
		association.setAgmAlleleAssociationObject(allele);
		association.setRelation(relation);
		association.setInternal(false);
		association.setObsolete(false);
		RestAssured.given().
			contentType("application/json").
			body(association).
			when().
			post("/api/agmalleleassociation").
			then().
			statusCode(200);
	}

	private void createDiseaseAnnotation(DiseaseAnnotation annotation, DOTerm term, Boolean obsolete, String endpoint) {
		annotation.setDiseaseAnnotationObject(term);
		annotation.setNegated(false);
		annotation.setDataProvider(dataProvider);
		annotation.setEvidenceCodes(List.of(ecoTerm));
		annotation.setEvidenceItem(reference);
		annotation.setDateCreated(OffsetDateTime.parse("2024-01-17T07:31:34-08:00"));
		annotation.setInternal(false);
		annotation.setObsolete(obsolete);
		RestAssured.given().
			contentType("application/json").
			body(annotation).
			when().
			post(endpoint).
			then().
			statusCode(200);
	}

	@FunctionalInterface
	private interface SourceIdReader {
		String read(Map<String, Object> doc);
	}
}
