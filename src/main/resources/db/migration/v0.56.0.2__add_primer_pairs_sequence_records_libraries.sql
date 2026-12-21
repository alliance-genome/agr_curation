-- SCRUM-6942: the nucleic-acid reagent model from agr_curation_schema v2.21.0 (PR #343), part 2 of 3.
--
-- PrimerPair, NucleicAcidSequenceRecord and NucleicAcidLibrary are SubmittedObjects, not Reagents:
-- a primer pair is a definition, not a material; a sequence record asserts no cloned material; a
-- library is a collection. Each is its own root table with the SubmittedObject columns, audit
-- columns and sequence, as geneexpressionexperiment is. Other rows point at them (pcr_primer_pair,
-- reagent_primer_pairs, source_library, the association subject), so they need tables even though
-- loading them is left to the DNA Clone, PCR Product and Oligo tickets.
--
-- NucleicAcidSource and ReagentSequence are inline value objects that belong either to a
-- NucleicAcidReagent or to a NucleicAcidSequenceRecord. Those two have no common table, so each row
-- carries two nullable owner columns and a CHECK that exactly one is set.

-- ---------------------------------------------------------------------------------------------
-- PrimerPair
-- ---------------------------------------------------------------------------------------------

CREATE TABLE primerpair (
	id bigint PRIMARY KEY,
	datecreated timestamp(6) with time zone,
	dateupdated timestamp(6) with time zone,
	dbdatecreated timestamp(6) with time zone,
	dbdateupdated timestamp(6) with time zone,
	internal boolean DEFAULT false NOT NULL,
	obsolete boolean DEFAULT false NOT NULL,
	createdby_id bigint,
	updatedby_id bigint,
	curie varchar(255),
	primaryexternalid varchar(255),
	modinternalid varchar(255),
	dataprovider_id bigint,
	dataprovidercrossreference_id bigint,
	name text,
	taxon_id bigint,
	forwardoligo_id bigint,
	reverseoligo_id bigint,
	forwardprimersequence text,
	reverseprimersequence text,
	primerpairtemplatedescription text
);

CREATE SEQUENCE primerpair_seq
	START WITH 1
	INCREMENT BY 50
	NO MINVALUE
	NO MAXVALUE
	CACHE 1;

ALTER TABLE primerpair ADD CONSTRAINT primerpair_createdby_id_fk FOREIGN KEY (createdby_id) REFERENCES person (id);
ALTER TABLE primerpair ADD CONSTRAINT primerpair_updatedby_id_fk FOREIGN KEY (updatedby_id) REFERENCES person (id);
ALTER TABLE primerpair ADD CONSTRAINT primerpair_dataprovider_id_fk FOREIGN KEY (dataprovider_id) REFERENCES organization (id);
ALTER TABLE primerpair ADD CONSTRAINT primerpair_dataprovidercrossreference_id_fk FOREIGN KEY (dataprovidercrossreference_id) REFERENCES crossreference (id);
ALTER TABLE primerpair ADD CONSTRAINT primerpair_taxon_id_fk FOREIGN KEY (taxon_id) REFERENCES ontologyterm (id);
ALTER TABLE primerpair ADD CONSTRAINT primerpair_forwardoligo_id_fk FOREIGN KEY (forwardoligo_id) REFERENCES oligo (id);
ALTER TABLE primerpair ADD CONSTRAINT primerpair_reverseoligo_id_fk FOREIGN KEY (reverseoligo_id) REFERENCES oligo (id);

CREATE INDEX primerpair_curie_index ON primerpair USING btree (curie);
ALTER TABLE primerpair ADD CONSTRAINT primerpair_primaryexternalid_uk UNIQUE (primaryexternalid);
CREATE INDEX primerpair_modinternalid_index ON primerpair USING btree (modinternalid);
CREATE INDEX primerpair_dataprovider_index ON primerpair USING btree (dataprovider_id);
CREATE INDEX primerpair_dataprovidercrossreference_index ON primerpair USING btree (dataprovidercrossreference_id);
CREATE INDEX primerpair_createdby_index ON primerpair USING btree (createdby_id);
CREATE INDEX primerpair_updatedby_index ON primerpair USING btree (updatedby_id);
CREATE INDEX primerpair_internal_index ON primerpair USING btree (internal);
CREATE INDEX primerpair_obsolete_index ON primerpair USING btree (obsolete);
CREATE INDEX primerpair_name_index ON primerpair USING btree (name);
CREATE INDEX primerpair_taxon_index ON primerpair USING btree (taxon_id);
CREATE INDEX primerpair_forwardoligo_index ON primerpair USING btree (forwardoligo_id);
CREATE INDEX primerpair_reverseoligo_index ON primerpair USING btree (reverseoligo_id);

CREATE TABLE primerpair_note (
	submittedobject_id bigint NOT NULL,
	relatednotes_id bigint NOT NULL
);
ALTER TABLE primerpair_note ADD CONSTRAINT primerpair_note_submittedobject_id_fk FOREIGN KEY (submittedobject_id) REFERENCES primerpair (id);
ALTER TABLE primerpair_note ADD CONSTRAINT primerpair_note_relatednotes_id_fk FOREIGN KEY (relatednotes_id) REFERENCES note (id);
ALTER TABLE primerpair_note ADD CONSTRAINT primerpair_note_relatednotes_id_uk UNIQUE (relatednotes_id);
CREATE INDEX idxky93y2r33ncw86fqhm4cv4qki ON primerpair_note USING btree (submittedobject_id);

CREATE TABLE primerpair_reference (
	primerpair_id bigint NOT NULL,
	references_id bigint NOT NULL
);
ALTER TABLE primerpair_reference ADD CONSTRAINT primerpair_reference_primerpair_id_fk FOREIGN KEY (primerpair_id) REFERENCES primerpair (id);
ALTER TABLE primerpair_reference ADD CONSTRAINT primerpair_reference_references_id_fk FOREIGN KEY (references_id) REFERENCES reference (id);
CREATE INDEX primerpair_reference_primerpair_index ON primerpair_reference USING btree (primerpair_id);
CREATE INDEX primerpair_reference_references_index ON primerpair_reference USING btree (references_id);

CREATE TABLE primerpair_crossreference (
	primerpair_id bigint NOT NULL,
	crossreferences_id bigint NOT NULL
);
ALTER TABLE primerpair_crossreference ADD CONSTRAINT primerpair_crossreference_primerpair_id_fk FOREIGN KEY (primerpair_id) REFERENCES primerpair (id);
ALTER TABLE primerpair_crossreference ADD CONSTRAINT primerpair_crossreference_crossreferences_id_fk FOREIGN KEY (crossreferences_id) REFERENCES crossreference (id);
CREATE INDEX primerpair_crossreference_primerpair_index ON primerpair_crossreference USING btree (primerpair_id);
CREATE INDEX primerpair_crossreference_crossreferences_index ON primerpair_crossreference USING btree (crossreferences_id);

-- The PCR product's primer pair, deferred from v0.56.0.1 until primerpair existed.
ALTER TABLE pcrproduct ADD CONSTRAINT pcrproduct_pcrprimerpair_id_fk FOREIGN KEY (pcrprimerpair_id) REFERENCES primerpair (id);

-- reagent_primer_pairs: primer pairs used in preparing or using any nucleic-acid reagent.
CREATE TABLE nucleicacidreagent_primerpair (
	nucleicacidreagent_id bigint NOT NULL,
	reagentprimerpairs_id bigint NOT NULL
);
ALTER TABLE nucleicacidreagent_primerpair ADD CONSTRAINT nucleicacidreagent_primerpair_nucleicacidreagent_id_fk FOREIGN KEY (nucleicacidreagent_id) REFERENCES nucleicacidreagent (id);
ALTER TABLE nucleicacidreagent_primerpair ADD CONSTRAINT nucleicacidreagent_primerpair_reagentprimerpairs_id_fk FOREIGN KEY (reagentprimerpairs_id) REFERENCES primerpair (id);
CREATE INDEX nucleicacidreagent_primerpair_nucleicacidreagent_index ON nucleicacidreagent_primerpair USING btree (nucleicacidreagent_id);
CREATE INDEX nucleicacidreagent_primerpair_reagentprimerpairs_index ON nucleicacidreagent_primerpair USING btree (reagentprimerpairs_id);

-- ---------------------------------------------------------------------------------------------
-- NucleicAcidSequenceRecord
-- ---------------------------------------------------------------------------------------------

CREATE TABLE nucleicacidsequencerecord (
	id bigint PRIMARY KEY,
	datecreated timestamp(6) with time zone,
	dateupdated timestamp(6) with time zone,
	dbdatecreated timestamp(6) with time zone,
	dbdateupdated timestamp(6) with time zone,
	internal boolean DEFAULT false NOT NULL,
	obsolete boolean DEFAULT false NOT NULL,
	createdby_id bigint,
	updatedby_id bigint,
	curie varchar(255),
	primaryexternalid varchar(255),
	modinternalid varchar(255),
	dataprovider_id bigint,
	dataprovidercrossreference_id bigint,
	name text,
	taxon_id bigint,
	sequencerecordtype_id bigint
);

CREATE SEQUENCE nucleicacidsequencerecord_seq
	START WITH 1
	INCREMENT BY 50
	NO MINVALUE
	NO MAXVALUE
	CACHE 1;

ALTER TABLE nucleicacidsequencerecord ADD CONSTRAINT nucleicacidsequencerecord_createdby_id_fk FOREIGN KEY (createdby_id) REFERENCES person (id);
ALTER TABLE nucleicacidsequencerecord ADD CONSTRAINT nucleicacidsequencerecord_updatedby_id_fk FOREIGN KEY (updatedby_id) REFERENCES person (id);
ALTER TABLE nucleicacidsequencerecord ADD CONSTRAINT nucleicacidsequencerecord_dataprovider_id_fk FOREIGN KEY (dataprovider_id) REFERENCES organization (id);
ALTER TABLE nucleicacidsequencerecord ADD CONSTRAINT nucleicacidsequencerecord_dataprovidercrossreference_id_fk FOREIGN KEY (dataprovidercrossreference_id) REFERENCES crossreference (id);
ALTER TABLE nucleicacidsequencerecord ADD CONSTRAINT nucleicacidsequencerecord_taxon_id_fk FOREIGN KEY (taxon_id) REFERENCES ontologyterm (id);
ALTER TABLE nucleicacidsequencerecord ADD CONSTRAINT nucleicacidsequencerecord_sequencerecordtype_id_fk FOREIGN KEY (sequencerecordtype_id) REFERENCES vocabularyterm (id);

CREATE INDEX nucleicacidsequencerecord_curie_index ON nucleicacidsequencerecord USING btree (curie);
ALTER TABLE nucleicacidsequencerecord ADD CONSTRAINT nucleicacidsequencerecord_primaryexternalid_uk UNIQUE (primaryexternalid);
CREATE INDEX nucleicacidsequencerecord_modinternalid_index ON nucleicacidsequencerecord USING btree (modinternalid);
CREATE INDEX nucleicacidsequencerecord_dataprovider_index ON nucleicacidsequencerecord USING btree (dataprovider_id);
CREATE INDEX nucleicacidsequencerecord_dataprovidercrossreference_index ON nucleicacidsequencerecord USING btree (dataprovidercrossreference_id);
CREATE INDEX nucleicacidsequencerecord_createdby_index ON nucleicacidsequencerecord USING btree (createdby_id);
CREATE INDEX nucleicacidsequencerecord_updatedby_index ON nucleicacidsequencerecord USING btree (updatedby_id);
CREATE INDEX nucleicacidsequencerecord_internal_index ON nucleicacidsequencerecord USING btree (internal);
CREATE INDEX nucleicacidsequencerecord_obsolete_index ON nucleicacidsequencerecord USING btree (obsolete);
CREATE INDEX nucleicacidsequencerecord_name_index ON nucleicacidsequencerecord USING btree (name);
CREATE INDEX nucleicacidsequencerecord_taxon_index ON nucleicacidsequencerecord USING btree (taxon_id);
CREATE INDEX nucleicacidsequencerecord_sequencerecordtype_index ON nucleicacidsequencerecord USING btree (sequencerecordtype_id);

CREATE TABLE nucleicacidsequencerecord_note (
	submittedobject_id bigint NOT NULL,
	relatednotes_id bigint NOT NULL
);
ALTER TABLE nucleicacidsequencerecord_note ADD CONSTRAINT nucleicacidsequencerecord_note_submittedobject_id_fk FOREIGN KEY (submittedobject_id) REFERENCES nucleicacidsequencerecord (id);
ALTER TABLE nucleicacidsequencerecord_note ADD CONSTRAINT nucleicacidsequencerecord_note_relatednotes_id_fk FOREIGN KEY (relatednotes_id) REFERENCES note (id);
ALTER TABLE nucleicacidsequencerecord_note ADD CONSTRAINT nucleicacidsequencerecord_note_relatednotes_id_uk UNIQUE (relatednotes_id);
CREATE INDEX idxpx2jif2vf08xxt1flv3cfd9xu ON nucleicacidsequencerecord_note USING btree (submittedobject_id);

-- Index and constraint names on nucleicacidsequencerecord_reference and _crossreference use the prefix
-- nasequencerecord_ in place of the table name, as the full names pass PostgreSQL's 63-character limit.
CREATE TABLE nucleicacidsequencerecord_reference (
	nucleicacidsequencerecord_id bigint NOT NULL,
	references_id bigint NOT NULL
);
ALTER TABLE nucleicacidsequencerecord_reference ADD CONSTRAINT nasequencerecord_reference_nucleicacidsequencerecord_id_fk FOREIGN KEY (nucleicacidsequencerecord_id) REFERENCES nucleicacidsequencerecord (id);
ALTER TABLE nucleicacidsequencerecord_reference ADD CONSTRAINT nasequencerecord_reference_references_id_fk FOREIGN KEY (references_id) REFERENCES reference (id);
CREATE INDEX nasequencerecord_reference_nucleicacidsequencerecord_index ON nucleicacidsequencerecord_reference USING btree (nucleicacidsequencerecord_id);
CREATE INDEX nasequencerecord_reference_references_index ON nucleicacidsequencerecord_reference USING btree (references_id);

CREATE TABLE nucleicacidsequencerecord_crossreference (
	nucleicacidsequencerecord_id bigint NOT NULL,
	crossreferences_id bigint NOT NULL
);
ALTER TABLE nucleicacidsequencerecord_crossreference ADD CONSTRAINT nasequencerecord_crossreference_nucleicacidsequencerecord_id_fk FOREIGN KEY (nucleicacidsequencerecord_id) REFERENCES nucleicacidsequencerecord (id);
ALTER TABLE nucleicacidsequencerecord_crossreference ADD CONSTRAINT nasequencerecord_crossreference_crossreferences_id_fk FOREIGN KEY (crossreferences_id) REFERENCES crossreference (id);
CREATE INDEX nasequencerecord_crossreference_nucleicacidsequencerecord_index ON nucleicacidsequencerecord_crossreference USING btree (nucleicacidsequencerecord_id);
CREATE INDEX nasequencerecord_crossreference_crossreferences_index ON nucleicacidsequencerecord_crossreference USING btree (crossreferences_id);

-- ---------------------------------------------------------------------------------------------
-- NucleicAcidLibrary
-- ---------------------------------------------------------------------------------------------

CREATE TABLE nucleicacidlibrary (
	id bigint PRIMARY KEY,
	datecreated timestamp(6) with time zone,
	dateupdated timestamp(6) with time zone,
	dbdatecreated timestamp(6) with time zone,
	dbdateupdated timestamp(6) with time zone,
	internal boolean DEFAULT false NOT NULL,
	obsolete boolean DEFAULT false NOT NULL,
	createdby_id bigint,
	updatedby_id bigint,
	curie varchar(255),
	primaryexternalid varchar(255),
	modinternalid varchar(255),
	dataprovider_id bigint,
	dataprovidercrossreference_id bigint,
	name text,
	taxon_id bigint,
	sourcelibrarytype_id bigint,
	sourcevector_id bigint,
	sourcevectorname varchar(255),
	sourcevectortype_id bigint,
	sourcetissue_id bigint,
	sourcestage_id bigint,
	sourcetissuefreetext text,
	sourcestagefreetext text,
	sourceage varchar(255),
	sourcegeneticbackground_id bigint
);

CREATE SEQUENCE nucleicacidlibrary_seq
	START WITH 1
	INCREMENT BY 50
	NO MINVALUE
	NO MAXVALUE
	CACHE 1;

ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_createdby_id_fk FOREIGN KEY (createdby_id) REFERENCES person (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_updatedby_id_fk FOREIGN KEY (updatedby_id) REFERENCES person (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_dataprovider_id_fk FOREIGN KEY (dataprovider_id) REFERENCES organization (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_dataprovidercrossreference_id_fk FOREIGN KEY (dataprovidercrossreference_id) REFERENCES crossreference (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_taxon_id_fk FOREIGN KEY (taxon_id) REFERENCES ontologyterm (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_sourcelibrarytype_id_fk FOREIGN KEY (sourcelibrarytype_id) REFERENCES vocabularyterm (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_sourcevector_id_fk FOREIGN KEY (sourcevector_id) REFERENCES construct (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_sourcevectortype_id_fk FOREIGN KEY (sourcevectortype_id) REFERENCES vocabularyterm (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_sourcetissue_id_fk FOREIGN KEY (sourcetissue_id) REFERENCES ontologyterm (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_sourcestage_id_fk FOREIGN KEY (sourcestage_id) REFERENCES ontologyterm (id);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_sourcegeneticbackground_id_fk FOREIGN KEY (sourcegeneticbackground_id) REFERENCES affectedgenomicmodel (id);

CREATE INDEX nucleicacidlibrary_curie_index ON nucleicacidlibrary USING btree (curie);
ALTER TABLE nucleicacidlibrary ADD CONSTRAINT nucleicacidlibrary_primaryexternalid_uk UNIQUE (primaryexternalid);
CREATE INDEX nucleicacidlibrary_modinternalid_index ON nucleicacidlibrary USING btree (modinternalid);
CREATE INDEX nucleicacidlibrary_dataprovider_index ON nucleicacidlibrary USING btree (dataprovider_id);
CREATE INDEX nucleicacidlibrary_dataprovidercrossreference_index ON nucleicacidlibrary USING btree (dataprovidercrossreference_id);
CREATE INDEX nucleicacidlibrary_createdby_index ON nucleicacidlibrary USING btree (createdby_id);
CREATE INDEX nucleicacidlibrary_updatedby_index ON nucleicacidlibrary USING btree (updatedby_id);
CREATE INDEX nucleicacidlibrary_internal_index ON nucleicacidlibrary USING btree (internal);
CREATE INDEX nucleicacidlibrary_obsolete_index ON nucleicacidlibrary USING btree (obsolete);
CREATE INDEX nucleicacidlibrary_name_index ON nucleicacidlibrary USING btree (name);
CREATE INDEX nucleicacidlibrary_taxon_index ON nucleicacidlibrary USING btree (taxon_id);
CREATE INDEX nucleicacidlibrary_sourcelibrarytype_index ON nucleicacidlibrary USING btree (sourcelibrarytype_id);
CREATE INDEX nucleicacidlibrary_sourcevector_index ON nucleicacidlibrary USING btree (sourcevector_id);
CREATE INDEX nucleicacidlibrary_sourcevectortype_index ON nucleicacidlibrary USING btree (sourcevectortype_id);
CREATE INDEX nucleicacidlibrary_sourcetissue_index ON nucleicacidlibrary USING btree (sourcetissue_id);
CREATE INDEX nucleicacidlibrary_sourcestage_index ON nucleicacidlibrary USING btree (sourcestage_id);
CREATE INDEX nucleicacidlibrary_sourcegeneticbackground_index ON nucleicacidlibrary USING btree (sourcegeneticbackground_id);

CREATE TABLE nucleicacidlibrary_note (
	submittedobject_id bigint NOT NULL,
	relatednotes_id bigint NOT NULL
);
ALTER TABLE nucleicacidlibrary_note ADD CONSTRAINT nucleicacidlibrary_note_submittedobject_id_fk FOREIGN KEY (submittedobject_id) REFERENCES nucleicacidlibrary (id);
ALTER TABLE nucleicacidlibrary_note ADD CONSTRAINT nucleicacidlibrary_note_relatednotes_id_fk FOREIGN KEY (relatednotes_id) REFERENCES note (id);
ALTER TABLE nucleicacidlibrary_note ADD CONSTRAINT nucleicacidlibrary_note_relatednotes_id_uk UNIQUE (relatednotes_id);
CREATE INDEX idx8mnm19f26n8mp6qf7wyfiq4gw ON nucleicacidlibrary_note USING btree (submittedobject_id);

CREATE TABLE nucleicacidlibrary_reference (
	nucleicacidlibrary_id bigint NOT NULL,
	references_id bigint NOT NULL
);
ALTER TABLE nucleicacidlibrary_reference ADD CONSTRAINT nucleicacidlibrary_reference_nucleicacidlibrary_id_fk FOREIGN KEY (nucleicacidlibrary_id) REFERENCES nucleicacidlibrary (id);
ALTER TABLE nucleicacidlibrary_reference ADD CONSTRAINT nucleicacidlibrary_reference_references_id_fk FOREIGN KEY (references_id) REFERENCES reference (id);
CREATE INDEX nucleicacidlibrary_reference_nucleicacidlibrary_index ON nucleicacidlibrary_reference USING btree (nucleicacidlibrary_id);
CREATE INDEX nucleicacidlibrary_reference_references_index ON nucleicacidlibrary_reference USING btree (references_id);

CREATE TABLE nucleicacidlibrary_crossreference (
	nucleicacidlibrary_id bigint NOT NULL,
	crossreferences_id bigint NOT NULL
);
ALTER TABLE nucleicacidlibrary_crossreference ADD CONSTRAINT nucleicacidlibrary_crossreference_nucleicacidlibrary_id_fk FOREIGN KEY (nucleicacidlibrary_id) REFERENCES nucleicacidlibrary (id);
ALTER TABLE nucleicacidlibrary_crossreference ADD CONSTRAINT nucleicacidlibrary_crossreference_crossreferences_id_fk FOREIGN KEY (crossreferences_id) REFERENCES crossreference (id);
CREATE INDEX nucleicacidlibrary_crossreference_nucleicacidlibrary_index ON nucleicacidlibrary_crossreference USING btree (nucleicacidlibrary_id);
CREATE INDEX nucleicacidlibrary_crossreference_crossreferences_index ON nucleicacidlibrary_crossreference USING btree (crossreferences_id);

CREATE TABLE nucleicacidlibrary_sourcecloningsites (
	nucleicacidlibrary_id bigint NOT NULL,
	sourcecloningsites varchar(255)
);
ALTER TABLE nucleicacidlibrary_sourcecloningsites ADD CONSTRAINT nucleicacidlibrary_sourcecloningsites_nucleicacidlibrary_id_fk FOREIGN KEY (nucleicacidlibrary_id) REFERENCES nucleicacidlibrary (id);
CREATE INDEX nucleicacidlibrary_sourcecloningsites_nucleicacidlibrary_index ON nucleicacidlibrary_sourcecloningsites USING btree (nucleicacidlibrary_id);

-- ---------------------------------------------------------------------------------------------
-- NucleicAcidSource (inline; owned by a NucleicAcidReagent or a NucleicAcidSequenceRecord)
-- ---------------------------------------------------------------------------------------------

CREATE TABLE nucleicacidsource (
	id bigint PRIMARY KEY,
	datecreated timestamp(6) with time zone,
	dateupdated timestamp(6) with time zone,
	dbdatecreated timestamp(6) with time zone,
	dbdateupdated timestamp(6) with time zone,
	internal boolean DEFAULT false NOT NULL,
	obsolete boolean DEFAULT false NOT NULL,
	createdby_id bigint,
	updatedby_id bigint,
	nucleicacidreagent_id bigint,
	nucleicacidsequencerecord_id bigint,
	sourcelibrary_id bigint,
	sourcelibraryname varchar(255),
	sourcelibrarytype_id bigint,
	sourcelibrarymembershiprelation_id bigint,
	sourcevector_id bigint,
	sourcevectorname varchar(255),
	sourcevectortype_id bigint,
	sourcetissue_id bigint,
	sourcestage_id bigint,
	sourcetissuefreetext text,
	sourcestagefreetext text,
	sourceage varchar(255),
	sourcegeneticbackground_id bigint,
	CONSTRAINT nucleicacidsource_one_owner_check CHECK (num_nonnulls(nucleicacidreagent_id, nucleicacidsequencerecord_id) = 1)
);

CREATE SEQUENCE nucleicacidsource_seq
	START WITH 1
	INCREMENT BY 50
	NO MINVALUE
	NO MAXVALUE
	CACHE 1;

ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_createdby_id_fk FOREIGN KEY (createdby_id) REFERENCES person (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_updatedby_id_fk FOREIGN KEY (updatedby_id) REFERENCES person (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_nucleicacidreagent_id_fk FOREIGN KEY (nucleicacidreagent_id) REFERENCES nucleicacidreagent (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_nucleicacidsequencerecord_id_fk FOREIGN KEY (nucleicacidsequencerecord_id) REFERENCES nucleicacidsequencerecord (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_sourcelibrary_id_fk FOREIGN KEY (sourcelibrary_id) REFERENCES nucleicacidlibrary (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_sourcelibrarytype_id_fk FOREIGN KEY (sourcelibrarytype_id) REFERENCES vocabularyterm (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_sourcelibrarymembershiprelation_id_fk FOREIGN KEY (sourcelibrarymembershiprelation_id) REFERENCES vocabularyterm (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_sourcevector_id_fk FOREIGN KEY (sourcevector_id) REFERENCES construct (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_sourcevectortype_id_fk FOREIGN KEY (sourcevectortype_id) REFERENCES vocabularyterm (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_sourcetissue_id_fk FOREIGN KEY (sourcetissue_id) REFERENCES ontologyterm (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_sourcestage_id_fk FOREIGN KEY (sourcestage_id) REFERENCES ontologyterm (id);
ALTER TABLE nucleicacidsource ADD CONSTRAINT nucleicacidsource_sourcegeneticbackground_id_fk FOREIGN KEY (sourcegeneticbackground_id) REFERENCES affectedgenomicmodel (id);

CREATE INDEX nucleicacidsource_nucleicacidreagent_index ON nucleicacidsource USING btree (nucleicacidreagent_id);
CREATE INDEX nucleicacidsource_nucleicacidsequencerecord_index ON nucleicacidsource USING btree (nucleicacidsequencerecord_id);
CREATE INDEX nucleicacidsource_sourcelibrary_index ON nucleicacidsource USING btree (sourcelibrary_id);
CREATE INDEX nucleicacidsource_sourcelibrarytype_index ON nucleicacidsource USING btree (sourcelibrarytype_id);
CREATE INDEX nucleicacidsource_sourcelibrarymembershiprelation_index ON nucleicacidsource USING btree (sourcelibrarymembershiprelation_id);
CREATE INDEX nucleicacidsource_sourcevector_index ON nucleicacidsource USING btree (sourcevector_id);
CREATE INDEX nucleicacidsource_sourcevectortype_index ON nucleicacidsource USING btree (sourcevectortype_id);
CREATE INDEX nucleicacidsource_sourcetissue_index ON nucleicacidsource USING btree (sourcetissue_id);
CREATE INDEX nucleicacidsource_sourcestage_index ON nucleicacidsource USING btree (sourcestage_id);
CREATE INDEX nucleicacidsource_sourcegeneticbackground_index ON nucleicacidsource USING btree (sourcegeneticbackground_id);
CREATE INDEX nucleicacidsource_createdby_index ON nucleicacidsource USING btree (createdby_id);
CREATE INDEX nucleicacidsource_updatedby_index ON nucleicacidsource USING btree (updatedby_id);

CREATE TABLE nucleicacidsource_reference (
	nucleicacidsource_id bigint NOT NULL,
	references_id bigint NOT NULL
);
ALTER TABLE nucleicacidsource_reference ADD CONSTRAINT nucleicacidsource_reference_nucleicacidsource_id_fk FOREIGN KEY (nucleicacidsource_id) REFERENCES nucleicacidsource (id);
ALTER TABLE nucleicacidsource_reference ADD CONSTRAINT nucleicacidsource_reference_references_id_fk FOREIGN KEY (references_id) REFERENCES reference (id);
CREATE INDEX nucleicacidsource_reference_nucleicacidsource_index ON nucleicacidsource_reference USING btree (nucleicacidsource_id);
CREATE INDEX nucleicacidsource_reference_references_index ON nucleicacidsource_reference USING btree (references_id);

CREATE TABLE nucleicacidsource_sourcecloningsites (
	nucleicacidsource_id bigint NOT NULL,
	sourcecloningsites varchar(255)
);
ALTER TABLE nucleicacidsource_sourcecloningsites ADD CONSTRAINT nucleicacidsource_sourcecloningsites_nucleicacidsource_id_fk FOREIGN KEY (nucleicacidsource_id) REFERENCES nucleicacidsource (id);
CREATE INDEX nucleicacidsource_sourcecloningsites_nucleicacidsource_index ON nucleicacidsource_sourcecloningsites USING btree (nucleicacidsource_id);

-- ---------------------------------------------------------------------------------------------
-- ReagentSequence (inline; owned by a NucleicAcidReagent or a NucleicAcidSequenceRecord)
-- ---------------------------------------------------------------------------------------------

CREATE TABLE reagentsequence (
	id bigint PRIMARY KEY,
	datecreated timestamp(6) with time zone,
	dateupdated timestamp(6) with time zone,
	dbdatecreated timestamp(6) with time zone,
	dbdateupdated timestamp(6) with time zone,
	internal boolean DEFAULT false NOT NULL,
	obsolete boolean DEFAULT false NOT NULL,
	createdby_id bigint,
	updatedby_id bigint,
	nucleicacidreagent_id bigint,
	nucleicacidsequencerecord_id bigint,
	reagentsequencesourceidentifier varchar(255),
	reagentsequenceresidues text,
	reagentsequencerole_id bigint,
	CONSTRAINT reagentsequence_one_owner_check CHECK (num_nonnulls(nucleicacidreagent_id, nucleicacidsequencerecord_id) = 1)
);

CREATE SEQUENCE reagentsequence_seq
	START WITH 1
	INCREMENT BY 50
	NO MINVALUE
	NO MAXVALUE
	CACHE 1;

ALTER TABLE reagentsequence ADD CONSTRAINT reagentsequence_createdby_id_fk FOREIGN KEY (createdby_id) REFERENCES person (id);
ALTER TABLE reagentsequence ADD CONSTRAINT reagentsequence_updatedby_id_fk FOREIGN KEY (updatedby_id) REFERENCES person (id);
ALTER TABLE reagentsequence ADD CONSTRAINT reagentsequence_nucleicacidreagent_id_fk FOREIGN KEY (nucleicacidreagent_id) REFERENCES nucleicacidreagent (id);
ALTER TABLE reagentsequence ADD CONSTRAINT reagentsequence_nucleicacidsequencerecord_id_fk FOREIGN KEY (nucleicacidsequencerecord_id) REFERENCES nucleicacidsequencerecord (id);
ALTER TABLE reagentsequence ADD CONSTRAINT reagentsequence_reagentsequencerole_id_fk FOREIGN KEY (reagentsequencerole_id) REFERENCES vocabularyterm (id);

CREATE INDEX reagentsequence_nucleicacidreagent_index ON reagentsequence USING btree (nucleicacidreagent_id);
CREATE INDEX reagentsequence_nucleicacidsequencerecord_index ON reagentsequence USING btree (nucleicacidsequencerecord_id);
CREATE INDEX reagentsequence_reagentsequencesourceidentifier_index ON reagentsequence USING btree (reagentsequencesourceidentifier);
CREATE INDEX reagentsequence_reagentsequencerole_index ON reagentsequence USING btree (reagentsequencerole_id);
CREATE INDEX reagentsequence_createdby_index ON reagentsequence USING btree (createdby_id);
CREATE INDEX reagentsequence_updatedby_index ON reagentsequence USING btree (updatedby_id);

CREATE TABLE reagentsequence_reference (
	reagentsequence_id bigint NOT NULL,
	references_id bigint NOT NULL
);
ALTER TABLE reagentsequence_reference ADD CONSTRAINT reagentsequence_reference_reagentsequence_id_fk FOREIGN KEY (reagentsequence_id) REFERENCES reagentsequence (id);
ALTER TABLE reagentsequence_reference ADD CONSTRAINT reagentsequence_reference_references_id_fk FOREIGN KEY (references_id) REFERENCES reference (id);
CREATE INDEX reagentsequence_reference_reagentsequence_index ON reagentsequence_reference USING btree (reagentsequence_id);
CREATE INDEX reagentsequence_reference_references_index ON reagentsequence_reference USING btree (references_id);

CREATE TABLE reagentsequence_accessions (
	reagentsequence_id bigint NOT NULL,
	reagentsequenceaccessions varchar(255)
);
ALTER TABLE reagentsequence_accessions ADD CONSTRAINT reagentsequence_accessions_reagentsequence_id_fk FOREIGN KEY (reagentsequence_id) REFERENCES reagentsequence (id);
CREATE INDEX reagentsequence_accessions_reagentsequence_index ON reagentsequence_accessions USING btree (reagentsequence_id);
CREATE INDEX reagentsequence_accessions_reagentsequenceaccessions_index ON reagentsequence_accessions USING btree (reagentsequenceaccessions);
