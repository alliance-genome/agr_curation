package org.alliancegenome.curation_api.dao;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.constants.YeastStrainTaxonConstants;
import org.alliancegenome.curation_api.dao.associations.AgmAlleleAssociationDAO;
import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.dao.slotAnnotations.AlleleSymbolSlotAnnotationDAO;


import org.alliancegenome.curation_api.model.document.es.AlleleSummaryDocument;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.AssemblyComponent;
import org.alliancegenome.curation_api.model.entities.GenomeAssembly;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Organization;
import org.alliancegenome.curation_api.model.entities.PredictedVariantConsequence;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptorPage;
import org.alliancegenome.curation_api.model.entities.Species;
import org.alliancegenome.curation_api.model.entities.Transcript;
import org.alliancegenome.curation_api.model.entities.Variant;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.AlleleGeneAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CuratedVariantGenomicLocationAssociation;
import org.alliancegenome.curation_api.model.entities.associations.TranscriptGeneAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.NCBITaxonTerm;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AlleleSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AlleleSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.GeneSymbolSlotAnnotation;
import org.alliancegenome.curation_api.model.input.Pagination;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.helpers.SearchResultDocumentHelper;
import org.apache.commons.collections.CollectionUtils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.Query;

@ApplicationScoped
public class AlleleDAO extends BaseCurieSQLDAO<Allele> {

	@Inject
	GeneDiseaseAnnotationDAO geneDiseaseAnnotationDAO;
	@Inject
	AlleleDiseaseAnnotationDAO alleleDiseaseAnnotationDAO;
	@Inject
	AGMDiseaseAnnotationDAO agmDiseaseAnnotationDAO;
	@Inject
	AllelePhenotypeAnnotationDAO allelePhenotypeAnnotationDAO;
	@Inject
	AGMPhenotypeAnnotationDAO agmPhenotypeAnnotationDAO;
	@Inject
	AgmAlleleAssociationDAO agmAlleleAssociationDAO;
	@Inject
	HTPExpressionDatasetSampleAnnotationDAO htpExpressionDatasetSampleAnnotationDAO;
	@Inject
	GeneGeneticInteractionDAO geneGeneticInteractionDAO;
	@Inject
	AlleleSymbolSlotAnnotationDAO alleleSymbolSlotAnnotationDAO;

	protected AlleleDAO() {
		super(Allele.class);
	}

	public Boolean hasReferencingDiseaseAnnotations(Long alleleId) {

		Map<String, Object> alleleDaParams = new HashMap<>();
		alleleDaParams.put("query_operator", "or");
		alleleDaParams.put(EntityFieldConstants.DA_SUBJECT + ".id", alleleId);
		alleleDaParams.put(EntityFieldConstants.DA_MODIFIER_ALLELES + ".id", alleleId);
		List<Long> results = alleleDiseaseAnnotationDAO.findIdsByParams(alleleDaParams);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> agmDaParams = new HashMap<>();
		agmDaParams.put("query_operator", "or");
		agmDaParams.put(EntityFieldConstants.ASSERTED_ALLELES + ".id", alleleId);
		agmDaParams.put(EntityFieldConstants.INFERRED_ALLELE + ".id", alleleId);
		agmDaParams.put(EntityFieldConstants.DA_MODIFIER_ALLELES + ".id", alleleId);
		results = agmDiseaseAnnotationDAO.findIdsByParams(agmDaParams);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> geneDaParams = new HashMap<>();
		geneDaParams.put(EntityFieldConstants.DA_MODIFIER_ALLELES + ".id", alleleId);
		results = geneDiseaseAnnotationDAO.findIdsByParams(geneDaParams);

		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingPhenotypeAnnotations(Long alleleId) {

		Map<String, Object> allelePaParams = new HashMap<>();
		allelePaParams.put(EntityFieldConstants.PA_SUBJECT + ".id", alleleId);
		List<Long> results = allelePhenotypeAnnotationDAO.findIdsByParams(allelePaParams);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> agmPaParams = new HashMap<>();
		agmPaParams.put("query_operator", "or");
		agmPaParams.put(EntityFieldConstants.ASSERTED_ALLELES + ".id", alleleId);
		agmPaParams.put(EntityFieldConstants.INFERRED_ALLELE + ".id", alleleId);
		results = agmPhenotypeAnnotationDAO.findIdsByParams(agmPaParams);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingAgmAlleleAssociations(Long alleleId) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.AGM_ALLELE_ASSOCIATION_OBJECT + ".id", alleleId);
		List<Long> results = agmAlleleAssociationDAO.findIdsByParams(params);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingHTPExpressionDatasetSampleAnnotation(Long alleleId) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.GENOMIC_INFORMATION_ALLELE + ".id", alleleId);
		List<Long> results = htpExpressionDatasetSampleAnnotationDAO.findIdsByParams(params);

		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingGeneGeneticInteractions(Long alleleId) {
		Map<String, Object> params = new HashMap<>();
		params.put("query_operator", "or");
		params.put("interactorAGeneticPerturbation.id", alleleId);
		params.put("interactorBGeneticPerturbation.id", alleleId);
		List<Long> results = geneGeneticInteractionDAO.findIdsByParams(params);
		return CollectionUtils.isNotEmpty(results);
	}

	/**
	 * Whether a non-obsolete allele other than {@code excludeId} has this symbol display text and taxon. The query
	 * starts from the symbols themselves, because a path through {@code Allele.alleleSymbol} also reaches the allele's
	 * synonyms and full name, which are held in the same table.
	 *
	 * @param displayText symbol display text to match
	 * @param taxonId id of the taxon to match
	 * @param excludeId id of the allele being validated, or null for a new allele
	 */
	public Boolean hasAlleleWithSymbolAndTaxon(String displayText, Long taxonId, Long excludeId) {
		Map<String, Object> params = new HashMap<>();
		params.put("displayText", displayText);
		params.put("singleAllele.taxon.id", taxonId);
		params.put("singleAllele.obsolete", false);
		return alleleSymbolSlotAnnotationDAO.findByParams(params).getResults().stream()
			.anyMatch(symbol -> !symbol.getSingleAllele().getId().equals(excludeId));
	}

	public List<String> getAllAllelePrimaryExternalIds() {
		String sql = """
				SELECT be.primaryexternalid
				FROM biologicalentity be, allele as a
				WHERE be.id = a.id and be.primaryexternalid is not NULL
			""";

		Query query = entityManager.createNativeQuery(sql);
		List<Object> objects = query.getResultList();
		List<String> list = new ArrayList<>();

		objects.forEach(object -> {
			list.add((String) object);
		});

		return list;
	}

	public SearchResponse<AlleleSummaryDocument> findAllelesForSummary(Pagination pagination, Map<String, Object> params) {

		String baseCountQuery = """
			SELECT count( a.id)
			""";
		String baseSelectQuery = """
			SELECT
			a.id,
			b.primaryExternalId,
			b.curie,
			b.modInternalId,
			s.formatText,
			s.displayText,
			ot.curie,
			ot.name,
			cr.referencedCurie,
			cr.displayName,
			rd.name,
			rd.urltemplate,
			org.id,
			org.abbreviation,
			org.fullname,
			org.shortname
			""";
		// Build cursor condition for optimization
		String cursorCondition = "";
		boolean useCursorCondition = false;
		if (pagination.getCursor() != null) {
			cursorCondition = " AND a.id > :cursor";
			useCursorCondition = true;
		}

		String baseQuery = """
			FROM Allele a
			INNER JOIN BiologicalEntity b ON b.id = a.id AND b.obsolete = false AND b.internal = false
			INNER JOIN SlotAnnotation s ON a.id = s.singleallele_id
				AND s.slotannotationtype = 'AlleleSymbolSlotAnnotation'
				AND s.formatText IS NOT NULL
			INNER JOIN OntologyTerm ot ON ot.id = b.taxon_id
			INNER JOIN CrossReference cr ON cr.id = b.dataprovidercrossreference_id
			INNER JOIN resourceDescriptorPage rd ON rd.id = cr.resourcedescriptorpage_id
			INNER JOIN organization org ON org.id = b.dataprovider_id
			""" + cursorCondition;

		Query query;
		if (pagination.getPage() == 0 && pagination.getLimit() == 0) {
			query = entityManager.createNativeQuery(baseCountQuery + baseQuery);
			if (useCursorCondition) {
				query.setParameter("cursor", pagination.getCursor());
			}
			SearchResponse<AlleleSummaryDocument> emptyResponse = new SearchResponse<>();
			emptyResponse.setResults(new ArrayList<>());
			Long totalCount = (Long) query.getSingleResult();
			emptyResponse.setTotalResults(totalCount);
			return emptyResponse;
		} else {
			query = entityManager.createNativeQuery(baseSelectQuery + baseQuery + " ORDER BY a.id");

			if (useCursorCondition) {
				query.setParameter("cursor", pagination.getCursor());
			}

			// Use cursor-based pagination if cursor is provided, otherwise fall back to
			// offset
			if (pagination.getCursor() != null) {
				// For cursor-based pagination, we don't need OFFSET
				query.setMaxResults(pagination.getLimit());
			} else {
				// Traditional offset-based pagination
				query.setFirstResult(pagination.getPage() * pagination.getLimit());
				query.setMaxResults(pagination.getLimit());
			}
		}

		List<Object[]> results = query.getResultList();

		List<Allele> alleles = buildAllelesFromResults(results);

		List<AlleleSummaryDocument> docs = enrichAllelesAndBuildDocuments(alleles);

		SearchResponse<AlleleSummaryDocument> response = new SearchResponse<>();
		response.setResults(docs);
		response.setTotalResults(alleles.size());

		// Set nextCursor for cursor-based pagination
		if (!alleles.isEmpty() && pagination.getCursor() != null) {
			Long lastId = alleles.get(alleles.size() - 1).getId();
			response.setNextCursor(lastId);
		}

		return response;
	}

