package org.alliancegenome.curation_api.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.alliancegenome.curation_api.config.RestDefaultObjectMapper;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.Cassette;
import org.alliancegenome.curation_api.model.entities.Construct;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.TransgenicTool;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.CassetteGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteStrAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteTransgenicToolAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.FBCVTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteComponentSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.TransgenicToolSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.TransgenicToolUseSlotAnnotation;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * SCRUM-6759: FilterPrivateData, through the system mapper. Under a document view the annotated lists keep only public
 * items, in id order, and a list left with none is omitted; under curation views, or without a view, they are written
 * in full. The lists themselves are never modified. Notes are filtered on every document (SubmittedObject.relatedNotes),
 * not only in the transgenic allele document.
 */
class FilterPrivateDataTest {

	private final ObjectMapper mapper = new RestDefaultObjectMapper().getMapper();
	private long nextId = 1;

	// --- fixtures ---

	private static VocabularyTerm term(String name) {
		VocabularyTerm term = new VocabularyTerm();
		term.setName(name);
		return term;
	}

	private Note note(String type, String text, boolean internal, boolean obsolete) {
		Note note = new Note();
		note.setId(nextId++);
		note.setNoteType(term(type));
		note.setFreeText(text);
		note.setInternal(internal);
		note.setObsolete(obsolete);
		return note;
	}

	private Note note(String text) {
		return note("comment", text, false, false);
	}

	// one public note and one of each kind of non-public note
	private List<Note> mixedNotes(String publicText) {
		return new ArrayList<>(List.of(note(publicText), note("comment", "INTERNAL FLAG NOTE", true, false), note("comment", "OBSOLETE NOTE", false, true), note(VocabularyConstants.INTERNAL_NOTE_TYPE, "INTERNAL TYPE NOTE", false, false)));
	}

	private Gene gene(String symbol, boolean internal, boolean obsolete) {
		GeneSymbolSlotAnnotation geneSymbol = new GeneSymbolSlotAnnotation();
		geneSymbol.setDisplayText(symbol);
		Gene gene = new Gene();
		gene.setId(nextId++);
		gene.setGeneSymbol(geneSymbol);
		gene.setInternal(internal);
		gene.setObsolete(obsolete);
		return gene;
	}

	private CassetteGenomicEntityAssociation geneAssociation(Gene gene, boolean internal) {
		CassetteGenomicEntityAssociation association = new CassetteGenomicEntityAssociation();
		association.setId(nextId++);
		association.setRelation(term("expresses"));
		association.setCassetteGenomicEntityAssociationObject(gene);
		association.setInternal(internal);
		association.setRelatedNotes(mixedNotes("gene component note"));
		return association;
	}

	private CassetteTransgenicToolAssociation toolAssociation(String symbol, boolean obsoleteTool) {
		TransgenicToolSymbolSlotAnnotation toolSymbol = new TransgenicToolSymbolSlotAnnotation();
		toolSymbol.setDisplayText(symbol);
		TransgenicTool tool = new TransgenicTool();
		tool.setId(nextId++);
		tool.setTransgenicToolSymbol(toolSymbol);
		tool.setObsolete(obsoleteTool);
		CassetteTransgenicToolAssociation association = new CassetteTransgenicToolAssociation();
		association.setId(nextId++);
		association.setRelation(term("tagged_with"));
		association.setCassetteTransgenicToolAssociationObject(tool);
		association.setRelatedNotes(mixedNotes("tool component note"));
		return association;
	}

	private CassetteStrAssociation strAssociation(String name, boolean internalStr) {
		SequenceTargetingReagent str = new SequenceTargetingReagent();
		str.setId(nextId++);
		str.setName(name);
		str.setInternal(internalStr);
		CassetteStrAssociation association = new CassetteStrAssociation();
		association.setId(nextId++);
		association.setRelation(term("targets"));
		association.setCassetteStrAssociationObject(str);
		association.setRelatedNotes(mixedNotes("str component note"));
		return association;
	}

