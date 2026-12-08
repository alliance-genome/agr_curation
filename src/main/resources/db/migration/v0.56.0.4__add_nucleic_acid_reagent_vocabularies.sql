-- SCRUM-6943: the controlled vocabularies the nucleic-acid reagent model (SCRUM-6942, schema v2.21.0)
-- validates against and the curation UI reads its dropdowns from.
--
-- Terms come from the vocabulary proposals page for agr_curation_schema PR #343
-- (agr_mod_data_modeling docs/nucleic-acid-reagent-review/vocabularies.md, 2026-10-30), where the
-- primer vocabularies are not listed the terms come from the slot descriptions in
-- nucleicAcidReagent.yaml. All values are treated as firm. Definitions are the "meaning" the page
-- gives for a term; where it gives none the definition is left NULL rather than invented. The SO and
-- ChEBI candidates on the page are mapping proposals and are not stored.
--
--   Vocabulary                                                 Used by
--   nucleic_acid_reagent_type                                  NucleicAcidReagent.nucleicAcidReagentType
--   reagent_availability                                       NucleicAcidReagent.reagentAvailability
--   clone_insert_origin                                        DNAClone.cloneInsertOrigin, PCRProduct.pcrTemplateOrigin
--   clone_vector_type                                          DNAClone.cloneVectorType, NucleicAcidSource/NucleicAcidLibrary.sourceVectorType
--   clone_collection_status                                    DNAClone.cloneCollectionStatuses
--   pcr_assay_method                                           PCRProduct.pcrAssayMethod
--   primer_use                                                 PCRProductPrimerUse.primerUse
--   primer_orientation                                         PCRProductPrimerUse.primerOrientation
--   probe_nucleic_acid_type                                    Oligo.oligoChemicalType (and the later NucleicAcidProbePreparation)
--   oligo_modification                                         Oligo.oligoModifications
--   oligo_sequence_context                                     Oligo.oligoSequenceContext
--   reagent_sequence_role                                      ReagentSequence.reagentSequenceRole
--   sequence_record_type                                       NucleicAcidSequenceRecord.sequenceRecordType
--   library_type                                               NucleicAcidSource/NucleicAcidLibrary.sourceLibraryType
--   library_membership_relation                                NucleicAcidSource.sourceLibraryMembershipRelation
--   nucleic_acid_reagent_genomic_entity_association_relation   NucleicAcidReagentGenomicEntityAssociation.relation
--   reagent_association_method                                 NucleicAcidReagentGenomicEntityAssociation.reagentAssociationMethod
--
-- Note types are terms of the existing note_type vocabulary, grouped by two new term sets in the
-- same shape as construct_note_type (v0.55.0.1). The page proposes the three terms without
-- assigning them to reagents or associations, so both sets carry all three.
--
-- Points to confirm with the vocabulary owners:
--   * oligo_modification: the page names no list, only "reviewed chemical/label entries, such as
--     biotin where actually recorded". biotin is installed as the one named entry.
--   * library_type, library_membership_relation and reagent_association_method also allow
--     "source assay wording", "source-supported membership predicates" and "other source-supported
--     methods"; only the named terms are installed. More can be added by migration.
--
-- Name Type and Synonym Scope are reused unchanged. Guarded on NOT EXISTS throughout.

-- ---------------------------------------------------------------------------------------------
-- Vocabularies
-- ---------------------------------------------------------------------------------------------

