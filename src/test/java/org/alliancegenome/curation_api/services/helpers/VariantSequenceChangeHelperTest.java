package org.alliancegenome.curation_api.services.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.alliancegenome.curation_api.services.helpers.VariantSequenceChangeHelper.SequenceChange;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-5755. The examples are real production locations; FMS sequences never include the padded base.
 */
class VariantSequenceChangeHelperTest {

	private static final SequenceChange NONE = new SequenceChange(null, null, null, null);

	@Test
	void deletionDeletesTheWholeReferenceSequenceEvenWhenItStartsWithThePaddedBase() {
		// MGI NC_000078.7:g.110591052_110591060del, padded base G
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.DELETION, "GCATAGTGA", null, 110591052, 110591060);

		assertEquals(new SequenceChange(null, null, "GCATAGTGA", 9), change);
	}

	@Test
	void singleBaseDeletionKeepsItsBase() {
		// RGD NC_086023.1:g.121487750_121487750del, padded base G
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.DELETION, "G", null, 121487750, 121487750);

		assertEquals(new SequenceChange(null, null, "G", 1), change);
	}

	@Test
	void deletionWithoutReferenceSequenceCountsFromTheCoordinates() {
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.DELETION, null, null, 100, 104);

		assertEquals(new SequenceChange(null, null, null, 5), change);
	}

	@Test
	void deletionWithoutReferenceSequenceAndReversedCoordinatesHasNoCount() {
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.DELETION, null, null, 56576970, 56576969);

		assertEquals(NONE, change);
	}

	@Test
	void insertionInsertsTheWholeVariantSequenceEvenWhenItEndsWithThePaddedBase() {
		// MGI NC_000077.7:g.78252271_78252272insCG, padded base G
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.INSERTION, null, "CG", 78252271, 78252272);

		assertEquals(new SequenceChange("CG", 2, null, null), change);
	}

	@Test
	void insertionWithoutVariantSequenceLeavesTheInsertedFieldsEmpty() {
		// most FB insertions (transposons) have no sequence
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.INSERTION, null, null, 11510247, 11510248);

		assertEquals(NONE, change);
	}

	@Test
	void delinsDeletesTheReferenceAndInsertsTheVariantSequence() {
		// MGI NC_000072.7:g.18198201_18198205delinsAACGTC
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.DELINS, "CAGCT", "AACGTC", 18198201, 18198205);

		assertEquals(new SequenceChange("AACGTC", 6, "CAGCT", 5), change);
	}

	@Test
	void delinsWithOnlyOneSequenceFillsOnlyThatSide() {
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.DELINS, "CAGCT", null, 1, 5);

		assertEquals(new SequenceChange(null, null, "CAGCT", 5), change);
	}

	@Test
	void mnvDeletesTheReferenceAndInsertsTheVariantSequence() {
		// MGI NC_000073.7:g.24600913_24600914delinsGT
		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.MNV, "AC", "GT", 24600913, 24600914);

		assertEquals(new SequenceChange("GT", 2, "AC", 2), change);
	}

	@Test
	void substitutionsAndPointMutationsInsertAndDeleteNothing() {
		assertEquals(NONE, VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.SUBSTITUTION, "A", "T", 1, 1));
		assertEquals(NONE, VariantSequenceChangeHelper.getSequenceChange(VariantSequenceChangeHelper.POINT_MUTATION, "T", "A", 75580974, 75580974));
	}

	@Test
	void missingOrUnknownTypeInsertsAndDeletesNothing() {
		assertEquals(NONE, VariantSequenceChangeHelper.getSequenceChange(null, "A", "T", 1, 1));
		assertEquals(NONE, VariantSequenceChangeHelper.getSequenceChange("SO:0000001", "A", "T", 1, 1));
	}
}
