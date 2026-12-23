package org.alliancegenome.curation_api.model.document.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.alliancegenome.curation_api.config.RestDefaultObjectMapper;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.document.es.TransgenicAlleleDocument;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.Cassette;
import org.alliancegenome.curation_api.model.entities.Construct;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.TransgenicTool;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AlleleConstructAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteTransgenicToolAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.FBCVTerm;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteComponentSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructComponentSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.TransgenicToolSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.TransgenicToolUseSlotAnnotation;
import org.alliancegenome.curation_api.view.CurationView;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * SCRUM-6759: the construct - cassette model in JSON.
 * - the transgenic allele document (/api/allele/document/transgenic): the cassettes with their components under
 *   the construct, no notes of the genes or tools themselves, no internal or obsolete items, and readable back
 *   (agr_java_software)
 * - curation views: a construct row (FieldsAndLists, construct search) has its cassettes without their component
 *   lists; a cassette row (CassetteSearchView, cassette search) and the cassette views keep them, internal and
 *   obsolete items included
 * All JSON goes through the system mapper (RestDefaultObjectMapper), as in the application.
 */
class TransgenicAlleleDocumentJsonTest {

	private final ObjectMapper mapper = new RestDefaultObjectMapper().getMapper();

	private static VocabularyTerm term(String name) {
		VocabularyTerm term = new VocabularyTerm();
		term.setName(name);
		return term;
	}

	private static Note note(String type, String text) {
		Note note = new Note();
		note.setNoteType(term(type));
		note.setFreeText(text);
		return note;
	}

	private static Construct construct() {
		GeneSymbolSlotAnnotation geneSymbol = new GeneSymbolSlotAnnotation();
		geneSymbol.setDisplayText("p53");
		Gene gene = new Gene();
		gene.setPrimaryExternalId("FB:FBgn0039044");
		gene.setGeneSymbol(geneSymbol);
		gene.setRelatedNotes(List.of(note("summary", "GENE RECORD NOTE")));
		gene.setInternal(false);

		SOTerm codingRegion = new SOTerm();
		codingRegion.setName("coding_region");
		CassetteGenomicEntityAssociation geneAssociation = new CassetteGenomicEntityAssociation();
		geneAssociation.setRelation(term("expresses"));
		geneAssociation.setCassetteGenomicEntityAssociationObject(gene);
		geneAssociation.setInternal(false);
		geneAssociation.setComponentTypes(List.of(codingRegion));
		Note internalNote = note("comment", "INTERNAL NOTE");
		internalNote.setInternal(true);
		geneAssociation.setRelatedNotes(List.of(note("comment", "gene component note"), internalNote, note(VocabularyConstants.INTERNAL_NOTE_TYPE, "INTERNAL TYPE NOTE")));
		CassetteGenomicEntityAssociation internalGeneAssociation = new CassetteGenomicEntityAssociation();
		internalGeneAssociation.setRelation(term("is_regulated_by"));
		internalGeneAssociation.setCassetteGenomicEntityAssociationObject(gene);
		internalGeneAssociation.setInternal(true);

		FBCVTerm epitopeTag = new FBCVTerm();
		epitopeTag.setName("epitope tag");
		TransgenicToolUseSlotAnnotation uses = new TransgenicToolUseSlotAnnotation();
		uses.setUses(List.of(epitopeTag));
		TransgenicToolSymbolSlotAnnotation toolSymbol = new TransgenicToolSymbolSlotAnnotation();
		toolSymbol.setDisplayText("Tag:PM(hLYN)");
		TransgenicTool tool = new TransgenicTool();
		tool.setPrimaryExternalId("FB:FBto0000257");
		tool.setTransgenicToolSymbol(toolSymbol);
		tool.setTransgenicToolUses(List.of(uses));
		tool.setRelatedNotes(List.of(note("summary", "TOOL RECORD NOTE")));
		CassetteTransgenicToolAssociation toolAssociation = new CassetteTransgenicToolAssociation();
		toolAssociation.setRelation(term("tagged_with"));
		toolAssociation.setCassetteTransgenicToolAssociationObject(tool);

		CassetteComponentSlotAnnotation freeText = new CassetteComponentSlotAnnotation();
		freeText.setComponentSymbol("SV40 polyA");
		freeText.setRelation(term("contains"));
		CassetteComponentSlotAnnotation obsoleteFreeText = new CassetteComponentSlotAnnotation();
		obsoleteFreeText.setComponentSymbol("OBSOLETE COMPONENT");
		obsoleteFreeText.setRelation(term("contains"));
		obsoleteFreeText.setObsolete(true);

		CassetteSymbolSlotAnnotation cassetteSymbol = new CassetteSymbolSlotAnnotation();
		cassetteSymbol.setDisplayText("UAS-p53");
		Cassette cassette = new Cassette();
		cassette.setPrimaryExternalId("FB:FBca0000001");
		cassette.setCassetteSymbol(cassetteSymbol);
		cassette.setInternal(false);
		cassette.setRelatedNotes(List.of(note("summary", "cassette summary")));
		cassette.setCassetteGenomicEntityAssociations(List.of(geneAssociation, internalGeneAssociation));
		cassette.setCassetteTransgenicToolAssociations(List.of(toolAssociation));
		cassette.setCassetteComponents(List.of(freeText, obsoleteFreeText));

		Construct construct = new Construct();
		construct.setPrimaryExternalId("FB:FBtp0000001");
		ConstructCassetteAssociation link = new ConstructCassetteAssociation();
		link.setRelation(term("has_transcriptional_unit"));
		link.setConstructCassetteAssociationObject(cassette);
		construct.setConstructCassetteAssociations(List.of(link));

		// old model: still in the construct table, not in the transgenic allele document
		ConstructGenomicEntityAssociation oldGene = new ConstructGenomicEntityAssociation();
		oldGene.setRelation(term("expresses"));
		oldGene.setConstructGenomicEntityAssociationObject(gene);
		construct.setConstructGenomicEntityAssociations(List.of(oldGene));
		ConstructComponentSlotAnnotation oldComponent = new ConstructComponentSlotAnnotation();
		oldComponent.setComponentSymbol("OLD MODEL COMPONENT");
		oldComponent.setRelation(term("expresses"));
		construct.setConstructComponents(List.of(oldComponent));
		return construct;
	}

