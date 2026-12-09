package org.alliancegenome.curation_api.services.validation.dto.fms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;

import org.alliancegenome.curation_api.constants.VariantConstants;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.Variant;
import org.alliancegenome.curation_api.model.entities.associations.CuratedVariantGenomicLocationAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-5755: the location fields the FMS variant load derives from the variant record.
 */
class VariantFmsDTOValidatorLocationFieldsTest {

	@Test
	void deletionGetsStrandTypeCuratedConsequenceEvidenceAndDeletedSequence() {
		SOTerm deletion = soTerm(VariantConstants.DELETION);
		SOTerm consequence = soTerm("SO:0001822");
		Reference reference = new Reference();
		Variant variant = variant(deletion, consequence, List.of(reference));
		CuratedVariantGenomicLocationAssociation location = location("GCATAGTGA", null, 110591052, 110591060);

		VariantFmsDTOValidator.setDerivedLocationFields(location, variant);

		assertEquals("+", location.getVariationStrand());
		assertSame(deletion, location.getDnaMutationType());
		assertSame(consequence, location.getCuratedConsequence());
		assertEquals(1, location.getEvidence().size());
		assertSame(reference, location.getEvidence().get(0));
		assertEquals("GCATAGTGA", location.getDeletedSequence());
		assertEquals(9, location.getNumberRemovedDnaBasePairs());
		assertNull(location.getInsertedSequence());
		assertNull(location.getNumberAdditionalDnaBasePairs());
		assertNull(location.getConsequence());
		assertNull(location.getGeneLocalizationType());
	}

	@Test
	void reloadClearsValuesThatNoLongerApply() {
		Reference oldReference = new Reference();
		CuratedVariantGenomicLocationAssociation location = location("A", "T", 1, 1);
		location.setInsertedSequence("GAA");
		location.setNumberAdditionalDnaBasePairs(3);
		location.setDeletedSequence("C");
		location.setNumberRemovedDnaBasePairs(1);
		location.setCuratedConsequence(soTerm("SO:0001587"));
		location.setEvidence(new ArrayList<>(List.of(oldReference)));

		VariantFmsDTOValidator.setDerivedLocationFields(location, variant(soTerm(VariantConstants.SUBSTITUTION), null, null));

		assertNull(location.getInsertedSequence());
		assertNull(location.getNumberAdditionalDnaBasePairs());
		assertNull(location.getDeletedSequence());
		assertNull(location.getNumberRemovedDnaBasePairs());
		assertNull(location.getCuratedConsequence());
		assertNull(location.getEvidence());
	}

	@Test
	void consequenceIsLeftForVep() {
		SOTerm vepConsequence = soTerm("SO:0001583");
		CuratedVariantGenomicLocationAssociation location = location("A", "T", 1, 1);
		location.setConsequence(vepConsequence);

		VariantFmsDTOValidator.setDerivedLocationFields(location, variant(soTerm(VariantConstants.SUBSTITUTION), soTerm("SO:0001587"), null));

		assertSame(vepConsequence, location.getConsequence());
		assertEquals("SO:0001587", location.getCuratedConsequence().getCurie());
	}

	@Test
	void reloadReplacesTheEvidence() {
		Reference oldReference = new Reference();
		Reference newReference = new Reference();
		CuratedVariantGenomicLocationAssociation location = location(null, "CG", 78252271, 78252272);
		location.setEvidence(new ArrayList<>(List.of(oldReference)));

		VariantFmsDTOValidator.setDerivedLocationFields(location, variant(soTerm(VariantConstants.INSERTION), null, List.of(newReference)));

		assertEquals(1, location.getEvidence().size());
		assertSame(newReference, location.getEvidence().get(0));
		assertEquals("CG", location.getInsertedSequence());
		assertEquals(2, location.getNumberAdditionalDnaBasePairs());
	}

	private static SOTerm soTerm(String curie) {
		SOTerm term = new SOTerm();
		term.setCurie(curie);
		return term;
	}

	private static Variant variant(SOTerm type, SOTerm consequence, List<Reference> references) {
		Variant variant = new Variant();
		variant.setVariantType(type);
		variant.setSourceGeneralConsequence(consequence);
		variant.setReferences(references == null ? null : new ArrayList<>(references));
		return variant;
	}

	private static CuratedVariantGenomicLocationAssociation location(String referenceSequence, String variantSequence, Integer start, Integer end) {
		CuratedVariantGenomicLocationAssociation location = new CuratedVariantGenomicLocationAssociation();
		location.setReferenceSequence(referenceSequence);
		location.setVariantSequence(variantSequence);
		location.setStart(start);
		location.setEnd(end);
		return location;
	}
}