INSERT INTO vocabulary (id, name, vocabularylabel, vocabularydescription)
	SELECT nextval('vocabulary_seq'), v.name, v.label, v.description
	FROM (VALUES
		('Nucleic Acid Reagent Type',                                  'nucleic_acid_reagent_type',                                'Provider-designated subtypes of a nucleic-acid reagent'),
		('Reagent Availability',                                       'reagent_availability',                                     'Whether the source reports that a nucleic-acid reagent can be obtained'),
		('Clone Insert Origin',                                        'clone_insert_origin',                                      'Origin of a DNA clone insert or a PCR product template'),
		('Clone Vector Type',                                          'clone_vector_type',                                        'Kinds of vector for DNA clones, sources and libraries'),
		('Clone Collection Status',                                    'clone_collection_status',                                  'Collections a DNA clone belongs to'),
		('PCR Assay Method',                                           'pcr_assay_method',                                         'Methods used to generate a PCR product'),
		('Primer Use',                                                 'primer_use',                                               'Use of a primer for a PCR product'),
		('Primer Orientation',                                         'primer_orientation',                                       'Direction of a primer in its use for a PCR product'),
		('Probe Nucleic Acid Type',                                    'probe_nucleic_acid_type',                                  'Chemistry of a nucleic-acid preparation or oligo'),
		('Oligo Modification',                                         'oligo_modification',                                       'Chemical modifications and labels recorded on an oligo'),
		('Oligo Sequence Context',                                     'oligo_sequence_context',                                   'Sequence context an oligo targets'),
		('Reagent Sequence Role',                                      'reagent_sequence_role',                                    'Role of a sequence reported for a nucleic-acid reagent or sequence record'),
		('Sequence Record Type',                                       'sequence_record_type',                                     'Kinds of nonmaterial nucleic-acid sequence record'),
		('Library Type',                                               'library_type',                                             'Kinds of nucleic-acid library'),
		('Library Membership Relation',                                'library_membership_relation',                              'Relations between a nucleic-acid reagent and its source library'),
		('Nucleic Acid Reagent Genomic Entity Association Relation',   'nucleic_acid_reagent_genomic_entity_association_relation', 'Relations between a nucleic-acid reagent and a genomic entity'),
		('Reagent Association Method',                                 'reagent_association_method',                               'Methods used to associate a nucleic-acid reagent with a genomic entity')
	) AS v(name, label, description)
	WHERE NOT EXISTS (SELECT 1 FROM vocabulary existing WHERE existing.vocabularylabel = v.label);

-- ---------------------------------------------------------------------------------------------
-- Terms
-- ---------------------------------------------------------------------------------------------

INSERT INTO vocabularyterm (id, name, definition, vocabulary_id)
	SELECT nextval('vocabularyterm_seq'), t.term, t.definition, v.id
	FROM (VALUES
		('nucleic_acid_reagent_type', 'EST', 'Provider-designated EST clone reagent, not an isolated EST sequence record'),

		('reagent_availability', 'available',     'Source explicitly reports that the reagent can be obtained'),
		('reagent_availability', 'not available', 'Source explicitly reports that the reagent cannot be obtained'),
		('reagent_availability', 'unknown',       'Source explicitly classifies availability as unknown'),

		('clone_insert_origin', 'cDNA',        'Insert derived by reverse transcription of RNA'),
		('clone_insert_origin', 'genomic DNA', 'Insert derived from genomic DNA'),

		('clone_vector_type', 'plasmid',              NULL),
		('clone_vector_type', 'phagemid',             NULL),
		('clone_vector_type', 'BAC',                  'Bacterial artificial chromosome'),
		('clone_vector_type', 'PAC',                  'P1-derived artificial chromosome'),
		('clone_vector_type', 'YAC',                  'Yeast artificial chromosome'),
		('clone_vector_type', 'cosmid',               NULL),
		('clone_vector_type', 'fosmid',               NULL),
		('clone_vector_type', 'phage',                NULL),
		('clone_vector_type', 'P1',                   NULL),
		('clone_vector_type', 'Gateway entry vector', NULL),
		('clone_vector_type', 'not specified',        NULL),
		('clone_vector_type', 'not applicable',       NULL),
		('clone_vector_type', 'unknown',              NULL),

		('clone_collection_status', 'BDGP',     NULL),
		('clone_collection_status', 'DGC gold', NULL),

		('pcr_assay_method', 'PCR',                       'Unspecified PCR protocol'),
		('pcr_assay_method', 'reverse-transcription PCR', 'RNA reverse-transcribed before amplification'),
		('pcr_assay_method', 'nested PCR',                'Successive amplification using nested primer pairs'),
		('pcr_assay_method', 'overlap-extension PCR',     'PCR assembly using overlapping segments'),

		('primer_use', 'product',      NULL),
		('primer_use', 'confirmation', NULL),

		('primer_orientation', 'forward', NULL),
		('primer_orientation', 'reverse', NULL),

		('probe_nucleic_acid_type', 'DNA',           NULL),
		('probe_nucleic_acid_type', 'RNA',           NULL),
		('probe_nucleic_acid_type', 'not specified', NULL),

		('oligo_modification', 'biotin', NULL),

		('oligo_sequence_context', 'insert',      NULL),
		('oligo_sequence_context', 'vector',      NULL),
		('oligo_sequence_context', 'mixed',       NULL),
		('oligo_sequence_context', 'unspecified', NULL),

		('reagent_sequence_role', 'full insert',          'Source explicitly identifies complete insert sequence'),
		('reagent_sequence_role', '5-prime EST',          'Source identifies a 5-prime expressed sequence read'),
		('reagent_sequence_role', '3-prime EST',          'Source identifies a 3-prime expressed sequence read'),
		('reagent_sequence_role', 'EST',                  'Expressed sequence read with no reliable end assignment'),
		('reagent_sequence_role', 'clone end',            'Source identifies an end read without a supported 5/3 assignment'),
		('reagent_sequence_role', 'insert sequence',      'Sequence evidence describes the insert without asserting completeness'),
		('reagent_sequence_role', 'PCR product sequence', 'Source reports sequence of the identified product'),

		('sequence_record_type', 'read anchor',     NULL),
		('sequence_record_type', 'sequence record', NULL),

		('library_type', 'reagent collection', NULL),
		('library_type', 'assay dataset',      NULL),

		('library_membership_relation', 'member_of_reagent_collection', NULL),
		('library_membership_relation', 'experimental_result',          NULL),

		('nucleic_acid_reagent_genomic_entity_association_relation', 'encodes',                 NULL),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'hybridizes_to',           NULL),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'amplifies',               NULL),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'overlaps_cds',            NULL),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'overlaps_transcript',     NULL),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'overlaps_pseudogene',     NULL),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'overlaps_variant',        NULL),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'sequence_supports',       NULL),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'contains_gene',           'Entire gene within insert'),
		('nucleic_acid_reagent_genomic_entity_association_relation', 'partially_overlaps_gene', 'Gene extending beyond an insert end'),

		('reagent_association_method', 'AEVAST with BLAST', NULL),

		('note_type', 'reagent_note',              NULL),
		('note_type', 'reagent_source_metadata',   NULL),
		('note_type', 'reagent_mapping_exception', NULL)
	) AS t(vocab_label, term, definition)
	JOIN vocabulary v ON v.vocabularylabel = t.vocab_label
	WHERE NOT EXISTS (
		SELECT 1 FROM vocabularyterm existing
		WHERE existing.vocabulary_id = v.id AND existing.name = t.term);

