-- SCRUM-6944: direct (LinkML) submission of nucleic-acid libraries (nucleic_acid_library_ingest_set) for FB, XB
-- and ZFIN. MGI follows once it is agreed which MGI probe sources are libraries.
--
-- The group is shared with the later nucleic-acid reagent loads (DNA clones, PCR products, oligos, sequence
-- records), which load after the libraries they name.
--
-- Affects every environment (alpha, beta, production): 1 bulkloadgroup row, 3 bulkload rows and 3 bulkmanualload
-- rows, so it runs instantly.
--
-- Nothing has to happen afterwards: the loads start STOPPED and run when a MOD submits a NUCLEIC_ACID_LIBRARY_<MOD>
-- file. No reindex is needed.
--
-- Guarded on NOT EXISTS so it is a no-op wherever a row already exists.

INSERT INTO bulkloadgroup (id, name)
	SELECT nextval('bulkloadgroup_seq'), 'Direct (LinkML) DQM Nucleic Acid Reagent Loads'
	WHERE NOT EXISTS (SELECT 1 FROM bulkloadgroup WHERE name = 'Direct (LinkML) DQM Nucleic Acid Reagent Loads');

INSERT INTO bulkload (id, backendbulkloadtype, name, bulkloadstatus, group_id)
	SELECT nextval('bulkload_seq'), 'NUCLEIC_ACID_LIBRARY', p.provider || ' Nucleic Acid Library Load', 'STOPPED', g.id
	FROM (VALUES ('FB'), ('XB'), ('ZFIN')) AS p(provider)
	CROSS JOIN bulkloadgroup g
	WHERE g.name = 'Direct (LinkML) DQM Nucleic Acid Reagent Loads'
	AND NOT EXISTS (SELECT 1 FROM bulkload existing WHERE existing.name = p.provider || ' Nucleic Acid Library Load');

INSERT INTO bulkmanualload (id, dataprovider)
	SELECT bl.id, p.provider
	FROM (VALUES ('FB'), ('XB'), ('ZFIN')) AS p(provider)
	JOIN bulkload bl ON bl.name = p.provider || ' Nucleic Acid Library Load'
	WHERE NOT EXISTS (SELECT 1 FROM bulkmanualload existing WHERE existing.id = bl.id);