	private static TransgenicAlleleDocument document() {
		Allele allele = new Allele();
		allele.setPrimaryExternalId("FB:FBal0000001");
		AlleleConstructAssociation association = new AlleleConstructAssociation();
		association.setAlleleAssociationSubject(allele);
		association.setAlleleConstructAssociationObject(construct());
		return new TransgenicAlleleDocumentBuilder().buildTransgenicAlleleDocument(List.of(association));
	}

	private String json(Object value, Class<?> view) throws Exception {
		return mapper.writerWithView(view).writeValueAsString(value);
	}

	@Test
	void documentHasTheConstructsPublicNotesButNotTheAllelesNotes() throws Exception {
		Note internalComment = note("comment", "CONSTRUCT INTERNAL COMMENT");
		internalComment.setInternal(true);
		Note obsoleteComment = note("comment", "CONSTRUCT OBSOLETE COMMENT");
		obsoleteComment.setObsolete(true);
		Construct construct = construct();
		construct.setRelatedNotes(List.of(note("comment", "construct comment"), internalComment, obsoleteComment, note(VocabularyConstants.INTERNAL_NOTE_TYPE, "CONSTRUCT INTERNAL TYPE NOTE")));
		Allele allele = new Allele();
		allele.setPrimaryExternalId("FB:FBal0000001");
		allele.setRelatedNotes(List.of(note("comment", "ALLELE RECORD NOTE")));
		AlleleConstructAssociation association = new AlleleConstructAssociation();
		association.setAlleleAssociationSubject(allele);
		association.setAlleleConstructAssociationObject(construct);

		String json = json(new TransgenicAlleleDocumentBuilder().buildTransgenicAlleleDocument(List.of(association)), CurationView.TransgenicAllelesDocument.class);
		JsonNode notes = mapper.readTree(json).at("/constructList/0/relatedNotes");

		assertEquals(1, notes.size());
		assertEquals("construct comment", notes.get(0).get("freeText").asText());
		assertFalse(json.contains("ALLELE RECORD NOTE"));
		assertFalse(json.contains("CONSTRUCT INTERNAL"));
		assertFalse(json.contains("CONSTRUCT OBSOLETE"));

		// curators still see every note of the construct
		JsonNode curationNotes = mapper.readTree(json(construct, CurationView.ConstructView.class)).at("/relatedNotes");
		assertEquals(4, curationNotes.size());
	}

