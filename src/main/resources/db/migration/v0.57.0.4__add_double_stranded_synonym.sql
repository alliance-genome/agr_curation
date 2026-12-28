-- SCRUM-7161: the source spelling "Double stranded" as a synonym of the Probe Strand Orientation term
-- "double stranded", which v0.57.0.2 added without it.
--
-- MGI's source value is capitalized and the term lookup is case-sensitive, so it would not match the term's
-- name. Synonyms are matched too, as for the source spellings in v0.57.0.2.
--
-- Affects every environment (alpha, beta, production): one row. It adds nothing where the synonym already exists.
--
-- Afterwards: reindex VocabularyTerm, because rows inserted by SQL are not indexed and the curation UI's
-- vocabulary term table reads the index. Loads look terms up in the database and need nothing.

INSERT INTO vocabularyterm_synonyms (vocabularyterm_id, synonyms)
	SELECT vt.id, 'Double stranded'
	FROM vocabularyterm vt
	JOIN vocabulary v ON v.id = vt.vocabulary_id
	WHERE v.vocabularylabel = 'probe_strand_orientation'
		AND vt.name = 'double stranded'
		AND NOT EXISTS (
			SELECT 1 FROM vocabularyterm_synonyms existing
			WHERE existing.vocabularyterm_id = vt.id AND existing.synonyms = 'Double stranded');
