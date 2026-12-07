-- SCRUM-7061: remove the "Direct (LinkML) DQM Full Ingest Loads" group that v0.54.0.9 added (SCRUM-6535),
-- with its ten FULL_INGEST manual loads. No MOD has used them: none of the loads has a file history row
-- in production or alpha, and none is scheduled or has dependencies. MODs submit through the per-type
-- Direct (LinkML) DQM groups instead.
--
-- v0.54.0.9 has already run everywhere, so it is left as is and this migration deletes its rows. The
-- history and dependency deletes find nothing in production; they are there for any environment where
-- one of these loads was run. Follows v0.56.0.5's temp-table/FK-order approach.

CREATE TEMPORARY TABLE full_ingest_loads AS
SELECT bl.id FROM bulkload bl
	JOIN bulkloadgroup g ON g.id = bl.group_id
	WHERE g.name = 'Direct (LinkML) DQM Full Ingest Loads' AND bl.backendbulkloadtype = 'FULL_INGEST';

CREATE TEMPORARY TABLE full_ingest_files AS
SELECT DISTINCT bulkloadfile_id AS id FROM bulkloadfilehistory
	WHERE bulkload_id IN (SELECT id FROM full_ingest_loads) AND bulkloadfile_id IS NOT NULL;

DELETE FROM bulkloadfileexception
	WHERE bulkloadfilehistory_id IN (SELECT id FROM bulkloadfilehistory WHERE bulkload_id IN (SELECT id FROM full_ingest_loads));

DELETE FROM bulkloadfilehistory WHERE bulkload_id IN (SELECT id FROM full_ingest_loads);

DELETE FROM bulkloadfile
	WHERE id IN (SELECT id FROM full_ingest_files)
	AND id NOT IN (SELECT bulkloadfile_id FROM bulkloadfilehistory WHERE bulkloadfile_id IS NOT NULL);

DELETE FROM bulkload_dependencies
	WHERE dependencies_id IN (SELECT id FROM full_ingest_loads) OR depends_id IN (SELECT id FROM full_ingest_loads);

DELETE FROM bulkmanualload WHERE id IN (SELECT id FROM full_ingest_loads);
DELETE FROM bulkload WHERE id IN (SELECT id FROM full_ingest_loads);

-- Only remove the group once it is empty.
DELETE FROM bulkloadgroup
	WHERE name = 'Direct (LinkML) DQM Full Ingest Loads'
	AND id NOT IN (SELECT DISTINCT group_id FROM bulkload WHERE group_id IS NOT NULL);

DROP TABLE full_ingest_files;
DROP TABLE full_ingest_loads;