	private CassetteComponentSlotAnnotation freeText(String symbol, boolean obsolete) {
		CassetteComponentSlotAnnotation component = new CassetteComponentSlotAnnotation();
		component.setId(nextId++);
		component.setComponentSymbol(symbol);
		component.setRelation(term("contains"));
		component.setObsolete(obsolete);
		component.setRelatedNotes(mixedNotes("free text note"));
		return component;
	}

	private Cassette cassette(String symbol) {
		CassetteSymbolSlotAnnotation cassetteSymbol = new CassetteSymbolSlotAnnotation();
		cassetteSymbol.setDisplayText(symbol);
		Cassette cassette = new Cassette();
		cassette.setId(nextId++);
		cassette.setCassetteSymbol(cassetteSymbol);
		return cassette;
	}

	// A cassette with a public component of each kind, each followed by non-public ones.
	private Cassette mixedCassette() {
		Cassette cassette = cassette("UAS-p53");
		cassette.setRelatedNotes(mixedNotes("cassette summary"));
		cassette.setCassetteGenomicEntityAssociations(new ArrayList<>(List.of(
			geneAssociation(gene("p53", false, false), false),
			geneAssociation(gene("INTERNAL ASSOCIATION", false, false), true),
			geneAssociation(gene("INTERNAL GENE", true, false), false),
			geneAssociation(gene("OBSOLETE GENE", false, true), false))));
		cassette.setCassetteTransgenicToolAssociations(new ArrayList<>(List.of(
			toolAssociation("Tag:PM(hLYN)", false),
			toolAssociation("OBSOLETE TOOL", true))));
		cassette.setCassetteStrAssociations(new ArrayList<>(List.of(
			strAssociation("HMS00001", false),
			strAssociation("INTERNAL STR", true))));
		cassette.setCassetteComponents(new ArrayList<>(List.of(
			freeText("SV40 polyA", false),
			freeText("OBSOLETE COMPONENT", true))));
		return cassette;
	}

	private ConstructCassetteAssociation link(Construct construct, Cassette cassette, String relation, boolean internal) {
		ConstructCassetteAssociation association = new ConstructCassetteAssociation();
		association.setId(nextId++);
		association.setConstructAssociationSubject(construct);
		association.setRelation(term(relation));
		association.setConstructCassetteAssociationObject(cassette);
		association.setInternal(internal);
		return association;
	}

	private JsonNode json(Object value, Class<?> view) throws Exception {
		return mapper.readTree(mapper.writerWithView(view).writeValueAsString(value));
	}

	private static List<String> texts(JsonNode list, String path) {
		List<String> texts = new ArrayList<>();
		list.forEach(item -> texts.add(item.at(path).asText()));
		return texts;
	}

	// --- tests ---

	@Test
	void documentViewDropsNonPublicNotes() throws Exception {
		JsonNode cassette = json(mixedCassette(), CurationView.TransgenicAllelesDocument.class);

		assertEquals(List.of("cassette summary"), texts(cassette.path("relatedNotes"), "/freeText"));
		assertEquals(List.of("gene component note"), texts(cassette.at("/cassetteGenomicEntityAssociations/0/relatedNotes"), "/freeText"));
		assertEquals(List.of("tool component note"), texts(cassette.at("/cassetteTransgenicToolAssociations/0/relatedNotes"), "/freeText"));
		assertEquals(List.of("str component note"), texts(cassette.at("/cassetteStrAssociations/0/relatedNotes"), "/freeText"));
		assertEquals(List.of("free text note"), texts(cassette.at("/cassetteComponents/0/relatedNotes"), "/freeText"));
	}

