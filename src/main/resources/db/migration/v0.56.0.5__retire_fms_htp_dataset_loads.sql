-- SCRUM-6981: retire the FMS HTPDATASET/HTPDATASAMPLE loads now that direct LinkML DQM submission
-- (SCRUM-6714/SCRUM-6715) has replaced them for all providers. Deletes the load, schedule and FMS
-- rows, their file history (39 rows in production) and exception history (1,731 rows in production),
-- and the groups that held them (captured by id, not name, since they've already been renamed once).
-- Mirrors v0.54.0.18__retire_resource_descriptor_load.sql's temp-table/FK-order approach, extended one
-- level deeper: BulkFMSLoad is joined inheritance two deep (bulkload -> bulkscheduledload ->
-- bulkfmsload), so both subtype tables need their own DELETE.

CREATE TEMPORARY TABLE fms_htp_loads AS
SELECT id FROM bulkload WHERE backendbulkloadtype IN ('HTPDATASET', 'HTPDATASAMPLE');

CREATE TEMPORARY TABLE fms_htp_groups AS
SELECT DISTINCT group_id AS id FROM bulkload WHERE id IN (SELECT id FROM fms_htp_loads) AND group_id IS NOT NULL;

-- These loads' files are their own: no other load's history references them (same reasoning as
-- v0.54.0.18's rd_files).
CREATE TEMPORARY TABLE fms_htp_files AS
SELECT DISTINCT bulkloadfile_id AS id FROM bulkloadfilehistory
WHERE bulkload_id IN (SELECT id FROM fms_htp_loads) AND bulkloadfile_id IS NOT NULL;

DELETE FROM bulkloadfileexception
WHERE bulkloadfilehistory_id IN (SELECT id FROM bulkloadfilehistory WHERE bulkload_id IN (SELECT id FROM fms_htp_loads));

DELETE FROM bulkloadfilehistory
WHERE bulkload_id IN (SELECT id FROM fms_htp_loads);

DELETE FROM bulkloadfile
WHERE id IN (SELECT id FROM fms_htp_files)
	AND id NOT IN (SELECT bulkloadfile_id FROM bulkloadfilehistory WHERE bulkloadfile_id IS NOT NULL);

-- No bulkload_dependencies rows exist for these load ids as of this migration's authoring, but this
-- is cheap and defensive, matching v0.54.0.18's own precedent.
DELETE FROM bulkload_dependencies
WHERE dependencies_id IN (SELECT id FROM fms_htp_loads) OR depends_id IN (SELECT id FROM fms_htp_loads);

DELETE FROM bulkfmsload WHERE id IN (SELECT id FROM fms_htp_loads);
DELETE FROM bulkscheduledload WHERE id IN (SELECT id FROM fms_htp_loads);
DELETE FROM bulkload WHERE id IN (SELECT id FROM fms_htp_loads);

-- The captured groups are now empty (their only loads were just deleted above) - remove them.
DELETE FROM bulkloadgroup
	WHERE id IN (SELECT id FROM fms_htp_groups)
	AND id NOT IN (SELECT DISTINCT group_id FROM bulkload WHERE group_id IS NOT NULL);

DROP TABLE fms_htp_files;
DROP TABLE fms_htp_loads;
DROP TABLE fms_htp_groups;

-- Drop "Direct" from the direct loads' own names - it was only there to distinguish them from the
-- now-deleted FMS loads of the same name.
UPDATE bulkload SET name = REPLACE(name, ' Annotation Direct Load', ' Annotation Load')
	WHERE backendbulkloadtype = 'HTP_EXPRESSION_DATASET_ANNOTATION';
UPDATE bulkload SET name = REPLACE(name, ' Annotation Direct Load', ' Annotation Load')
	WHERE backendbulkloadtype = 'HTP_EXPRESSION_DATASET_SAMPLE_ANNOTATION';
