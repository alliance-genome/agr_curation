package org.alliancegenome.curation_api.model.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.alliancegenome.curation_api.model.entities.associations.NucleicAcidReagentGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.NucleicAcidReagentSynonymSlotAnnotation;
import org.alliancegenome.curation_api.view.CurationView;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

/**
 * SCRUM-6942: the nucleic-acid reagent entities as JSON. Covers what the JPA mapping alone does not:
 * - the abstract NucleicAcidReagent reads back as the right subclass (Reagent's "type" property)
 * - inline objects (sources, sequences, primer uses, synonyms) get their back reference on the way in,
 *   including NucleicAcidSource and ReagentSequence, which have two possible owners
 * - reagents that refer to each other (derived_from, replaces_clones) do not loop
 * - the association keeps exactly one subject
 */
class NucleicAcidReagentJsonTest {

	// as the application maps JSON: properties without a view are not in any view
	private final ObjectMapper mapper = JsonMapper.builder().disable(MapperFeature.DEFAULT_VIEW_INCLUSION).build();

	private static VocabularyTerm term(String name) {
		VocabularyTerm term = new VocabularyTerm();
		term.setName(name);
		return term;
	}

	private static DNAClone clone(String id) {
		NucleicAcidReagentSynonymSlotAnnotation synonym = new NucleicAcidReagentSynonymSlotAnnotation();
		synonym.setDisplayText(id + "-synonym");

		NucleicAcidSource source = new NucleicAcidSource();
		source.setSourceLibraryName("DGC1");
		source.setSourceCloningSites(List.of("EcoRI", "XhoI"));

		ReagentSequence sequence = new ReagentSequence();
		sequence.setReagentSequenceSourceIdentifier("FB:" + id + "-5prime");
		sequence.setReagentSequenceAccessions(List.of("AA123456.1"));
		sequence.setReagentSequenceRole(term("5-prime EST"));

		DNAClone clone = new DNAClone();
		clone.setPrimaryExternalId(id);
		clone.setName(id);
		clone.setCloneInsertOrigin(term("cDNA"));
		clone.setCloneInsertLength(1500);
		clone.setNucleicAcidReagentSynonyms(List.of(synonym));
		clone.setNucleicAcidSources(List.of(source));
		clone.setReagentSequences(List.of(sequence));
		return clone;
	}

	@Test
	void cloneReadsBackAsDnaCloneWithItsInlineObjectsOwnedByIt() throws Exception {
		String json = mapper.writerWithView(CurationView.NucleicAcidReagentView.class).writeValueAsString(clone("FB:FBcl0000001"));

		NucleicAcidReagent read = mapper.readValue(json, NucleicAcidReagent.class);

		DNAClone clone = assertInstanceOf(DNAClone.class, read, json);
		assertEquals(1500, clone.getCloneInsertLength());
		assertEquals("cDNA", clone.getCloneInsertOrigin().getName());
		assertSame(clone, clone.getNucleicAcidReagentSynonyms().get(0).getSingleNucleicAcidReagent());
		assertSame(clone, clone.getNucleicAcidSources().get(0).getNucleicAcidReagent());
		assertNull(clone.getNucleicAcidSources().get(0).getNucleicAcidSequenceRecord());
		assertEquals(List.of("EcoRI", "XhoI"), clone.getNucleicAcidSources().get(0).getSourceCloningSites());
		assertSame(clone, clone.getReagentSequences().get(0).getNucleicAcidReagent());
		assertEquals(List.of("AA123456.1"), clone.getReagentSequences().get(0).getReagentSequenceAccessions());
	}

