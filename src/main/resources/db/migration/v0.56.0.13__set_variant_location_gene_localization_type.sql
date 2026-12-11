-- SCRUM-5755: set each variant location's gene localization type from the VEP consequence terms of all its
-- transcripts. The VEP transcript load does the same after every load
-- (CuratedVariantGenomicLocationAssociationDAO.updateGeneLocalizationTypes); keep the two in step.
--   exon (SO:0000147): any coding, UTR or non-coding exon term, or transcript_ablation
--   intron (SO:0000188): otherwise, intron_variant or a splice-site term
--   intergenic_region (SO:0000605): every term is intergenic_variant
--   none: anything else, and locations without VEP results
-- Locations aren't in the search index, so no reindex is needed.
WITH computed AS (
	SELECT p.variantgenomiclocation_id AS location_id,
		CASE
			WHEN bool_or(t.name IN ('missense_variant', 'synonymous_variant', 'stop_gained', 'stop_lost',
				'stop_retained_variant', 'start_lost', 'start_retained_variant', 'frameshift_variant',
				'inframe_deletion', 'inframe_insertion', 'coding_sequence_variant', 'protein_altering_variant',
				'incomplete_terminal_codon_variant', '5_prime_UTR_variant', '3_prime_UTR_variant',
				'non_coding_transcript_exon_variant', 'transcript_ablation')) THEN 'SO:0000147'
			WHEN bool_or(t.name IN ('intron_variant', 'splice_donor_variant', 'splice_acceptor_variant',
				'splice_donor_5th_base_variant', 'splice_donor_region_variant',
				'splice_polypyrimidine_tract_variant', 'splice_region_variant')) THEN 'SO:0000188'
			WHEN bool_and(t.name = 'intergenic_variant') THEN 'SO:0000605'
		END AS localization_curie
	FROM predictedvariantconsequence p
	JOIN predictedvariantconsequence_ontologyterm pt ON pt.predictedvariantconsequence_id = p.id
	JOIN ontologyterm t ON t.id = pt.vepconsequences_id
	WHERE p.obsolete = false
	GROUP BY p.variantgenomiclocation_id
),
target AS (
	SELECT l.id, so.id AS localization_id
	FROM curatedvariantgenomiclocation l
	LEFT JOIN computed c ON c.location_id = l.id
	LEFT JOIN ontologyterm so ON so.curie = c.localization_curie AND so.ontologytermtype = 'SOTerm'
)
UPDATE curatedvariantgenomiclocation l
	SET genelocalizationtype_id = target.localization_id
	FROM target
	WHERE target.id = l.id
		AND l.genelocalizationtype_id IS DISTINCT FROM target.localization_id;
