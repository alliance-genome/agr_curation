package org.alliancegenome.curation_api.services;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.CrossReferenceConstants;
import org.alliancegenome.curation_api.constants.OntologyConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.dao.GeneDAO;
import org.alliancegenome.curation_api.model.document.es.GeneSearchResultDocument;
import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.exceptions.KnownIssueValidationException;
import org.alliancegenome.curation_api.exceptions.ObjectValidationException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.interfaces.base.BasePopularityInterface;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.ingest.dto.GeneDTO;
import org.alliancegenome.curation_api.response.ObjectListResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.associations.AlleleGeneAssociationService;
import org.alliancegenome.curation_api.services.associations.ConstructGenomicEntityAssociationService;
import org.alliancegenome.curation_api.services.base.SubmittedObjectCrudService;
import org.alliancegenome.curation_api.services.helpers.GeneXrefHelper;
import org.alliancegenome.curation_api.services.helpers.SearchResultDocumentHelper;
import org.alliancegenome.curation_api.services.helpers.SubResourceListHelper;
import org.alliancegenome.curation_api.services.ontology.NcbiTaxonTermService;
import org.alliancegenome.curation_api.services.orthology.GeneToGeneOrthologyService;
import org.alliancegenome.curation_api.services.validation.GeneValidator;
import org.alliancegenome.curation_api.services.validation.dto.GeneDTOValidator;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import io.quarkus.logging.Log;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class GeneService extends SubmittedObjectCrudService<Gene, GeneDTO, GeneDAO> implements BasePopularityInterface {

	@Inject GeneDAO geneDAO;
	@Inject NoteService noteService;
	@Inject GeneValidator geneValidator;
	@Inject CrossReferenceService crossReferenceService;
	@Inject GeneDTOValidator geneDtoValidator;
	@Inject DiseaseAnnotationService diseaseAnnotationService;
	@Inject PersonService personService;
	@Inject GeneToGeneOrthologyService orthologyService;
	@Inject AlleleGeneAssociationService alleleGeneAssociationService;
	@Inject ConstructGenomicEntityAssociationService constructGenomicEntityAssociationService;
	@Inject GeneInteractionService geneInteractionService;
	@Inject PhenotypeAnnotationService phenotypeAnnotationService;
	@Inject NcbiTaxonTermService ncbiTaxonTermService;
	@Inject GeneXrefHelper geneXrefHelper;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(geneDAO);
	}

	@Override
	@Transactional
	public ObjectResponse<Gene> update(Gene uiEntity) {
		// GeneView carries crossReferences, related notes and the synonym and secondary ID lists, so this path
		// manages them.
		Gene dbEntity = geneValidator.validateGeneUpdate(uiEntity, true);
		return new ObjectResponse<Gene>(dbEntity);
	}

	@Transactional
	public ObjectResponse<Gene> updateDetail(Gene uiEntity) {
		// GeneDetailView carries none of crossReferences, related notes or the synonym and secondary ID lists, so this
		// path leaves them as they are stored.
		Gene dbEntity = geneValidator.validateGeneUpdate(uiEntity, false);
		return new ObjectResponse<Gene>(dbEntity);
	}

	public ObjectListResponse<CrossReference> getCrossReferences(Long id) {
		return SubResourceListHelper.listResponse(findGeneOrThrow(id).getCrossReferences());
	}

	@Transactional
	public ObjectListResponse<CrossReference> updateCrossReferences(Long id, List<CrossReference> crossReferences) {
		Gene gene = findGeneOrThrow(id);
		geneValidator.validateCrossReferenceReplacement(gene, crossReferences);
		return crossReferenceService.replaceForOwner(gene, crossReferences);
	}

	public ObjectListResponse<GeneSynonymSlotAnnotation> getSynonyms(Long id) {
		return SubResourceListHelper.listResponse(findGeneOrThrow(id).getGeneSynonyms());
	}

	@Transactional
	public ObjectListResponse<GeneSynonymSlotAnnotation> updateSynonyms(Long id, List<GeneSynonymSlotAnnotation> synonyms) {
		Gene gene = findGeneOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(gene, geneValidator.validateSynonymReplacement(gene, synonyms), Gene::getGeneSynonyms, Gene::setGeneSynonyms);
	}

	public ObjectListResponse<GeneSecondaryIdSlotAnnotation> getSecondaryIds(Long id) {
		return SubResourceListHelper.listResponse(findGeneOrThrow(id).getGeneSecondaryIds());
	}

	@Transactional
	public ObjectListResponse<GeneSecondaryIdSlotAnnotation> updateSecondaryIds(Long id, List<GeneSecondaryIdSlotAnnotation> secondaryIds) {
		Gene gene = findGeneOrThrow(id);
		return SubResourceListHelper.replaceSlotAnnotations(gene, geneValidator.validateSecondaryIdReplacement(gene, secondaryIds), Gene::getGeneSecondaryIds, Gene::setGeneSecondaryIds);
	}

	public ObjectListResponse<Note> getRelatedNotes(Long id) {
		return SubResourceListHelper.listResponse(findGeneOrThrow(id).getRelatedNotes());
	}

	@Transactional
	public ObjectListResponse<Note> updateRelatedNotes(Long id, List<Note> relatedNotes) {
		Gene gene = findGeneOrThrow(id);
		return SubResourceListHelper.replaceRelatedNotes(gene, geneValidator.validateRelatedNoteReplacement(gene, relatedNotes));
	}

	private Gene findGeneOrThrow(Long id) {
		Gene gene = geneDAO.find(id);
		if (gene == null) {
			ObjectResponse<Gene> response = new ObjectResponse<>();
			response.addErrorMessage("id", ValidationConstants.INVALID_MESSAGE);
			throw new ApiErrorException(response);
		}
		return gene;
	}

	@Override
	@Transactional
	public ObjectResponse<Gene> create(Gene uiEntity) {
		Gene dbEntity = geneValidator.validateGeneCreate(uiEntity);
		return new ObjectResponse<Gene>(dbEntity);
	}

	@Override
	public ObjectResponse<Gene> upsert(GeneDTO dto) throws ValidationException {
		return upsert(dto, null);
	}

	// @Transactional is load-bearing for addGeneCardsXrefIfHumanGene below, not decoration.
	// validateGeneDTO ends in geneDAO.persist, and nothing above this method opens a transaction —
	// neither GeneExecutor.execLoad, BulkLoadJobExecutor.process nor LoadFileExecutor.runLoad is
	// annotated. Annotating here keeps the gene managed until the helper's own @Transactional
	// joins this transaction. Otherwise the helper would open a fresh context, in which
	// entityManager.persist(gene) sees a detached entity with an assigned id and throws
	// PersistentObjectException.
	// The three sibling entry points (addGeoXref, addBiogridXref, addExpressionAtlasXref) are
	// annotated for the same reason.
	@Override
	@Transactional
	public ObjectResponse<Gene> upsert(GeneDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		ObjectResponse<Gene> response = geneDtoValidator.validateGeneDTO(dto, dataProvider);
		addGeneCardsXrefIfHumanGene(response.getEntity());
		return response;
	}

	/**
	 * SCRUM-6455: attach the GeneCards linkout to human genes as they load.
	 *
	 * Unlike the GEO, BioGRID and Expression Atlas xrefs, which each have their own load supplying
	 * identifiers from a file, GeneCards needs no external data: the HGNC id it keys on is already
	 * the gene's primaryExternalId. So it is derived here rather than given a load of its own.
	 *
	 * The HGNC: prefix is the human-gene test. Every human gene in production carries one — 44,662
	 * of 44,662 under NCBITaxon:9606 — and no non-human gene does, so this leaves MOD genes alone
	 * without needing to resolve a taxon.
	 *
	 * Failure is deliberately silent. The helper looks the page up in the database and returns null
	 * when it is absent, which is the case until v0.53.0.6 has been applied to the environment. A
	 * missing linkout must not fail a gene load or reject the record.
	 */
	private void addGeneCardsXrefIfHumanGene(Gene gene) {
		if (gene == null || StringUtils.isBlank(gene.getPrimaryExternalId())
				|| !gene.getPrimaryExternalId().startsWith("HGNC:")) {
			return;
		}
		if (geneXrefHelper.addGeneCardsCrossReference(gene, gene.getPrimaryExternalId()) == null) {
			Log.debug("GeneCards page (HGNC:" + CrossReferenceConstants.GENECARDS_PAGE_AREA
				+ ") is not registered; skipping the GeneCards cross reference for "
				+ gene.getPrimaryExternalId());
		}
	}

	@Override
	@Transactional
	public ObjectResponse<Gene> deleteById(Long id) {
		deprecateOrDelete(id, true, "Gene DELETE API call", false);
		ObjectResponse<Gene> ret = new ObjectResponse<>();
		return ret;
	}

	/**
	 * Hard-deletes a gene on a curator's request. The gene's own slot annotations, notes and cross references go with
	 * it. Anything listed by {@link #getReferencingReasons} blocks the deletion.
	 *
	 * @param identifierString curie, primary external ID or MOD internal ID of the gene
	 * @return response holding the deleted gene
	 * @throws ApiErrorException when no gene matches or the gene is still referenced
	 */
	@Override
	@Transactional
	public ObjectResponse<Gene> deleteByIdentifier(String identifierString) {
		Gene gene = findByIdentifierString(identifierString);
		if (gene == null) {
			ObjectResponse<Gene> response = new ObjectResponse<>();
			response.setErrorMessage("Could not find Gene with identifier: " + identifierString);
			throw new ApiErrorException(response);
		}

		List<String> referencingReasons = getReferencingReasons(gene);
		if (CollectionUtils.isNotEmpty(referencingReasons)) {
			ObjectResponse<Gene> response = new ObjectResponse<>();
			response.setErrorMessage("Gene " + gene.getIdentifier() + " is in use and cannot be deleted: " + String.join("; ", referencingReasons));
			throw new ApiErrorException(response);
		}

		geneDAO.remove(gene.getId());
		return new ObjectResponse<>(gene);
	}

	/**
	 * The annotations, interactions, orthology and paralogy pairs and associations that reference the gene, each as a
	 * reason it cannot be deleted.
	 *
	 * @param gene the gene to check
	 * @return the reasons, empty when nothing references the gene
	 */
	private List<String> getReferencingReasons(Gene gene) {
		Long id = gene.getId();
		List<String> reasons = new ArrayList<>();
		if (geneDAO.hasReferencingDiseaseAnnotations(id)) {
			reasons.add("Gene is referenced by disease annotation(s)");
		}
		if (geneDAO.hasReferencingPhenotypeAnnotations(id)) {
			reasons.add("Gene is referenced by phenotype annotation(s)");
		}
		if (geneDAO.hasReferencingOrthologyPairs(id)) {
			reasons.add("Gene is referenced by orthology pair(s)");
		}
		if (geneDAO.hasReferencingParalogyPairs(id)) {
			reasons.add("Gene is referenced by paralogy pair(s)");
		}
		if (geneDAO.hasReferencingInteractions(id)) {
			reasons.add("Gene is referenced by interaction(s)");
		}
		if (geneDAO.hasReferencingGeneExpressionAnnotations(id)) {
			reasons.add("Gene is referenced by expression annotation(s)");
		}
		if (CollectionUtils.isNotEmpty(gene.getAlleleGeneAssociations())) {
			reasons.add("Gene has allele association(s)");
		}
		if (CollectionUtils.isNotEmpty(gene.getGeneOntologyAnnotations())) {
			reasons.add("Gene is referenced by gene ontology annotation(s)");
		}
		if (CollectionUtils.isNotEmpty(gene.getSequenceTargetingReagentGeneAssociations())) {
			reasons.add("Gene has sequence targeting reagent association(s)");
		}
		if (CollectionUtils.isNotEmpty(gene.getTranscriptGeneAssociations())) {
			reasons.add("Gene has transcript association(s)");
		}
		if (CollectionUtils.isNotEmpty(gene.getGeneGenomicLocationAssociations())) {
			reasons.add("Gene has genomic location association(s)");
		}
		if (CollectionUtils.isNotEmpty(gene.getConstructGenomicEntityAssociations())) {
			reasons.add("Gene has construct association(s)");
		}
		return reasons;
	}

	@Override
	@Transactional
	public Gene deprecateOrDelete(Long id, Boolean throwApiError, String requestSource, Boolean forceDeprecate) {
		Gene gene = geneDAO.find(id);
		List<String> deprecationReasons = new ArrayList<>();
		if (gene != null) {
			if (forceDeprecate) {
				deprecationReasons.add(ValidationConstants.DEPRECATION_INSTEAD_OF_DELETION_REASON);
			}
			deprecationReasons.addAll(getReferencingReasons(gene));
			if (CollectionUtils.isNotEmpty(deprecationReasons)) {
				if (!gene.getObsolete()) {
					gene.setUpdatedBy(personService.fetchByUniqueIdOrCreate(requestSource));
					gene.setDateUpdated(OffsetDateTime.now());
					gene.setObsolete(true);
					
					Note deprecationNote = noteService.createDeprecationNote(gene.getIdentifier(), requestSource, deprecationReasons);
					if (gene.getRelatedNotes() == null) {
						gene.setRelatedNotes(new ArrayList<>());
					}
					gene.getRelatedNotes().add(deprecationNote);
					
					return geneDAO.persist(gene);
				} else {
					return gene;
				}
			} else {
				geneDAO.remove(id);
			}
		} else {
			String errorMessage = "Could not find Gene with id: " + id;
			if (throwApiError) {
				ObjectResponse<Gene> response = new ObjectResponse<>();
				response.addErrorMessage("id", errorMessage);
				throw new ApiErrorException(response);
			}
			Log.error(errorMessage);
		}
		return null;
	}

	public List<Long> getIdsByDataProvider(BackendBulkDataProvider dataProvider) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.DATA_PROVIDER, dataProvider.sourceOrganization);
		if (StringUtils.equals(dataProvider.sourceOrganization, "RGD")) {
			params.put(EntityFieldConstants.TAXON, dataProvider.canonicalTaxonCurie);
		}
		List<Long> ids = geneDAO.findIdsByParams(params);
		ids.removeIf(Objects::isNull);

		return ids;
	}

	@Transactional
	public void addBiogridXref(String entrezId, BackendBulkDataProvider dataProvider) throws ValidationException {
		NCBITaxonTerm taxon = ncbiTaxonTermService.getByCurie(dataProvider.canonicalTaxonCurie).getEntity();
		if (taxon == null) {
			throw new ObjectValidationException(entrezId, "dataProvider - canonical taxon: " + ValidationConstants.INVALID_MESSAGE + " (" + dataProvider.canonicalTaxonCurie + " not found)");
		}

		Gene allianceGene = null;
		SearchResponse<Gene> searchResponse = findByField("crossReferences.referencedCurie", "NCBI_Gene:" + entrezId);
		if (searchResponse != null) {
			// Need to check that returned gene belongs to MOD corresponding to taxon
			for (Gene searchResult : searchResponse.getResults()) {
				String resultDataProviderCoreGenus = BackendBulkDataProvider.getCoreGenus(searchResult.getDataProvider().getAbbreviation());
				if (taxon.getName().startsWith(resultDataProviderCoreGenus + " ")) {
					allianceGene = searchResult;
					break;
				}
				if (StringUtils.equals(taxon.getCurie(), "NCBITaxon:9606") && StringUtils.equals(searchResult.getDataProvider().getAbbreviation(), "RGD")) {
					allianceGene = searchResult;
					break;
				}
			}
		}
		
		if (allianceGene == null) {
			throw new KnownIssueValidationException("crossReferences - referencedCurie: " + ValidationConstants.INVALID_MESSAGE + " (NCBI_Gene:" + entrezId + ")");
		}
		
		allianceGene = geneXrefHelper.addBiogridCrossReference(allianceGene, "NCBI_Gene:" + entrezId);
		
		if (allianceGene == null) {
			throw new ObjectValidationException(entrezId, "resourceDescriptorPage: " + ValidationConstants.INVALID_MESSAGE + " (NCBI_Gene:biogrid/orcs)");
		}
	}

	@Transactional
	public void addGeoXref(String entrezId, BackendBulkDataProvider dataProvider) throws ValidationException {
		NCBITaxonTerm taxon = ncbiTaxonTermService.getByCurie(dataProvider.canonicalTaxonCurie).getEntity();
		if (taxon == null) {
			throw new ObjectValidationException(entrezId, "dataProvider - canonical taxon: " + ValidationConstants.INVALID_MESSAGE + " (" + dataProvider.canonicalTaxonCurie + " not found)");
		}

		Gene allianceGene = null;
		SearchResponse<Gene> searchResponse = findByField("crossReferences.referencedCurie", "NCBI_Gene:" + entrezId);
		if (searchResponse != null) {
			// Need to check that returned gene belongs to MOD corresponding to taxon
			for (Gene searchResult : searchResponse.getResults()) {
				String resultDataProviderCoreGenus = BackendBulkDataProvider.getCoreGenus(searchResult.getDataProvider().getAbbreviation());
				if (taxon.getName().startsWith(resultDataProviderCoreGenus + " ")) {
					allianceGene = searchResult;
					break;
				}
				if (StringUtils.equals(taxon.getCurie(), "NCBITaxon:9606") && StringUtils.equals(searchResult.getDataProvider().getAbbreviation(), "RGD")) {
					allianceGene = searchResult;
					break;
				}
			}
		}
		
		if (allianceGene == null) {
			throw new KnownIssueValidationException("crossReferences - referencedCurie: " + ValidationConstants.INVALID_MESSAGE + " (NCBI_Gene:" + entrezId + ")");
		}
		
		allianceGene = geneXrefHelper.addGeoCrossReference(allianceGene, "NCBI_Gene:" + entrezId);
		
		if (allianceGene == null) {
			throw new ObjectValidationException(entrezId, "resourceDescriptorPage: " + ValidationConstants.INVALID_MESSAGE + " (NCBI_Gene:gene/other_expression)");
		}
	}

	@Transactional
	public void addExpressionAtlasXref(String identifier, BackendBulkDataProvider dataProvider) throws ValidationException {
		NCBITaxonTerm taxon = ncbiTaxonTermService.getByCurie(dataProvider.canonicalTaxonCurie).getEntity();
		if (taxon == null) {
			throw new ObjectValidationException(identifier, "dataProvider - canonical taxon: " + ValidationConstants.INVALID_MESSAGE + " (" + dataProvider.canonicalTaxonCurie + " not found)");
		}

		
		String searchField;
		String searchValue;
		String referencedCurie;
		String resourceDescriptorPrefix;
		switch (dataProvider) {
			case FB -> {
				searchField = "primaryExternalId";
				searchValue = "FB:" + identifier;
				referencedCurie = searchValue;
				resourceDescriptorPrefix = "FB";
			}
			case SGD -> {
				searchField = "geneSymbol.displayText";
				searchValue = identifier;
				referencedCurie = "SGD:" + identifier;
				resourceDescriptorPrefix = "SGD";
			}
			default -> {
				searchField = "crossReferences.referencedCurie";
				searchValue = "ENSEMBL:" + identifier;
				referencedCurie = searchValue;
				resourceDescriptorPrefix = "ENSEMBL";
			}
		}
		
		Gene allianceGene = null;
		SearchResponse<Gene> searchResponse = findByField(searchField, searchValue);
		if (searchResponse != null) {
			// Need to check that returned gene belongs to MOD corresponding to taxon
			for (Gene searchResult : searchResponse.getResults()) {
				String resultDataProviderCoreGenus = BackendBulkDataProvider.getCoreGenus(searchResult.getDataProvider().getAbbreviation());
				if (taxon.getName().startsWith(resultDataProviderCoreGenus + " ")) {
					allianceGene = searchResult;
					break;
				}
				if (StringUtils.equals(taxon.getCurie(), "NCBITaxon:9606") && StringUtils.equals(searchResult.getDataProvider().getAbbreviation(), "RGD")) {
					allianceGene = searchResult;
					break;
				}
			}
		}
		
		if (allianceGene == null) {
			throw new KnownIssueValidationException(searchField + ": " + ValidationConstants.INVALID_MESSAGE + " (" + searchValue + ")");
		}
		
		allianceGene = geneXrefHelper.addExpressionAtlasXref(allianceGene, resourceDescriptorPrefix, referencedCurie);
		
		if (allianceGene == null) {
			throw new ObjectValidationException(identifier, "resourceDescriptorPage: " + ValidationConstants.INVALID_MESSAGE + " (" + resourceDescriptorPrefix + ":expression_atlas)");
		}
	}

	@Override
	@Transactional
	public void updatePopularity(String curie, Double popularity) {
		SearchResponse<Gene> searchResponse = findByField("primaryExternalId", curie);
		if (searchResponse != null) {
			Gene gene = searchResponse.getSingleResult();
			gene.setPopularity(popularity);
		}
	}

	public List<Long> getAllIds() {
		return geneDAO.getAllIds();
	}

	public List<Gene> findByIds(List<Long> ids) {
		return geneDAO.findByIds(ids);
	}

	public Map<Long, Set<String>> getReferencesByGeneIds(List<Long> ids) {
		return geneDAO.getReferencesByGeneIds(ids);
	}

	// --- Batch assembly for GeneSearchResultDocument ---

	private static final Set<String> BIOTYPE_LEVEL_0 = Set.of(
		"protein_coding_gene", "pseudogene", "ncRNA_gene", "other_gene"
	);

	private static final Set<String> BIOTYPE_LEVEL_1 = Set.of(
		"unclassified_ncRNA_gene", "lncRNA_gene", "piRNA_gene", "miRNA_gene",
		"snoRNA_gene", "tRNA_gene", "snRNA_gene", "rRNA_gene", "enzymatic_RNA_gene",
		"SRP_RNA_gene", "scRNA_gene", "RNase_P_RNA_gene", "telomerase_RNA_gene",
		"RNase_MRP_RNA_gene", "unclassified_gene", "heritable_phenotypic_marker",
		"gene_segment", "pseudogenic_gene_segment", "transposable_element_gene",
		"blocked_reading_frame"
	);

	private static final Set<String> BIOTYPE_LEVEL_2 = Set.of(
		"unclassified_lncRNA_gene", "lncRNA_gene", "antisense_lncRNA_gene",
		"sense_intronic_ncRNA_gene", "bidirectional_promoter_lncRNA",
		"sense_overlap_ncRNA_gene"
	);

	public List<GeneSearchResultDocument> buildSearchResultDocuments(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}

		// Run all batch queries in parallel
		ExecutorService executor = Executors.newFixedThreadPool(16);
		CompletableFuture<List<Object[]>> baseInfoFuture = CompletableFuture.supplyAsync(() -> geneDAO.getBaseGeneInfo(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> soAncestorsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getSoTermAncestors(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> synonymsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneSynonyms(geneIds), executor);
		CompletableFuture<Map<Long, String>> systematicNamesFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneSystematicNames(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> secondaryIdsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneSecondaryIds(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> crossRefsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneCrossReferences(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> chromosomesFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneChromosomes(geneIds), executor);
		CompletableFuture<List<Object[]>> allelesFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneAlleles(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> phenotypesFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGenePhenotypeStatements(geneIds), executor);
		CompletableFuture<List<Object[]>> directDiseaseFuture = CompletableFuture.supplyAsync(() -> geneDAO.getDirectGeneDiseases(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> strictOrthoFuture = CompletableFuture.supplyAsync(() -> geneDAO.getStrictOrthologySymbols(geneIds), executor);
		CompletableFuture<List<Object[]>> orthoDiseaseFuture = CompletableFuture.supplyAsync(() -> geneDAO.getOrthologDiseases(geneIds), executor);
		CompletableFuture<List<Object[]>> goFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneGoTerms(geneIds), executor);
		CompletableFuture<List<Object[]>> subcellularFuture = CompletableFuture.supplyAsync(() -> geneDAO.getExpressionSubcellularCC(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> anatomicalFuture = CompletableFuture.supplyAsync(() -> geneDAO.getExpressionAnatomical(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> anatomicalSlimFuture = CompletableFuture.supplyAsync(() -> geneDAO.getExpressionAnatomicalSlim(geneIds), executor);
		CompletableFuture<List<Object[]>> whereExpressedFuture = CompletableFuture.supplyAsync(() -> geneDAO.getWhereExpressedAndStages(geneIds), executor);
		CompletableFuture<List<Object[]>> descriptionFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneDescriptions(geneIds), executor);
		CompletableFuture<List<Object[]>> modelsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneModels(geneIds), executor);
		CompletableFuture<Map<Long, Set<String>>> diseaseAgrSlimFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneDiseaseAgrSlim(geneIds), executor);
		CompletableFuture<Map<Long, Long>> diseaseCountsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneDiseaseCounts(geneIds), executor);
		CompletableFuture<Map<Long, Long>> alleleCountsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneAlleleCounts(geneIds), executor);
		CompletableFuture<Map<Long, Long>> goTermCountsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneGoTermCounts(geneIds), executor);
		CompletableFuture<Map<Long, Long>> modelCountsFuture = CompletableFuture.supplyAsync(() -> geneDAO.getGeneModelCounts(geneIds), executor);

		CompletableFuture.allOf(baseInfoFuture, soAncestorsFuture, synonymsFuture, systematicNamesFuture, secondaryIdsFuture,
			crossRefsFuture, chromosomesFuture, allelesFuture, phenotypesFuture, directDiseaseFuture,
			strictOrthoFuture, orthoDiseaseFuture, goFuture, subcellularFuture, anatomicalFuture,
			anatomicalSlimFuture, whereExpressedFuture, descriptionFuture, modelsFuture, diseaseAgrSlimFuture,
			diseaseCountsFuture, alleleCountsFuture, goTermCountsFuture, modelCountsFuture).join();
		executor.shutdown();

		List<Object[]> baseInfoRows = baseInfoFuture.join();
		Map<Long, Set<String>> soAncestors = soAncestorsFuture.join();
		Map<Long, Set<String>> synonyms = synonymsFuture.join();
		Map<Long, String> systematicNames = systematicNamesFuture.join();
		Map<Long, Set<String>> secondaryIds = secondaryIdsFuture.join();
		Map<Long, Set<String>> crossRefs = crossRefsFuture.join();
		Map<Long, Set<String>> chromosomes = chromosomesFuture.join();
		List<Object[]> alleleRows = allelesFuture.join();
		Map<Long, Set<String>> phenotypes = phenotypesFuture.join();
		List<Object[]> directDiseaseRows = directDiseaseFuture.join();
		Map<Long, Set<String>> strictOrthoSymbols = strictOrthoFuture.join();
		List<Object[]> orthoDiseaseRows = orthoDiseaseFuture.join();
		List<Object[]> goRows = goFuture.join();
		List<Object[]> subcellularRows = subcellularFuture.join();
		Map<Long, Set<String>> anatomical = anatomicalFuture.join();
		Map<Long, Set<String>> anatomicalSlim = anatomicalSlimFuture.join();
		List<Object[]> whereExpressedRows = whereExpressedFuture.join();
		List<Object[]> descriptionRows = descriptionFuture.join();
		List<Object[]> modelRows = modelsFuture.join();
		Map<Long, Set<String>> diseaseAgrSlim = diseaseAgrSlimFuture.join();
		Map<Long, Long> diseaseCounts = diseaseCountsFuture.join();
		Map<Long, Long> alleleCounts = alleleCountsFuture.join();
		Map<Long, Long> goTermCounts = goTermCountsFuture.join();
		Map<Long, Long> modelCounts = modelCountsFuture.join();
		Map<Long, Set<String>> alleles = new HashMap<>();
		Map<Long, Set<String>> alleleIds = new HashMap<>();
		collectNamesAndIds(alleleRows, alleles, alleleIds);
		Map<Long, Set<String>> models = new HashMap<>();
		Map<Long, Set<String>> modelIds = new HashMap<>();
		collectNamesAndIds(modelRows, models, modelIds);

		// Build base documents from Q1
		Map<Long, GeneSearchResultDocument> docMap = new HashMap<>();
		Map<Long, String> speciesAbbrevMap = new HashMap<>();
		for (Object[] row : baseInfoRows) {
			Long id = (Long) row[0];
			GeneSearchResultDocument doc = new GeneSearchResultDocument();
			doc.setCurie((String) row[1]);

			String fullName = (String) row[2];
			String taxonName = (String) row[3];
			String speciesAbbrev = (String) row[4];
			String symbol = (String) row[5];
			String soTermCurie = (String) row[6];
			String soTermName = (String) row[7];
			if (speciesAbbrev != null) {
				speciesAbbrevMap.put(id, speciesAbbrev);
			}

			if (fullName != null) {
				doc.setName(fullName);
			}
			if (symbol != null && speciesAbbrev != null) {
				doc.setNameKey(symbol + " (" + speciesAbbrev + ")");
			} else if (symbol != null) {
				doc.setNameKey(symbol);
			}

			if (taxonName != null) {
				doc.setSpecies(taxonName);
			}
			doc.setSymbol(symbol);
			doc.setSoTermId(soTermCurie);
			doc.setSoTermName(soTermName);

			docMap.put(id, doc);
		}

		// Q2: Biotypes from SO term ancestors
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			Long id = entry.getKey();
			GeneSearchResultDocument doc = entry.getValue();
			if (doc.getSoTermName() != null) {
				Set<String> ancestors = soAncestors.getOrDefault(id, new HashSet<>());
				Set<String> biotypes = new HashSet<>(ancestors);
				biotypes.add(doc.getSoTermName());
				doc.setBiotypes(biotypes);
				doc.setSoTermNameWithParents(new HashSet<>(biotypes));
				handleBioTypes(doc);
				// Sync soTermNameWithParents with biotypes after handleBioTypes adds items
				doc.setSoTermNameWithParents(new HashSet<>(doc.getBiotypes()));
			}
		}

		// Q3-Q7: Simple set fields
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			Long id = entry.getKey();
			GeneSearchResultDocument doc = entry.getValue();
			Set<String> geneSynonyms = new HashSet<>(synonyms.getOrDefault(id, new HashSet<>()));
			if (doc.getName() != null) {
				geneSynonyms.add(doc.getName());
			}
			if (doc.getSymbol() != null) {
				geneSynonyms.add(doc.getSymbol());
			}
			doc.setSynonyms(geneSynonyms);
			doc.setSystematicName(systematicNames.get(id));
			doc.setSecondaryIds(secondaryIds.getOrDefault(id, new HashSet<>()));
			doc.setCrossReferences(crossRefs.getOrDefault(id, new HashSet<>()));
			doc.setChromosomes(chromosomes.getOrDefault(id, new HashSet<>()));
			Set<String> rawAlleles = alleles.getOrDefault(id, new HashSet<>());
			String abbrev = speciesAbbrevMap.get(id);
			if (abbrev != null && !rawAlleles.isEmpty()) {
				Set<String> formattedAlleles = new HashSet<>();
				for (String allele : rawAlleles) {
					formattedAlleles.add(allele + " (" + abbrev + ")");
				}
				doc.setAlleles(formattedAlleles);
			} else {
				doc.setAlleles(rawAlleles);
			}
			doc.setAlleleIds(alleleIds.getOrDefault(id, new HashSet<>()));
		}

		// Q8: Phenotype statements
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			entry.getValue().setPhenotypeStatements(phenotypes.getOrDefault(entry.getKey(), new HashSet<>()));
		}

		// Q9 + Q10b: Diseases (direct gene + ortholog)
		Map<Long, Set<String>> diseases = new HashMap<>();
		Map<Long, Set<String>> diseasesWithParents = new HashMap<>();
		Map<Long, Set<String>> diseaseIdsWithParents = new HashMap<>();
		List<Object[]> diseaseRows = new ArrayList<>(directDiseaseRows);
		diseaseRows.addAll(orthoDiseaseRows);
		for (Object[] row : diseaseRows) {
			Long id = (Long) row[0];
			String diseaseName = (String) row[1];
			String ancestorName = (String) row[2];
			String diseaseCurie = (String) row[3];
			String ancestorCurie = (String) row[4];
			if (diseaseName != null) {
				diseases.computeIfAbsent(id, k -> new HashSet<>()).add(diseaseName);
				diseasesWithParents.computeIfAbsent(id, k -> new HashSet<>()).add(diseaseName);
			}
			if (ancestorName != null) {
				diseasesWithParents.computeIfAbsent(id, k -> new HashSet<>()).add(ancestorName);
			}
			SearchResultDocumentHelper.addIfNotNull(diseaseIdsWithParents, id, diseaseCurie);
			SearchResultDocumentHelper.addIfNotNull(diseaseIdsWithParents, id, ancestorCurie);
		}
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			Long id = entry.getKey();
			GeneSearchResultDocument doc = entry.getValue();
			doc.setDiseases(diseases.getOrDefault(id, new HashSet<>()));
			doc.setDiseasesWithParents(diseasesWithParents.getOrDefault(id, new HashSet<>()));
			doc.setDiseaseIdsWithParents(diseaseIdsWithParents.getOrDefault(id, new HashSet<>()));
			doc.setDiseasesAgrSlim(diseaseAgrSlim.getOrDefault(id, new HashSet<>()));
		}

		// Q10a: Strict orthology symbols
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			entry.getValue().setStrictOrthologySymbols(strictOrthoSymbols.getOrDefault(entry.getKey(), new HashSet<>()));
		}

		// Q11: GO terms (namespace-based)
		Map<Long, Set<String>> ccWithParents = new HashMap<>();
		Map<Long, Set<String>> ccAgrSlim = new HashMap<>();
		Map<Long, Set<String>> bpWithParents = new HashMap<>();
		Map<Long, Set<String>> bpAgrSlim = new HashMap<>();
		Map<Long, Set<String>> mfWithParents = new HashMap<>();
		Map<Long, Set<String>> mfAgrSlim = new HashMap<>();
		Map<Long, Set<String>> ccIdsWithParents = new HashMap<>();
		Map<Long, Set<String>> bpIdsWithParents = new HashMap<>();
		Map<Long, Set<String>> mfIdsWithParents = new HashMap<>();
		for (Object[] row : goRows) {
			Long id = (Long) row[0];
			String namespace = (String) row[1];
			String termName = (String) row[2];
			boolean isAgrSlim = row[3] != null && (Boolean) row[3];
			String termCurie = (String) row[4];
			if (namespace == null || termName == null) {
				continue;
			}
			switch (namespace) {
				case OntologyConstants.GO_CELLULAR_COMPONENT_NAMESPACE -> {
					ccWithParents.computeIfAbsent(id, k -> new HashSet<>()).add(termName);
					SearchResultDocumentHelper.addIfNotNull(ccIdsWithParents, id, termCurie);
					if (isAgrSlim) {
						ccAgrSlim.computeIfAbsent(id, k -> new HashSet<>()).add(termName);
					}
				}
				case OntologyConstants.GO_BIOLOGICAL_PROCESS_NAMESPACE -> {
					bpWithParents.computeIfAbsent(id, k -> new HashSet<>()).add(termName);
					SearchResultDocumentHelper.addIfNotNull(bpIdsWithParents, id, termCurie);
					if (isAgrSlim) {
						bpAgrSlim.computeIfAbsent(id, k -> new HashSet<>()).add(termName);
					}
				}
				case OntologyConstants.GO_MOLECULAR_FUNCTION_NAMESPACE -> {
					mfWithParents.computeIfAbsent(id, k -> new HashSet<>()).add(termName);
					SearchResultDocumentHelper.addIfNotNull(mfIdsWithParents, id, termCurie);
					if (isAgrSlim) {
						mfAgrSlim.computeIfAbsent(id, k -> new HashSet<>()).add(termName);
					}
				}
				default -> { }
			}
		}
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			Long id = entry.getKey();
			GeneSearchResultDocument doc = entry.getValue();
			doc.setCellularComponentWithParents(ccWithParents.getOrDefault(id, new HashSet<>()));
			doc.setCellularComponentAgrSlim(ccAgrSlim.getOrDefault(id, new HashSet<>()));
			doc.setBiologicalProcessWithParents(bpWithParents.getOrDefault(id, new HashSet<>()));
			doc.setBiologicalProcessAgrSlim(bpAgrSlim.getOrDefault(id, new HashSet<>()));
			doc.setMolecularFunctionWithParents(mfWithParents.getOrDefault(id, new HashSet<>()));
			doc.setMolecularFunctionAgrSlim(mfAgrSlim.getOrDefault(id, new HashSet<>()));
			doc.setCellularComponentIdsWithParents(ccIdsWithParents.getOrDefault(id, new HashSet<>()));
			doc.setBiologicalProcessIdsWithParents(bpIdsWithParents.getOrDefault(id, new HashSet<>()));
			doc.setMolecularFunctionIdsWithParents(mfIdsWithParents.getOrDefault(id, new HashSet<>()));
		}

		// Q12: Expression subcellular CC
		Map<Long, Set<String>> subCCWithParents = new HashMap<>();
		Map<Long, Set<String>> subCCAgrSlim = new HashMap<>();
		Map<Long, Set<String>> subCCIdsWithParents = new HashMap<>();
		for (Object[] row : subcellularRows) {
			Long id = (Long) row[0];
			String termName = (String) row[1];
			boolean isAgrSlim = row[2] != null && (Boolean) row[2];
			String termCurie = (String) row[3];
			if (termName != null) {
				subCCWithParents.computeIfAbsent(id, k -> new HashSet<>()).add(termName);
				SearchResultDocumentHelper.addIfNotNull(subCCIdsWithParents, id, termCurie);
				if (isAgrSlim) {
					subCCAgrSlim.computeIfAbsent(id, k -> new HashSet<>()).add(termName);
				}
			}
		}
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			Long id = entry.getKey();
			GeneSearchResultDocument doc = entry.getValue();
			doc.setSubcellularExpressionWithParents(subCCWithParents.getOrDefault(id, new HashSet<>()));
			doc.setSubcellularExpressionAgrSlim(subCCAgrSlim.getOrDefault(id, new HashSet<>()));
			doc.setSubcellularExpressionIdsWithParents(subCCIdsWithParents.getOrDefault(id, new HashSet<>()));
		}

		// Q13: Expression anatomical
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			entry.getValue().setAnatomicalExpressionSlim(anatomicalSlim.getOrDefault(entry.getKey(), new HashSet<>()));
			entry.getValue().setAnatomicalExpressionWithParents(anatomical.getOrDefault(entry.getKey(), new HashSet<>()));
		}

		// Q14: Where expressed + expression stages
		Map<Long, Set<String>> whereExpressed = new HashMap<>();
		Map<Long, Set<String>> expressionStages = new HashMap<>();
		for (Object[] row : whereExpressedRows) {
			Long id = (Long) row[0];
			String whereExpr = (String) row[1];
			String stage = (String) row[2];
			if (whereExpr != null) {
				whereExpressed.computeIfAbsent(id, k -> new HashSet<>()).add(whereExpr);
			}
			if (stage != null) {
				expressionStages.computeIfAbsent(id, k -> new HashSet<>()).add(stage);
			}
		}
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			Long id = entry.getKey();
			GeneSearchResultDocument doc = entry.getValue();
			doc.setWhereExpressed(whereExpressed.getOrDefault(id, new HashSet<>()));
			doc.setExpressionStages(expressionStages.getOrDefault(id, new HashSet<>()));
		}

		// Q15: Gene descriptions
		for (Object[] row : descriptionRows) {
			Long id = (Long) row[0];
			String noteType = (String) row[1];
			String freetext = (String) row[2];
			GeneSearchResultDocument doc = docMap.get(id);
			if (doc != null && freetext != null) {
				if ("automated_gene_description".equals(noteType)) {
					doc.setAutomatedGeneDescription(freetext);
				} else if ("MOD_provided_gene_description".equals(noteType)) {
					doc.setGeneDescription(freetext);
				}
			}
		}

		// Q16: Models (Gene -> Allele -> AGM)
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			Long id = entry.getKey();
			Set<String> rawModels = models.getOrDefault(id, new HashSet<>());
			String abbrev = speciesAbbrevMap.get(id);
			if (abbrev != null && !rawModels.isEmpty()) {
				Set<String> formattedModels = new HashSet<>();
				for (String model : rawModels) {
					formattedModels.add(model + " (" + abbrev + ")");
				}
				entry.getValue().setModels(formattedModels);
			} else {
				entry.getValue().setModels(rawModels);
			}
			entry.getValue().setModelIds(modelIds.getOrDefault(id, new HashSet<>()));
		}

		// Q17: Related data links, each count is the number of target docs whose geneIds list contains this gene
		for (Map.Entry<Long, GeneSearchResultDocument> entry : docMap.entrySet()) {
			Long id = entry.getKey();
			GeneSearchResultDocument doc = entry.getValue();
			List<RelatedDataLink> relatedData = new ArrayList<>();
			String sourceName = doc.getCurie();
			SearchResultDocumentHelper.addRelatedDataLink(relatedData, SearchResultConstants.DISEASE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, sourceName, diseaseCounts.get(id));
			SearchResultDocumentHelper.addRelatedDataLink(relatedData, SearchResultConstants.ALLELE_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, sourceName, alleleCounts.get(id));
			SearchResultDocumentHelper.addRelatedDataLink(relatedData, SearchResultConstants.GO_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, sourceName, goTermCounts.get(id));
			SearchResultDocumentHelper.addRelatedDataLink(relatedData, SearchResultConstants.MODEL_CATEGORY, SearchResultConstants.GENE_IDS_FIELD, sourceName, modelCounts.get(id));
			doc.setRelatedData(relatedData);
		}

		// Return documents in input order
		List<GeneSearchResultDocument> result = new ArrayList<>();
		for (Long id : geneIds) {
			GeneSearchResultDocument doc = docMap.get(id);
			if (doc != null) {
				result.add(doc);
			}
		}
		return result;
	}

	private static void collectNamesAndIds(List<Object[]> rows, Map<Long, Set<String>> names, Map<Long, Set<String>> ids) {
		for (Object[] row : rows) {
			Long id = (Long) row[0];
			SearchResultDocumentHelper.addIfNotNull(names, id, (String) row[1]);
			SearchResultDocumentHelper.addIfNotNull(ids, id, (String) row[2]);
		}
	}

	private static void handleBioTypes(GeneSearchResultDocument doc) {
		Set<String> allBiotypes = doc.getBiotypes();

		doc.setBiotype0(new HashSet<String>());
		doc.getBiotype0().add(doc.getSoTermName());
		doc.setBiotype0(new HashSet<>(CollectionUtils.intersection(allBiotypes, BIOTYPE_LEVEL_0)));
		doc.setBiotype1(new HashSet<>(CollectionUtils.intersection(allBiotypes, BIOTYPE_LEVEL_1)));
		doc.setBiotype2(new HashSet<>(CollectionUtils.intersection(allBiotypes, BIOTYPE_LEVEL_2)));

		if (doc.getBiotypes().contains("ncRNA_gene") && CollectionUtils.isEmpty(doc.getBiotype1())) {
			doc.getBiotypes().add("unclassified ncRNA gene");
			doc.getBiotype1().add("unclassified ncRNA gene");
		}

		if (doc.getBiotypes().contains("lncRNA_gene") && CollectionUtils.isEmpty(doc.getBiotype2())) {
			doc.getBiotypes().add("unclassified lncRNA gene");
			doc.getBiotype2().add("unclassified lncRNA gene");
		}

		if (CollectionUtils.isEmpty(doc.getBiotype0())) {
			doc.getBiotypes().add("other_gene");
			doc.getBiotype0().add("other_gene");

			if ("gene".equals(doc.getSoTermName())) {
				doc.getBiotype1().add("unclassified gene");
			}
			if ("biological_region".equals(doc.getSoTermName())) {
				doc.getBiotype1().add("unclassified biological region");
			}

			doc.getBiotypes().addAll(doc.getBiotype1());
		}
	}
}