	@Test
	void documentViewDropsNonPublicComponentsAndComponentsWithNonPublicTargets() throws Exception {
		JsonNode cassette = json(mixedCassette(), CurationView.TransgenicAllelesDocument.class);

		assertEquals(List.of("p53"), texts(cassette.path("cassetteGenomicEntityAssociations"), "/cassetteGenomicEntityAssociationObject/geneSymbol/displayText"));
		assertEquals(List.of("Tag:PM(hLYN)"), texts(cassette.path("cassetteTransgenicToolAssociations"), "/cassetteTransgenicToolAssociationObject/transgenicToolSymbol/displayText"));
		assertEquals(List.of("HMS00001"), texts(cassette.path("cassetteStrAssociations"), "/cassetteStrAssociationObject/name"));
		assertEquals(List.of("SV40 polyA"), texts(cassette.path("cassetteComponents"), "/componentSymbol"));
	}

	@Test
	void documentViewDropsNonPublicLinksAndInternalAndObsoleteCassettes() throws Exception {
		Construct construct = new Construct();
		Cassette internalCassette = cassette("INTERNAL CASSETTE");
		internalCassette.setInternal(true);
		Cassette obsoleteCassette = cassette("OBSOLETE CASSETTE");
		obsoleteCassette.setObsolete(true);
		construct.setConstructCassetteAssociations(new ArrayList<>(List.of(
			link(construct, cassette("UAS-p53"), "has_transcriptional_unit", false),
			link(construct, cassette("w[+mC]"), "has_selectable_marker", false),
			link(construct, internalCassette, "has_component", false),
			link(construct, obsoleteCassette, "has_component", false),
			link(construct, cassette("INTERNAL LINK"), "has_component", true))));

		JsonNode links = json(construct, CurationView.TransgenicAllelesDocument.class).path("constructCassetteAssociations");

		assertEquals(List.of("UAS-p53", "w[+mC]"), texts(links, "/constructCassetteAssociationObject/cassetteSymbol/displayText"));
		assertEquals(List.of("has_transcriptional_unit", "has_selectable_marker"), texts(links, "/relation/name"));
		// nothing in the document carries an internal flag: what is internal is left out
		assertTrue(links.get(0).at("/constructCassetteAssociationObject/internal").isMissingNode(), links.toString());
	}

	@Test
	void curationViewsWriteEverything() throws Exception {
		Cassette cassette = mixedCassette();

		for (Class<?> view : List.of(CurationView.CassetteView.class, CurationView.CassetteSearchView.class)) {
			JsonNode node = json(cassette, view);
			String name = view.getSimpleName();
			assertEquals(4, node.path("relatedNotes").size(), name);
			assertEquals(4, node.path("cassetteGenomicEntityAssociations").size(), name);
			assertEquals(2, node.path("cassetteTransgenicToolAssociations").size(), name);
			assertEquals(2, node.path("cassetteStrAssociations").size(), name);
			assertEquals(2, node.path("cassetteComponents").size(), name);
			assertEquals(4, node.at("/cassetteGenomicEntityAssociations/0/relatedNotes").size(), name);
		}

		Construct construct = new Construct();
		construct.setConstructCassetteAssociations(new ArrayList<>(List.of(
			link(construct, cassette("public"), "has_component", false),
			link(construct, cassette("INTERNAL LINK"), "has_component", true))));
		assertEquals(2, json(construct, CurationView.ConstructView.class).path("constructCassetteAssociations").size());
	}

	@Test
	void summaryDocumentsDropNonPublicNotes() throws Exception {
		Gene gene = gene("p53", false, false);
		gene.setRelatedNotes(mixedNotes("gene summary"));
		Allele allele = new Allele();
		allele.setId(nextId++);
		allele.setRelatedNotes(mixedNotes("allele summary"));

		assertEquals(List.of("gene summary"), texts(json(gene, CurationView.GeneSummaryDocument.class).path("relatedNotes"), "/freeText"));
		assertEquals(List.of("allele summary"), texts(json(allele, CurationView.AlleleSummaryDocument.class).path("relatedNotes"), "/freeText"));
		// curators still see every note
		assertEquals(4, json(gene, CurationView.GeneView.class).path("relatedNotes").size());
		assertEquals(4, json(allele, CurationView.AlleleView.class).path("relatedNotes").size());
	}

