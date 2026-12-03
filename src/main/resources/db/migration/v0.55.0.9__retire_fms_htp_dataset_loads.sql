-- SCRUM-6981: retire the FMS HTPDATASET/HTPDATASAMPLE loads now that direct LinkML DQM submission
-- (SCRUM-6714/SCRUM-6715) has replaced them. v0.55.0.8 already disabled the dataset-side nightly
-- schedule; this migration removes the rows themselves for both HTPDATASET and HTPDATASAMPLE
-- (superseding the still-unmerged disable-only migration that would otherwise have claimed this
-- version number for the sample side - deleting the bulkscheduledload row makes a separate
-- schedule-disable step for samples moot). Mirrors v0.54.0.18__retire_resource_descriptor_load.sql's
-- temp-table/FK-order approach, extended one level deeper: BulkFMSLoad is joined inheritance two
-- deep (bulkload -> bulkscheduledload -> bulkfmsload), so both subtype tables need their own DELETE,
-- where the resource descriptor case (BulkUrlLoad, one level) only needed one.
--
-- The two FMS-only groups ('HTP Expression Dataset Annotation Bulk Loads' and 'HTP Expression
-- Dataset Sample Annotation Bulk Loads', from v0.36.0.6/v0.37.0.59) never held anything but these
-- FMS loads - the direct loads added by v0.55.0.3/v0.55.0.5 live in their own separate groups. Once
-- the FMS load rows below are gone, both FMS groups are empty, so this deletes each one outright
-- (per the ticket's "remove the old groups if nothing else is left in them") and renames the
-- (now-sole) direct-load group into the vacated name - the delete must happen first, or the rename
-- would collide with the still-present original row of the same name.

CREATE TEMPORARY TABLE fms_htp_loads AS
SELECT id FROM bulkload WHERE backendbulkloadtype IN ('HTPDATASET', 'HTPDATASAMPLE');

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

DROP TABLE fms_htp_files;
DROP TABLE fms_htp_loads;

-- Both FMS groups are now empty (their only loads were just deleted above) - remove them outright,
-- then move the direct loads into the vacated names by renaming their own group (simpler than
-- repointing six bulkload rows' group_id and dropping the direct group instead).
DELETE FROM bulkloadgroup
	WHERE name = 'HTP Expression Dataset Annotation Bulk Loads'
	AND id NOT IN (SELECT DISTINCT group_id FROM bulkload WHERE group_id IS NOT NULL);
DELETE FROM bulkloadgroup
	WHERE name = 'HTP Expression Dataset Sample Annotation Bulk Loads'
	AND id NOT IN (SELECT DISTINCT group_id FROM bulkload WHERE group_id IS NOT NULL);

UPDATE bulkloadgroup SET name = 'HTP Expression Dataset Annotation Bulk Loads'
	WHERE name = 'Direct (LinkML) DQM HTP Expression Dataset Annotation Loads';
UPDATE bulkloadgroup SET name = 'HTP Expression Dataset Sample Annotation Bulk Loads'
	WHERE name = 'Direct (LinkML) DQM HTP Expression Dataset Sample Annotation Loads';

UPDATE bulkload SET name = REPLACE(name, ' Annotation Direct Load', ' Annotation Load')
	WHERE backendbulkloadtype = 'HTP_EXPRESSION_DATASET_ANNOTATION';
UPDATE bulkload SET name = REPLACE(name, ' Annotation Direct Load', ' Annotation Load')
	WHERE backendbulkloadtype = 'HTP_EXPRESSION_DATASET_SAMPLE_ANNOTATION';
