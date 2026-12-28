-- SCRUM-7161: the probe vocabulary terms that v0.56.0.18 held back until they were reviewed. Chris Grove
-- confirmed them on the ticket on 2026-12-21 and 2026-12-22.
--
-- Names come from the vocabulary proposals page (agr_mod_data_modeling
-- docs/nucleic-acid-reagent-review/vocabularies.md, 2026-10-30). The page gives no definitions for these
-- terms, so they are NULL, as in v0.56.0.18, except for "double stranded". Source spellings that differ from
-- a term's name are stored as synonyms, so that submitted values match.
--
-- "double stranded" was already added by hand on alpha. The guard skips it there and adds it everywhere else,
-- with the definition it has on alpha.
--
-- Affects every environment (alpha, beta, production): up to 17 terms and 10 synonyms, so it runs instantly.
-- Guarded on NOT EXISTS throughout, so it adds nothing where a row already exists.
--
-- Afterwards: reindex VocabularyTerm, because rows inserted by SQL are not indexed and the curation UI's
-- vocabulary term table reads the index. Loads look terms up in the database and need nothing.

-- ---------------------------------------------------------------------------------------------
-- Terms
-- ---------------------------------------------------------------------------------------------

INSERT INTO vocabularyterm (id, name, definition, vocabulary_id)
	SELECT nextval('vocabularyterm_seq'), t.term, t.definition, v.id
	FROM (VALUES
		('probe_strand_orientation', 'double stranded', 'Used by MGI to indicate that the probe preparation is double stranded'),

		('probe_label', 'Opal', NULL),
		('probe_label', 'alkaline phosphatase', NULL),
		('probe_label', 'horseradish peroxidase', NULL),
		('probe_label', 'beta-galactosidase', NULL),
		('probe_label', 'SYBR Green', NULL),
		('probe_label', 'EvaGreen', NULL),

		('probe_visualization_method', 'alkaline-phosphatase-based detection', NULL),
		('probe_visualization_method', 'horseradish-peroxidase-based detection', NULL),
		('probe_visualization_method', 'beta-galactosidase-based detection', NULL),
		('probe_visualization_method', 'ethidium-bromide-based detection', NULL),
		('probe_visualization_method', 'Cy2-based detection', NULL),
		('probe_visualization_method', 'Cy3-based detection', NULL),
		('probe_visualization_method', 'Cy5-based detection', NULL),
		('probe_visualization_method', 'fluorescein-based detection', NULL),
		('probe_visualization_method', 'rhodamine-based detection', NULL),

		('nucleic_acid_polymerase', 'reverse transcriptase', NULL)
	) AS t(vocab_label, term, definition)
	JOIN vocabulary v ON v.vocabularylabel = t.vocab_label
	WHERE NOT EXISTS (
		SELECT 1 FROM vocabularyterm existing
		WHERE existing.vocabulary_id = v.id AND existing.name = t.term);

-- ---------------------------------------------------------------------------------------------
-- Synonyms: source spellings
-- ---------------------------------------------------------------------------------------------

INSERT INTO vocabularyterm_synonyms (vocabularyterm_id, synonyms)
	SELECT vt.id, s.synonym
	FROM (VALUES
		('probe_label', 'SYBR Green', 'SYBR green'),
		('probe_visualization_method', 'alkaline-phosphatase-based detection', 'Alkaline phosphatase'),
		('probe_visualization_method', 'horseradish-peroxidase-based detection', 'Horseradish peroxidase'),
		('probe_visualization_method', 'beta-galactosidase-based detection', 'Beta-galactosidase'),
		('probe_visualization_method', 'ethidium-bromide-based detection', 'Ethidium bromide'),
		('probe_visualization_method', 'Cy2-based detection', 'Cy2'),
		('probe_visualization_method', 'Cy3-based detection', 'Cy3'),
		('probe_visualization_method', 'Cy5-based detection', 'Cy5'),
		('probe_visualization_method', 'fluorescein-based detection', 'Fluorescein'),
		('probe_visualization_method', 'rhodamine-based detection', 'Rhodamine')
	) AS s(vocab_label, term, synonym)
	JOIN vocabulary v ON v.vocabularylabel = s.vocab_label
	JOIN vocabularyterm vt ON vt.vocabulary_id = v.id AND vt.name = s.term
	WHERE NOT EXISTS (
		SELECT 1 FROM vocabularyterm_synonyms existing
		WHERE existing.vocabularyterm_id = vt.id AND existing.synonyms = s.synonym);
