-- SCRUM-6703: allows the note type "deprecation_reason" on sequence targeting reagents.
--
-- Deprecating an STR adds a note of this type to it. The set str_note_type, which v0.56.0.12 created without it, is what
-- a curator's save checks the STR's notes against, so every later save of a deprecated STR would be rejected.
-- v0.41.0.6 and v0.41.0.7 did the same for genes and alleles.
--
-- Affects every environment (alpha, beta, production): one row. It adds nothing where the term is already in the set.
--
-- Afterwards: reindex VocabularyTermSet and VocabularyTerm, which both index this link, because rows inserted by SQL
-- are not indexed and the curation UI's vocabulary tables read the index. Saves and the note type menu read the
-- database and need nothing.

INSERT INTO vocabularytermset_vocabularyterm (vocabularytermsets_id, memberterms_id)
	SELECT vts.id, vt.id
	FROM vocabularytermset vts
	JOIN vocabulary v ON v.vocabularylabel = 'note_type'
	JOIN vocabularyterm vt ON vt.vocabulary_id = v.id AND vt.name = 'deprecation_reason'
	WHERE vts.vocabularylabel = 'str_note_type'
	AND NOT EXISTS (
		SELECT 1 FROM vocabularytermset_vocabularyterm existing
		WHERE existing.vocabularytermsets_id = vts.id AND existing.memberterms_id = vt.id);
