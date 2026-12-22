package org.alliancegenome.curation_api.model.document.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.alliancegenome.curation_api.config.RestDefaultObjectMapper;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.document.es.TransgenicAlleleDocument;
import org.alliancegenome.curation_api.model.entities.AGMDiseaseAnnotation;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.AlleleDiseaseAnnotation;
import org.alliancegenome.curation_api.model.entities.AllelePhenotypeAnnotation;
import org.alliancegenome.curation_api.model.entities.Cassette;
import org.alliancegenome.curation_api.model.entities.Construct;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.TransgenicTool;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AlleleConstructAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteStrAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteTransgenicToolAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteComponentSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.ConstructSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.TransgenicToolSymbolSlotAnnotation;
import org.alliancegenome.curation_api.view.CurationView;
import org.apache.commons.collections4.CollectionUtils;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-6759: the construct on the transgenic allele document, in the construct model itself. Plain objects, no
 * database: checks that the document holds the loaded construct and never modifies it, and how the disease / phenotype
 * flags are computed (only genes the document shows count). What the document leaves out is filtered during
 * serialization: see FilterPrivateDataTest and TransgenicAlleleDocumentJsonTest.
 */
class TransgenicAlleleDocumentBuilderTest {

	private final TransgenicAlleleDocumentBuilder builder = new TransgenicAlleleDocumentBuilder();
	private long nextId = 1;

	// --- fixtures ---

	private VocabularyTerm term(String name) {
		VocabularyTerm term = new VocabularyTerm();
		term.setName(name);
		return term;
	}

	private Note note(String type, String text, boolean internal) {
		Note note = new Note();
		note.setId(nextId++);
		note.setNoteType(term(type));
		note.setFreeText(text);
		note.setInternal(internal);
		note.setObsolete(false);
		return note;
	}

	private List<Note> mixedNotes(String publicText) {
		return new ArrayList<>(List.of(note("comment", publicText, false), note("comment", "internal flag note", true), note(VocabularyConstants.INTERNAL_NOTE_TYPE, "internal type note", false)));
	}

	private Gene gene(String id, String symbol) {
		GeneSymbolSlotAnnotation geneSymbol = new GeneSymbolSlotAnnotation();
		geneSymbol.setDisplayText(symbol);
		Gene gene = new Gene();
		gene.setId(nextId++);
		gene.setPrimaryExternalId(id);
		gene.setGeneSymbol(geneSymbol);
		gene.setRelatedNotes(List.of(note("summary", "GENE RECORD NOTE", false)));
		return gene;
	}

	private CassetteGenomicEntityAssociation geneComponent(Gene gene, String relation, boolean internal) {
		CassetteGenomicEntityAssociation association = new CassetteGenomicEntityAssociation();
		association.setId(nextId++);
		association.setRelation(term(relation));
		association.setCassetteGenomicEntityAssociationObject(gene);
		association.setRelatedNotes(mixedNotes("gene component note"));
		association.setInternal(internal);
		return association;
	}

	private CassetteTransgenicToolAssociation toolComponent(String id, String symbol, boolean obsoleteTool) {
		TransgenicToolSymbolSlotAnnotation toolSymbol = new TransgenicToolSymbolSlotAnnotation();
		toolSymbol.setDisplayText(symbol);
		CrossReference xref = new CrossReference();
		xref.setReferencedCurie(id);
		TransgenicTool tool = new TransgenicTool();
		tool.setId(nextId++);
		tool.setPrimaryExternalId(id);
		tool.setTransgenicToolSymbol(toolSymbol);
		tool.setDataProviderCrossReference(xref);
		tool.setObsolete(obsoleteTool);

		CassetteTransgenicToolAssociation association = new CassetteTransgenicToolAssociation();
		association.setId(nextId++);
		association.setRelation(term("tagged_with"));
		association.setCassetteTransgenicToolAssociationObject(tool);
		association.setRelatedNotes(mixedNotes("tool component note"));
		return association;
	}

	private CassetteStrAssociation strComponent() {
		SequenceTargetingReagent str = new SequenceTargetingReagent();
		str.setId(nextId++);
		str.setName("HMS00001");
		CassetteStrAssociation association = new CassetteStrAssociation();
		association.setId(nextId++);
		association.setRelation(term("targets"));
		association.setCassetteStrAssociationObject(str);
		return association;
	}