	@Test
	void sequenceRecordOwnsItsSourcesAndSequences() throws Exception {
		NucleicAcidSource source = new NucleicAcidSource();
		source.setSourceLibraryName("LD");
		ReagentSequence sequence = new ReagentSequence();
		sequence.setReagentSequenceSourceIdentifier("FB:FBcl0999999-read");

		NucleicAcidSequenceRecord record = new NucleicAcidSequenceRecord();
		record.setPrimaryExternalId("FB:FBcl0999999");
		record.setSequenceRecordType(term("read anchor"));
		record.setNucleicAcidSources(List.of(source));
		record.setReagentSequences(List.of(sequence));

		String json = mapper.writerWithView(CurationView.NucleicAcidReagentView.class).writeValueAsString(record);
		NucleicAcidSequenceRecord read = mapper.readValue(json, NucleicAcidSequenceRecord.class);

		assertSame(read, read.getNucleicAcidSources().get(0).getNucleicAcidSequenceRecord());
		assertNull(read.getNucleicAcidSources().get(0).getNucleicAcidReagent());
		assertSame(read, read.getReagentSequences().get(0).getNucleicAcidSequenceRecord());
		assertNull(read.getReagentSequences().get(0).getNucleicAcidReagent());
	}

	@Test
	void pcrProductPrimerUsesPointBackAtTheProduct() throws Exception {
		Oligo forward = new Oligo();
		forward.setPrimaryExternalId("WB:oligo1");

		PCRProductPrimerUse use = new PCRProductPrimerUse();
		use.setPrimerOligo(forward);
		use.setPrimerUse(term("product"));
		use.setPrimerOrientation(term("forward"));

		PrimerPair pair = new PrimerPair();
		pair.setPrimaryExternalId("WB:pair1");
		pair.setForwardOligo(forward);

		PCRProduct product = new PCRProduct();
		product.setPrimaryExternalId("WB:pcr1");
		product.setPcrPrimerPair(pair);
		product.setPcrAmplificationSuccessful(false);
		product.setPcrPrimerUses(List.of(use));

		String json = mapper.writerWithView(CurationView.NucleicAcidReagentView.class).writeValueAsString(product);
		PCRProduct read = assertInstanceOf(PCRProduct.class, mapper.readValue(json, NucleicAcidReagent.class), json);

		// false is an outcome, not an absent value
		assertEquals(Boolean.FALSE, read.getPcrAmplificationSuccessful());
		assertSame(read, read.getPcrPrimerUses().get(0).getPcrProduct());
		assertEquals("WB:oligo1", read.getPcrPrimerUses().get(0).getPrimerOligo().getPrimaryExternalId());
		assertEquals("WB:pair1", read.getPcrPrimerPair().getPrimaryExternalId());
	}

	@Test
	void reagentsThatReferToEachOtherDoNotLoop() throws Exception {
		DNAClone first = clone("FB:FBcl0000001");
		DNAClone second = clone("FB:FBcl0000002");
		first.setDerivedFromReagents(List.of(second));
		second.setDerivedFromReagents(List.of(first));
		first.setReplacesClones(List.of(second));
		second.setReplacesClones(List.of(first));

		for (Class<?> view : List.of(CurationView.NucleicAcidReagentView.class, CurationView.FieldsAndLists.class)) {
			String json = mapper.writerWithView(view).writeValueAsString(first);

			assertTrue(json.contains("\"primaryExternalId\":\"FB:FBcl0000002\""), json);
			// the nested clone is reduced to its fields: none of its own lists come along
			assertFalse(json.contains("FB:FBcl0000002-synonym"), json);
			assertFalse(json.contains("FB:FBcl0000002-5prime"), json);
		}
	}

	@Test
	void associationKeepsExactlyOneSubject() {
		NucleicAcidReagentGenomicEntityAssociation association = new NucleicAcidReagentGenomicEntityAssociation();
		DNAClone clone = clone("FB:FBcl0000001");
		PrimerPair pair = new PrimerPair();

		association.setSubject(clone);
		assertSame(clone, association.getSubject());

		association.setSubject(pair);
		assertSame(pair, association.getSubject());
		assertNull(association.getNucleicAcidReagentSubject());
		assertNull(association.getSequenceRecordSubject());

		assertThrows(IllegalArgumentException.class, () -> association.setSubject(new NucleicAcidLibrary()));
	}
}
