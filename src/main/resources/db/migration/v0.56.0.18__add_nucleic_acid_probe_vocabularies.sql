-- SCRUM-7161: the controlled vocabularies of NucleicAcidProbePreparation (agr_curation_schema v2.23.0,
-- nucleicAcidReagent.yaml), part 2 of the nucleic-acid reagent vocabularies after SCRUM-6943 (v0.56.0.4).
-- The preparation load validates against them and the curation UI reads its dropdowns from them.
--
-- Terms come from the vocabulary proposals page (agr_mod_data_modeling
-- docs/nucleic-acid-reagent-review/vocabularies.md, 2026-10-30, sections "Strand orientation", "Probe label",
-- "Probe visualization method" and "Polymerase"). As in part 1, a definition is the meaning the page gives for
-- the term and is NULL where it gives none, and the ChEBI candidates are mapping proposals that are not stored.
-- Source spellings that differ from a term's name are stored as synonyms, so that submitted values match.
--
-- Vocabulary, and the slot it is for:
--   probe_strand_orientation: NucleicAcidProbePreparation.probe_strand_orientation
--   probe_label: NucleicAcidProbePreparation.probe_labels
--   probe_visualization_method: NucleicAcidProbePreparation.probe_visualization_methods
--   nucleic_acid_polymerase: NucleicAcidProbePreparation.probe_polymerase
--
-- Terms held back until they are reviewed, to be added by a later migration:
--   * probe_strand_orientation: "double stranded" describes strandedness, not orientation (question on the ticket).
--   * probe_label: alkaline phosphatase, horseradish peroxidase, beta-galactosidase, Opal, SYBR Green and
--     EvaGreen. The page asks whether these are attached labels or assay reagents and detection methods.
--   * probe_visualization_method: the reagent-specific "...-based detection" terms, which the page lists as
--     proposed descriptive terms with the condition "retain source specificity".
--   * nucleic_acid_polymerase: "reverse transcriptase", which the page says could be added for a source that
--     does not name the enzyme.
--
-- Affects every environment (alpha, beta, production): 4 vocabularies, 40 terms and 9 synonyms, so it runs
-- instantly. Guarded on NOT EXISTS throughout, so it adds nothing where a row already exists.
--
-- Afterwards: reindex VocabularyTerm, because rows inserted by SQL are not indexed and the curation UI's
-- vocabulary term table reads the index. Loads look terms up in the database and need nothing.

-- ---------------------------------------------------------------------------------------------
-- Vocabularies
-- ---------------------------------------------------------------------------------------------

INSERT INTO vocabulary (id, name, vocabularylabel, vocabularydescription)
	SELECT nextval('vocabulary_seq'), v.name, v.label, v.description
	FROM (VALUES
		('Probe Strand Orientation', 'probe_strand_orientation', 'Orientation of a nucleic-acid probe preparation relative to its target'),
		('Probe Label', 'probe_label', 'Labels attached to a nucleic-acid probe preparation'),
		('Probe Visualization Method', 'probe_visualization_method', 'Methods used to visualize a nucleic-acid probe preparation in its source assay'),
		('Nucleic Acid Polymerase', 'nucleic_acid_polymerase', 'Polymerases recorded for the preparation of a nucleic-acid probe')
	) AS v(name, label, description)
	WHERE NOT EXISTS (SELECT 1 FROM vocabulary existing WHERE existing.vocabularylabel = v.label);

-- ---------------------------------------------------------------------------------------------
-- Terms
-- ---------------------------------------------------------------------------------------------

INSERT INTO vocabularyterm (id, name, definition, vocabulary_id)
	SELECT nextval('vocabularyterm_seq'), t.term, t.definition, v.id
	FROM (VALUES
		('probe_strand_orientation', 'sense', 'Same orientation as the source''s named target. Not inferred from the genomic plus or minus strand'),
		('probe_strand_orientation', 'antisense', 'Opposite orientation to the source''s named target. Not inferred from the genomic plus or minus strand'),
		('probe_strand_orientation', 'not specified', NULL),
		('probe_strand_orientation', 'not applicable', NULL),

		('probe_label', 'digoxigenin', NULL),
		('probe_label', 'biotin', NULL),
		('probe_label', 'dinitrophenyl', NULL),
		('probe_label', 'phosphorus-32', NULL),
		('probe_label', 'phosphorus-33', NULL),
		('probe_label', 'sulfur-35', NULL),
		('probe_label', 'iodine-125', NULL),
		('probe_label', 'tritium', NULL),
		('probe_label', 'radioactivity', 'Isotope label whose isotope the source does not specify'),
		('probe_label', 'FAM', NULL),
		('probe_label', 'fluorescein', NULL),
		('probe_label', 'rhodamine', NULL),
		('probe_label', 'Texas Red', NULL),
		('probe_label', 'Cy2', NULL),
		('probe_label', 'Cy3', NULL),
		('probe_label', 'Cy5', NULL),
		('probe_label', 'Alexa Fluor 488', NULL),
		('probe_label', 'Alexa Fluor 546', NULL),
		('probe_label', 'Alexa Fluor 555', NULL),
		('probe_label', 'Alexa Fluor 594', NULL),
		('probe_label', 'Alexa Fluor 647', NULL),
		('probe_label', 'Alexa Fluor', 'Dye family, for a source that does not name the specific member'),
		('probe_label', 'cyanine dye', 'Dye family, for a source that does not name the specific member'),
		('probe_label', 'not specified', NULL),
		('probe_label', 'not applicable', NULL),
		('probe_label', 'other - see notes', 'Label given in the accompanying note'),

		('probe_visualization_method', 'autoradiography', NULL),
		('probe_visualization_method', 'phosphorimaging', NULL),
		('probe_visualization_method', 'fluorescence', NULL),
		('probe_visualization_method', 'chromogenic detection', NULL),
		('probe_visualization_method', 'not specified', NULL),
		('probe_visualization_method', 'not applicable', NULL),

		('nucleic_acid_polymerase', 'T3 RNA polymerase', NULL),
		('nucleic_acid_polymerase', 'T7 RNA polymerase', NULL),
		('nucleic_acid_polymerase', 'SP6 RNA polymerase', NULL),
		('nucleic_acid_polymerase', 'SuperScript II reverse transcriptase', NULL)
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
		('probe_label', 'digoxigenin', 'DIG'),
		('probe_label', 'phosphorus-32', 'P32'),
		('probe_label', 'phosphorus-33', 'P33'),
		('probe_label', 'sulfur-35', 'S35'),
		('probe_label', 'iodine-125', 'I125'),
		('probe_label', 'tritium', 'H3'),
		('probe_label', 'tritium', 'tritium (H3)'),
		('probe_visualization_method', 'chromogenic detection', 'Chromogenic'),
		('nucleic_acid_polymerase', 'SuperScript II reverse transcriptase', 'Super Script II reverse transcriptase')
	) AS s(vocab_label, term, synonym)
	JOIN vocabulary v ON v.vocabularylabel = s.vocab_label
	JOIN vocabularyterm vt ON vt.vocabulary_id = v.id AND vt.name = s.term
	WHERE NOT EXISTS (
		SELECT 1 FROM vocabularyterm_synonyms existing
		WHERE existing.vocabularyterm_id = vt.id AND existing.synonyms = s.synonym);