	@Test
	void documentViewDropsNonPublicToolUses() throws Exception {
		TransgenicTool tool = toolAssociation("Tag:PM(hLYN)", false).getCassetteTransgenicToolAssociationObject();
		tool.setTransgenicToolUses(new ArrayList<>(List.of(toolUse("epitope tag", false, false), toolUse("INTERNAL USE", true, false), toolUse("OBSOLETE USE", false, true))));

		assertEquals(List.of("epitope tag"), texts(json(tool, CurationView.TransgenicAllelesDocument.class).path("transgenicToolUses"), "/uses/0/name"));
		assertEquals(3, json(tool, CurationView.TransgenicToolView.class).path("transgenicToolUses").size());
	}

	private TransgenicToolUseSlotAnnotation toolUse(String name, boolean internal, boolean obsolete) {
		FBCVTerm term = new FBCVTerm();
		term.setName(name);
		TransgenicToolUseSlotAnnotation use = new TransgenicToolUseSlotAnnotation();
		use.setId(nextId++);
		use.setUses(List.of(term));
		use.setInternal(internal);
		use.setObsolete(obsolete);
		return use;
	}

	@Test
	void noViewWritesEverything() throws Exception {
		Cassette cassette = cassette("notes only");
		cassette.setRelatedNotes(mixedNotes("cassette summary"));

		JsonNode node = mapper.readTree(mapper.writeValueAsString(cassette));

		assertEquals(4, node.path("relatedNotes").size(), node.toString());
	}

	@Test
	void documentViewLeavesOutAListWithNoPublicItems() throws Exception {
		Cassette cassette = cassette("no public notes");
		cassette.setRelatedNotes(new ArrayList<>(List.of(note("comment", "INTERNAL FLAG NOTE", true, false), note(VocabularyConstants.INTERNAL_NOTE_TYPE, "INTERNAL TYPE NOTE", false, false))));

		assertTrue(json(cassette, CurationView.TransgenicAllelesDocument.class).path("relatedNotes").isMissingNode());
		assertEquals(2, json(cassette, CurationView.CassetteView.class).path("relatedNotes").size());
	}

	@Test
	void documentViewWritesPublicItemsInIdOrder() throws Exception {
		Note third = note("third");
		Note first = note("first");
		Note second = note("second");
		third.setId(30L);
		first.setId(10L);
		second.setId(20L);
		Cassette cassette = cassette("ordered");
		cassette.setRelatedNotes(new ArrayList<>(List.of(third, first, second)));

		assertEquals(List.of("first", "second", "third"), texts(json(cassette, CurationView.TransgenicAllelesDocument.class).path("relatedNotes"), "/freeText"));
		assertEquals(List.of("third", "first", "second"), texts(json(cassette, CurationView.CassetteView.class).path("relatedNotes"), "/freeText"));
	}

	@Test
	void serializingDoesNotModifyTheLists() throws Exception {
		Cassette cassette = mixedCassette();

		String json = mapper.writerWithView(CurationView.TransgenicAllelesDocument.class).writeValueAsString(cassette);

		assertFalse(json.contains("INTERNAL"), json);
		assertEquals(4, cassette.getRelatedNotes().size());
		assertEquals(4, cassette.getCassetteGenomicEntityAssociations().size());
		assertEquals(4, cassette.getCassetteGenomicEntityAssociations().getFirst().getRelatedNotes().size());
		assertEquals(2, cassette.getCassetteTransgenicToolAssociations().size());
		assertEquals(2, cassette.getCassetteStrAssociations().size());
		assertEquals(2, cassette.getCassetteComponents().size());
	}
}
