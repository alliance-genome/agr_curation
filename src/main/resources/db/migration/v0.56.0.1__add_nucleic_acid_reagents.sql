-- SCRUM-6942: the nucleic-acid reagent model from agr_curation_schema v2.21.0 (PR #343), part 1 of 3.
--
-- NucleicAcidReagent is_a Reagent and is abstract; DNAClone, PCRProduct and Oligo are its concrete
-- subclasses. Under the JOINED inheritance Reagent uses, each gets a table keyed by id back to its
-- parent, the same arrangement as transgenictool and cassette. NucleicAcidProbePreparation is out of
-- scope (no loads planned yet).
--
-- Vocabulary-term slots are plain FKs to vocabularyterm. The vocabularies themselves (SCRUM-6943) are
-- not needed for the columns, only for validating which terms a curator or load may pick.
--
-- pcrproduct.pcrprimerpair_id is created here; its FK is added in v0.56.0.2 together with the
-- primerpair table it references.

-- ---------------------------------------------------------------------------------------------
-- NucleicAcidReagent (abstract)
-- ---------------------------------------------------------------------------------------------

CREATE TABLE nucleicacidreagent (
	id bigint PRIMARY KEY,
	name text,
	reagentpreparationprotocol text,
	taxon_id bigint,
	nucleicacidreagenttype_id bigint,
	reagentavailability_id bigint
);

ALTER TABLE nucleicacidreagent ADD CONSTRAINT nucleicacidreagent_id_fk FOREIGN KEY (id) REFERENCES reagent (id);
ALTER TABLE nucleicacidreagent ADD CONSTRAINT nucleicacidreagent_taxon_id_fk FOREIGN KEY (taxon_id) REFERENCES ontologyterm (id);
ALTER TABLE nucleicacidreagent ADD CONSTRAINT nucleicacidreagent_nucleicacidreagenttype_id_fk FOREIGN KEY (nucleicacidreagenttype_id) REFERENCES vocabularyterm (id);
ALTER TABLE nucleicacidreagent ADD CONSTRAINT nucleicacidreagent_reagentavailability_id_fk FOREIGN KEY (reagentavailability_id) REFERENCES vocabularyterm (id);

CREATE INDEX nucleicacidreagent_name_index ON nucleicacidreagent USING btree (name);
CREATE INDEX nucleicacidreagent_taxon_index ON nucleicacidreagent USING btree (taxon_id);
CREATE INDEX nucleicacidreagent_nucleicacidreagenttype_index ON nucleicacidreagent USING btree (nucleicacidreagenttype_id);
CREATE INDEX nucleicacidreagent_reagentavailability_index ON nucleicacidreagent USING btree (reagentavailability_id);

-- Synonyms live in the shared slotannotation table, as for every other slot annotation subtype.
ALTER TABLE slotannotation ADD COLUMN singlenucleicacidreagent_id bigint;
ALTER TABLE slotannotation
	ADD CONSTRAINT slotannotation_singlenucleicacidreagent_id_fk
	FOREIGN KEY (singlenucleicacidreagent_id) REFERENCES nucleicacidreagent (id);
CREATE INDEX slotannotation_singlenucleicacidreagent_index ON slotannotation USING btree (singlenucleicacidreagent_id);

CREATE TABLE nucleicacidreagent_reference (
	nucleicacidreagent_id bigint NOT NULL,
	references_id bigint NOT NULL
);
ALTER TABLE nucleicacidreagent_reference ADD CONSTRAINT nucleicacidreagent_reference_nucleicacidreagent_id_fk FOREIGN KEY (nucleicacidreagent_id) REFERENCES nucleicacidreagent (id);
ALTER TABLE nucleicacidreagent_reference ADD CONSTRAINT nucleicacidreagent_reference_references_id_fk FOREIGN KEY (references_id) REFERENCES reference (id);
CREATE INDEX nucleicacidreagent_reference_nucleicacidreagent_index ON nucleicacidreagent_reference USING btree (nucleicacidreagent_id);
CREATE INDEX nucleicacidreagent_reference_references_index ON nucleicacidreagent_reference USING btree (references_id);

CREATE TABLE nucleicacidreagent_crossreference (
	nucleicacidreagent_id bigint NOT NULL,
	crossreferences_id bigint NOT NULL
);
ALTER TABLE nucleicacidreagent_crossreference ADD CONSTRAINT nucleicacidreagent_crossreference_nucleicacidreagent_id_fk FOREIGN KEY (nucleicacidreagent_id) REFERENCES nucleicacidreagent (id);
ALTER TABLE nucleicacidreagent_crossreference ADD CONSTRAINT nucleicacidreagent_crossreference_crossreferences_id_fk FOREIGN KEY (crossreferences_id) REFERENCES crossreference (id);
CREATE INDEX nucleicacidreagent_crossreference_nucleicacidreagent_index ON nucleicacidreagent_crossreference USING btree (nucleicacidreagent_id);
CREATE INDEX nucleicacidreagent_crossreference_crossreferences_index ON nucleicacidreagent_crossreference USING btree (crossreferences_id);

-- derived_from_reagents: other nucleic-acid reagents used as templates or starting materials.
CREATE TABLE nucleicacidreagent_derivedfrom (
	nucleicacidreagent_id bigint NOT NULL,
	derivedfromreagents_id bigint NOT NULL
);
ALTER TABLE nucleicacidreagent_derivedfrom ADD CONSTRAINT nucleicacidreagent_derivedfrom_nucleicacidreagent_id_fk FOREIGN KEY (nucleicacidreagent_id) REFERENCES nucleicacidreagent (id);
ALTER TABLE nucleicacidreagent_derivedfrom ADD CONSTRAINT nucleicacidreagent_derivedfrom_derivedfromreagents_id_fk FOREIGN KEY (derivedfromreagents_id) REFERENCES nucleicacidreagent (id);
CREATE INDEX nucleicacidreagent_derivedfrom_nucleicacidreagent_index ON nucleicacidreagent_derivedfrom USING btree (nucleicacidreagent_id);
CREATE INDEX nucleicacidreagent_derivedfrom_derivedfromreagents_index ON nucleicacidreagent_derivedfrom USING btree (derivedfromreagents_id);

-- ---------------------------------------------------------------------------------------------
-- DNAClone
-- ---------------------------------------------------------------------------------------------

CREATE TABLE dnaclone (
	id bigint PRIMARY KEY,
	clonevector_id bigint,
	clonevectorname varchar(255),
	clonevectortype_id bigint,
	cloneinsertorigin_id bigint,
	cloneinsertlength integer,
	clonebackbonelength integer,
	cloneassessment text,
	CONSTRAINT dnaclone_cloneinsertlength_check CHECK (cloneinsertlength IS NULL OR cloneinsertlength >= 1),
	CONSTRAINT dnaclone_clonebackbonelength_check CHECK (clonebackbonelength IS NULL OR clonebackbonelength >= 1)
);

ALTER TABLE dnaclone ADD CONSTRAINT dnaclone_id_fk FOREIGN KEY (id) REFERENCES nucleicacidreagent (id);
ALTER TABLE dnaclone ADD CONSTRAINT dnaclone_clonevector_id_fk FOREIGN KEY (clonevector_id) REFERENCES construct (id);
ALTER TABLE dnaclone ADD CONSTRAINT dnaclone_clonevectortype_id_fk FOREIGN KEY (clonevectortype_id) REFERENCES vocabularyterm (id);
ALTER TABLE dnaclone ADD CONSTRAINT dnaclone_cloneinsertorigin_id_fk FOREIGN KEY (cloneinsertorigin_id) REFERENCES vocabularyterm (id);

CREATE INDEX dnaclone_clonevector_index ON dnaclone USING btree (clonevector_id);
CREATE INDEX dnaclone_clonevectortype_index ON dnaclone USING btree (clonevectortype_id);
CREATE INDEX dnaclone_cloneinsertorigin_index ON dnaclone USING btree (cloneinsertorigin_id);

CREATE TABLE dnaclone_clonecollectionstatuses (
	dnaclone_id bigint NOT NULL,
	clonecollectionstatuses_id bigint NOT NULL
);
ALTER TABLE dnaclone_clonecollectionstatuses ADD CONSTRAINT dnaclone_clonecollectionstatuses_dnaclone_id_fk FOREIGN KEY (dnaclone_id) REFERENCES dnaclone (id);
ALTER TABLE dnaclone_clonecollectionstatuses ADD CONSTRAINT dnaclone_clonecollectionstatuses_clonecollectionstatuses_id_fk FOREIGN KEY (clonecollectionstatuses_id) REFERENCES vocabularyterm (id);
CREATE INDEX dnaclone_clonecollectionstatuses_dnaclone_index ON dnaclone_clonecollectionstatuses USING btree (dnaclone_id);
CREATE INDEX dnaclone_clonecollectionstatuses_clonecollectionstatuses_index ON dnaclone_clonecollectionstatuses USING btree (clonecollectionstatuses_id);

-- replaces_clones: earlier clones superseded by this one (replacement, not derivation).
CREATE TABLE dnaclone_replacesclones (
	dnaclone_id bigint NOT NULL,
	replacesclones_id bigint NOT NULL
);
ALTER TABLE dnaclone_replacesclones ADD CONSTRAINT dnaclone_replacesclones_dnaclone_id_fk FOREIGN KEY (dnaclone_id) REFERENCES dnaclone (id);
ALTER TABLE dnaclone_replacesclones ADD CONSTRAINT dnaclone_replacesclones_replacesclones_id_fk FOREIGN KEY (replacesclones_id) REFERENCES dnaclone (id);
CREATE INDEX dnaclone_replacesclones_dnaclone_index ON dnaclone_replacesclones USING btree (dnaclone_id);
CREATE INDEX dnaclone_replacesclones_replacesclones_index ON dnaclone_replacesclones USING btree (replacesclones_id);

CREATE TABLE dnaclone_cloneknownproblems (
	dnaclone_id bigint NOT NULL,
	cloneknownproblems text
);
ALTER TABLE dnaclone_cloneknownproblems ADD CONSTRAINT dnaclone_cloneknownproblems_dnaclone_id_fk FOREIGN KEY (dnaclone_id) REFERENCES dnaclone (id);
CREATE INDEX dnaclone_cloneknownproblems_dnaclone_index ON dnaclone_cloneknownproblems USING btree (dnaclone_id);

CREATE TABLE dnaclone_clonecloningsites (
	dnaclone_id bigint NOT NULL,
	clonecloningsites varchar(255)
);
ALTER TABLE dnaclone_clonecloningsites ADD CONSTRAINT dnaclone_clonecloningsites_dnaclone_id_fk FOREIGN KEY (dnaclone_id) REFERENCES dnaclone (id);
CREATE INDEX dnaclone_clonecloningsites_dnaclone_index ON dnaclone_clonecloningsites USING btree (dnaclone_id);

-- ---------------------------------------------------------------------------------------------
-- Oligo
-- ---------------------------------------------------------------------------------------------

CREATE TABLE oligo (
	id bigint PRIMARY KEY,
	oligosequence text,
	oligochemicaltype_id bigint,
	oligosequencecontext_id bigint
);

ALTER TABLE oligo ADD CONSTRAINT oligo_id_fk FOREIGN KEY (id) REFERENCES nucleicacidreagent (id);
ALTER TABLE oligo ADD CONSTRAINT oligo_oligochemicaltype_id_fk FOREIGN KEY (oligochemicaltype_id) REFERENCES vocabularyterm (id);
ALTER TABLE oligo ADD CONSTRAINT oligo_oligosequencecontext_id_fk FOREIGN KEY (oligosequencecontext_id) REFERENCES vocabularyterm (id);

CREATE INDEX oligo_oligochemicaltype_index ON oligo USING btree (oligochemicaltype_id);
CREATE INDEX oligo_oligosequencecontext_index ON oligo USING btree (oligosequencecontext_id);

CREATE TABLE oligo_oligomodifications (
	oligo_id bigint NOT NULL,
	oligomodifications_id bigint NOT NULL
);
ALTER TABLE oligo_oligomodifications ADD CONSTRAINT oligo_oligomodifications_oligo_id_fk FOREIGN KEY (oligo_id) REFERENCES oligo (id);
ALTER TABLE oligo_oligomodifications ADD CONSTRAINT oligo_oligomodifications_oligomodifications_id_fk FOREIGN KEY (oligomodifications_id) REFERENCES vocabularyterm (id);
CREATE INDEX oligo_oligomodifications_oligo_index ON oligo_oligomodifications USING btree (oligo_id);
CREATE INDEX oligo_oligomodifications_oligomodifications_index ON oligo_oligomodifications USING btree (oligomodifications_id);

-- ---------------------------------------------------------------------------------------------
-- PCRProduct
-- ---------------------------------------------------------------------------------------------

CREATE TABLE pcrproduct (
	id bigint PRIMARY KEY,
	pcrprimerpair_id bigint,
	pcrtemplateorigin_id bigint,
	pcrassaymethod_id bigint,
	pcramplificationsuccessful boolean,
	forwardprimersequence text,
	reverseprimersequence text,
	pcrassayconditions text,
	pcrtemplatedescription text
);

ALTER TABLE pcrproduct ADD CONSTRAINT pcrproduct_id_fk FOREIGN KEY (id) REFERENCES nucleicacidreagent (id);
ALTER TABLE pcrproduct ADD CONSTRAINT pcrproduct_pcrtemplateorigin_id_fk FOREIGN KEY (pcrtemplateorigin_id) REFERENCES vocabularyterm (id);
ALTER TABLE pcrproduct ADD CONSTRAINT pcrproduct_pcrassaymethod_id_fk FOREIGN KEY (pcrassaymethod_id) REFERENCES vocabularyterm (id);

CREATE INDEX pcrproduct_pcrprimerpair_index ON pcrproduct USING btree (pcrprimerpair_id);
CREATE INDEX pcrproduct_pcrtemplateorigin_index ON pcrproduct USING btree (pcrtemplateorigin_id);
CREATE INDEX pcrproduct_pcrassaymethod_index ON pcrproduct USING btree (pcrassaymethod_id);

CREATE TABLE pcrproduct_pcrtemplatesourceidentifiers (
	pcrproduct_id bigint NOT NULL,
	pcrtemplatesourceidentifiers varchar(255)
);
ALTER TABLE pcrproduct_pcrtemplatesourceidentifiers ADD CONSTRAINT pcrproduct_pcrtemplatesourceidentifiers_pcrproduct_id_fk FOREIGN KEY (pcrproduct_id) REFERENCES pcrproduct (id);
CREATE INDEX pcrproduct_pcrtemplatesourceidentifiers_pcrproduct_index ON pcrproduct_pcrtemplatesourceidentifiers USING btree (pcrproduct_id);

-- PCRProductPrimerUse: an inline value object owned by one PCR product, with its own audit columns
-- and sequence. The schema's any_of (an oligo, a sequence, or both) is enforced here as well as in
-- the validator, so a row can never hold neither.
CREATE TABLE pcrproductprimeruse (
	id bigint PRIMARY KEY,
	datecreated timestamp(6) with time zone,
	dateupdated timestamp(6) with time zone,
	dbdatecreated timestamp(6) with time zone,
	dbdateupdated timestamp(6) with time zone,
	internal boolean DEFAULT false NOT NULL,
	obsolete boolean DEFAULT false NOT NULL,
	createdby_id bigint,
	updatedby_id bigint,
	pcrproduct_id bigint NOT NULL,
	primeroligo_id bigint,
	primersequence text,
	primeruse_id bigint NOT NULL,
	primerorientation_id bigint,
	primersourcerelation varchar(255),
	primersourcerelease varchar(255),
	primersourcedetail varchar(255),
	CONSTRAINT pcrproductprimeruse_oligo_or_sequence_check CHECK (primeroligo_id IS NOT NULL OR primersequence IS NOT NULL)
);

CREATE SEQUENCE pcrproductprimeruse_seq
	START WITH 1
	INCREMENT BY 50
	NO MINVALUE
	NO MAXVALUE
	CACHE 1;

ALTER TABLE pcrproductprimeruse ADD CONSTRAINT pcrproductprimeruse_pcrproduct_id_fk FOREIGN KEY (pcrproduct_id) REFERENCES pcrproduct (id);
ALTER TABLE pcrproductprimeruse ADD CONSTRAINT pcrproductprimeruse_primeroligo_id_fk FOREIGN KEY (primeroligo_id) REFERENCES oligo (id);
ALTER TABLE pcrproductprimeruse ADD CONSTRAINT pcrproductprimeruse_primeruse_id_fk FOREIGN KEY (primeruse_id) REFERENCES vocabularyterm (id);
ALTER TABLE pcrproductprimeruse ADD CONSTRAINT pcrproductprimeruse_primerorientation_id_fk FOREIGN KEY (primerorientation_id) REFERENCES vocabularyterm (id);
ALTER TABLE pcrproductprimeruse ADD CONSTRAINT pcrproductprimeruse_createdby_id_fk FOREIGN KEY (createdby_id) REFERENCES person (id);
ALTER TABLE pcrproductprimeruse ADD CONSTRAINT pcrproductprimeruse_updatedby_id_fk FOREIGN KEY (updatedby_id) REFERENCES person (id);

CREATE INDEX pcrproductprimeruse_pcrproduct_index ON pcrproductprimeruse USING btree (pcrproduct_id);
CREATE INDEX pcrproductprimeruse_primeroligo_index ON pcrproductprimeruse USING btree (primeroligo_id);
CREATE INDEX pcrproductprimeruse_primeruse_index ON pcrproductprimeruse USING btree (primeruse_id);
CREATE INDEX pcrproductprimeruse_primerorientation_index ON pcrproductprimeruse USING btree (primerorientation_id);
CREATE INDEX pcrproductprimeruse_createdby_index ON pcrproductprimeruse USING btree (createdby_id);
CREATE INDEX pcrproductprimeruse_updatedby_index ON pcrproductprimeruse USING btree (updatedby_id);