	public List<Long> getAllAlleleSummaryIds() {
		String sql = """
			SELECT a.id
			FROM Allele a
			INNER JOIN BiologicalEntity b ON b.id = a.id AND b.obsolete = false AND b.internal = false
			LEFT JOIN slotannotation sa ON sa.singleallele_id = a.id AND sa.slotannotationtype = 'AlleleFullNameSlotAnnotation'
			WHERE sa.displaytext IS NULL OR sa.displaytext <> :wildType
			ORDER BY a.id
			""";

		Query query = entityManager.createNativeQuery(sql);
		query.setParameter("wildType", SearchResultConstants.WILD_TYPE_ALLELE_FULL_NAME);
		List<Object> results = query.getResultList();
		return results.stream().map(obj -> (Long) obj).collect(Collectors.toList());
	}

	public SearchResponse<AlleleSummaryDocument> findAllelesForSummaryByIds(List<Long> alleleIds) {
		if (CollectionUtils.isEmpty(alleleIds)) {
			SearchResponse<AlleleSummaryDocument> emptyResponse = new SearchResponse<>();
			emptyResponse.setTotalResults(0L);
			return emptyResponse;
		}

		String selectQuery = """
			SELECT
			a.id,
			b.primaryExternalId,
			b.curie,
			b.modInternalId,
			s.formatText,
			s.displayText,
			ot.curie,
			ot.name,
			cr.referencedCurie,
			cr.displayName,
			rd.name,
			rd.urltemplate,
			org.id,
			org.abbreviation,
			org.fullname,
			org.shortname,
			sp.abbreviation,
			sp.fullname,
			sp.displayname,
			ga_be.primaryExternalId
			FROM Allele a
			INNER JOIN BiologicalEntity b ON b.id = a.id
			INNER JOIN SlotAnnotation s ON a.id = s.singleallele_id
				AND s.slotannotationtype = 'AlleleSymbolSlotAnnotation'
				AND s.formatText IS NOT NULL
			INNER JOIN OntologyTerm ot ON ot.id = b.taxon_id
			INNER JOIN CrossReference cr ON cr.id = b.dataprovidercrossreference_id
			INNER JOIN resourceDescriptorPage rd ON rd.id = cr.resourcedescriptorpage_id
			INNER JOIN organization org ON org.id = b.dataprovider_id
			-- SCRUM-6152: SGD strain-level taxa have no `species` row of their own, so they
			-- resolve through the canonical S. cerevisiae taxon. Everything else joins as-is.
			-- The allele's own taxon (ot) is unchanged - only the attached species resolves.
			LEFT JOIN OntologyTerm ot_eff
				ON ot_eff.curie = CASE WHEN ot.curie IN :strainTaxa THEN :canonicalTaxon ELSE ot.curie END
			LEFT JOIN species sp ON sp.taxon_id = ot_eff.id
			LEFT JOIN genomeassembly ga ON ga.id = sp.genomeassembly_id
			LEFT JOIN biologicalentity ga_be ON ga_be.id = ga.id
			WHERE a.id IN :alleleIds
			""";

		Query query = entityManager.createNativeQuery(selectQuery);
		query.setParameter("alleleIds", alleleIds);
		query.setParameter("strainTaxa", YeastStrainTaxonConstants.SCE_STRAIN_TAXA);
		query.setParameter("canonicalTaxon", YeastStrainTaxonConstants.CANONICAL_SCE_TAXON);
		List<Object[]> results = query.getResultList();

		List<Allele> alleles = buildAllelesFromResults(results);

		List<AlleleSummaryDocument> docs = enrichAllelesAndBuildDocuments(alleles);

		SearchResponse<AlleleSummaryDocument> response = new SearchResponse<>();
		response.setResults(docs);
		response.setTotalResults(alleles.size());
		return response;
	}

	/**
	 * Rows of allele id, model primaryExternalId, model full name formatText, species abbreviation and model entity id,
	 * for the models of each allele that get a model document. The models are the inverse of the model document's
	 * alleleIds (AffectedGenomicModelDAO.enrichWithComponents). A model without a primaryExternalId gets a document
	 * too, so count the entity ids.
	 */
	@SuppressWarnings("unchecked")
	public List<Object[]> findAlleleModels(List<Long> alleleIds) {
		String sql = """
			SELECT aa.agmalleleassociationobject_id, be.primaryexternalid, sa.formattext, sp.abbreviation, agm.id
			FROM agmalleleassociation aa
			JOIN affectedgenomicmodel agm ON agm.id = aa.agmassociationsubject_id
			JOIN biologicalentity be ON be.id = agm.id AND be.obsolete = false AND be.internal = false
			LEFT JOIN slotannotation sa ON sa.singleagm_id = agm.id
				AND sa.slotannotationtype = 'AgmFullNameSlotAnnotation'
			LEFT JOIN ontologyterm ot ON ot.id = be.taxon_id
			LEFT JOIN (SELECT id FROM ontologyterm WHERE curie = :canonicalTaxon) sce ON true
			LEFT JOIN species sp ON sp.taxon_id = CASE WHEN ot.curie IN :strainTaxa THEN sce.id ELSE be.taxon_id END
			WHERE aa.agmalleleassociationobject_id IN :alleleIds
			""";
		Query query = entityManager.createNativeQuery(sql);
		query.setParameter("alleleIds", alleleIds);
		query.setParameter("strainTaxa", YeastStrainTaxonConstants.SCE_STRAIN_TAXA);
		query.setParameter("canonicalTaxon", YeastStrainTaxonConstants.CANONICAL_SCE_TAXON);
		return query.getResultList();
	}

	/**
	 * Number of disease search result docs whose alleleIds hold each allele. Reverse of DoTermDAO.findDiseaseAlleleIds.
	 */
	public Map<Long, Long> getAlleleDiseaseCounts(List<Long> alleleIds) {
		String sql = """
			SELECT ada.diseaseannotationsubject_id, COUNT(DISTINCT da.diseaseannotationobject_id)
			FROM diseaseannotation da
			JOIN allelediseaseannotation ada ON ada.id = da.id
			JOIN ontologyterm doterm ON doterm.id = da.diseaseannotationobject_id
				AND doterm.ontologytermtype = 'DOTerm' AND doterm.obsolete = false AND doterm.internal = false
			WHERE ada.diseaseannotationsubject_id IN :alleleIds
			AND da.internal = false AND da.obsolete = false
			AND EXISTS (SELECT 1 FROM slotannotation sa
				JOIN biologicalentity be ON be.id = sa.singleallele_id
				JOIN species sp ON sp.taxon_id = be.taxon_id
				WHERE sa.singleallele_id = ada.diseaseannotationsubject_id
				AND sa.slotannotationtype = 'AlleleSymbolSlotAnnotation')
			GROUP BY ada.diseaseannotationsubject_id
			""";
		return findCountsByNativeQuery(sql, Map.of("alleleIds", alleleIds));
	}

	/**
	 * Number of gene search result docs whose alleleIds hold each allele. Reverse of GeneDAO.getGeneAlleles.
	 */
	public Map<Long, Long> getAlleleGeneCounts(List<Long> alleleIds) {
		String sql = """
			SELECT aga.alleleassociationsubject_id, COUNT(DISTINCT aga.allelegeneassociationobject_id)
			FROM allelegeneassociation aga
			JOIN vocabularyterm v ON v.id = aga.relation_id AND v.name = :alleleOfRelation
			JOIN gene g ON g.id = aga.allelegeneassociationobject_id
			JOIN biologicalentity be_g ON be_g.id = g.id AND be_g.obsolete = false AND be_g.internal = false
			JOIN species sp_g ON sp_g.taxon_id = be_g.taxon_id
			WHERE aga.alleleassociationsubject_id IN :alleleIds
			AND aga.internal = false AND aga.obsolete = false
			AND EXISTS (SELECT 1 FROM slotannotation sa
				WHERE sa.singleallele_id = aga.alleleassociationsubject_id
				AND sa.slotannotationtype = 'AlleleSymbolSlotAnnotation'
				AND sa.formattext IS NOT NULL)
			GROUP BY aga.alleleassociationsubject_id
			""";
		return findCountsByNativeQuery(sql, Map.of("alleleIds", alleleIds, "alleleOfRelation", VocabularyConstants.ALLELE_OF_VOCABULARY_TERM));
	}

