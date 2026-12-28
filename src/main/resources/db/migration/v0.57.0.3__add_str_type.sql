-- SCRUM-7174: STR Type, the Sequence Ontology term that classifies a sequence targeting reagent
-- (agr_curation_schema v2.23.1, slot str_type). Optional, so existing STRs start without one.
--
-- The direct STR load fills it from str_type_curie. SequenceTargetingReagent needs a reindex after
-- deployment, because the STR table sorts and filters on the new field.

ALTER TABLE sequencetargetingreagent ADD COLUMN strtype_id bigint;

ALTER TABLE sequencetargetingreagent
	ADD CONSTRAINT sequencetargetingreagent_strtype_id_fk
	FOREIGN KEY (strtype_id) REFERENCES ontologyterm (id);

CREATE INDEX sequencetargetingreagent_strtype_index ON sequencetargetingreagent USING btree (strtype_id);