	@Test
	void documentHoldsEveryConstructOfTheAllele() throws Exception {
		Allele allele = new Allele();
		allele.setPrimaryExternalId("FB:FBal0000001");
		Construct second = new Construct();
		second.setPrimaryExternalId("FB:FBtp0000002");
		AlleleConstructAssociation first = new AlleleConstructAssociation();
		first.setAlleleAssociationSubject(allele);
		first.setAlleleConstructAssociationObject(construct());
		AlleleConstructAssociation other = new AlleleConstructAssociation();
		other.setAlleleAssociationSubject(allele);
		other.setAlleleConstructAssociationObject(second);

		String json = json(new TransgenicAlleleDocumentBuilder().buildTransgenicAlleleDocument(List.of(first, other)), CurationView.TransgenicAllelesDocument.class);
		JsonNode constructs = mapper.readTree(json).at("/constructList");

		assertEquals(2, constructs.size());
		assertEquals("FB:FBtp0000001", constructs.get(0).get("primaryExternalId").asText());
		assertEquals("FB:FBtp0000002", constructs.get(1).get("primaryExternalId").asText());
	}

	@Test
	void documentHasTheCassettesUnderTheConstruct() throws Exception {
		String json = json(document(), CurationView.TransgenicAllelesDocument.class);
		JsonNode link = mapper.readTree(json).at("/constructList/0/constructCassetteAssociations/0");

		assertEquals("has_transcriptional_unit", link.at("/relation/name").asText(), json);
		JsonNode cassette = link.path("constructCassetteAssociationObject");
		assertEquals("FB:FBca0000001", cassette.path("primaryExternalId").asText(), json);
		assertEquals("UAS-p53", cassette.at("/cassetteSymbol/displayText").asText(), json);
		assertEquals("cassette summary", cassette.at("/relatedNotes/0/freeText").asText(), json);
		assertEquals("summary", cassette.at("/relatedNotes/0/noteType/name").asText(), json);

		JsonNode gene = cassette.at("/cassetteGenomicEntityAssociations/0");
		assertEquals("expresses", gene.at("/relation/name").asText(), json);
		assertEquals("Gene", gene.at("/cassetteGenomicEntityAssociationObject/type").asText(), json);
		assertEquals("p53", gene.at("/cassetteGenomicEntityAssociationObject/geneSymbol/displayText").asText(), json);
		assertEquals("coding_region", gene.at("/componentTypes/0/name").asText(), json);
		assertEquals("gene component note", gene.at("/relatedNotes/0/freeText").asText(), json);

		JsonNode tool = cassette.at("/cassetteTransgenicToolAssociations/0");
		assertEquals("tagged_with", tool.at("/relation/name").asText(), json);
		assertEquals("Tag:PM(hLYN)", tool.at("/cassetteTransgenicToolAssociationObject/transgenicToolSymbol/displayText").asText(), json);
		assertEquals("epitope tag", tool.at("/cassetteTransgenicToolAssociationObject/transgenicToolUses/0/uses/0/name").asText(), json);

		assertEquals("SV40 polyA", cassette.at("/cassetteComponents/0/componentSymbol").asText(), json);

		// no internal flags: what is internal is left out instead
		assertTrue(cassette.path("internal").isMissingNode(), json);
		assertTrue(gene.path("internal").isMissingNode(), json);
		assertTrue(gene.at("/cassetteGenomicEntityAssociationObject/internal").isMissingNode(), json);
		assertTrue(link.path("internal").isMissingNode(), json);

		// internal and obsolete items are left out (FilterPrivateData)
		assertEquals(1, cassette.path("cassetteGenomicEntityAssociations").size(), json);
		assertEquals(1, gene.path("relatedNotes").size(), json);
		assertEquals(1, cassette.path("cassetteComponents").size(), json);
		assertFalse(json.contains("INTERNAL"), json);
		assertFalse(json.contains("OBSOLETE"), json);

		assertFalse(json.contains("GENE RECORD NOTE"), json);
		assertFalse(json.contains("TOOL RECORD NOTE"), json);
	}

