-- SCRUM-6713: direct (LinkML) submission of sequence targeting reagents (str_ingest_set) for FB and ZFIN,
-- to replace the FMS SQTR load (backendbulkloadtype SEQUENCE_TARGETING_REAGENT).
--
-- Both loads clean up the provider's STRs, so only one may run per provider. The FMS SQTR loads stay
-- until the direct loads also carry the STR-gene associations (str_gene_association_ingest_set); a
-- later migration retires them then, as v0.56.0.5 did for HTP.
--
-- Guarded on NOT EXISTS so it is a no-op wherever a row already exists.

INSERT INTO bulkloadgroup (id, name)
	SELECT nextval('bulkloadgroup_seq'), 'Direct (LinkML) DQM Sequence Targeting Reagent Loads'
	WHERE NOT EXISTS (SELECT 1 FROM bulkloadgroup WHERE name = 'Direct (LinkML) DQM Sequence Targeting Reagent Loads');

-- Named "... Direct Load" so the NOT EXISTS guards, which match by name, can't hit the FMS loads.
INSERT INTO bulkload (id, backendbulkloadtype, name, bulkloadstatus, group_id)
	SELECT nextval('bulkload_seq'), 'STR', p.provider || ' Sequence Targeting Reagent Direct Load', 'STOPPED', g.id
	FROM (VALUES ('FB'), ('ZFIN')) AS p(provider)
	CROSS JOIN bulkloadgroup g
	WHERE g.name = 'Direct (LinkML) DQM Sequence Targeting Reagent Loads'
	AND NOT EXISTS (SELECT 1 FROM bulkload existing WHERE existing.name = p.provider || ' Sequence Targeting Reagent Direct Load');

INSERT INTO bulkmanualload (id, dataprovider)
	SELECT bl.id, p.provider
	FROM (VALUES ('FB'), ('ZFIN')) AS p(provider)
	JOIN bulkload bl ON bl.name = p.provider || ' Sequence Targeting Reagent Direct Load'
	WHERE NOT EXISTS (SELECT 1 FROM bulkmanualload existing WHERE existing.id = bl.id);

-- Note types an STR's note_dtos may use. FB submits "comment".
INSERT INTO vocabularytermset (id, name, vocabularylabel, vocabularytermsetvocabulary_id, vocabularytermsetdescription)
	SELECT nextval('vocabularytermset_seq'), 'Sequence Targeting Reagent Note Type', 'str_note_type', v.id, 'Note types applicable to sequence targeting reagents'
	FROM vocabulary v
	WHERE v.vocabularylabel = 'note_type'
	AND NOT EXISTS (SELECT 1 FROM vocabularytermset existing WHERE existing.vocabularylabel = 'str_note_type');

INSERT INTO vocabularytermset_vocabularyterm (vocabularytermsets_id, memberterms_id)
	SELECT vts.id, vt.id
	FROM (VALUES ('comment'), ('internal_note')) AS m(term_name)
	JOIN vocabularytermset vts ON vts.vocabularylabel = 'str_note_type'
	JOIN vocabulary v ON v.vocabularylabel = 'note_type'
	JOIN vocabularyterm vt ON vt.name = m.term_name AND vt.vocabulary_id = v.id
	WHERE NOT EXISTS (
		SELECT 1 FROM vocabularytermset_vocabularyterm existing
		WHERE existing.vocabularytermsets_id = vts.id AND existing.memberterms_id = vt.id);
