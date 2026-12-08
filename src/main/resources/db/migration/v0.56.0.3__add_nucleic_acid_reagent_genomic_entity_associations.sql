-- SCRUM-6942: the nucleic-acid reagent model from agr_curation_schema v2.21.0 (PR #343), part 3 of 3.
--
-- NucleicAcidReagentGenomicEntityAssociation: a typed, evidenced link from a nucleic-acid record to a
-- GenomicEntity. Standalone with its own audit columns and sequence, as cassettegenomicentityassociation.
--
-- The LinkML subject (nucleic_acid_reagent_association_subject) ranges over SubmittedObject: a
-- NucleicAcidReagent, a PrimerPair or a NucleicAcidSequenceRecord. Those three have no common table,
-- so the subject is three nullable FK columns with a CHECK that exactly one is set.
--
-- Collection tables are named explicitly: the Hibernate defaults would start with the 42-character
-- entity name and run past PostgreSQL's 63-character identifier limit, which PostgreSQL truncates
-- silently and Hibernate's schema validation would then not find.
-- For the same reason, index and constraint names on the association and its reference table use
-- the prefix narge_ in place of the table name; the column part is kept in full.

CREATE TABLE nucleicacidreagentgenomicentityassociation (
	id bigint PRIMARY KEY,
	datecreated timestamp(6) with time zone,
	dateupdated timestamp(6) with time zone,
	dbdatecreated timestamp(6) with time zone,
	dbdateupdated timestamp(6) with time zone,
	internal boolean DEFAULT false NOT NULL,
	obsolete boolean DEFAULT false NOT NULL,
	createdby_id bigint,
	updatedby_id bigint,
	nucleicacidreagentsubject_id bigint,
	primerpairsubject_id bigint,
	sequencerecordsubject_id bigint,
	nucleicacidreagentgenomicentityassociationobject_id bigint NOT NULL,
	relation_id bigint,
	sourceassociationidentifier varchar(255),
	reagentassociationsourcerelation varchar(255),
	reagentassociationmethod_id bigint,
	reagentassociationmethodversion varchar(255),
	reagentassociationsourcerelease varchar(255),
	CONSTRAINT narge_one_subject_check CHECK (num_nonnulls(nucleicacidreagentsubject_id, primerpairsubject_id, sequencerecordsubject_id) = 1)
);

CREATE SEQUENCE nucleicacidreagentgenomicentityassociation_seq
	START WITH 1
	INCREMENT BY 50
	NO MINVALUE
	NO MAXVALUE
	CACHE 1;

ALTER TABLE nucleicacidreagentgenomicentityassociation ADD CONSTRAINT narge_nucleicacidreagentsubject_id_fk FOREIGN KEY (nucleicacidreagentsubject_id) REFERENCES nucleicacidreagent (id);
ALTER TABLE nucleicacidreagentgenomicentityassociation ADD CONSTRAINT narge_primerpairsubject_id_fk FOREIGN KEY (primerpairsubject_id) REFERENCES primerpair (id);
ALTER TABLE nucleicacidreagentgenomicentityassociation ADD CONSTRAINT narge_sequencerecordsubject_id_fk FOREIGN KEY (sequencerecordsubject_id) REFERENCES nucleicacidsequencerecord (id);
ALTER TABLE nucleicacidreagentgenomicentityassociation ADD CONSTRAINT narge_nucleicacidreagentgenomicentityassociationobject_id_fk FOREIGN KEY (nucleicacidreagentgenomicentityassociationobject_id) REFERENCES genomicentity (id);
ALTER TABLE nucleicacidreagentgenomicentityassociation ADD CONSTRAINT narge_relation_id_fk FOREIGN KEY (relation_id) REFERENCES vocabularyterm (id);
ALTER TABLE nucleicacidreagentgenomicentityassociation ADD CONSTRAINT narge_reagentassociationmethod_id_fk FOREIGN KEY (reagentassociationmethod_id) REFERENCES vocabularyterm (id);
ALTER TABLE nucleicacidreagentgenomicentityassociation ADD CONSTRAINT narge_createdby_id_fk FOREIGN KEY (createdby_id) REFERENCES person (id);
ALTER TABLE nucleicacidreagentgenomicentityassociation ADD CONSTRAINT narge_updatedby_id_fk FOREIGN KEY (updatedby_id) REFERENCES person (id);

CREATE INDEX narge_nucleicacidreagentsubject_index ON nucleicacidreagentgenomicentityassociation USING btree (nucleicacidreagentsubject_id);
CREATE INDEX narge_primerpairsubject_index ON nucleicacidreagentgenomicentityassociation USING btree (primerpairsubject_id);
CREATE INDEX narge_sequencerecordsubject_index ON nucleicacidreagentgenomicentityassociation USING btree (sequencerecordsubject_id);
CREATE INDEX narge_nucleicacidreagentgenomicentityassociationobject_index ON nucleicacidreagentgenomicentityassociation USING btree (nucleicacidreagentgenomicentityassociationobject_id);
CREATE INDEX narge_relation_index ON nucleicacidreagentgenomicentityassociation USING btree (relation_id);
CREATE INDEX narge_reagentassociationmethod_index ON nucleicacidreagentgenomicentityassociation USING btree (reagentassociationmethod_id);
CREATE INDEX narge_createdby_index ON nucleicacidreagentgenomicentityassociation USING btree (createdby_id);
CREATE INDEX narge_updatedby_index ON nucleicacidreagentgenomicentityassociation USING btree (updatedby_id);
CREATE INDEX narge_internal_index ON nucleicacidreagentgenomicentityassociation USING btree (internal);
CREATE INDEX narge_obsolete_index ON nucleicacidreagentgenomicentityassociation USING btree (obsolete);

-- evidence (EvidenceAssociation.evidence); the Hibernate default name, 52 characters.
CREATE TABLE nucleicacidreagentgenomicentityassociation_reference (
	association_id bigint NOT NULL,
	evidence_id bigint NOT NULL
);
ALTER TABLE nucleicacidreagentgenomicentityassociation_reference ADD CONSTRAINT narge_reference_association_id_fk FOREIGN KEY (association_id) REFERENCES nucleicacidreagentgenomicentityassociation (id);
ALTER TABLE nucleicacidreagentgenomicentityassociation_reference ADD CONSTRAINT narge_reference_evidence_id_fk FOREIGN KEY (evidence_id) REFERENCES reference (id);
CREATE INDEX idxl65soc1kxbc4f6u312fxcdrv8 ON nucleicacidreagentgenomicentityassociation_reference USING btree (association_id);
CREATE INDEX idxpm1d2d3g5oa5s2maax2gxl30x ON nucleicacidreagentgenomicentityassociation_reference USING btree (evidence_id);

CREATE TABLE narge_note (
	association_id bigint NOT NULL,
	relatednotes_id bigint NOT NULL
);
ALTER TABLE narge_note ADD CONSTRAINT narge_note_association_id_fk FOREIGN KEY (association_id) REFERENCES nucleicacidreagentgenomicentityassociation (id);
ALTER TABLE narge_note ADD CONSTRAINT narge_note_relatednotes_id_fk FOREIGN KEY (relatednotes_id) REFERENCES note (id);
CREATE INDEX narge_note_association_index ON narge_note USING btree (association_id);
ALTER TABLE narge_note ADD CONSTRAINT narge_note_relatednotes_id_uk UNIQUE (relatednotes_id);

CREATE TABLE narge_supportingsequenceidentifiers (
	association_id bigint NOT NULL,
	supportingsequenceidentifiers varchar(255)
);
ALTER TABLE narge_supportingsequenceidentifiers ADD CONSTRAINT narge_supportingsequenceidentifiers_association_id_fk FOREIGN KEY (association_id) REFERENCES nucleicacidreagentgenomicentityassociation (id);
CREATE INDEX narge_supportingsequenceidentifiers_association_index ON narge_supportingsequenceidentifiers USING btree (association_id);

CREATE TABLE narge_supportingtranscriptidentifiers (
	association_id bigint NOT NULL,
	supportingtranscriptidentifiers varchar(255)
);
ALTER TABLE narge_supportingtranscriptidentifiers ADD CONSTRAINT narge_supportingtranscriptidentifiers_association_id_fk FOREIGN KEY (association_id) REFERENCES nucleicacidreagentgenomicentityassociation (id);
CREATE INDEX narge_supportingtranscriptidentifiers_association_index ON narge_supportingtranscriptidentifiers USING btree (association_id);