	/**
	 * Rows of allele id, relation name, component name and species abbreviation, for the components in the cassettes of
	 * each allele's constructs. The relation is the component's to its cassette. Only genes have an abbreviation.
	 * Selectable markers are left out: they say nothing about what the construct is for, and would list many FlyBase
	 * alleles under white only for their w[+mC] marker. Internal and obsolete links, constructs, cassettes and
	 * components are left out too.
	 */
	@SuppressWarnings("unchecked")
	public List<Object[]> findAlleleConstructComponents(List<Long> alleleIds) {
		String sql = """
			WITH allele_cassette AS MATERIALIZED (
				SELECT DISTINCT aca.alleleassociationsubject_id AS allele_id, cassette.id AS cassette_id
				FROM alleleconstructassociation aca
				JOIN reagent construct ON construct.id = aca.alleleconstructassociationobject_id
					AND construct.obsolete = false AND construct.internal = false
				JOIN constructcassetteassociation cca ON cca.constructassociationsubject_id = construct.id
					AND cca.obsolete = false AND cca.internal = false
				JOIN vocabularyterm cassette_relation ON cassette_relation.id = cca.relation_id
					AND cassette_relation.name <> 'has_selectable_marker'
				JOIN reagent cassette ON cassette.id = cca.constructcassetteassociationobject_id
					AND cassette.obsolete = false AND cassette.internal = false
				WHERE aca.alleleassociationsubject_id IN :alleleIds
				AND aca.obsolete = false AND aca.internal = false
			),
			component AS (
				SELECT ac.allele_id, cgea.relation_id,
					COALESCE(gene_symbol.displaytext, allele_symbol.displaytext) AS name,
					CASE WHEN gene_symbol.id IS NOT NULL THEN sp.abbreviation END AS species
				FROM allele_cassette ac
				JOIN cassettegenomicentityassociation cgea ON cgea.cassetteassociationsubject_id = ac.cassette_id
					AND cgea.obsolete = false AND cgea.internal = false
				JOIN biologicalentity be ON be.id = cgea.cassettegenomicentityassociationobject_id
					AND be.obsolete = false AND be.internal = false
				LEFT JOIN slotannotation gene_symbol ON gene_symbol.singlegene_id = be.id
					AND gene_symbol.slotannotationtype = 'GeneSymbolSlotAnnotation'
				LEFT JOIN slotannotation allele_symbol ON allele_symbol.singleallele_id = be.id
					AND allele_symbol.slotannotationtype = 'AlleleSymbolSlotAnnotation'
				LEFT JOIN ontologyterm taxon ON taxon.id = be.taxon_id
				LEFT JOIN ontologyterm species_taxon
					ON species_taxon.curie = CASE WHEN taxon.curie IN :strainTaxa THEN :canonicalTaxon ELSE taxon.curie END
				LEFT JOIN species sp ON sp.taxon_id = species_taxon.id
				UNION
				SELECT ac.allele_id, ctta.relation_id, tool_symbol.displaytext, NULL
				FROM allele_cassette ac
				JOIN cassettetransgenictoolassociation ctta ON ctta.cassetteassociationsubject_id = ac.cassette_id
					AND ctta.obsolete = false AND ctta.internal = false
				JOIN reagent tool ON tool.id = ctta.cassettetransgenictoolassociationobject_id
					AND tool.obsolete = false AND tool.internal = false
				JOIN slotannotation tool_symbol ON tool_symbol.singletransgenictool_id = tool.id
					AND tool_symbol.slotannotationtype = 'TransgenicToolSymbolSlotAnnotation'
				UNION
				SELECT ac.allele_id, csa.relation_id, str.name, NULL
				FROM allele_cassette ac
				JOIN cassettestrassociation csa ON csa.cassetteassociationsubject_id = ac.cassette_id
					AND csa.obsolete = false AND csa.internal = false
				JOIN sequencetargetingreagent str ON str.id = csa.cassettestrassociationobject_id
				JOIN biologicalentity be ON be.id = str.id
					AND be.obsolete = false AND be.internal = false
				UNION
				SELECT ac.allele_id, free_text.relation_id, free_text.componentsymbol, NULL
				FROM allele_cassette ac
				JOIN slotannotation free_text ON free_text.singlecassette_id = ac.cassette_id
					AND free_text.slotannotationtype = 'CassetteComponentSlotAnnotation'
					AND free_text.obsolete = false AND free_text.internal = false
			)
			SELECT component.allele_id, relation.name AS relation_name, component.name, component.species
			FROM component
			JOIN vocabularyterm relation ON relation.id = component.relation_id
			WHERE component.name IS NOT NULL
			""";
		Query query = entityManager.createNativeQuery(sql);
		query.setParameter("alleleIds", alleleIds);
		query.setParameter("strainTaxa", YeastStrainTaxonConstants.SCE_STRAIN_TAXA);
		query.setParameter("canonicalTaxon", YeastStrainTaxonConstants.CANONICAL_SCE_TAXON);
		return query.getResultList();
	}

	private List<Allele> buildAllelesFromResults(List<Object[]> results) {
		List<Allele> alleles = new ArrayList<>();
		for (Object[] row : results) {
			Allele allele = new Allele();
			allele.setId((Long) row[0]);
			allele.setPrimaryExternalId((String) row[1]);
			allele.setCurie((String) row[2]);
			allele.setModInternalId((String) row[3]);

			if (row[4] != null || row[5] != null) {
				AlleleSymbolSlotAnnotation symbolAnnotation = new AlleleSymbolSlotAnnotation();
				symbolAnnotation.setFormatText((String) row[4]);
				symbolAnnotation.setDisplayText((String) row[5]);
				allele.setAlleleSymbol(symbolAnnotation);
			}
			if (row[6] != null || row[7] != null) {
				NCBITaxonTerm term = new NCBITaxonTerm();
				term.setCurie((String) row[6]);
				term.setName((String) row[7]);
				if (row[16] != null) {
					Species species = new Species();
					species.setAbbreviation((String) row[16]);
					species.setFullName((String) row[17]);
					species.setDisplayName((String) row[18]);
					if (row[19] != null) {
						GenomeAssembly genomeAssembly = new GenomeAssembly();
						genomeAssembly.setPrimaryExternalId((String) row[19]);
						species.setGenomeAssembly(genomeAssembly);
					}
					term.setSpecies(species);
				}
				allele.setTaxon(term);
			}
			if (row[8] != null || row[9] != null) {
				CrossReference term = new CrossReference();
				term.setReferencedCurie((String) row[8]);
				term.setDisplayName((String) row[9]);
				allele.setDataProviderCrossReference(term);
				if (row[10] != null || row[11] != null) {
					ResourceDescriptorPage page = new ResourceDescriptorPage();
					page.setName((String) row[10]);
					page.setUrlTemplate((String) row[11]);
					term.setResourceDescriptorPage(page);
				}
			}
			if (row[12] != null) {
				Organization org = new Organization();
				org.setId((Long) row[12]);
				org.setAbbreviation((String) row[13]);
				org.setFullName((String) row[14]);
				org.setShortName((String) row[15]);
				allele.setDataProvider(org);
			}
			alleles.add(allele);
		}
		return alleles;
	}