	@Test
	void documentLeavesOutTheOldModel() throws Exception {
		String json = json(document(), CurationView.TransgenicAllelesDocument.class);
		JsonNode construct = mapper.readTree(json).at("/constructList/0");

		assertTrue(construct.path("constructGenomicEntityAssociations").isMissingNode(), json);
		assertTrue(construct.path("constructComponents").isMissingNode(), json);
		assertFalse(json.contains("OLD MODEL COMPONENT"), json);

		for (Class<?> view : List.of(CurationView.FieldsAndLists.class, CurationView.ConstructView.class)) {
			JsonNode row = mapper.readTree(json(construct(), view));
			assertEquals("expresses", row.at("/constructGenomicEntityAssociations/0/relation/name").asText(), view.getSimpleName());
			assertEquals("OLD MODEL COMPONENT", row.at("/constructComponents/0/componentSymbol").asText(), view.getSimpleName());
		}
	}

	@Test
	void documentReadsBack() throws Exception {
		String json = json(document(), CurationView.TransgenicAllelesDocument.class);

		TransgenicAlleleDocument doc = mapper.readValue(json, TransgenicAlleleDocument.class);

		Cassette cassette = doc.getConstructList().getFirst().getConstructCassetteAssociations().getFirst().getConstructCassetteAssociationObject();
		assertEquals("UAS-p53", cassette.getCassetteSymbol().getDisplayText());
		CassetteGenomicEntityAssociation gene = cassette.getCassetteGenomicEntityAssociations().getFirst();
		assertEquals("expresses", gene.getRelation().getName());
		assertEquals("p53", ((Gene) gene.getCassetteGenomicEntityAssociationObject()).getGeneSymbol().getDisplayText());
		assertEquals("Tag:PM(hLYN)", cassette.getCassetteTransgenicToolAssociations().getFirst().getCassetteTransgenicToolAssociationObject().getTransgenicToolSymbol().getDisplayText());
		assertEquals("SV40 polyA", cassette.getCassetteComponents().getFirst().getComponentSymbol());
	}

	@Test
	void constructRowHasCassettesWithoutTheirComponents() throws Exception {
		String json = json(construct(), CurationView.FieldsAndLists.class);
		JsonNode cassette = mapper.readTree(json).at("/constructCassetteAssociations/0/constructCassetteAssociationObject");

		assertEquals("UAS-p53", cassette.at("/cassetteSymbol/displayText").asText(), json);
		assertTrue(cassette.path("cassetteGenomicEntityAssociations").isMissingNode(), json);
		assertTrue(cassette.path("cassetteTransgenicToolAssociations").isMissingNode(), json);
		assertTrue(cassette.path("cassetteComponents").isMissingNode(), json);
	}

	@Test
	void cassetteRowAndCassetteViewKeepTheirComponents() throws Exception {
		Cassette cassette = construct().getConstructCassetteAssociations().getFirst().getConstructCassetteAssociationObject();

		for (Class<?> view : List.of(CurationView.CassetteSearchView.class, CurationView.CassetteView.class)) {
			JsonNode node = mapper.readTree(json(cassette, view));
			assertEquals("p53", node.at("/cassetteGenomicEntityAssociations/0/cassetteGenomicEntityAssociationObject/geneSymbol/displayText").asText(), view.getSimpleName());
			assertEquals("Tag:PM(hLYN)", node.at("/cassetteTransgenicToolAssociations/0/cassetteTransgenicToolAssociationObject/transgenicToolSymbol/displayText").asText(), view.getSimpleName());
			assertEquals("SV40 polyA", node.at("/cassetteComponents/0/componentSymbol").asText(), view.getSimpleName());
			assertEquals("cassette summary", node.at("/relatedNotes/0/freeText").asText(), view.getSimpleName());
			// curators see internal and obsolete items
			assertEquals(2, node.path("cassetteGenomicEntityAssociations").size(), view.getSimpleName());
			assertEquals(3, node.at("/cassetteGenomicEntityAssociations/0/relatedNotes").size(), view.getSimpleName());
			assertEquals(2, node.path("cassetteComponents").size(), view.getSimpleName());
		}
	}

	@Test
	void cassetteSearchViewIsFieldsAndListsPlusTheComponentLists() throws Exception {
		Cassette cassette = construct().getConstructCassetteAssociations().getFirst().getConstructCassetteAssociationObject();

		JsonNode search = mapper.readTree(json(cassette, CurationView.CassetteSearchView.class));
		JsonNode fieldsAndLists = mapper.readTree(json(cassette, CurationView.FieldsAndLists.class));
		((ObjectNode) search).remove(List.of("cassetteGenomicEntityAssociations", "cassetteTransgenicToolAssociations", "cassetteStrAssociations", "cassetteComponents"));

		assertEquals(fieldsAndLists, search);
	}
}
