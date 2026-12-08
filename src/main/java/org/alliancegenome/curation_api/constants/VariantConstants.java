package org.alliancegenome.curation_api.constants;

/**
 * SO terms for the variant types a variant submission may have.
 */
public final class VariantConstants {
	private VariantConstants() {
		// Hidden from view, as it is a utility class
	}

	public static final String SUBSTITUTION = "SO:1000002";
	public static final String POINT_MUTATION = "SO:1000008";
	public static final String INSERTION = "SO:0000667";
	public static final String DELETION = "SO:0000159";
	public static final String MNV = "SO:0002007";
	public static final String DELINS = "SO:1000032";
}
