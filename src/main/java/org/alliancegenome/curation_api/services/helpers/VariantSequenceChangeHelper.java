package org.alliancegenome.curation_api.services.helpers;

import org.apache.commons.lang3.StringUtils;

/**
 * SCRUM-5755: the inserted and deleted sequences of a variant genomic location, derived from its variant type and
 * the reference and variant sequences as submitted.
 *
 * <p>FMS submissions give the padded base as a separate field, so the sequences are never padded: a deletion's
 * reference sequence is exactly the deleted bases and an insertion's variant sequence is exactly the inserted bases.
 * They are therefore used unchanged, even where they happen to start or end with the padded base.
 */
public final class VariantSequenceChangeHelper {

	public static final String SUBSTITUTION = "SO:1000002";
	public static final String POINT_MUTATION = "SO:1000008";
	public static final String INSERTION = "SO:0000667";
	public static final String DELETION = "SO:0000159";
	public static final String MNV = "SO:0002007";
	public static final String DELINS = "SO:1000032";

	public record SequenceChange(String insertedSequence, Integer numberAdditionalDnaBasePairs, String deletedSequence, Integer numberRemovedDnaBasePairs) {
	}

	private VariantSequenceChangeHelper() {
	}

	/**
	 * <ul>
	 * <li>Insertion: the variant sequence is inserted. An insertion with no variant sequence (e.g. of a transposon)
	 * leaves both inserted fields empty.</li>
	 * <li>Deletion: the reference sequence is deleted. With no reference sequence, the removed count comes from the
	 * coordinates (end - start + 1), as in the HGVS name.</li>
	 * <li>Delins and MNV: the reference sequence is deleted and the variant sequence inserted; a missing side stays
	 * empty.</li>
	 * <li>Substitution, point mutation and any other type: nothing is inserted or deleted.</li>
	 * </ul>
	 */
	public static SequenceChange getSequenceChange(String variantTypeCurie, String referenceSequence, String variantSequence, Integer start, Integer end) {
		String inserted = null;
		String deleted = null;
		Integer removedCount = null;

		if (variantTypeCurie == null) {
			return new SequenceChange(null, null, null, null);
		}
		switch (variantTypeCurie) {
			case INSERTION -> inserted = variantSequence;
			case DELETION -> {
				deleted = referenceSequence;
				if (StringUtils.isEmpty(deleted) && start != null && end != null && end >= start) {
					removedCount = end - start + 1;
				}
			}
			case DELINS, MNV -> {
				inserted = variantSequence;
				deleted = referenceSequence;
			}
			default -> {
				return new SequenceChange(null, null, null, null);
			}
		}

		inserted = StringUtils.trimToNull(inserted);
		deleted = StringUtils.trimToNull(deleted);
		if (deleted != null) {
			removedCount = deleted.length();
		}
		return new SequenceChange(inserted, inserted == null ? null : inserted.length(), deleted, removedCount);
	}
}