	private List<AlleleSummaryDocument> enrichAllelesAndBuildDocuments(List<Allele> alleles) {
		List<Long> alleleIds = alleles.stream().map(Allele::getId).collect(Collectors.toList());

		Map<Long, Allele> alleleMap = alleles.stream().collect(Collectors.toMap(Allele::getId, Function.identity()));

		// Synonyms
		String synonymQueryString = """
			select singleallele_id, string_agg(displaytext,'||'), string_agg(formatText,'||')
			from slotannotation
			where slotannotationtype = 'AlleleSynonymSlotAnnotation'
			and singleallele_id in :alleleIds
			group by singleallele_id
							""";
		Query synonymQuery = entityManager.createNativeQuery(synonymQueryString);
		synonymQuery.setParameter("alleleIds", alleleIds);
		List<Object[]> synonymQueryResults = synonymQuery.getResultList();
		synonymQueryResults.forEach(objects -> {
			String synonymList = (String) objects[1];
			String synonymListFormat = (String) objects[2];
			if (synonymList != null) {
				String[] synonymArray = synonymList.split("\\|\\|");
				String[] synonymArrayFormat = synonymListFormat.split("\\|\\|");
				AtomicInteger index = new AtomicInteger(0);
				List<AlleleSynonymSlotAnnotation> slotList = Arrays.stream(synonymArray).map(synonym -> {
					AlleleSynonymSlotAnnotation slot = new AlleleSynonymSlotAnnotation();
					slot.setDisplayText(synonym);
					slot.setFormatText(synonymArrayFormat[index.get()]);
					index.incrementAndGet();
					return slot;
				}).toList();
				alleleMap.get(objects[0]).setAlleleSynonyms(slotList);
			}
		});

		// Gene associations
		String geneAssociationInfoQuery = """
			select alleleassociationsubject_id as allele_id,
				allelegeneassociationobject_id as gene_id,
				be.primaryexternalid as gene_primary_id,
				sa.displaytext as gene_symbol,
				sa.formattext as gene_symbol_format,
				ot.name as taxon_nameagain
			from allelegeneassociation aga
				join vocabularyterm v on v.id = aga.relation_id
				join gene g on g.id = aga.allelegeneassociationobject_id
				join biologicalentity be on be.id = g.id
				join slotannotation sa on sa.singlegene_id = g.id and sa.slotannotationtype = 'GeneSymbolSlotAnnotation'
				join OntologyTerm ot on ot.id=be.taxon_id
			where alleleassociationsubject_id in :alleleIds
			and aga.internal = false
			and aga.obsolete = false
			and v.name = :alleleOfRelation
			order by aga.alleleassociationsubject_id, aga.id;
			""";

		Query geneAssociationQuery = entityManager.createNativeQuery(geneAssociationInfoQuery);
		geneAssociationQuery.setParameter("alleleIds", alleleIds);
		geneAssociationQuery.setParameter("alleleOfRelation", VocabularyConstants.ALLELE_OF_VOCABULARY_TERM);
		List<Object[]> geneAssociationResults = geneAssociationQuery.getResultList();

		List<AlleleGeneAssociation> associationList = geneAssociationResults.stream().map(objects -> {
			Long alleleID = (Long) objects[0];
			Allele allele = alleleMap.get(alleleID);
			AlleleGeneAssociation association = new AlleleGeneAssociation();
			association.setAlleleAssociationSubject(allele);
			VocabularyTerm term = new VocabularyTerm();
			term.setName(VocabularyConstants.ALLELE_OF_VOCABULARY_TERM);
			association.setRelation(term);
			Gene gene = new Gene();
			gene.setId((Long) objects[1]);
			gene.setPrimaryExternalId((String) objects[2]);

			GeneSymbolSlotAnnotation annotation = new GeneSymbolSlotAnnotation();
			annotation.setDisplayText((String) objects[3]);
			annotation.setFormatText((String) objects[4]);
			gene.setGeneSymbol(annotation);
			association.setAlleleGeneAssociationObject(gene);
			allele.setAlleleGeneAssociations(List.of(association));
			return association;
		}).toList();

		Map<Allele, List<AlleleGeneAssociation>> map = associationList.stream().collect(Collectors.groupingBy(AlleleGeneAssociation::getAlleleAssociationSubject));
		map.forEach((mapAllele, alleleGeneAssociations) -> {
			Allele allele = alleleMap.get(mapAllele.getId());
			allele.setAlleleGeneAssociations(alleleGeneAssociations);
		});

		// Gene synonyms per allele (via allele -> gene association)
		String geneSynonymsQueryString = """
			SELECT DISTINCT aga.alleleassociationsubject_id AS allele_id, sa.displaytext AS synonym
			FROM allelegeneassociation aga
			JOIN vocabularyterm v ON v.id = aga.relation_id AND v.name = :alleleOfRelation
			JOIN slotannotation sa ON sa.singlegene_id = aga.allelegeneassociationobject_id
				AND sa.slotannotationtype = 'GeneSynonymSlotAnnotation'
			WHERE aga.alleleassociationsubject_id IN :alleleIds
			AND aga.internal = false AND aga.obsolete = false
			""";
		Query geneSynonymsQuery = entityManager.createNativeQuery(geneSynonymsQueryString);
		geneSynonymsQuery.setParameter("alleleIds", alleleIds);
		geneSynonymsQuery.setParameter("alleleOfRelation", VocabularyConstants.ALLELE_OF_VOCABULARY_TERM);
		List<Object[]> geneSynonymsResults = geneSynonymsQuery.getResultList();

		Map<Long, Set<String>> alleleGeneSynonymsMap = new HashMap<>();
		for (Object[] row : geneSynonymsResults) {
			Long alleleId = (Long) row[0];
			String synonym = (String) row[1];
			if (synonym != null) {
				alleleGeneSynonymsMap.computeIfAbsent(alleleId, k -> new HashSet<>()).add(synonym);
			}
		}

		// Gene systematic name per allele (via allele -> gene association)
		String geneSystematicNameQueryString = """
			SELECT DISTINCT aga.alleleassociationsubject_id AS allele_id, sa.displaytext AS systematic_name
			FROM allelegeneassociation aga
			JOIN vocabularyterm v ON v.id = aga.relation_id AND v.name = :alleleOfRelation
			JOIN slotannotation sa ON sa.singlegene_id = aga.allelegeneassociationobject_id
				AND sa.slotannotationtype = 'GeneSystematicNameSlotAnnotation'
			WHERE aga.alleleassociationsubject_id IN :alleleIds
			AND aga.internal = false AND aga.obsolete = false
			""";
		Query geneSystematicNameQuery = entityManager.createNativeQuery(geneSystematicNameQueryString);
		geneSystematicNameQuery.setParameter("alleleIds", alleleIds);
		geneSystematicNameQuery.setParameter("alleleOfRelation", VocabularyConstants.ALLELE_OF_VOCABULARY_TERM);
		List<Object[]> geneSystematicNameResults = geneSystematicNameQuery.getResultList();

		Map<Long, String> alleleGeneSystematicNameMap = new HashMap<>();
		for (Object[] row : geneSystematicNameResults) {
			Long alleleId = (Long) row[0];
			String systematicName = (String) row[1];
			if (systematicName != null) {
				alleleGeneSystematicNameMap.put(alleleId, systematicName);
			}
		}

		// Gene cross references per allele (via allele -> gene association)
		String geneCrossRefsQueryString = """
			SELECT DISTINCT aga.alleleassociationsubject_id AS allele_id, cr.referencedcurie AS xref
			FROM allelegeneassociation aga
			JOIN vocabularyterm v ON v.id = aga.relation_id AND v.name = :alleleOfRelation
			JOIN genomicentity_crossreference gecr ON gecr.genomicentity_id = aga.allelegeneassociationobject_id
			JOIN crossreference cr ON cr.id = gecr.crossreferences_id
			WHERE aga.alleleassociationsubject_id IN :alleleIds
			AND aga.internal = false AND aga.obsolete = false
			UNION
			SELECT DISTINCT aga.alleleassociationsubject_id AS allele_id, cr.referencedcurie AS xref
			FROM allelegeneassociation aga
			JOIN vocabularyterm v ON v.id = aga.relation_id AND v.name = :alleleOfRelation
			JOIN gene g ON g.id = aga.allelegeneassociationobject_id
			JOIN crossreference cr ON cr.id = g.gcrpcrossreference_id
			WHERE aga.alleleassociationsubject_id IN :alleleIds
			AND aga.internal = false AND aga.obsolete = false
			""";
		Query geneCrossRefsQuery = entityManager.createNativeQuery(geneCrossRefsQueryString);
		geneCrossRefsQuery.setParameter("alleleIds", alleleIds);
		geneCrossRefsQuery.setParameter("alleleOfRelation", VocabularyConstants.ALLELE_OF_VOCABULARY_TERM);
		List<Object[]> geneCrossRefsResults = geneCrossRefsQuery.getResultList();

		Map<Long, Set<String>> alleleGeneCrossRefsMap = new HashMap<>();
		for (Object[] row : geneCrossRefsResults) {
			Long alleleId = (Long) row[0];
			String xref = (String) row[1];
			if (xref != null) {
				alleleGeneCrossRefsMap.computeIfAbsent(alleleId, k -> new HashSet<>()).add(xref);
			}
		}

		// Variants
		String variantQueryString = """
			SELECT DISTINCT ava.alleleassociationsubject_id as allele_id,
				v.id as variant_id,
				o.name as variant_type,
				cvg.hgvs,
				cvg.start,
				cvg.end,
				ac.name as chromosome,
				otc.name as consequence,
				pvc.id as pvc_id,
				vt_impact.name as vep_impact,
				vt_sift.name as sift_prediction,
				pvc.siftscore,
				vt_poly.name as polyphen_prediction,
				pvc.polyphenscore,
				t.name as transcript_name,
				be_t.primaryexternalid as transcript_id,
				be_t.curie as transcript_curie,
				ot_tt.name as transcript_type,
				pvc.genelevelconsequence,
				be_g.primaryexternalid as gene_id,
				cvg.id as cvg_id,
				sa_g.displaytext as gene_symbol,
				sa_g.formattext as gene_symbol_format,
				ot_taxon.curie as taxon_curie,
				ot_taxon.name as taxon_name,
				otc.severityorder as consequence_severity,
				be_ga.primaryexternalid as genome_assembly,
				pvc.hgvscodingnomenclature as hgvs_coding,
				pvc.hgvsproteinnomenclature as hgvs_protein,
				cvg.referencesequence,
				cvg.variantsequence,
				cvg.paddedbase,
				o.curie as variant_type_curie,
				pvc.aminoacidreference,
				pvc.aminoacidvariant,
				pvc.codonreference,
				pvc.codonvariant,
				pvc.calculatedcdnastart,
				pvc.calculatedcdnaend,
				pvc.calculatedcdsstart,
				pvc.calculatedcdsend,
				pvc.calculatedproteinstart,
				pvc.calculatedproteinend
			FROM allelevariantassociation ava
				JOIN variant v ON v.id = ava.allelevariantassociationobject_id
				JOIN ontologyterm o ON o.id = v.varianttype_id
				JOIN biologicalentity be_v ON be_v.id = v.id
				LEFT JOIN ontologyterm ot_taxon ON ot_taxon.id = be_v.taxon_id
				JOIN curatedvariantgenomiclocation cvg ON cvg.variantassociationsubject_id = v.id
				JOIN assemblycomponent ac ON cvg.variantgenomiclocationassociationobject_id = ac.id
				LEFT JOIN genomeassembly ga ON ga.id = ac.genomeassembly_id
				LEFT JOIN biologicalentity be_ga ON be_ga.id = ga.id
				LEFT JOIN predictedvariantconsequence pvc ON pvc.variantgenomiclocation_id = cvg.id
				LEFT JOIN predictedvariantconsequence_ontologyterm pvco ON pvco.predictedvariantconsequence_id = pvc.id
				LEFT JOIN ontologyterm otc ON otc.id = pvco.vepconsequences_id
				LEFT JOIN vocabularyterm vt_impact ON vt_impact.id = pvc.vepimpact_id
				LEFT JOIN vocabularyterm vt_sift ON vt_sift.id = pvc.siftprediction_id
				LEFT JOIN vocabularyterm vt_poly ON vt_poly.id = pvc.polyphenprediction_id
				LEFT JOIN transcript t ON t.id = pvc.varianttranscript_id
				LEFT JOIN biologicalentity be_t ON be_t.id = t.id
				LEFT JOIN ontologyterm ot_tt ON ot_tt.id = t.transcripttype_id
				LEFT JOIN transcriptgeneassociation tga ON tga.transcriptassociationsubject_id = t.id
				LEFT JOIN biologicalentity be_g ON be_g.id = tga.transcriptgeneassociationobject_id
				LEFT JOIN slotannotation sa_g ON sa_g.singlegene_id = be_g.id AND sa_g.slotannotationtype = 'GeneSymbolSlotAnnotation'
				WHERE ava.alleleassociationsubject_id IN :alleleIds
			AND ava.obsolete = false AND ava.internal = false
			""";

		Query variantQuery = entityManager.createNativeQuery(variantQueryString);
		variantQuery.setParameter("alleleIds", alleleIds);
		List<Object[]> variantResults = variantQuery.getResultList();

		Map<Long, Map<Long, Variant>> alleleVariantMap = new HashMap<>();

		for (Object[] row : variantResults) {
			Long alleleId = (Long) row[0];
			Long variantId = (Long) row[1];
			Long pvcId = (Long) row[8];
			Long cvgId = (Long) row[20];

			Map<Long, Variant> variantMap = alleleVariantMap.computeIfAbsent(alleleId, k -> new HashMap<>());
			Variant variant = variantMap.get(variantId);
			if (variant == null) {
				variant = new Variant();
				variant.setId(variantId);
				SOTerm variantType = new SOTerm();
				variantType.setName((String) row[2]);
				variantType.setCurie((String) row[32]);
				variant.setVariantType(variantType);
				variant.setCuratedVariantGenomicLocations(new ArrayList<>());
				if (row[23] != null) {
					NCBITaxonTerm taxon = new NCBITaxonTerm();
					taxon.setCurie((String) row[23]);
					taxon.setName((String) row[24]);
					variant.setTaxon(taxon);
				}
				variantMap.put(variantId, variant);
			}

			// Find or create the genomic location
			CuratedVariantGenomicLocationAssociation cvgla = variant.getCuratedVariantGenomicLocations().stream().filter(c -> cvgId.equals(c.getId())).findFirst().orElse(null);
			if (cvgla == null) {
				cvgla = new CuratedVariantGenomicLocationAssociation();
				cvgla.setId(cvgId);
				cvgla.setHgvs((String) row[3]);
				cvgla.setStart((Integer) row[4]);
				cvgla.setEnd((Integer) row[5]);
				AssemblyComponent ac = new AssemblyComponent();
				ac.setName((String) row[6]);
				if (row[26] != null) {
					GenomeAssembly genomeAssembly = new GenomeAssembly();
					genomeAssembly.setPrimaryExternalId((String) row[26]);
					ac.setGenomeAssembly(genomeAssembly);
				}
				cvgla.setVariantGenomicLocationAssociationObject(ac);
				cvgla.setReferenceSequence(row[29] != null ? row[29].toString() : null);
				cvgla.setVariantSequence(row[30] != null ? row[30].toString() : null);
				cvgla.setPaddedBase(row[31] != null ? row[31].toString() : null);
				cvgla.setVariantAssociationSubject(variant);
				cvgla.setPredictedVariantConsequences(new ArrayList<>());
				variant.getCuratedVariantGenomicLocations().add(cvgla);
			}

			if (pvcId == null) {
				continue;
			}

			// Find or create the predicted variant consequence
			PredictedVariantConsequence pvc = cvgla.getPredictedVariantConsequences().stream().filter(p -> pvcId.equals(p.getId())).findFirst().orElse(null);
			if (pvc == null) {
				pvc = new PredictedVariantConsequence();
				pvc.setId(pvcId);
				pvc.setVepConsequences(new ArrayList<>());
				if (row[9] != null) {
					VocabularyTerm vepImpact = new VocabularyTerm();
					vepImpact.setName((String) row[9]);
					pvc.setVepImpact(vepImpact);
				}
				if (row[10] != null) {
					VocabularyTerm siftPrediction = new VocabularyTerm();
					siftPrediction.setName((String) row[10]);
					pvc.setSiftPrediction(siftPrediction);
				}
				pvc.setSiftScore((Float) row[11]);
				if (row[12] != null) {
					VocabularyTerm polyphenPrediction = new VocabularyTerm();
					polyphenPrediction.setName((String) row[12]);
					pvc.setPolyphenPrediction(polyphenPrediction);
				}
				pvc.setPolyphenScore((Float) row[13]);
				if (row[14] != null || row[15] != null || row[16] != null) {
					Transcript transcript = new Transcript();
					transcript.setName((String) row[14]);
					transcript.setPrimaryExternalId((String) row[15]);
					transcript.setCurie((String) row[16]);
					if (row[17] != null) {
						SOTerm transcriptType = new SOTerm();
						transcriptType.setName((String) row[17]);
						transcript.setTranscriptType(transcriptType);
					}
					if (row[19] != null) {
						Gene gene = new Gene();
						gene.setPrimaryExternalId((String) row[19]);
						if (row[21] != null) {
							GeneSymbolSlotAnnotation annotation = new GeneSymbolSlotAnnotation();
							annotation.setDisplayText((String) row[21]);
							annotation.setFormatText((String) row[22]);
							gene.setGeneSymbol(annotation);
						}
						TranscriptGeneAssociation tga = new TranscriptGeneAssociation();
						tga.setTranscriptGeneAssociationObject(gene);
						transcript.setTranscriptGeneAssociations(List.of(tga));
					}
					pvc.setVariantTranscript(transcript);
				}
				pvc.setGeneLevelConsequence(row[18] != null ? (Boolean) row[18] : false);
				pvc.setHgvsCodingNomenclature((String) row[27]);
				pvc.setHgvsProteinNomenclature((String) row[28]);
				pvc.setAminoAcidReference((String) row[33]);
				pvc.setAminoAcidVariant((String) row[34]);
				pvc.setCodonReference((String) row[35]);
				pvc.setCodonVariant((String) row[36]);
				pvc.setCalculatedCdnaStart((Integer) row[37]);
				pvc.setCalculatedCdnaEnd((Integer) row[38]);
				pvc.setCalculatedCdsStart((Integer) row[39]);
				pvc.setCalculatedCdsEnd((Integer) row[40]);
				pvc.setCalculatedProteinStart((Integer) row[41]);
				pvc.setCalculatedProteinEnd((Integer) row[42]);
				cvgla.getPredictedVariantConsequences().add(pvc);
			}

			if (row[7] != null) {
				SOTerm consequence = new SOTerm();
				consequence.setName((String) row[7]);
				consequence.setSeverityOrder((Integer) row[25]);
				if (pvc.getVepConsequences().stream().noneMatch(c -> consequence.getName().equals(c.getName()))) {
					pvc.getVepConsequences().add(consequence);
				}
			}
		}

		// Intron/Exon location computation
		Map<Long, PredictedVariantConsequence> pvcById = new HashMap<>();
		for (Map<Long, Variant> variantMap : alleleVariantMap.values()) {
			for (Variant v : variantMap.values()) {
				for (CuratedVariantGenomicLocationAssociation loc : v.getCuratedVariantGenomicLocations()) {
					for (PredictedVariantConsequence pvc : loc.getPredictedVariantConsequences()) {
						if (pvc.getId() != null && pvc.getVariantTranscript() != null) {
							pvcById.put(pvc.getId(), pvc);
						}
					}
				}
			}
		}

		if (!pvcById.isEmpty()) {
			String intronExonQueryString = """
				WITH exon_data AS (
					SELECT pvc.id as pvc_id,
						cvg.start as vstart,
						egla.start as estart, egla.end as eend,
						egla.strand,
						COUNT(*) OVER (PARTITION BY pvc.id) as total_exons,
						CASE WHEN egla.strand = '-'
							THEN ROW_NUMBER() OVER (PARTITION BY pvc.id ORDER BY egla.start DESC)
							ELSE ROW_NUMBER() OVER (PARTITION BY pvc.id ORDER BY egla.start ASC)
						END as exon_num,
						CASE WHEN cvg.start BETWEEN egla.start AND egla.end THEN true ELSE false END as in_exon
					FROM predictedvariantconsequence pvc
					JOIN curatedvariantgenomiclocation cvg ON cvg.id = pvc.variantgenomiclocation_id
					JOIN transcriptexonassociation tea ON tea.transcriptassociationsubject_id = pvc.varianttranscript_id
					JOIN exongenomiclocationassociation egla ON egla.exonassociationsubject_id = tea.transcriptexonassociationobject_id
					WHERE pvc.id IN :pvcIds
				)
				SELECT pvc_id,
					CASE
						WHEN bool_or(in_exon) THEN
							MAX(CASE WHEN in_exon THEN exon_num END) || '/' || MAX(total_exons)
						ELSE NULL
					END as exon_location,
					CASE
						WHEN NOT bool_or(in_exon) THEN
							(CASE WHEN MAX(strand) = '-'
								THEN MAX(total_exons) - MIN(CASE WHEN estart > vstart THEN exon_num END)
								ELSE MIN(CASE WHEN estart > vstart THEN exon_num END) - 1
							END) || '/' || (MAX(total_exons) - 1)
						ELSE NULL
					END as intron_location
				FROM exon_data
				GROUP BY pvc_id
				""";

			Query intronExonQuery = entityManager.createNativeQuery(intronExonQueryString);
			intronExonQuery.setParameter("pvcIds", pvcById.keySet());
			List<Object[]> intronExonResults = intronExonQuery.getResultList();

			for (Object[] row : intronExonResults) {
				Long pvcId = (Long) row[0];
				PredictedVariantConsequence pvc = pvcById.get(pvcId);
				if (pvc != null) {
					pvc.setExons((String) row[1]);
					pvc.setIntrons((String) row[2]);
				}
			}
		}

		// Sort vepConsequences by severity within each PVC, then sort PVCs by their most severe consequence
		for (Map<Long, Variant> variantMap : alleleVariantMap.values()) {
			for (Variant v : variantMap.values()) {
				for (CuratedVariantGenomicLocationAssociation loc : v.getCuratedVariantGenomicLocations()) {
					for (PredictedVariantConsequence pvc : loc.getPredictedVariantConsequences()) {
						pvc.getVepConsequences().sort(Comparator.comparingInt(
							soTerm -> soTerm.getSeverityOrder() != null ? soTerm.getSeverityOrder() : Integer.MAX_VALUE
						));
					}
					loc.getPredictedVariantConsequences().sort(Comparator.comparingInt(pvc -> {
						if (pvc.getVepConsequences() == null || pvc.getVepConsequences().isEmpty()) {
							return Integer.MAX_VALUE;
						}
						return pvc.getVepConsequences().stream()
							.mapToInt(c -> c.getSeverityOrder() != null ? c.getSeverityOrder() : Integer.MAX_VALUE)
							.min().orElse(Integer.MAX_VALUE);
					}));
				}
			}
		}

		// Phenotype existence
		String phenotypeQueryString = """
			SELECT DISTINCT phenotypeannotationsubject_id as allele_id
			FROM allelephenotypeannotation
			WHERE phenotypeannotationsubject_id IN :alleleIds
			UNION
			SELECT DISTINCT inferredallele_id as allele_id
			FROM agmphenotypeannotation
			WHERE inferredallele_id IN :alleleIds
			UNION
			SELECT DISTINCT assertedalleles_id as allele_id
			FROM agmphenotypeannotation_allele
			WHERE assertedalleles_id IN :alleleIds
			""";

		Query phenotypeQuery = entityManager.createNativeQuery(phenotypeQueryString);
		phenotypeQuery.setParameter("alleleIds", alleleIds);
		List<Object> phenotypeResults = phenotypeQuery.getResultList();

		Set<Long> allelesWithPhenotype = phenotypeResults.stream().map(obj -> (Long) obj).collect(Collectors.toSet());

		// Phenotype statements per allele (from direct allele annotations + AGM annotations + phenotype term names)
		String phenotypeStatementsQueryString = """
			SELECT DISTINCT allele_id, statement FROM (
				SELECT apa.phenotypeannotationsubject_id AS allele_id, pa.phenotypeannotationobject AS statement
				FROM allelephenotypeannotation apa
				JOIN phenotypeannotation pa ON pa.id = apa.id
				WHERE apa.phenotypeannotationsubject_id IN :alleleIds
				AND pa.obsolete = false AND pa.internal = false
				AND pa.phenotypeannotationobject IS NOT NULL
				UNION
				SELECT agmpa.inferredallele_id AS allele_id, pa.phenotypeannotationobject AS statement
				FROM agmphenotypeannotation agmpa
				JOIN phenotypeannotation pa ON pa.id = agmpa.id
				WHERE agmpa.inferredallele_id IN :alleleIds
				AND pa.obsolete = false AND pa.internal = false
				AND pa.phenotypeannotationobject IS NOT NULL
				UNION
				SELECT agmpa_a.assertedalleles_id AS allele_id, pa.phenotypeannotationobject AS statement
				FROM agmphenotypeannotation_allele agmpa_a
				JOIN agmphenotypeannotation agmpa ON agmpa.id = agmpa_a.agmphenotypeannotation_id
				JOIN phenotypeannotation pa ON pa.id = agmpa.id
				WHERE agmpa_a.assertedalleles_id IN :alleleIds
				AND pa.obsolete = false AND pa.internal = false
				AND pa.phenotypeannotationobject IS NOT NULL
				UNION
				SELECT apa.phenotypeannotationsubject_id AS allele_id, ot.name AS statement
				FROM allelephenotypeannotation apa
				JOIN phenotypeannotation pa ON pa.id = apa.id
				JOIN phenotypeannotation_ontologyterm pat ON pat.phenotypeannotation_id = pa.id
				JOIN ontologyterm ot ON ot.id = pat.phenotypeterms_id
				WHERE apa.phenotypeannotationsubject_id IN :alleleIds
				AND pa.obsolete = false AND pa.internal = false
				UNION
				SELECT agmpa.inferredallele_id AS allele_id, ot.name AS statement
				FROM agmphenotypeannotation agmpa
				JOIN phenotypeannotation pa ON pa.id = agmpa.id
				JOIN phenotypeannotation_ontologyterm pat ON pat.phenotypeannotation_id = pa.id
				JOIN ontologyterm ot ON ot.id = pat.phenotypeterms_id
				WHERE agmpa.inferredallele_id IN :alleleIds
				AND pa.obsolete = false AND pa.internal = false
				UNION
				SELECT agmpa_a.assertedalleles_id AS allele_id, ot.name AS statement
				FROM agmphenotypeannotation_allele agmpa_a
				JOIN agmphenotypeannotation agmpa ON agmpa.id = agmpa_a.agmphenotypeannotation_id
				JOIN phenotypeannotation pa ON pa.id = agmpa.id
				JOIN phenotypeannotation_ontologyterm pat ON pat.phenotypeannotation_id = pa.id
				JOIN ontologyterm ot ON ot.id = pat.phenotypeterms_id
				WHERE agmpa_a.assertedalleles_id IN :alleleIds
				AND pa.obsolete = false AND pa.internal = false
			) sub WHERE statement IS NOT NULL
			""";
		Query phenotypeStatementsQuery = entityManager.createNativeQuery(phenotypeStatementsQueryString);
		phenotypeStatementsQuery.setParameter("alleleIds", alleleIds);
		List<Object[]> phenotypeStatementsResults = phenotypeStatementsQuery.getResultList();

		Map<Long, Set<String>> allelePhenotypeStatementsMap = new HashMap<>();
		for (Object[] row : phenotypeStatementsResults) {
			Long alleleId = (Long) row[0];
			String statement = (String) row[1];
			if (statement != null) {
				allelePhenotypeStatementsMap.computeIfAbsent(alleleId, k -> new HashSet<>()).add(statement);
			}
		}

		// Disease existence
		String diseaseQueryString = """
			SELECT DISTINCT ada.diseaseannotationsubject_id as allele_id
			FROM allelediseaseannotation ada
			JOIN diseaseannotation da ON da.id = ada.id
			WHERE ada.diseaseannotationsubject_id IN :alleleIds
			AND da.negated = false
			UNION
			SELECT DISTINCT agmda.inferredallele_id as allele_id
			FROM agmdiseaseannotation agmda
			JOIN diseaseannotation da ON da.id = agmda.id
			WHERE agmda.inferredallele_id IN :alleleIds
			AND da.negated = false
			UNION
			SELECT DISTINCT agmdaa.assertedalleles_id as allele_id
			FROM agmdiseaseannotation_allele agmdaa
			JOIN agmdiseaseannotation agmda ON agmda.id = agmdaa.agmdiseaseannotation_id
			JOIN diseaseannotation da ON da.id = agmda.id
			WHERE agmdaa.assertedalleles_id IN :alleleIds
			AND da.negated = false
			""";

		Query diseaseQuery = entityManager.createNativeQuery(diseaseQueryString);
		diseaseQuery.setParameter("alleleIds", alleleIds);
		List<Object> diseaseResults = diseaseQuery.getResultList();

		Set<Long> allelesWithDisease = diseaseResults.stream().map(obj -> (Long) obj).collect(Collectors.toSet());

		// Disease AGR slim groups per allele
		String diseaseAgrSlimQueryString = """
			SELECT allele_id, ancestor.name
			FROM (
				SELECT DISTINCT ada.diseaseannotationsubject_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM allelediseaseannotation ada
				JOIN diseaseannotation da ON da.id = ada.id
				WHERE ada.diseaseannotationsubject_id IN :alleleIds
				UNION
				SELECT DISTINCT agm.inferredallele_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM agmdiseaseannotation agm
				JOIN diseaseannotation da ON da.id = agm.id
				WHERE agm.inferredallele_id IN :alleleIds
				UNION
				SELECT DISTINCT agma.assertedalleles_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM agmdiseaseannotation_allele agma
				JOIN agmdiseaseannotation agm ON agm.id = agma.agmdiseaseannotation_id
				JOIN diseaseannotation da ON da.id = agm.id
				WHERE agma.assertedalleles_id IN :alleleIds
			) allele_diseases
			JOIN ontologytermclosure otc ON otc.closuresubject_id = allele_diseases.doterm_id
			JOIN ontologyterm ancestor ON ancestor.id = otc.closureobject_id
			JOIN ontologyterm_subsets sub ON sub.ontologyterm_id = ancestor.id
			WHERE sub.subsets = 'DO_AGR_slim'
			""";
		Query diseaseAgrSlimQuery = entityManager.createNativeQuery(diseaseAgrSlimQueryString);
		diseaseAgrSlimQuery.setParameter("alleleIds", alleleIds);
		List<Object[]> diseaseAgrSlimResults = diseaseAgrSlimQuery.getResultList();

		Map<Long, Set<String>> alleleDiseaseAgrSlimMap = new HashMap<>();
		for (Object[] row : diseaseAgrSlimResults) {
			Long alleleId = (Long) row[0];
			String slimName = (String) row[1];
			alleleDiseaseAgrSlimMap.computeIfAbsent(alleleId, k -> new HashSet<>()).add(slimName);
		}

		// Disease names with all parent terms per allele
		String diseaseWithParentsQueryString = """
			SELECT allele_id, doterm.name AS direct_name, ancestor.name AS ancestor_name,
				doterm.curie AS direct_curie, ancestor.curie AS ancestor_curie
			FROM (
				SELECT DISTINCT ada.diseaseannotationsubject_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM allelediseaseannotation ada
				JOIN diseaseannotation da ON da.id = ada.id
				WHERE ada.diseaseannotationsubject_id IN :alleleIds
				UNION
				SELECT DISTINCT agm.inferredallele_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM agmdiseaseannotation agm
				JOIN diseaseannotation da ON da.id = agm.id
				WHERE agm.inferredallele_id IN :alleleIds
				UNION
				SELECT DISTINCT agma.assertedalleles_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM agmdiseaseannotation_allele agma
				JOIN agmdiseaseannotation agm ON agm.id = agma.agmdiseaseannotation_id
				JOIN diseaseannotation da ON da.id = agm.id
				WHERE agma.assertedalleles_id IN :alleleIds
			) allele_diseases
			JOIN ontologyterm doterm ON doterm.id = allele_diseases.doterm_id
			LEFT JOIN ontologytermclosure otc ON otc.closuresubject_id = allele_diseases.doterm_id
			LEFT JOIN ontologyterm ancestor ON ancestor.id = otc.closureobject_id
				AND ancestor.ontologytermtype = 'DOTerm'
			""";
		Query diseaseWithParentsQuery = entityManager.createNativeQuery(diseaseWithParentsQueryString);
		diseaseWithParentsQuery.setParameter("alleleIds", alleleIds);
		List<Object[]> diseaseWithParentsResults = diseaseWithParentsQuery.getResultList();

		Map<Long, Set<String>> alleleDiseaseWithParentsMap = new HashMap<>();
		Map<Long, Set<String>> alleleDiseaseIdsWithParentsMap = new HashMap<>();
		for (Object[] row : diseaseWithParentsResults) {
			Long alleleId = (Long) row[0];
			String directName = (String) row[1];
			String ancestorName = (String) row[2];
			String directCurie = (String) row[3];
			String ancestorCurie = (String) row[4];
			alleleDiseaseWithParentsMap.computeIfAbsent(alleleId, k -> new HashSet<>()).add(directName);
			if (ancestorName != null) {
				alleleDiseaseWithParentsMap.computeIfAbsent(alleleId, k -> new HashSet<>()).add(ancestorName);
			}
			SearchResultDocumentHelper.addIfNotNull(alleleDiseaseIdsWithParentsMap, alleleId, directCurie);
			SearchResultDocumentHelper.addIfNotNull(alleleDiseaseIdsWithParentsMap, alleleId, ancestorCurie);
		}

		// Disease names per allele
		String diseaseNamesQueryString = """
			SELECT DISTINCT allele_id, doterm.name
			FROM (
				SELECT ada.diseaseannotationsubject_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM allelediseaseannotation ada
				JOIN diseaseannotation da ON da.id = ada.id
				WHERE ada.diseaseannotationsubject_id IN :alleleIds
				UNION
				SELECT agm.inferredallele_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM agmdiseaseannotation agm
				JOIN diseaseannotation da ON da.id = agm.id
				WHERE agm.inferredallele_id IN :alleleIds
				UNION
				SELECT agma.assertedalleles_id AS allele_id, da.diseaseannotationobject_id AS doterm_id
				FROM agmdiseaseannotation_allele agma
				JOIN agmdiseaseannotation agm ON agm.id = agma.agmdiseaseannotation_id
				JOIN diseaseannotation da ON da.id = agm.id
				WHERE agma.assertedalleles_id IN :alleleIds
			) allele_diseases
			JOIN ontologyterm doterm ON doterm.id = allele_diseases.doterm_id
			""";
		Query diseaseNamesQuery = entityManager.createNativeQuery(diseaseNamesQueryString);
		diseaseNamesQuery.setParameter("alleleIds", alleleIds);
		List<Object[]> diseaseNamesResults = diseaseNamesQuery.getResultList();

		Map<Long, Set<String>> alleleDiseaseNamesMap = new HashMap<>();
		for (Object[] row : diseaseNamesResults) {
			Long alleleId = (Long) row[0];
			String diseaseName = (String) row[1];
			alleleDiseaseNamesMap.computeIfAbsent(alleleId, k -> new HashSet<>()).add(diseaseName);
		}

		// Construct IDs per allele
		String constructIdsQueryString = """
			SELECT DISTINCT aca.alleleassociationsubject_id AS allele_id,
				COALESCE(r.primaryexternalid, r.modinternalid) AS construct_id
			FROM alleleconstructassociation aca
			JOIN reagent r ON r.id = aca.alleleconstructassociationobject_id
			WHERE aca.alleleassociationsubject_id IN :alleleIds
			AND aca.obsolete = false AND aca.internal = false
			AND (r.primaryexternalid IS NOT NULL OR r.modinternalid IS NOT NULL)
			""";
		Query constructIdsQuery = entityManager.createNativeQuery(constructIdsQueryString);
		constructIdsQuery.setParameter("alleleIds", alleleIds);
		List<Object[]> constructIdsResults = constructIdsQuery.getResultList();

		Map<Long, Set<String>> alleleConstructIdsMap = new HashMap<>();
		for (Object[] row : constructIdsResults) {
			Long alleleId = (Long) row[0];
			String constructId = (String) row[1];
			alleleConstructIdsMap.computeIfAbsent(alleleId, k -> new HashSet<>()).add(constructId);
		}

		// Variant references
		Set<Long> allVariantIds = new HashSet<>();
		for (Map<Long, Variant> variantMap : alleleVariantMap.values()) {
			allVariantIds.addAll(variantMap.keySet());
		}
		if (!allVariantIds.isEmpty()) {
			String variantRefsQueryString = """
				SELECT vr.variant_id, r.id AS ref_id, r.curie, cr.referencedcurie, cr.displayname, rdp.name AS rdp_name, rdp.urltemplate
				FROM variant_reference vr
				JOIN reference r ON r.id = vr.references_id
				LEFT JOIN reference_crossreference rcr ON rcr.reference_id = r.id
				LEFT JOIN crossreference cr ON cr.id = rcr.crossreferences_id
				LEFT JOIN resourcedescriptorpage rdp ON rdp.id = cr.resourcedescriptorpage_id
				WHERE vr.variant_id IN :variantIds
				""";
			Query variantRefsQuery = entityManager.createNativeQuery(variantRefsQueryString);
			variantRefsQuery.setParameter("variantIds", allVariantIds);
			List<Object[]> variantRefsResults = variantRefsQuery.getResultList();

			Map<Long, Map<Long, Reference>> variantRefMap = new HashMap<>();
			for (Object[] row : variantRefsResults) {
				Long variantId = (Long) row[0];
				Long refId = (Long) row[1];
				String curie = (String) row[2];
				Map<Long, Reference> refMap = variantRefMap.computeIfAbsent(variantId, k -> new HashMap<>());
				Reference ref = refMap.get(refId);
				if (ref == null) {
					ref = new Reference();
					ref.setCurie(curie);
					ref.setCrossReferences(new HashSet<>());
					refMap.put(refId, ref);
				}
				if (row[3] != null) {
					CrossReference cr = new CrossReference();
					cr.setReferencedCurie((String) row[3]);
					cr.setDisplayName((String) row[4]);
					if (row[5] != null) {
						ResourceDescriptorPage rdp = new ResourceDescriptorPage();
						rdp.setName((String) row[5]);
						rdp.setUrlTemplate((String) row[6]);
						cr.setResourceDescriptorPage(rdp);
					}
					if (ref.getCrossReferences().stream().noneMatch(c -> cr.getReferencedCurie().equals(c.getReferencedCurie()))) {
						ref.getCrossReferences().add(cr);
					}
				}
			}

			for (Map<Long, Variant> variantMap : alleleVariantMap.values()) {
				for (Map.Entry<Long, Variant> entry : variantMap.entrySet()) {
					Map<Long, Reference> refMap = variantRefMap.get(entry.getKey());
					if (refMap != null) {
						entry.getValue().setReferences(new ArrayList<>(refMap.values()));
					}
				}
			}
		}

		// Variant notes
		if (!allVariantIds.isEmpty()) {
			String variantNotesQueryString = """
				SELECT ben.submittedobject_id AS variant_id, n.freetext
				FROM biologicalentity_note ben
				JOIN note n ON n.id = ben.relatednotes_id
				WHERE ben.submittedobject_id IN :variantIds
				""";
			Query variantNotesQuery = entityManager.createNativeQuery(variantNotesQueryString);
			variantNotesQuery.setParameter("variantIds", allVariantIds);
			List<Object[]> variantNotesResults = variantNotesQuery.getResultList();

			Map<Long, List<Note>> variantNotesMap = new HashMap<>();
			for (Object[] row : variantNotesResults) {
				Long variantId = (Long) row[0];
				Note note = new Note();
				note.setFreeText((String) row[1]);
				variantNotesMap.computeIfAbsent(variantId, k -> new ArrayList<>()).add(note);
			}

			for (Map<Long, Variant> variantMap : alleleVariantMap.values()) {
				for (Map.Entry<Long, Variant> entry : variantMap.entrySet()) {
					List<Note> notes = variantNotesMap.get(entry.getKey());
					if (notes != null) {
						entry.getValue().setRelatedNotes(notes);
					}
				}
			}
		}

		// Allele references
		String alleleRefsQueryString = """
			SELECT ar.allele_id, r.id AS ref_id, r.curie, r.shortcitation, cr.referencedcurie, cr.displayname, rdp.name AS rdp_name, rdp.urltemplate
			FROM allele_reference ar
			JOIN reference r ON r.id = ar.references_id
			LEFT JOIN reference_crossreference rcr ON rcr.reference_id = r.id
			LEFT JOIN crossreference cr ON cr.id = rcr.crossreferences_id
			LEFT JOIN resourcedescriptorpage rdp ON rdp.id = cr.resourcedescriptorpage_id
			WHERE ar.allele_id IN :alleleIds
			""";
		Query alleleRefsQuery = entityManager.createNativeQuery(alleleRefsQueryString);
		alleleRefsQuery.setParameter("alleleIds", alleleIds);
		List<Object[]> alleleRefsResults = alleleRefsQuery.getResultList();

		Map<Long, Map<Long, Reference>> alleleRefMap = new HashMap<>();
		for (Object[] row : alleleRefsResults) {
			Long alleleId = (Long) row[0];
			Long refId = (Long) row[1];
			Map<Long, Reference> refMap = alleleRefMap.computeIfAbsent(alleleId, k -> new HashMap<>());
			Reference ref = refMap.get(refId);
			if (ref == null) {
				ref = new Reference();
				ref.setCurie((String) row[2]);
				ref.setShortCitation((String) row[3]);
				ref.setCrossReferences(new HashSet<>());
				refMap.put(refId, ref);
			}
			if (row[4] != null) {
				CrossReference cr = new CrossReference();
				cr.setReferencedCurie((String) row[4]);
				cr.setDisplayName((String) row[5]);
				if (row[6] != null) {
					ResourceDescriptorPage rdp = new ResourceDescriptorPage();
					rdp.setName((String) row[6]);
					rdp.setUrlTemplate((String) row[7]);
					cr.setResourceDescriptorPage(rdp);
				}
				if (ref.getCrossReferences().stream().noneMatch(c -> cr.getReferencedCurie().equals(c.getReferencedCurie()))) {
					ref.getCrossReferences().add(cr);
				}
			}
		}

		for (Map.Entry<Long, Map<Long, Reference>> entry : alleleRefMap.entrySet()) {
			Allele allele = alleleMap.get(entry.getKey());
			if (allele != null) {
				allele.setReferences(new ArrayList<>(entry.getValue().values()));
			}
		}

		// Build documents
		List<AlleleSummaryDocument> docs = new ArrayList<>();
		for (Allele allele : alleles) {
			AlleleSummaryDocument doc = new AlleleSummaryDocument();
			doc.setAllele(allele);
			doc.setVariantList(new ArrayList<>(alleleVariantMap.getOrDefault(allele.getId(), new HashMap<>()).values()));
			doc.setHasPhenotype(allelesWithPhenotype.contains(allele.getId()));
			doc.setHasDisease(allelesWithDisease.contains(allele.getId()));
			doc.setDiseases(alleleDiseaseNamesMap.get(allele.getId()));
			doc.setDiseasesWithParents(alleleDiseaseWithParentsMap.get(allele.getId()));
			doc.setDiseaseIdsWithParents(alleleDiseaseIdsWithParentsMap.get(allele.getId()));
			doc.setDiseasesAgrSlim(alleleDiseaseAgrSlimMap.get(allele.getId()));
			doc.setConstructs(alleleConstructIdsMap.get(allele.getId()));
			doc.setGeneCrossReferences(alleleGeneCrossRefsMap.get(allele.getId()));
			doc.setGeneSynonyms(alleleGeneSynonymsMap.get(allele.getId()));
			doc.setGeneSystematicName(alleleGeneSystematicNameMap.get(allele.getId()));
			doc.setPhenotypeStatements(allelePhenotypeStatementsMap.get(allele.getId()));
			docs.add(doc);
		}

		// Notes
		String notesQueryString = """
			SELECT ben.submittedobject_id as allele_id,
			n.freetext as note,
			vt.id as notetype_id,
			vt.name as notetype_name
			from note n
			join biologicalentity_note ben on ben.relatednotes_id = n.id
			join vocabularyterm vt on vt.id = n.notetype_id
			WHERE ben.submittedobject_id IN :alleleIds
			and vt.name IN ('mutation_description', 'transgene_content_summary', 'transgene_construction_summary');
			""";
		Query notesQueryExec = entityManager.createNativeQuery(notesQueryString);
		notesQueryExec.setParameter("alleleIds", alleleIds);
		List<Object[]> notesResults = notesQueryExec.getResultList();

		notesResults.forEach(objects -> {
			Note note = new Note();
			note.setFreeText((String) objects[1]);

			VocabularyTerm noteType = new VocabularyTerm();
			noteType.setId((Long) objects[2]);
			noteType.setName((String) objects[3]);
			note.setNoteType(noteType);

			Long alleleId = (Long) objects[0];
			Allele allele = alleleMap.get(alleleId);
			List<Note> noteList = allele.getRelatedNotes();
			if (noteList == null) {
				noteList = new ArrayList<>();
			}
			noteList.add(note);
			allele.setRelatedNotes(noteList);
		});

		return docs;
	}
}
