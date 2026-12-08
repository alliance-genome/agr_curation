-- Drop plain indexes that duplicate the index backing a unique constraint on the same column.
-- Each unique constraint (kept, named in the trailing comment) already provides an identical btree index.

DROP INDEX analysis_note_relatednotes_index; -- analysis_relatednotes_id_uk
DROP INDEX biologicalentity_curie_index; -- biologicalentity_curie_uk
DROP INDEX biologicalentity_modinternalid_index; -- biologicalentity_modinternalid_uk
DROP INDEX biologicalentity_primaryexternalid_index; -- biologicalentity_primaryexternalid_uk
DROP INDEX idx6i4hjvhqrlly2gvu85dyjpq1g; -- biologicalentity_note_relatednotes_id_uk
DROP INDEX bulkloadfile_md5sum_index; -- uk_7nic6jxn8vx9mykmsjhmjck9k
DROP INDEX diseaseannotation_primaryexternalid_index; -- diseaseannotation_primaryexternalid_uk
DROP INDEX geneexpressionannotation_primaryexternalid_index; -- geneexpressionannotation_primaryexternalid_uk
DROP INDEX geneexpressionexperiment_primaryexternalid_index; -- geneexpressionexperiment_primaryexternalid_uk
DROP INDEX gee_crossreference_crossreferences_index; -- uk4iuct6if4r4edsjvuwawwb61g
DROP INDEX idxqqs0kd5xc4gd9loyfhwm3cptb; -- geneexpressionexperiment_note_relatednotes_id_uk
DROP INDEX htpdatasetannotation_htpexpressiondataset_index; -- htpdatasetexpressionannotation_htpdataset_id_uk
DROP INDEX htpdatasetannotation_relatednote_index; -- htpexpressiondatasetannotation_relatednote_id_uk
DROP INDEX htpdatasample_genomicinformation_index; -- htpdatasameple_genomicinformation_id_uk
DROP INDEX htpdatasample_htpexpressionsample_index; -- htpdatasample_htpexpressionsample_id_uk
DROP INDEX htpdatasample_htpexpressionsampleage_index; -- htpdatasample_htpexpressionsampleage_id_uk
DROP INDEX htpdatasample_microarraysampledetails_index; -- htpdatasample_microarraysampledetails_id_uk
DROP INDEX htpdatasample_note_relatednotes_index; -- htpdatasample_relatednotes_id_uk
DROP INDEX ontologyterm_curie_index; -- ontologyterm_curie_uk
DROP INDEX organization_abbreviation_index; -- uk_7kj9rrdnqg4olayctqlcv270t
DROP INDEX person_uniqueid_index; -- uk_eqlixdg38sapqqrm25vt079jb
DROP INDEX phenotypeannotation_primaryexternalid_index; -- phenotypeannotation_primaryexternalid_uk
DROP INDEX reagent_modinternalid_index; -- reagent_modinternalid_uk
DROP INDEX reagent_primaryexternalid_index; -- reagent_primaryexternalid_uk
DROP INDEX idxags0p43afm5906murhxo9g3wh; -- reagent_note_relatednotes_id_uk
DROP INDEX reference_curie_index; -- reference_curie_uk
DROP INDEX vocabulary_name_index; -- vocabulary_name_uk
DROP INDEX vocabulary_vocabularylabel_index; -- vocabulary_vocabularylabel_uk
DROP INDEX vocabularytermset_vocabularylabel_index; -- vocabularytermset_vocabularylabel_uk

-- Duplicate of organization_homepageresourcedescriptorpage_index (v0.16.0.3), re-created under an _id name in v0.19.0.5 without dropping the original
DROP INDEX organization_homepageresourcedescriptorpage_id_index;
