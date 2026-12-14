package org.alliancegenome.curation_api.constants;

import java.util.List;

/**
 * SO terms used for variants: the variant types a variant submission may have, and the gene localization
 * types worked out from a location's VEP consequences.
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

	// SCRUM-5755: gene localization types of a variant location
	public static final String EXON = "SO:0000147";
	public static final String INTRON = "SO:0000188";

	// SCRUM-5755: VEP consequences that put a location in an exon: these terms and their SO descendants
	public static final String EXON_VARIANT = "SO:0001791";
	public static final String EXONIC_SPLICE_REGION_VARIANT = "SO:0002084";
	public static final String TRANSCRIPT_ABLATION = "SO:0001893";
	public static final List<String> EXONIC_CONSEQUENCES = List.of(EXON_VARIANT, EXONIC_SPLICE_REGION_VARIANT, TRANSCRIPT_ABLATION);

	// SCRUM-5755: VEP consequences that put a location in an intron, unless another puts it in an exon:
	// these terms and their SO descendants
	public static final String INTRON_VARIANT = "SO:0001627";
	public static final String SPLICE_REGION_VARIANT = "SO:0001630";
	public static final String SPLICE_POLYPYRIMIDINE_TRACT_VARIANT = "SO:0002169";
	public static final List<String> INTRONIC_CONSEQUENCES = List.of(INTRON_VARIANT, SPLICE_REGION_VARIANT, SPLICE_POLYPYRIMIDINE_TRACT_VARIANT);
}
