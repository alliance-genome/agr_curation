-- SCRUM-5755: the FMS VARIATION load now puts a variant's submitted consequence in the location's curated
-- consequence, not its consequence (agreed with the Variants curators). The consequence is kept for one derived from
-- VEP.
--
-- Until now only that load has set a location's consequence, so every consequence already stored is a submitted one:
-- move it. Production and beta have none; alpha has the MGI and WB loads run with the earlier code.
UPDATE curatedvariantgenomiclocation
	SET curatedconsequence_id = consequence_id,
		consequence_id = NULL
	WHERE consequence_id IS NOT NULL
		AND curatedconsequence_id IS NULL;
