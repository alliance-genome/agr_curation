package org.alliancegenome.curation_api.jobs.executors;

import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.AGM;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.AGM_AGM_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.AGM_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.AGM_DISEASE_ANNOTATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.ALLELE;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.ALLELE_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.ALLELE_DISEASE_ANNOTATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.ANTIBODY;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CASSETTE;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CASSETTE_GENOMIC_ENTITY_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CASSETTE_STR_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CASSETTE_TRANSGENIC_TOOL_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CONSTRUCT;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CONSTRUCT_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CONSTRUCT_CASSETTE_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.TRANSGENIC_TOOL;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.DISEASE_ANNOTATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.FULL_INGEST;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.GENE;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.GENE_DISEASE_ANNOTATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.HTP_EXPRESSION_DATASET_ANNOTATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.HTP_EXPRESSION_DATASET_SAMPLE_ANNOTATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.NUCLEIC_ACID_LIBRARY;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.STR;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.STR_GENE_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.VARIANT;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.config.RestDefaultObjectMapper;
import org.alliancegenome.curation_api.enums.BackendBulkLoadType;
import org.alliancegenome.curation_api.enums.JobStatus;
import org.alliancegenome.curation_api.jobs.executors.associations.AgmAgmAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.CassetteGenomicEntityAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.CassetteStrAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.CassetteTransgenicToolAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.ConstructCassetteAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.StrGeneAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.TransgenicToolTransgenicToolAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.AgmAlleleAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.AgmStrAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.AlleleConstructAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.AlleleGeneAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.associations.ConstructGenomicEntityAssociationExecutor;
import org.alliancegenome.curation_api.jobs.executors.gff.Gff3CDSExecutor;
import org.alliancegenome.curation_api.jobs.executors.gff.Gff3ExonExecutor;
import org.alliancegenome.curation_api.jobs.executors.gff.Gff3GeneExecutor;
import org.alliancegenome.curation_api.jobs.executors.gff.Gff3TranscriptExecutor;
import org.alliancegenome.curation_api.model.entities.bulkloads.BulkLoadFileHistory;
import org.alliancegenome.curation_api.model.ingest.dto.IngestDTO;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.jbosslog.JBossLog;

@JBossLog
@ApplicationScoped
public class BulkLoadJobExecutor {

	/**
	 * SCRUM-7009: load types whose file must carry their own ingest set and nothing else. The later reagent loads
	 * (DNA clones, PCR products, oligos, sequence records) join this map.
	 */
	private static final Map<BackendBulkLoadType, String> SINGLE_INGEST_SET_LOAD_TYPES = Map.of(
		NUCLEIC_ACID_LIBRARY, "nucleic_acid_library_ingest_set");

	@Inject IngestFileReader ingestFileReader;

	@Inject AlleleDiseaseAnnotationExecutor alleleDiseaseAnnotationExecutor;
	@Inject AgmDiseaseAnnotationExecutor agmDiseaseAnnotationExecutor;
	@Inject GeneDiseaseAnnotationExecutor geneDiseaseAnnotationExecutor;
	@Inject GeneExecutor geneExecutor;
	@Inject AlleleExecutor alleleExecutor;
	@Inject AgmExecutor agmExecutor;
	@Inject MoleculeExecutor moleculeExecutor;
	@Inject OrthologyExecutor orthologyExecutor;
	@Inject OntologyExecutor ontologyExecutor;
	@Inject ConstructExecutor constructExecutor;
	@Inject CassetteExecutor cassetteExecutor;
	@Inject TransgenicToolExecutor transgenicToolExecutor;
	@Inject ConstructCassetteAssociationExecutor constructCassetteAssociationExecutor;
	@Inject CassetteGenomicEntityAssociationExecutor cassetteGenomicEntityAssociationExecutor;
	@Inject CassetteTransgenicToolAssociationExecutor cassetteTransgenicToolAssociationExecutor;
	@Inject CassetteStrAssociationExecutor cassetteStrAssociationExecutor;
	@Inject StrGeneAssociationExecutor strGeneAssociationExecutor;
	@Inject TransgenicToolTransgenicToolAssociationExecutor transgenicToolTransgenicToolAssociationExecutor;
	@Inject AntibodyExecutor antibodyExecutor;
	@Inject AlleleGeneAssociationExecutor alleleGeneAssociationExecutor;
	@Inject AlleleConstructAssociationExecutor alleleConstructAssociationExecutor;
	@Inject ConstructGenomicEntityAssociationExecutor constructGenomicEntityAssociationExecutor;
	@Inject AgmStrAssociationExecutor agmStrAssociationExecutor;
	@Inject AgmAlleleAssociationExecutor agmAlleleAssociationExecutor;
	@Inject
	AgmAgmAssociationExecutor agmAgmAssociationExecutor;
	@Inject PhenotypeAnnotationExecutor phenotypeAnnotationExecutor;
	@Inject GeneMolecularInteractionExecutor geneMolecularInteractionExecutor;
	@Inject GeneGeneticInteractionExecutor geneGeneticInteractionExecutor;
	@Inject ParalogyExecutor paralogyExecutor;
	@Inject GeneExpressionExecutor geneExpressionExecutor;
	@Inject SequenceTargetingReagentExecutor sqtrExecutor;
	@Inject SequenceTargetingReagentFmsExecutor sqtrFmsExecutor;
	@Inject NucleicAcidLibraryExecutor nucleicAcidLibraryExecutor;
	@Inject VariantFmsExecutor variantFmsExecutor;
	@Inject HTPExpressionDatasetAnnotationExecutor htpExpressionDatasetAnnotationExecutor;
	@Inject HTPExpressionDatasetSampleAnnotationExecutor htpExpressionDatasetSampleAnnotationExecutor;
	@Inject GeoXrefExecutor geoXrefExecutor;

