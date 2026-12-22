-- SCRUM-6718: direct (LinkML) submission of STR-gene associations (str_gene_association_ingest_set) for
-- FB and ZFIN, to replace the targetGeneIds pass of the FMS SQTR load.
--
-- Both loads clean up the provider's STR-gene associations, so only one may run per provider. The FMS
-- SQTR loads stay until the direct STR and STR gene association loads are validated; a later
-- migration retires them then, as v0.56.0.5 did for HTP.
--
-- The associations need their STR and gene in the database: run each provider's Gene and STR loads
-- first.
--
-- Guarded on NOT EXISTS so it is a no-op wherever a row already exists.

-- The relation term set, over the construct_relation term the FMS-loaded associations already use, so
-- they match the direct submission's and keep their ids.
INSERT INTO vocabularytermset (id, name, vocabularylabel, vocabularytermsetvocabulary_id, vocabularytermsetdescription)
	SELECT nextval('vocabularytermset_seq'), 'STR Gene Association Relation', 'str_gene_relation', v.id, 'Relations between a sequence targeting reagent and a gene it targets'
	FROM vocabulary v
	WHERE v.vocabularylabel = 'construct_relation'
	AND NOT EXISTS (SELECT 1 FROM vocabularytermset existing WHERE existing.vocabularylabel = 'str_gene_relation');

INSERT INTO vocabularytermset_vocabularyterm (vocabularytermsets_id, memberterms_id)
	SELECT vts.id, vt.id
	FROM vocabularytermset vts
	JOIN vocabulary v ON v.vocabularylabel = 'construct_relation'
	JOIN vocabularyterm vt ON vt.name = 'targets' AND vt.vocabulary_id = v.id
	WHERE vts.vocabularylabel = 'str_gene_relation'
	AND NOT EXISTS (
		SELECT 1 FROM vocabularytermset_vocabularyterm existing
		WHERE existing.vocabularytermsets_id = vts.id AND existing.memberterms_id = vt.id);

INSERT INTO bulkloadgroup (id, name)
	SELECT nextval('bulkloadgroup_seq'), 'Direct (LinkML) DQM STR Association Loads'
	WHERE NOT EXISTS (SELECT 1 FROM bulkloadgroup WHERE name = 'Direct (LinkML) DQM STR Association Loads');

INSERT INTO bulkload (id, backendbulkloadtype, name, bulkloadstatus, group_id)
	SELECT nextval('bulkload_seq'), 'STR_GENE_ASSOCIATION', p.provider || ' STR Gene Association Direct Load', 'STOPPED', g.id
	FROM (VALUES ('FB'), ('ZFIN')) AS p(provider)
	CROSS JOIN bulkloadgroup g
	WHERE g.name = 'Direct (LinkML) DQM STR Association Loads'
	AND NOT EXISTS (SELECT 1 FROM bulkload existing WHERE existing.name = p.provider || ' STR Gene Association Direct Load');

INSERT INTO bulkmanualload (id, dataprovider)
	SELECT bl.id, p.provider
	FROM (VALUES ('FB'), ('ZFIN')) AS p(provider)
	JOIN bulkload bl ON bl.name = p.provider || ' STR Gene Association Direct Load'
	WHERE NOT EXISTS (SELECT 1 FROM bulkmanualload existing WHERE existing.id = bl.id);
