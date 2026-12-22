-- SCRUM-6943: add does_not_contain_gene to the Nucleic Acid Reagent Genomic Entity Association Relation
-- vocabulary (v0.56.0.4), as asked for in curator review.
--
-- The definition comes from the agr_curation_schema nucleic-acid reagent proposal
-- (docs/nucleic-acid-reagents-proposal.md). contains_gene and does_not_contain_gene may both be
-- asserted for the same clone and gene; neither alone asserts whole-gene inclusion or exclusion.
--
-- Guarded on NOT EXISTS.

INSERT INTO vocabularyterm (id, name, definition, vocabulary_id)
	SELECT nextval('vocabularyterm_seq'), 'does_not_contain_gene', 'At least part of the gene is absent from the clone', v.id
	FROM vocabulary v
	WHERE v.vocabularylabel = 'nucleic_acid_reagent_genomic_entity_association_relation'
	AND NOT EXISTS (
		SELECT 1 FROM vocabularyterm existing
		WHERE existing.vocabulary_id = v.id AND existing.name = 'does_not_contain_gene');