	private CassetteComponentSlotAnnotation freeTextComponent(boolean obsolete) {
		CassetteComponentSlotAnnotation component = new CassetteComponentSlotAnnotation();
		component.setId(nextId++);
		component.setComponentSymbol(obsolete ? "obsolete component" : "SV40 polyA");
		component.setRelation(term("contains"));
		component.setTaxonText("Simian virus 40");
		component.setRelatedNotes(mixedNotes("free text note"));
		component.setObsolete(obsolete);
		return component;
	}

	private Cassette cassette(String id, String symbol) {
		CassetteSymbolSlotAnnotation cassetteSymbol = new CassetteSymbolSlotAnnotation();
		cassetteSymbol.setDisplayText(symbol);
		Cassette cassette = new Cassette();
		cassette.setId(nextId++);
		cassette.setPrimaryExternalId(id);
		cassette.setCassetteSymbol(cassetteSymbol);
		cassette.setRelatedNotes(mixedNotes("cassette summary"));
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

	private AlleleConstructAssociation alleleConstruct(Allele allele, Construct construct) {
		AlleleConstructAssociation association = new AlleleConstructAssociation();
		association.setAlleleAssociationSubject(allele);
		association.setAlleleConstructAssociationObject(construct);
		return association;
	}

	private Allele allele() {
		Allele allele = new Allele();
		allele.setId(nextId++);
		return allele;
	}

	private Construct construct() {
		ConstructSymbolSlotAnnotation constructSymbol = new ConstructSymbolSlotAnnotation();
		constructSymbol.setDisplayText("P{UAS-p53}");
		Construct construct = new Construct();
		construct.setId(nextId++);
		construct.setPrimaryExternalId("FB:FBtp0000001");
		construct.setConstructSymbol(constructSymbol);
		construct.setPlaceholder(false);
		return construct;
	}

	// A transcriptional unit (gene, tool, STR, free text, plus filtered-out components), a selectable marker, an
	// obsolete cassette and an internal construct - cassette link.
	private Construct fullConstruct() {
		Construct construct = construct();

		Cassette unit = cassette("FB:FBca0000001", "UAS-p53");
		unit.setCassetteGenomicEntityAssociations(new ArrayList<>(List.of(
			geneComponent(gene("FB:FBgn0039044", "p53"), "expresses", false),
			geneComponent(gene("FB:FBgn0000001", "internalAssociation"), "is_regulated_by", true))));
		unit.setCassetteTransgenicToolAssociations(new ArrayList<>(List.of(
			toolComponent("FB:FBto0000257", "Tag:PM(hLYN)", false),
			toolComponent("FB:FBto0000999", "obsoleteTool", true))));
		unit.setCassetteStrAssociations(new ArrayList<>(List.of(strComponent())));
		unit.setCassetteComponents(new ArrayList<>(List.of(freeTextComponent(false), freeTextComponent(true))));

		Cassette marker = cassette("FB:FBca0000002", "w[+mC]");
		marker.setCassetteGenomicEntityAssociations(new ArrayList<>(List.of(geneComponent(gene("FB:FBgn0003996", "w"), "expresses", false))));

		Cassette obsolete = cassette("FB:FBca0000003", "obsolete");
		obsolete.setObsolete(true);
		Cassette hidden = cassette("FB:FBca0000004", "hidden");

		construct.setConstructCassetteAssociations(new ArrayList<>(List.of(
			link(construct, unit, "has_transcriptional_unit", false),
			link(construct, marker, "has_selectable_marker", false),
			link(construct, obsolete, "has_component", false),
			link(construct, hidden, "has_component", true))));
		return construct;
	}

	private static Construct constructOf(TransgenicAlleleDocument doc) {
		return doc.getConstructList().getFirst();
	}

	// --- tests ---

	@Test
	void documentHoldsTheLoadedConstructAndNeverModifiesIt() throws Exception {
		Construct original = fullConstruct();
		Cassette unit = original.getConstructCassetteAssociations().getFirst().getConstructCassetteAssociationObject();

		TransgenicAlleleDocument doc = builder.buildTransgenicAlleleDocument(List.of(alleleConstruct(allele(), original)));
		new RestDefaultObjectMapper().getMapper().writerWithView(CurationView.TransgenicAllelesDocument.class).writeValueAsString(doc);

		assertSame(original, constructOf(doc));

		assertEquals(4, original.getConstructCassetteAssociations().size());
		assertEquals(2, unit.getCassetteGenomicEntityAssociations().size());
		assertEquals(2, unit.getCassetteTransgenicToolAssociations().size());
		assertEquals(2, unit.getCassetteComponents().size());
		assertEquals(3, unit.getRelatedNotes().size());
		assertEquals(3, unit.getCassetteGenomicEntityAssociations().getFirst().getRelatedNotes().size());
	}

	@Test
	void flagsComeFromCassetteGenesAndIgnoreNonPublicAnnotations() {
		Allele allele = allele();
		AlleleDiseaseAnnotation internalDisease = new AlleleDiseaseAnnotation();
		internalDisease.setInternal(true);
		allele.setAlleleDiseaseAnnotations(List.of(internalDisease));
		allele.setAllelePhenotypeAnnotations(List.of(new AllelePhenotypeAnnotation()));
		List<AGMDiseaseAnnotation> asserted = new ArrayList<>();
		AGMDiseaseAnnotation obsoleteInferred = new AGMDiseaseAnnotation();
		obsoleteInferred.setObsolete(true);
		List<AGMDiseaseAnnotation> inferred = new ArrayList<>(List.of(obsoleteInferred));
		allele.setAgmDiseaseAssertedAlleleAnnotations(asserted);
		allele.setAgmDiseaseInferredAlleleAnnotations(inferred);

		TransgenicAlleleDocument doc = builder.buildTransgenicAlleleDocument(List.of(alleleConstruct(allele, fullConstruct())));

		assertFalse(doc.getHasDiseaseAnnotations());
		assertTrue(doc.getHasPhenotypeAnnotations());
		// the allele's managed collections are not modified (the old builder added inferred into asserted)
		assertTrue(asserted.isEmpty());
		assertEquals(1, inferred.size());
	}

	@Test
	void oldModelGenesStillTriggerTheFlags() {
		Construct construct = construct();
		ConstructGenomicEntityAssociation old = new ConstructGenomicEntityAssociation();
		old.setRelation(term("is_regulated_by"));
		old.setConstructGenomicEntityAssociationObject(gene("FB:FBgn0000577", "e"));
		construct.setConstructGenomicEntityAssociations(List.of(old));
		Allele allele = allele();
		allele.setAlleleDiseaseAnnotations(List.of(new AlleleDiseaseAnnotation()));

		TransgenicAlleleDocument doc = builder.buildTransgenicAlleleDocument(List.of(alleleConstruct(allele, construct)));

		assertTrue(CollectionUtils.isEmpty(constructOf(doc).getConstructCassetteAssociations()));
		// the old model counts for the flags; that it is not in the document's JSON is checked in
		// TransgenicAlleleDocumentJsonTest.documentLeavesOutTheOldModel
		assertEquals(1, construct.getConstructGenomicEntityAssociations().size());
		assertTrue(doc.getHasDiseaseAnnotations());
		assertFalse(doc.getHasPhenotypeAnnotations());
	}

	@Test
	void documentHoldsEveryConstructAndAnyOfThemCanTriggerTheFlags() {
		Construct withoutGenes = construct();
		Construct withGene = construct();
		withGene.setConstructGenomicEntityAssociations(List.of(oldModelLink(gene("FB:FBgn0000577", "e"))));
		Allele allele = allele();
		allele.setAllelePhenotypeAnnotations(List.of(new AllelePhenotypeAnnotation()));

		TransgenicAlleleDocument doc = builder.buildTransgenicAlleleDocument(List.of(alleleConstruct(allele, withoutGenes), alleleConstruct(allele, withGene)));

		assertSame(allele, doc.getAllele());
		assertEquals(List.of(withoutGenes, withGene), doc.getConstructList());
		assertFalse(doc.getHasDiseaseAnnotations());
		assertTrue(doc.getHasPhenotypeAnnotations());
	}

	@Test
	void oldModelLinksToPrivateGenesDoNotTriggerTheFlags() {
		Gene internalGene = gene("FB:FBgn0000003", "internalGene");
		internalGene.setInternal(true);
		Gene obsoleteGene = gene("FB:FBgn0000004", "obsoleteGene");
		obsoleteGene.setObsolete(true);
		Construct construct = construct();
		construct.setConstructGenomicEntityAssociations(List.of(oldModelLink(internalGene), oldModelLink(obsoleteGene)));
		Allele allele = allele();
		allele.setAlleleDiseaseAnnotations(List.of(new AlleleDiseaseAnnotation()));

		TransgenicAlleleDocument doc = builder.buildTransgenicAlleleDocument(List.of(alleleConstruct(allele, construct)));

		assertNull(doc.getHasDiseaseAnnotations());
		assertNull(doc.getHasPhenotypeAnnotations());
	}

	private ConstructGenomicEntityAssociation oldModelLink(Gene gene) {
		ConstructGenomicEntityAssociation association = new ConstructGenomicEntityAssociation();
		association.setRelation(term("expresses"));
		association.setConstructGenomicEntityAssociationObject(gene);
		return association;
	}

	@Test
	void nonPublicCassetteGenesDoNotTriggerTheFlags() {
		Gene p53 = gene("FB:FBgn0039044", "p53");
		Gene internalGene = gene("FB:FBgn0000002", "internalGene");
		internalGene.setInternal(true);
		Allele allele = allele();
		allele.setAlleleDiseaseAnnotations(List.of(new AlleleDiseaseAnnotation()));

		// an internal association, an association to an internal gene, a public gene on an internal link and on an
		// obsolete cassette: the document shows none of them
		Construct construct = construct();
		Cassette internalAssociation = cassette("FB:FBca0000011", "internalAssociation");
		internalAssociation.setCassetteGenomicEntityAssociations(List.of(geneComponent(p53, "expresses", true)));
		Cassette internalTarget = cassette("FB:FBca0000012", "internalTarget");
		internalTarget.setCassetteGenomicEntityAssociations(List.of(geneComponent(internalGene, "expresses", false)));
		Cassette onInternalLink = cassette("FB:FBca0000013", "onInternalLink");
		onInternalLink.setCassetteGenomicEntityAssociations(List.of(geneComponent(p53, "expresses", false)));
		Cassette obsoleteCassette = cassette("FB:FBca0000014", "obsoleteCassette");
		obsoleteCassette.setObsolete(true);
		obsoleteCassette.setCassetteGenomicEntityAssociations(List.of(geneComponent(p53, "expresses", false)));
		construct.setConstructCassetteAssociations(List.of(
			link(construct, internalAssociation, "has_transcriptional_unit", false),
			link(construct, internalTarget, "has_transcriptional_unit", false),
			link(construct, onInternalLink, "has_transcriptional_unit", true),
			link(construct, obsoleteCassette, "has_transcriptional_unit", false)));

		TransgenicAlleleDocument doc = builder.buildTransgenicAlleleDocument(List.of(alleleConstruct(allele, construct)));

		assertNull(doc.getHasDiseaseAnnotations());
		assertNull(doc.getHasPhenotypeAnnotations());
	}

	@Test
	void noGenesNoFlags() {
		Construct construct = construct();
		Cassette cassette = cassette("FB:FBca0000009", "toolOnly");
		cassette.setCassetteTransgenicToolAssociations(List.of(toolComponent("FB:FBto0000039", "lacZ", false)));
		construct.setConstructCassetteAssociations(List.of(link(construct, cassette, "has_transcriptional_unit", false)));
		Allele allele = allele();
		allele.setAlleleDiseaseAnnotations(List.of(new AlleleDiseaseAnnotation()));

		TransgenicAlleleDocument doc = builder.buildTransgenicAlleleDocument(List.of(alleleConstruct(allele, construct)));

		assertEquals(1, constructOf(doc).getConstructCassetteAssociations().size());
		assertNull(doc.getHasDiseaseAnnotations());
		assertNull(doc.getHasPhenotypeAnnotations());
	}
}