	@Inject Gff3ExonExecutor gff3ExonExecutor;
	@Inject Gff3CDSExecutor gff3CDSExecutor;
	@Inject Gff3GeneExecutor gff3GeneExecutor;
	@Inject Gff3TranscriptExecutor gff3TranscriptExecutor;
	@Inject VepTranscriptExecutor vepTranscriptExecutor;
	@Inject VepGeneExecutor vepGeneExecutor;

	@Inject ExpressionAtlasExecutor expressionAtlasExecutor;
	@Inject
	GeneOntologyAnnotationExecutor gafExecutor;

	@Inject BiogridOrcExecutor biogridOrcExecutor;
	@Inject GoogleAnalyticsExecutor googleAnalyticsExecutor;

	public void process(BulkLoadFileHistory bulkLoadFileHistory, Boolean cleanUp) throws Exception {

		BackendBulkLoadType loadType = bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType();

		List<BackendBulkLoadType> ingestTypes = List.of(AGM_DISEASE_ANNOTATION, ALLELE_DISEASE_ANNOTATION, GENE_DISEASE_ANNOTATION, DISEASE_ANNOTATION, AGM, ALLELE, GENE, VARIANT, CONSTRUCT, ANTIBODY, CASSETTE, TRANSGENIC_TOOL, FULL_INGEST, ALLELE_ASSOCIATION, AGM_ASSOCIATION, AGM_AGM_ASSOCIATION, CONSTRUCT_ASSOCIATION, CONSTRUCT_CASSETTE_ASSOCIATION, CASSETTE_GENOMIC_ENTITY_ASSOCIATION, CASSETTE_TRANSGENIC_TOOL_ASSOCIATION, CASSETTE_STR_ASSOCIATION, STR, STR_GENE_ASSOCIATION, NUCLEIC_ACID_LIBRARY, HTP_EXPRESSION_DATASET_ANNOTATION, HTP_EXPRESSION_DATASET_SAMPLE_ANNOTATION);

		if (ingestTypes.contains(loadType)) {

			// Parsed once and shared, so a FULL_INGEST or CONSTRUCT load that fans out to several
			// executors reads the file once instead of once per executor.
			IngestDTO ingestDto = ingestFileReader.read(bulkLoadFileHistory);
			if (ingestDto == null) {
				// readIngestFile has already failed the load with the parse error
				return;
			}

			// SCRUM-7009: a load type that owns a single ingest set refuses a file that carries any other
			List<String> unexpectedIngestSets = unexpectedIngestSets(loadType, ingestDto);
			if (!unexpectedIngestSets.isEmpty()) {
				String message = "Unexpected ingest set(s) for a " + loadType + " load: " + String.join(", ", unexpectedIngestSets);
				log.error(message);
				bulkLoadFileHistory.setErrorMessage(message);
				bulkLoadFileHistory.setBulkloadStatus(JobStatus.FAILED);
				return;
			}

			// Each executor skips itself when its own ingest set is absent or empty (see
			// LoadFileExecutor.execLoad), so the fan-out only needs to know which sets a load type owns.
			if (loadType == AGM || loadTypeOwnsIngestSet(loadType, "agm_ingest_set")) {
				agmExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == ALLELE || loadTypeOwnsIngestSet(loadType, "allele_ingest_set")) {
				alleleExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == GENE || loadTypeOwnsIngestSet(loadType, "gene_ingest_set")) {
				geneExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadTypeOwnsIngestSet(loadType, "construct_ingest_set")) {
				constructExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == TRANSGENIC_TOOL || loadTypeOwnsIngestSet(loadType, "transgenic_tool_ingest_set")) {
				transgenicToolExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == CASSETTE || loadTypeOwnsIngestSet(loadType, "cassette_ingest_set")) {
				cassetteExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			// Before the associations, so those naming an STR find the one this file creates.
			// STR loads only: a FULL_INGEST would clean up the same STRs as the FMS SQTR load, which
			// stays in use until the direct loads also carry the STR-gene associations.
			if (loadType == STR) {
				sqtrExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			// SCRUM-6944: after the constructs and AGMs a library names. NUCLEIC_ACID_LIBRARY loads only, as for STR.
			if (loadType == NUCLEIC_ACID_LIBRARY) {
				nucleicAcidLibraryExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == ANTIBODY || loadTypeOwnsIngestSet(loadType, "antibody_ingest_set")) {
				antibodyExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == HTP_EXPRESSION_DATASET_ANNOTATION || loadTypeOwnsIngestSet(loadType, "high_throughput_expression_dataset_annotation_ingest_set")) {
				htpExpressionDatasetAnnotationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == HTP_EXPRESSION_DATASET_SAMPLE_ANNOTATION || loadTypeOwnsIngestSet(loadType, "high_throughput_expression_dataset_sample_annotation_ingest_set")) {
				htpExpressionDatasetSampleAnnotationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == VARIANT || loadTypeOwnsIngestSet(loadType, "variant_ingest_set")) {
				// TODO: re-enable once accepting direct submissions of variants by DQMs again and FMS load turned off
				// variantExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == ALLELE_DISEASE_ANNOTATION || loadType == DISEASE_ANNOTATION || loadTypeOwnsIngestSet(loadType, "disease_allele_ingest_set")) {
				alleleDiseaseAnnotationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == AGM_DISEASE_ANNOTATION || loadType == DISEASE_ANNOTATION || loadTypeOwnsIngestSet(loadType, "disease_agm_ingest_set")) {
				agmDiseaseAnnotationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == GENE_DISEASE_ANNOTATION || loadType == DISEASE_ANNOTATION || loadTypeOwnsIngestSet(loadType, "disease_gene_ingest_set")) {
				geneDiseaseAnnotationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			// Two executors behind one load type, so each is gated on its own ingest set.
			if (loadType == ALLELE_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "allele_gene_association_ingest_set")) {
				alleleGeneAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == ALLELE_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "allele_construct_association_ingest_set")) {
				alleleConstructAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadTypeOwnsIngestSet(loadType, "construct_genomic_entity_association_ingest_set")) {
				constructGenomicEntityAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == CONSTRUCT_CASSETTE_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "construct_cassette_association_ingest_set")) {
				constructCassetteAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == CASSETTE_GENOMIC_ENTITY_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "cassette_genomic_entity_association_ingest_set")) {
				cassetteGenomicEntityAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == CASSETTE_TRANSGENIC_TOOL_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "cassette_transgenic_tool_association_ingest_set")) {
				cassetteTransgenicToolAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == CASSETTE_STR_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "cassette_str_association_ingest_set")) {
				cassetteStrAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			// STR_GENE_ASSOCIATION loads only, as for STR: its cleanup covers the same associations as
			// the FMS SQTR load's, so a FULL_INGEST must not run it alongside that load (SCRUM-6718).
			if (loadType == STR_GENE_ASSOCIATION) {
				strGeneAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadTypeOwnsIngestSet(loadType, "transgenic_tool_transgenic_tool_association_ingest_set")) {
				transgenicToolTransgenicToolAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			// The AGM/STR set is named for sequence_targeting_reagent in the schema, not for
			// the agmStr abbreviation the Java field uses.
			if (loadType == AGM_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "agm_sequence_targeting_reagent_association_ingest_set")) {
				agmStrAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == AGM_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "agm_allele_association_ingest_set")) {
				agmAlleleAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}
			if (loadType == AGM_ASSOCIATION || loadTypeOwnsIngestSet(loadType, "agm_agm_association_ingest_set")) {
				agmAgmAssociationExecutor.execLoad(bulkLoadFileHistory, ingestDto, cleanUp);
			}

		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.MOLECULE) {
			moleculeExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.SEQUENCE_TARGETING_REAGENT) {
			sqtrFmsExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.INTERACTION_MOL) {
			geneMolecularInteractionExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.INTERACTION_GEN) {
			geneGeneticInteractionExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.PHENOTYPE) {
			phenotypeAnnotationExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.ORTHOLOGY) {
			orthologyExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.PARALOGY) {
			paralogyExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.ONTOLOGY) {
			ontologyExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.EXPRESSION) {
			geneExpressionExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.VARIATION) {
			variantFmsExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.GFF_EXON) {
			gff3ExonExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.GFF_CDS) {
			gff3CDSExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.GFF_TRANSCRIPT) {
			gff3TranscriptExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.GFF_GENE) {
			gff3GeneExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.EXPRESSION_ATLAS) {
			expressionAtlasExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.GEOXREF) {
			geoXrefExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.BIOGRID_ORCS) {
			biogridOrcExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.VEPTRANSCRIPT) {
			vepTranscriptExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.VEPGENE) {
			vepGeneExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.GAF) {
			gafExecutor.execLoad(bulkLoadFileHistory);
		} else if (bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() == BackendBulkLoadType.GOOGLE_ANALYTICS) {
			googleAnalyticsExecutor.execLoad(bulkLoadFileHistory);
		} else {
			log.info("Load: " + bulkLoadFileHistory.getBulkLoad().getName() + " for type " + bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() + " not implemented");
			throw new Exception("Load: " + bulkLoadFileHistory.getBulkLoad().getName() + " for type " + bulkLoadFileHistory.getBulkLoad().getBackendBulkLoadType() + " not implemented");
		}
		log.info("Process Finished for: " + bulkLoadFileHistory.getBulkLoad().getName());
	}

	/**
	 * The constructs model is submitted as a family of files, split over two load types: a
	 * CONSTRUCT_&lt;MOD&gt; submission carries constructs, cassettes and transgenic tools, and a
	 * CONSTRUCT_ASSOCIATION_&lt;MOD&gt; submission carries their associations. Listing the sets each
	 * owns keeps them from straying into the rest of a FULL_INGEST when the two overlap in a file.
	 *
	 * str_ingest_set is not one of them: STRs are loaded by the STR load type only (SCRUM-6713).
	 */
	private static final Set<String> CONSTRUCT_INGEST_SETS = Set.of(
		"construct_ingest_set",
		"cassette_ingest_set",
		"transgenic_tool_ingest_set");

	private static final Set<String> CONSTRUCT_ASSOCIATION_INGEST_SETS = Set.of(
		"construct_cassette_association_ingest_set",
		"construct_genomic_entity_association_ingest_set",
		"cassette_genomic_entity_association_ingest_set",
		"cassette_transgenic_tool_association_ingest_set",
		"cassette_str_association_ingest_set",
		"transgenic_tool_transgenic_tool_association_ingest_set");

	/**
	 * The non-empty ingest sets of {@code ingestDto} that a single ingest set load type doesn't own, by their
	 * LinkML names. Empty for every other load type, and for an absent or empty set.
	 */
	List<String> unexpectedIngestSets(BackendBulkLoadType loadType, IngestDTO ingestDto) {
		List<String> unexpected = new ArrayList<>();
		String ownIngestSet = SINGLE_INGEST_SET_LOAD_TYPES.get(loadType);
		if (ownIngestSet == null) {
			return unexpected;
		}
		// The ingest sets as the file names them: the properties the JSON mapper reads IngestDTO with
		ObjectMapper mapper = new RestDefaultObjectMapper().getMapper();
		BeanDescription ingestDescription = mapper.getSerializationConfig().introspect(mapper.constructType(IngestDTO.class));
		for (BeanPropertyDefinition property : ingestDescription.findProperties()) {
			if (property.getName().equals(ownIngestSet) || !property.hasGetter() || !Collection.class.isAssignableFrom(property.getRawPrimaryType())) {
				continue;
			}
			Collection<?> ingestSet = (Collection<?>) property.getGetter().getValue(ingestDto);
			if (ingestSet != null && !ingestSet.isEmpty()) {
				unexpected.add(property.getName());
			}
		}
		return unexpected;
	}

	/** Load types that carry more than one kind of entity and so are dispatched by file content. */
	boolean fansOut(BackendBulkLoadType loadType) {
		return loadType == FULL_INGEST || loadType == CONSTRUCT || loadType == CONSTRUCT_ASSOCIATION;
	}

	/**
	 * Whether a content dispatched load type owns {@code ingestSetName}, so the fan-out hands the
	 * submission to that set's executor. FULL_INGEST owns every set; CONSTRUCT and
	 * CONSTRUCT_ASSOCIATION own only their part of the constructs model. The single type loads keep
	 * their own explicit check alongside this, so an operator submitting CASSETTE still gets the
	 * cassette executor either way.
	 */
	boolean loadTypeOwnsIngestSet(BackendBulkLoadType loadType, String ingestSetName) {
		if (!fansOut(loadType)) {
			return false;
		}
		if (loadType == CONSTRUCT) {
			return CONSTRUCT_INGEST_SETS.contains(ingestSetName);
		}
		if (loadType == CONSTRUCT_ASSOCIATION) {
			return CONSTRUCT_ASSOCIATION_INGEST_SETS.contains(ingestSetName);
		}
		return true;
	}
}