-- ---------------------------------------------------------------------------------------------
-- Note type term sets
-- ---------------------------------------------------------------------------------------------

INSERT INTO vocabularytermset (id, name, vocabularylabel, vocabularytermsetvocabulary_id, vocabularytermsetdescription)
	SELECT nextval('vocabularytermset_seq'), s.set_name, s.set_label, v.id, s.set_description
	FROM (VALUES
		('Nucleic Acid Reagent Note Type',
		 'nucleic_acid_reagent_note_type',
		 'Note types applicable to nucleic-acid reagents'),
		('Nucleic Acid Reagent Genomic Entity Association Note Type',
		 'nucleic_acid_reagent_genomic_entity_association_note_type',
		 'Note types applicable to nucleic-acid reagent genomic entity associations')
	) AS s(set_name, set_label, set_description)
	JOIN vocabulary v ON v.vocabularylabel = 'note_type'
	WHERE NOT EXISTS (SELECT 1 FROM vocabularytermset existing WHERE existing.vocabularylabel = s.set_label);

INSERT INTO vocabularytermset_vocabularyterm (vocabularytermsets_id, memberterms_id)
	SELECT vts.id, vt.id
	FROM (VALUES
		('nucleic_acid_reagent_note_type',                            'reagent_note'),
		('nucleic_acid_reagent_note_type',                            'reagent_source_metadata'),
		('nucleic_acid_reagent_note_type',                            'reagent_mapping_exception'),
		('nucleic_acid_reagent_genomic_entity_association_note_type', 'reagent_note'),
		('nucleic_acid_reagent_genomic_entity_association_note_type', 'reagent_source_metadata'),
		('nucleic_acid_reagent_genomic_entity_association_note_type', 'reagent_mapping_exception')
	) AS m(set_label, term_name)
	JOIN vocabularytermset vts ON vts.vocabularylabel = m.set_label
	JOIN vocabulary v ON v.vocabularylabel = 'note_type'
	JOIN vocabularyterm vt ON vt.name = m.term_name AND vt.vocabulary_id = v.id
	WHERE NOT EXISTS (
		SELECT 1 FROM vocabularytermset_vocabularyterm existing
		WHERE existing.vocabularytermsets_id = vts.id AND existing.memberterms_id = vt.id);
