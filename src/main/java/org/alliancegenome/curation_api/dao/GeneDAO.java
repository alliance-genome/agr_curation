package org.alliancegenome.curation_api.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.SearchResultConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.base.BaseCurieSQLDAO;
import org.alliancegenome.curation_api.dao.orthology.GeneToGeneOrthologyDAO;
import org.alliancegenome.curation_api.dao.slotAnnotations.GeneSymbolSlotAnnotationDAO;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.services.helpers.SearchResultDocumentHelper;
import org.apache.commons.collections.CollectionUtils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.Query;

@ApplicationScoped
public class GeneDAO extends BaseCurieSQLDAO<Gene> {

	@Inject DataSource dataSource;
	@Inject AlleleDiseaseAnnotationDAO alleleDiseaseAnnotationDAO;
	@Inject AGMDiseaseAnnotationDAO agmDiseaseAnnotationDAO;
	@Inject GeneDiseaseAnnotationDAO geneDiseaseAnnotationDAO;
	@Inject GeneToGeneOrthologyDAO geneToGeneOrthologyDAO;
	@Inject GeneToGeneParalogyDAO geneToGeneParalogyDAO;
	@Inject GeneGeneticInteractionDAO geneGeneticInteractionDAO;
	@Inject GeneMolecularInteractionDAO geneMolecularInteractionDAO;
	@Inject GeneSymbolSlotAnnotationDAO geneSymbolSlotAnnotationDAO;
	@Inject AllelePhenotypeAnnotationDAO allelePhenotypeAnnotationDAO;
	@Inject AGMPhenotypeAnnotationDAO agmPhenotypeAnnotationDAO;
	@Inject GenePhenotypeAnnotationDAO genePhenotypeAnnotationDAO;
	@Inject GeneExpressionAnnotationDAO geneExpressionAnnotationDAO;

	protected GeneDAO() {
		super(Gene.class);
	}

	public Map<String, Gene> findByIdentifiers(Collection<String> identifiers) {
		if (identifiers == null || identifiers.isEmpty()) {
			return new HashMap<>();
		}
		List<Gene> results = entityManager.createQuery(
				"SELECT g FROM Gene g WHERE g.primaryExternalId IN :ids OR g.modInternalId IN :ids",
				Gene.class)
			.setParameter("ids", identifiers)
			.getResultList();
		Map<String, Gene> map = new HashMap<>();
		for (Gene g : results) {
			if (g.getPrimaryExternalId() != null) {
				map.put(g.getPrimaryExternalId(), g);
			}
			if (g.getModInternalId() != null) {
				map.put(g.getModInternalId(), g);
			}
		}
		return map;
	}

	public Boolean hasReferencingDiseaseAnnotations(Long geneId) {
		Map<String, Object> geneDaParams = new HashMap<>();
		geneDaParams.put("query_operator", "or");
		geneDaParams.put(EntityFieldConstants.DA_SUBJECT + ".id", geneId);
		geneDaParams.put(EntityFieldConstants.DA_MODIFIER_GENES + ".id", geneId);
		geneDaParams.put(EntityFieldConstants.WITH_GENE + ".id", geneId);
		List<Long> results = geneDiseaseAnnotationDAO.findIdsByParams(geneDaParams);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> alleleDaParams = new HashMap<>();
		alleleDaParams.put("query_operator", "or");
		alleleDaParams.put(EntityFieldConstants.ASSERTED_GENES + ".id", geneId);
		alleleDaParams.put(EntityFieldConstants.INFERRED_GENE + ".id", geneId);
		alleleDaParams.put(EntityFieldConstants.DA_MODIFIER_GENES + ".id", geneId);
		alleleDaParams.put(EntityFieldConstants.WITH_GENE + ".id", geneId);
		results = alleleDiseaseAnnotationDAO.findIdsByParams(alleleDaParams);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> agmDaParams = new HashMap<>();
		agmDaParams.put("query_operator", "or");
		agmDaParams.put(EntityFieldConstants.ASSERTED_GENES + ".id", geneId);
		agmDaParams.put(EntityFieldConstants.INFERRED_GENE + ".id", geneId);
		agmDaParams.put(EntityFieldConstants.DA_MODIFIER_GENES + ".id", geneId);
		agmDaParams.put(EntityFieldConstants.WITH_GENE + ".id", geneId);
		results = agmDiseaseAnnotationDAO.findIdsByParams(agmDaParams);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingInteractions(Long geneId) {
		Map<String, Object> interactionParams = new HashMap<>();
		interactionParams.put("query_operator", "or");
		interactionParams.put(EntityFieldConstants.GENE_ASSOCIATION_SUBJECT + ".id", geneId);
		interactionParams.put(EntityFieldConstants.GENE_GENE_ASSOCIATION_OBJECT + ".id", geneId);
		List<Long> results = geneGeneticInteractionDAO.findIdsByParams(interactionParams);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}
		results = geneMolecularInteractionDAO.findIdsByParams(interactionParams);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingOrthologyPairs(Long geneId) {
		Map<String, Object> orthologyParams = new HashMap<>();
		orthologyParams.put("query_operator", "or");
		orthologyParams.put(EntityFieldConstants.SUBJECT_GENE + ".id", geneId);
		orthologyParams.put(EntityFieldConstants.OBJECT_GENE + ".id", geneId);
		List<Long> results = geneToGeneOrthologyDAO.findIdsByParams(orthologyParams);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingParalogyPairs(Long geneId) {
		Map<String, Object> paralogyParams = new HashMap<>();
		paralogyParams.put("query_operator", "or");
		paralogyParams.put(EntityFieldConstants.SUBJECT_GENE + ".id", geneId);
		paralogyParams.put(EntityFieldConstants.OBJECT_GENE + ".id", geneId);
		List<Long> results = geneToGeneParalogyDAO.findIdsByParams(paralogyParams);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingPhenotypeAnnotations(Long geneId) {
		Map<String, Object> genePaParams = new HashMap<>();
		genePaParams.put(EntityFieldConstants.PA_SUBJECT + ".id", geneId);
		List<Long> results = genePhenotypeAnnotationDAO.findIdsByParams(genePaParams);
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> agmPaParams = new HashMap<>();
		agmPaParams.put("query_operator", "or");
		agmPaParams.put(EntityFieldConstants.ASSERTED_GENES + ".id", geneId);
		agmPaParams.put(EntityFieldConstants.INFERRED_GENE + ".id", geneId);
		results.addAll(agmPhenotypeAnnotationDAO.findIdsByParams(agmPaParams));
		if (CollectionUtils.isNotEmpty(results)) {
			return true;
		}

		Map<String, Object> allelePaParams = new HashMap<>();
		allelePaParams.put("query_operator", "or");
		allelePaParams.put(EntityFieldConstants.ASSERTED_GENES + ".id", geneId);
		allelePaParams.put(EntityFieldConstants.INFERRED_GENE + ".id", geneId);
		results = allelePhenotypeAnnotationDAO.findIdsByParams(allelePaParams);
		return CollectionUtils.isNotEmpty(results);
	}

	public Boolean hasReferencingGeneExpressionAnnotations(Long geneId) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.EA_SUBJECT + ".id", geneId);
		List<Long> results = geneExpressionAnnotationDAO.findIdsByParams(params);
		return CollectionUtils.isNotEmpty(results);
	}

	/**
	 * Whether a non-obsolete gene other than {@code excludeId} has this symbol display text and taxon. The query starts
	 * from the symbols themselves, because a path through {@code Gene.geneSymbol} also reaches the gene's synonyms,
	 * full name and systematic name, which are held in the same table.
	 *
	 * @param displayText symbol display text to match
	 * @param taxonId id of the taxon to match
	 * @param excludeId id of the gene being validated, or null for a new gene
	 */
	public Boolean hasGeneWithSymbolAndTaxon(String displayText, Long taxonId, Long excludeId) {
		Map<String, Object> params = new HashMap<>();
		params.put("displayText", displayText);
		params.put("singleGene.taxon.id", taxonId);
		params.put("singleGene.obsolete", false);
		return geneSymbolSlotAnnotationDAO.findByParams(params).getResults().stream()
			.anyMatch(symbol -> !symbol.getSingleGene().getId().equals(excludeId));
	}

	public List<String> getAllGenePrimaryExternalIds() {
		String sql = """
			SELECT be.primaryexternalid
			FROM biologicalentity be, gene as g
			WHERE be.id = g.id and be.primaryexternalid is not NULL
		""";

		Query query = entityManager.createNativeQuery(sql);
		List<Object> objects = query.getResultList();
		List<String> list = new ArrayList<>();

		objects.forEach(object -> {
			list.add((String) object);
		});

		return list;
	}

	public List<Long> getAllIds() {
		String sql = """
				SELECT g.id
				FROM gene g
				INNER JOIN biologicalentity b ON b.id = g.id AND b.obsolete = false AND b.internal = false
				INNER JOIN species sp ON sp.taxon_id = b.taxon_id
				ORDER BY g.id
				""";

		Query query = entityManager.createNativeQuery(sql);
		List<Object> results = query.getResultList();
		return results.stream().map(obj -> (Long) obj).collect(Collectors.toList());
	}

	public List<Gene> findByIds(List<Long> ids) {

		if (CollectionUtils.isEmpty(ids)) {
			return new ArrayList<>();
		}

		String sql = """
				SELECT g FROM Gene g
				LEFT JOIN FETCH g.geneFullName
				LEFT JOIN FETCH g.dataProvider
				LEFT JOIN FETCH g.dataProviderCrossReference
				WHERE g.id IN :ids
				""";

		return entityManager.createQuery(sql, Gene.class)
			.setParameter("ids", ids)
			.getResultList();
	}

	/**
	 * Collects the comprehensive set of AGRKB reference curies (papers) associated with each gene,
	 * unioned across every route by which a gene is tied to a Reference, for the gene_summary doc.
	 * The reference AGRKB curie lives on reference.curie (Reference extends CurieObject, not
	 * BiologicalEntity), so it is read from the reference table directly.
	 */
	public Map<Long, Set<String>> getReferencesByGeneIds(List<Long> geneIds) {
		Map<Long, Set<String>> referencesByGene = new HashMap<>();
		if (CollectionUtils.isEmpty(geneIds)) {
			return referencesByGene;
		}

		String referencesQueryString = """
			WITH gene_refs AS (

				-- Route 1: gene is the direct annotation subject (disease/phenotype/expression); paper = the annotation's evidence reference
				SELECT gda.diseaseannotationsubject_id AS gene_id, da.evidenceitem_id AS ref_id
					FROM genediseaseannotation gda JOIN diseaseannotation da ON da.id = gda.id
					WHERE gda.diseaseannotationsubject_id IN :geneIds AND da.evidenceitem_id IS NOT NULL AND da.obsolete = false AND da.internal = false
				UNION SELECT gpa.phenotypeannotationsubject_id, pa.evidenceitem_id
					FROM genephenotypeannotation gpa JOIN phenotypeannotation pa ON pa.id = gpa.id
					WHERE gpa.phenotypeannotationsubject_id IN :geneIds AND pa.evidenceitem_id IS NOT NULL AND pa.obsolete = false AND pa.internal = false
				UNION SELECT gea.expressionannotationsubject_id, gea.evidenceitem_id
					FROM geneexpressionannotation gea
					WHERE gea.expressionannotationsubject_id IN :geneIds AND gea.evidenceitem_id IS NOT NULL AND gea.obsolete = false AND gea.internal = false

				-- Route 2: an allele's annotation rolled up to its gene (inferred or asserted gene); paper = the annotation's evidence reference
				UNION SELECT apa.inferredgene_id, pa.evidenceitem_id
					FROM allelephenotypeannotation apa JOIN phenotypeannotation pa ON pa.id = apa.id
					WHERE apa.inferredgene_id IN :geneIds AND pa.evidenceitem_id IS NOT NULL AND pa.obsolete = false AND pa.internal = false
				UNION SELECT apag.assertedgenes_id, pa.evidenceitem_id
					FROM allelephenotypeannotation_gene apag JOIN phenotypeannotation pa ON pa.id = apag.allelephenotypeannotation_id
					WHERE apag.assertedgenes_id IN :geneIds AND pa.evidenceitem_id IS NOT NULL AND pa.obsolete = false AND pa.internal = false
				UNION SELECT ada.inferredgene_id, da.evidenceitem_id
					FROM allelediseaseannotation ada JOIN diseaseannotation da ON da.id = ada.id
					WHERE ada.inferredgene_id IN :geneIds AND da.evidenceitem_id IS NOT NULL AND da.obsolete = false AND da.internal = false
				UNION SELECT adag.assertedgenes_id, da.evidenceitem_id
					FROM allelediseaseannotation_gene adag JOIN diseaseannotation da ON da.id = adag.allelediseaseannotation_id
					WHERE adag.assertedgenes_id IN :geneIds AND da.evidenceitem_id IS NOT NULL AND da.obsolete = false AND da.internal = false

				-- Route 3: an AGM (model) annotation rolled up to gene (inferred or asserted gene); paper = the annotation's evidence reference
				UNION SELECT apa.inferredgene_id, pa.evidenceitem_id
					FROM agmphenotypeannotation apa JOIN phenotypeannotation pa ON pa.id = apa.id
					WHERE apa.inferredgene_id IN :geneIds AND pa.evidenceitem_id IS NOT NULL AND pa.obsolete = false AND pa.internal = false
				UNION SELECT apag.assertedgenes_id, pa.evidenceitem_id
					FROM agmphenotypeannotation_gene apag JOIN phenotypeannotation pa ON pa.id = apag.agmphenotypeannotation_id
					WHERE apag.assertedgenes_id IN :geneIds AND pa.evidenceitem_id IS NOT NULL AND pa.obsolete = false AND pa.internal = false
				UNION SELECT ada.inferredgene_id, da.evidenceitem_id
					FROM agmdiseaseannotation ada JOIN diseaseannotation da ON da.id = ada.id
					WHERE ada.inferredgene_id IN :geneIds AND da.evidenceitem_id IS NOT NULL AND da.obsolete = false AND da.internal = false
				UNION SELECT adag.assertedgenes_id, da.evidenceitem_id
					FROM agmdiseaseannotation_gene adag JOIN diseaseannotation da ON da.id = adag.agmdiseaseannotation_id
					WHERE adag.assertedgenes_id IN :geneIds AND da.evidenceitem_id IS NOT NULL AND da.obsolete = false AND da.internal = false

				-- Route 4: papers linked directly to the gene's alleles (allele_reference), rolled up through allelegeneassociation
				UNION SELECT aga.allelegeneassociationobject_id, ar.references_id
					FROM allelegeneassociation aga
					JOIN allele_reference ar ON ar.allele_id = aga.alleleassociationsubject_id
					WHERE aga.allelegeneassociationobject_id IN :geneIds AND aga.obsolete = false AND aga.internal = false

				-- Route 5: molecular/genetic interactions the gene takes part in (as subject or object); paper = the interaction's evidence reference
				UNION SELECT gmi.geneassociationsubject_id, ie.evidence_id
					FROM genemolecularinteraction gmi
					JOIN genemolecularinteraction_reference ie ON ie.association_id = gmi.id
					WHERE gmi.geneassociationsubject_id IN :geneIds AND gmi.obsolete = false AND gmi.internal = false
				UNION SELECT gmi.genegeneassociationobject_id, ie.evidence_id
					FROM genemolecularinteraction gmi
					JOIN genemolecularinteraction_reference ie ON ie.association_id = gmi.id
					WHERE gmi.genegeneassociationobject_id IN :geneIds AND gmi.obsolete = false AND gmi.internal = false
				UNION SELECT ggi.geneassociationsubject_id, ie.evidence_id
					FROM genegeneticinteraction ggi
					JOIN genegeneticinteraction_reference ie ON ie.association_id = ggi.id
					WHERE ggi.geneassociationsubject_id IN :geneIds AND ggi.obsolete = false AND ggi.internal = false
				UNION SELECT ggi.genegeneassociationobject_id, ie.evidence_id
					FROM genegeneticinteraction ggi
					JOIN genegeneticinteraction_reference ie ON ie.association_id = ggi.id
					WHERE ggi.genegeneassociationobject_id IN :geneIds AND ggi.obsolete = false AND ggi.internal = false

				-- Route 6: gene is a construct component; papers via the construct's alleles, the construct's own references, and the gene-construct association's evidence
				UNION SELECT cga.constructgenomicentityassociationobject_id, ar.references_id
					FROM constructgenomicentityassociation cga
					JOIN alleleconstructassociation aca ON aca.alleleconstructassociationobject_id = cga.constructassociationsubject_id
					JOIN allele_reference ar ON ar.allele_id = aca.alleleassociationsubject_id
					WHERE cga.constructgenomicentityassociationobject_id IN :geneIds AND cga.obsolete = false AND cga.internal = false AND aca.obsolete = false AND aca.internal = false
				UNION SELECT cga.constructgenomicentityassociationobject_id, cr.references_id
					FROM constructgenomicentityassociation cga
					JOIN construct_reference cr ON cr.construct_id = cga.constructassociationsubject_id
					WHERE cga.constructgenomicentityassociationobject_id IN :geneIds AND cga.obsolete = false AND cga.internal = false
				UNION SELECT cga.constructgenomicentityassociationobject_id, ie.evidence_id
					FROM constructgenomicentityassociation cga
					JOIN constructgenomicentityassociation_reference ie ON ie.association_id = cga.id
					WHERE cga.constructgenomicentityassociationobject_id IN :geneIds AND cga.obsolete = false AND cga.internal = false
			)
			SELECT DISTINCT gr.gene_id, r.curie
			FROM gene_refs gr
			JOIN reference r ON r.id = gr.ref_id
			WHERE r.curie IS NOT NULL
			""";
		Query referencesQuery = entityManager.createNativeQuery(referencesQueryString);
		referencesQuery.setParameter("geneIds", geneIds);
		List<Object[]> referencesResults = referencesQuery.getResultList();

		for (Object[] row : referencesResults) {
			Long geneId = ((Number) row[0]).longValue();
			String referenceCurie = (String) row[1];
			referencesByGene.computeIfAbsent(geneId, key -> new HashSet<>()).add(referenceCurie);
		}
		return referencesByGene;
	}

	// --- Batch SQL methods for GeneSearchResultDocument assembly ---

	public List<Object[]> getBaseGeneInfo(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			SELECT g.id, be.primaryexternalid, fn.formattext, sp.fullname, sp.abbreviation,
				sym.displaytext, so.curie, so.name
			FROM gene g
			JOIN biologicalentity be ON be.id = g.id AND be.obsolete = false AND be.internal = false
			LEFT JOIN slotannotation sym ON sym.singlegene_id = g.id AND sym.slotannotationtype = 'GeneSymbolSlotAnnotation'
			LEFT JOIN slotannotation fn ON fn.singlegene_id = g.id AND fn.slotannotationtype = 'GeneFullNameSlotAnnotation'
			LEFT JOIN ontologyterm ot_taxon ON ot_taxon.id = be.taxon_id
			LEFT JOIN species sp ON sp.taxon_id = ot_taxon.id
			LEFT JOIN ontologyterm so ON so.id = g.genetype_id
			WHERE g.id IN :geneIds
			""", geneIds);
	}

	public Map<Long, Set<String>> getSoTermAncestors(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT g.id, ancestor_ot.name
			FROM gene g
			JOIN ontologytermclosure otc ON otc.closuresubject_id = g.genetype_id
			JOIN ontologyterm ancestor_ot ON ancestor_ot.id = otc.closureobject_id AND ancestor_ot.ontologytermtype = 'SOTerm'
			WHERE g.id IN :geneIds
			""", geneIds);
	}

	public Map<Long, Set<String>> getGeneSynonyms(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT singlegene_id, displaytext FROM slotannotation
			WHERE slotannotationtype = 'GeneSynonymSlotAnnotation' AND singlegene_id IN :geneIds
			""", geneIds);
	}

	public Map<Long, String> getGeneSystematicNames(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		List<Object[]> rows = runJdbcQuery("""
			SELECT singlegene_id, displaytext FROM slotannotation
			WHERE slotannotationtype = 'GeneSystematicNameSlotAnnotation' AND singlegene_id IN :geneIds
			""", geneIds);
		Map<Long, String> result = new HashMap<>();
		for (Object[] row : rows) {
			Long id = (Long) row[0];
			String name = (String) row[1];
			if (name != null) {
				result.put(id, name);
			}
		}
		return result;
	}

	public Map<Long, Set<String>> getGeneSecondaryIds(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT singlegene_id, secondaryid FROM slotannotation
			WHERE slotannotationtype = 'GeneSecondaryIdSlotAnnotation' AND singlegene_id IN :geneIds
			""", geneIds);
	}

	public Map<Long, Set<String>> getGeneCrossReferences(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT gc.genomicentity_id, cr.referencedcurie
			FROM genomicentity_crossreference gc
			JOIN crossreference cr ON cr.id = gc.crossreferences_id
			WHERE gc.genomicentity_id IN :geneIds
			UNION
			SELECT g.id, cr.referencedcurie
			FROM gene g
			JOIN crossreference cr ON cr.id = g.gcrpcrossreference_id
			WHERE g.id IN :geneIds
			""", geneIds);
	}

	public Map<Long, Set<String>> getGeneChromosomes(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT ggla.geneassociationsubject_id,
				CASE WHEN ac.name LIKE 'chr%' THEN substring(ac.name, 4) ELSE ac.name END
			FROM genegenomiclocationassociation ggla
			JOIN assemblycomponent ac ON ac.id = ggla.genegenomiclocationassociationobject_id
			WHERE ggla.geneassociationsubject_id IN :geneIds
			""", geneIds);
	}

	public List<Object[]> getGeneAlleles(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			SELECT aga.allelegeneassociationobject_id, sa.formattext, be.primaryexternalid
			FROM allelegeneassociation aga
			JOIN vocabularyterm v ON v.id = aga.relation_id AND v.name = '%s'
			JOIN slotannotation sa ON sa.singleallele_id = aga.alleleassociationsubject_id
				AND sa.slotannotationtype = 'AlleleSymbolSlotAnnotation'
			JOIN biologicalentity be ON be.id = aga.alleleassociationsubject_id
			WHERE aga.allelegeneassociationobject_id IN :geneIds AND aga.internal = false AND aga.obsolete = false
			""".formatted(VocabularyConstants.ALLELE_OF_VOCABULARY_TERM), geneIds);
	}

	public Map<Long, Set<String>> getGenePhenotypeStatements(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT gpa.phenotypeannotationsubject_id, pa.phenotypeannotationobject
			FROM genephenotypeannotation gpa
			JOIN phenotypeannotation pa ON pa.id = gpa.id
			WHERE gpa.phenotypeannotationsubject_id IN :geneIds
			UNION ALL
			SELECT apa.inferredgene_id, pa.phenotypeannotationobject
			FROM allelephenotypeannotation apa
			JOIN phenotypeannotation pa ON pa.id = apa.id
			WHERE apa.inferredgene_id IN :geneIds
			UNION ALL
			SELECT apg.assertedgenes_id, pa.phenotypeannotationobject
			FROM allelephenotypeannotation_gene apg
			JOIN phenotypeannotation pa ON pa.id = apg.allelephenotypeannotation_id
			WHERE apg.assertedgenes_id IN :geneIds
			UNION ALL
			SELECT agmpa.inferredgene_id, pa.phenotypeannotationobject
			FROM agmphenotypeannotation agmpa
			JOIN phenotypeannotation pa ON pa.id = agmpa.id
			WHERE agmpa.inferredgene_id IN :geneIds
			UNION ALL
			SELECT agmpg.assertedgenes_id, pa.phenotypeannotationobject
			FROM agmphenotypeannotation_gene agmpg
			JOIN phenotypeannotation pa ON pa.id = agmpg.agmphenotypeannotation_id
			WHERE agmpg.assertedgenes_id IN :geneIds
			""", geneIds);
	}

	public List<Object[]> getDirectGeneDiseases(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			SELECT gda.diseaseannotationsubject_id, do_term.name, ancestor_ot.name, do_term.curie, ancestor_ot.curie
			FROM genediseaseannotation gda
			JOIN diseaseannotation da ON da.id = gda.id
			JOIN ontologyterm do_term ON do_term.id = da.diseaseannotationobject_id
			LEFT JOIN ontologytermclosure otc ON otc.closuresubject_id = do_term.id
			LEFT JOIN ontologyterm ancestor_ot ON ancestor_ot.id = otc.closureobject_id
				AND ancestor_ot.ontologytermtype = 'DOTerm'
			WHERE gda.diseaseannotationsubject_id IN :geneIds
			""", geneIds);
	}

	public Map<Long, Set<String>> getGeneDiseaseAgrSlim(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT gene_id, ancestor.name
			FROM (
				SELECT DISTINCT gda.diseaseannotationsubject_id AS gene_id, da.diseaseannotationobject_id AS doterm_id
				FROM genediseaseannotation gda
				JOIN diseaseannotation da ON da.id = gda.id
				WHERE gda.diseaseannotationsubject_id IN :geneIds
				UNION
				SELECT DISTINCT o.subjectgene_id AS gene_id, da.diseaseannotationobject_id AS doterm_id
				FROM genetogeneorthology o
				JOIN genetogeneorthologygenerated og ON og.id = o.id AND og.strictfilter = true
				JOIN genediseaseannotation gda ON gda.diseaseannotationsubject_id = o.objectgene_id
				JOIN diseaseannotation da ON da.id = gda.id
				WHERE o.subjectgene_id IN :geneIds
			) gene_diseases
			JOIN ontologytermclosure otc ON otc.closuresubject_id = gene_diseases.doterm_id
			JOIN ontologyterm ancestor ON ancestor.id = otc.closureobject_id
			JOIN ontologyterm_subsets sub ON sub.ontologyterm_id = ancestor.id
			WHERE sub.subsets = 'DO_AGR_slim'
			""", geneIds);
	}

	public Map<Long, Set<String>> getStrictOrthologySymbols(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT o.subjectgene_id, sa.displaytext
			FROM genetogeneorthology o
			JOIN genetogeneorthologygenerated og ON og.id = o.id AND og.strictfilter = true
			JOIN slotannotation sa ON sa.singlegene_id = o.objectgene_id
				AND sa.slotannotationtype = 'GeneSymbolSlotAnnotation'
			WHERE o.subjectgene_id IN :geneIds
			""", geneIds);
	}

	public List<Object[]> getOrthologDiseases(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			WITH ortho_diseases AS MATERIALIZED (
				SELECT o.subjectgene_id, da.diseaseannotationobject_id AS term_id
				FROM genetogeneorthology o
				JOIN genediseaseannotation gda ON gda.diseaseannotationsubject_id = o.objectgene_id
				JOIN diseaseannotation da ON da.id = gda.id
				WHERE o.subjectgene_id IN :geneIds
			),
			distinct_ortho_disease_terms AS MATERIALIZED (
				SELECT DISTINCT term_id FROM ortho_diseases
			),
			ortho_disease_ancestors AS MATERIALIZED (
				SELECT dodt.term_id, ancestor.name, ancestor.curie
				FROM distinct_ortho_disease_terms dodt
				JOIN ontologytermclosure otc ON otc.closuresubject_id = dodt.term_id
				JOIN ontologyterm ancestor ON ancestor.id = otc.closureobject_id AND ancestor.ontologytermtype = 'DOTerm'
			)
			SELECT od.subjectgene_id, do_term.name, oda.name, do_term.curie, oda.curie
			FROM ortho_diseases od
			JOIN ontologyterm do_term ON do_term.id = od.term_id
			LEFT JOIN ortho_disease_ancestors oda ON oda.term_id = od.term_id
			""", geneIds);
	}

	public List<Object[]> getGeneGoTerms(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			WITH gene_go AS MATERIALIZED (
				SELECT goa.singlegene_id, goa.goterm_id
				FROM geneontologyannotation goa
				WHERE goa.singlegene_id IN :geneIds
			),
			distinct_go_terms AS MATERIALIZED (
				SELECT DISTINCT goterm_id AS term_id FROM gene_go
			),
			go_ancestors AS MATERIALIZED (
				SELECT dgt.term_id, ancestor.id AS ancestor_id, ancestor.name, ancestor.curie,
					CASE WHEN ots.ontologyterm_id IS NOT NULL THEN true ELSE false END AS is_agr_slim
				FROM distinct_go_terms dgt
				JOIN ontologytermclosure otc ON otc.closuresubject_id = dgt.term_id
				JOIN ontologyterm ancestor ON ancestor.id = otc.closureobject_id AND ancestor.ontologytermtype = 'GOTerm'
				LEFT JOIN ontologyterm_subsets ots ON ots.ontologyterm_id = ancestor.id AND ots.subsets = 'goslim_agr'
			)
			SELECT gg.singlegene_id, ot.namespace, ot.name,
				CASE WHEN ots.ontologyterm_id IS NOT NULL THEN true ELSE false END, ot.curie
			FROM gene_go gg
			JOIN ontologyterm ot ON ot.id = gg.goterm_id AND ot.ontologytermtype = 'GOTerm'
			LEFT JOIN ontologyterm_subsets ots ON ots.ontologyterm_id = ot.id AND ots.subsets = 'goslim_agr'
			UNION ALL
			SELECT gg.singlegene_id, ot.namespace, ga.name, ga.is_agr_slim, ga.curie
			FROM gene_go gg
			JOIN ontologyterm ot ON ot.id = gg.goterm_id AND ot.ontologytermtype = 'GOTerm'
			JOIN go_ancestors ga ON ga.term_id = gg.goterm_id
			""", geneIds);
	}

	public List<Object[]> getExpressionSubcellularCC(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			WITH gene_cc AS MATERIALIZED (
				SELECT gea.expressionannotationsubject_id AS gene_id, ans.cellularcomponentterm_id AS term_id
				FROM geneexpressionannotation gea
				JOIN expressionpattern ep ON ep.id = gea.expressionpattern_id
				JOIN anatomicalsite ans ON ans.id = ep.whereexpressed_id
				WHERE gea.expressionannotationsubject_id IN :geneIds
				AND ans.cellularcomponentterm_id IS NOT NULL
			),
			distinct_cc_terms AS MATERIALIZED (
				SELECT DISTINCT term_id FROM gene_cc
			),
			cc_ancestors AS MATERIALIZED (
				SELECT dct.term_id, ancestor.name, ancestor.curie,
					CASE WHEN ots.ontologyterm_id IS NOT NULL THEN true ELSE false END AS is_agr_slim
				FROM distinct_cc_terms dct
				JOIN ontologytermclosure otc ON otc.closuresubject_id = dct.term_id
				JOIN ontologyterm ancestor ON ancestor.id = otc.closureobject_id AND ancestor.ontologytermtype = 'GOTerm'
				LEFT JOIN ontologyterm_subsets ots ON ots.ontologyterm_id = ancestor.id AND ots.subsets = 'goslim_agr'
			)
			SELECT gcc.gene_id, cc_term.name,
				CASE WHEN ots.ontologyterm_id IS NOT NULL THEN true ELSE false END, cc_term.curie
			FROM gene_cc gcc
			JOIN ontologyterm cc_term ON cc_term.id = gcc.term_id AND cc_term.ontologytermtype = 'GOTerm'
			LEFT JOIN ontologyterm_subsets ots ON ots.ontologyterm_id = cc_term.id AND ots.subsets = 'goslim_agr'
			UNION ALL
			SELECT gcc.gene_id, ca.name, ca.is_agr_slim, ca.curie
			FROM gene_cc gcc
			JOIN cc_ancestors ca ON ca.term_id = gcc.term_id
			""", geneIds);
	}

	public Map<Long, Set<String>> getExpressionAnatomical(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			WITH gene_anat AS MATERIALIZED (
				SELECT gea.expressionannotationsubject_id AS gene_id, ans.anatomicalstructure_id AS term_id
				FROM geneexpressionannotation gea
				JOIN expressionpattern ep ON ep.id = gea.expressionpattern_id
				JOIN anatomicalsite ans ON ans.id = ep.whereexpressed_id
				WHERE gea.expressionannotationsubject_id IN :geneIds
				AND ans.anatomicalstructure_id IS NOT NULL
			),
			distinct_anat_terms AS MATERIALIZED (
				SELECT DISTINCT dat.term_id, ot.name
				FROM (SELECT DISTINCT term_id FROM gene_anat) dat
				JOIN ontologyterm ot ON ot.id = dat.term_id
			),
			anat_ancestors AS MATERIALIZED (
				SELECT dat.term_id, ancestor.name
				FROM distinct_anat_terms dat
				JOIN ontologytermclosure otc ON otc.closuresubject_id = dat.term_id
				JOIN ontologyterm ancestor ON ancestor.id = otc.closureobject_id
			)
			SELECT ga.gene_id, dat.name
			FROM gene_anat ga
			JOIN distinct_anat_terms dat ON dat.term_id = ga.term_id
			UNION ALL
			SELECT ga.gene_id, aa.name
			FROM gene_anat ga
			JOIN anat_ancestors aa ON aa.term_id = ga.term_id
			""", geneIds);
	}

	public Map<Long, Set<String>> getExpressionAnatomicalSlim(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcSetQuery("""
			SELECT gea.expressionannotationsubject_id, ot.name
			FROM geneexpressionannotation gea
			JOIN expressionpattern ep ON ep.id = gea.expressionpattern_id
			JOIN anatomicalsite ans ON ans.id = ep.whereexpressed_id
			JOIN anatomicalsite_anatomicalstructureuberonterms asut
				ON asut.anatomicalsite_id = ans.id
			JOIN ontologyterm ot ON ot.id = asut.anatomicalstructureuberonterms_id
			WHERE gea.expressionannotationsubject_id IN :geneIds
			""", geneIds);
	}

	public List<Object[]> getWhereExpressedAndStages(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			SELECT gea.expressionannotationsubject_id, gea.whereexpressedstatement, gea.whenexpressedstagename
			FROM geneexpressionannotation gea
			WHERE gea.expressionannotationsubject_id IN :geneIds
			""", geneIds);
	}

	public List<Object[]> getGeneModels(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			SELECT ag.allelegeneassociationobject_id, slag.formattext, agm_be.primaryexternalid
			FROM allelegeneassociation ag
			JOIN allele a ON a.id = ag.alleleassociationsubject_id
			JOIN agmalleleassociation aa ON aa.agmalleleassociationobject_id = a.id
			JOIN affectedgenomicmodel agm ON agm.id = aa.agmassociationsubject_id
			JOIN slotannotation slag ON slag.singleagm_id = agm.id AND slag.slotannotationtype = 'AgmFullNameSlotAnnotation'
			JOIN biologicalentity agm_be ON agm_be.id = agm.id
			WHERE ag.allelegeneassociationobject_id IN :geneIds
			AND ag.internal = false AND ag.obsolete = false
			AND aa.internal = false AND aa.obsolete = false
			""", geneIds);
	}

	public List<Object[]> getGeneDescriptions(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new ArrayList<>();
		}
		return runJdbcQuery("""
			SELECT ben.submittedobject_id, vt.name, n.freetext
			FROM biologicalentity_note ben
			JOIN note n ON n.id = ben.relatednotes_id
			JOIN vocabularyterm vt ON vt.id = n.notetype_id
			WHERE ben.submittedobject_id IN :geneIds
			AND vt.name IN ('automated_gene_description', 'MOD_provided_gene_description')
			""", geneIds);
	}

	/**
	 * Number of disease search result docs that list each gene in geneIds. Reverse of DoTermDAO.findDiseaseGeneIds:
	 * the five direct annotation sources plus strict orthologs of directly annotated genes, limited to indexed DO terms
	 * and to genes in DoTermService's gene symbol cache (gene symbol and species).
	 */
	public Map<Long, Long> getGeneDiseaseCounts(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcCountQuery("""
			WITH eligible_genes AS MATERIALIZED (
				SELECT DISTINCT sa.singlegene_id AS gene_id
				FROM slotannotation sa
				JOIN biologicalentity be ON be.id = sa.singlegene_id
				JOIN ontologyterm taxon ON taxon.id = be.taxon_id
				JOIN species sp ON sp.taxon_id = taxon.id
				WHERE sa.slotannotationtype = 'GeneSymbolSlotAnnotation' AND sa.singlegene_id IN :geneIds
			),
			ortholog_sources AS MATERIALIZED (
				SELECT g2g.objectgene_id AS gene_id, g2g.subjectgene_id AS source_gene_id
				FROM eligible_genes eg
				JOIN genetogeneorthology g2g ON g2g.objectgene_id = eg.gene_id
				WHERE EXISTS (
					SELECT 1 FROM genetogeneorthologygenerated g2gg
					WHERE g2gg.id = g2g.id AND g2gg.strictfilter = true
				)
			),
			source_genes AS MATERIALIZED (
				SELECT gene_id FROM eligible_genes
				UNION
				SELECT source_gene_id FROM ortholog_sources
			),
			direct_genes AS MATERIALIZED (
				SELECT da.diseaseannotationobject_id AS doterm_id, gda.diseaseannotationsubject_id AS gene_id
				FROM diseaseannotation da
				JOIN genediseaseannotation gda ON gda.id = da.id
				JOIN source_genes sg ON sg.gene_id = gda.diseaseannotationsubject_id
				WHERE da.internal = false AND da.obsolete = false
				UNION
				SELECT da.diseaseannotationobject_id, agmda.inferredgene_id
				FROM diseaseannotation da
				JOIN agmdiseaseannotation agmda ON agmda.id = da.id
				JOIN source_genes sg ON sg.gene_id = agmda.inferredgene_id
				WHERE da.internal = false AND da.obsolete = false
				UNION
				SELECT da.diseaseannotationobject_id, ag.assertedgenes_id
				FROM diseaseannotation da
				JOIN agmdiseaseannotation agmda ON agmda.id = da.id
				JOIN agmdiseaseannotation_gene ag ON ag.agmdiseaseannotation_id = agmda.id
				JOIN source_genes sg ON sg.gene_id = ag.assertedgenes_id
				WHERE da.internal = false AND da.obsolete = false
				UNION
				SELECT da.diseaseannotationobject_id, ada.inferredgene_id
				FROM diseaseannotation da
				JOIN allelediseaseannotation ada ON ada.id = da.id
				JOIN source_genes sg ON sg.gene_id = ada.inferredgene_id
				WHERE da.internal = false AND da.obsolete = false
				UNION
				SELECT da.diseaseannotationobject_id, adag.assertedgenes_id
				FROM diseaseannotation da
				JOIN allelediseaseannotation ada ON ada.id = da.id
				JOIN allelediseaseannotation_gene adag ON adag.allelediseaseannotation_id = ada.id
				JOIN source_genes sg ON sg.gene_id = adag.assertedgenes_id
				WHERE da.internal = false AND da.obsolete = false
			),
			gene_terms AS (
				SELECT dg.gene_id, dg.doterm_id
				FROM direct_genes dg
				JOIN eligible_genes eg ON eg.gene_id = dg.gene_id
				UNION
				SELECT os.gene_id, dg.doterm_id
				FROM ortholog_sources os
				JOIN direct_genes dg ON dg.gene_id = os.source_gene_id
			)
			SELECT gt.gene_id, COUNT(DISTINCT gt.doterm_id)
			FROM gene_terms gt
			JOIN ontologyterm ot ON ot.id = gt.doterm_id
				AND ot.ontologytermtype = 'DOTerm' AND ot.obsolete = false AND ot.internal = false
			GROUP BY gt.gene_id
			""", geneIds);
	}

	/**
	 * Number of allele summary docs whose alleleOfGene is each gene in geneIds. Reverse of
	 * AlleleDAO.findAllelesForSummaryByIds (indexed alleles and their gene association query) and
	 * AlleleSummaryDocumentBuilder.buildAlleleOfGene, which takes the first association. That query orders by
	 * association id, so the association with the lowest id is used here. runJdbcQuery cannot bind parameters, so the
	 * constants are formatted into the SQL.
	 */
	public Map<Long, Long> getGeneAlleleCounts(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcCountQuery("""
			WITH batch_alleles AS MATERIALIZED (
				SELECT DISTINCT aga.alleleassociationsubject_id AS allele_id
				FROM allelegeneassociation aga
				JOIN vocabularyterm v ON v.id = aga.relation_id AND v.name = '%1$s'
				WHERE aga.allelegeneassociationobject_id IN :geneIds
				AND aga.internal = false AND aga.obsolete = false
			),
			chosen_gene AS MATERIALIZED (
				SELECT ba.allele_id, first_gene.gene_id
				FROM batch_alleles ba
				CROSS JOIN LATERAL (
					SELECT aga.allelegeneassociationobject_id AS gene_id
					FROM allelegeneassociation aga
					JOIN vocabularyterm v ON v.id = aga.relation_id AND v.name = '%1$s'
					JOIN gene g ON g.id = aga.allelegeneassociationobject_id
					JOIN biologicalentity gbe ON gbe.id = g.id
					JOIN slotannotation gsa ON gsa.singlegene_id = g.id AND gsa.slotannotationtype = 'GeneSymbolSlotAnnotation'
					JOIN ontologyterm got ON got.id = gbe.taxon_id
					WHERE aga.alleleassociationsubject_id = ba.allele_id
					AND aga.internal = false AND aga.obsolete = false
					ORDER BY aga.id
					LIMIT 1
				) first_gene
			)
			SELECT cg.gene_id, COUNT(DISTINCT cg.allele_id)
			FROM chosen_gene cg
			JOIN biologicalentity abe ON abe.id = cg.allele_id AND abe.obsolete = false AND abe.internal = false
			LEFT JOIN slotannotation afn ON afn.singleallele_id = cg.allele_id AND afn.slotannotationtype = 'AlleleFullNameSlotAnnotation'
			JOIN slotannotation asym ON asym.singleallele_id = cg.allele_id
				AND asym.slotannotationtype = 'AlleleSymbolSlotAnnotation' AND asym.formattext IS NOT NULL
			JOIN ontologyterm aot ON aot.id = abe.taxon_id
			JOIN crossreference cr ON cr.id = abe.dataprovidercrossreference_id
			JOIN resourcedescriptorpage rd ON rd.id = cr.resourcedescriptorpage_id
			JOIN organization org ON org.id = abe.dataprovider_id
			WHERE cg.gene_id IN :geneIds
			AND (afn.displaytext IS NULL OR afn.displaytext <> '%2$s')
			GROUP BY cg.gene_id
			""".formatted(VocabularyConstants.ALLELE_OF_VOCABULARY_TERM, SearchResultConstants.WILD_TYPE_ALLELE_FULL_NAME), geneIds);
	}

	/**
	 * Number of GO search result docs that list each gene in geneIds. Reverse of
	 * GODocumentBuilder.buildSearchResultDocument genes: indexed GO terms, annotation and gene not obsolete or
	 * internal, gene with a symbol and a species.
	 */
	public Map<Long, Long> getGeneGoTermCounts(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcCountQuery("""
			SELECT goa.singlegene_id, COUNT(DISTINCT goa.goterm_id)
			FROM geneontologyannotation goa
			JOIN ontologyterm ot ON ot.id = goa.goterm_id
				AND ot.ontologytermtype = 'GOTerm' AND ot.obsolete = false AND ot.internal = false
			JOIN biologicalentity be ON be.id = goa.singlegene_id AND be.obsolete IS NOT TRUE AND be.internal IS NOT TRUE
			WHERE goa.singlegene_id IN :geneIds
			AND goa.obsolete IS NOT TRUE AND goa.internal IS NOT TRUE
			AND EXISTS (
				SELECT 1 FROM slotannotation sa
				WHERE sa.singlegene_id = goa.singlegene_id AND sa.slotannotationtype = 'GeneSymbolSlotAnnotation'
			)
			AND EXISTS (SELECT 1 FROM species sp WHERE sp.taxon_id = be.taxon_id)
			GROUP BY goa.singlegene_id
			""", geneIds);
	}

	/**
	 * Number of model search result docs that list each gene in geneIds. Reverse of
	 * AffectedGenomicModelDAO.enrichWithComponents genes (AGM -> agmalleleassociation -> allelegeneassociation, any
	 * relation, no internal or obsolete filter, gene symbol formatText required), limited to indexed AGMs.
	 */
	public Map<Long, Long> getGeneModelCounts(List<Long> geneIds) {
		if (CollectionUtils.isEmpty(geneIds)) {
			return new HashMap<>();
		}
		return runJdbcCountQuery("""
			SELECT aga.allelegeneassociationobject_id, COUNT(DISTINCT comp.agmassociationsubject_id)
			FROM allelegeneassociation aga
			JOIN gene g ON g.id = aga.allelegeneassociationobject_id
			JOIN biologicalentity be_g ON be_g.id = g.id
			JOIN slotannotation sa_gene ON sa_gene.singlegene_id = g.id
				AND sa_gene.slotannotationtype = 'GeneSymbolSlotAnnotation' AND sa_gene.formattext IS NOT NULL
			JOIN allele allele ON allele.id = aga.alleleassociationsubject_id
			JOIN biologicalentity be_a ON be_a.id = allele.id
			JOIN agmalleleassociation comp ON comp.agmalleleassociationobject_id = allele.id
			JOIN affectedgenomicmodel agm ON agm.id = comp.agmassociationsubject_id
			JOIN biologicalentity be_agm ON be_agm.id = agm.id AND be_agm.obsolete = false AND be_agm.internal = false
			WHERE aga.allelegeneassociationobject_id IN :geneIds
			GROUP BY aga.allelegeneassociationobject_id
			""", geneIds);
	}

	private Map<Long, Set<String>> collectToSetMap(List<Object[]> rows) {
		Map<Long, Set<String>> map = new HashMap<>();
		for (Object[] row : rows) {
			SearchResultDocumentHelper.addIfNotNull(map, (Long) row[0], (String) row[1]);
		}
		return map;
	}

	// --- Thread-safe JDBC query helpers (bypass request-scoped EntityManager) ---

	public List<Object[]> runJdbcQuery(String sql, List<Long> geneIds) {
		String expandedSql = sql.replace(":geneIds", buildInClause(geneIds));
		List<Object[]> results = new ArrayList<>();
		try (Connection conn = dataSource.getConnection();
				PreparedStatement ps = conn.prepareStatement(expandedSql);
				ResultSet rs = ps.executeQuery()) {
			int colCount = rs.getMetaData().getColumnCount();
			while (rs.next()) {
				Object[] row = new Object[colCount];
				for (int i = 0; i < colCount; i++) {
					row[i] = rs.getObject(i + 1);
				}
				results.add(row);
			}
		} catch (SQLException e) {
			throw new RuntimeException("JDBC query failed: " + e.getMessage(), e);
		}
		return results;
	}

	public Map<Long, Set<String>> runJdbcSetQuery(String sql, List<Long> geneIds) {
		return collectToSetMap(runJdbcQuery(sql, geneIds));
	}

	private Map<Long, Long> runJdbcCountQuery(String sql, List<Long> geneIds) {
		return toCountMap(runJdbcQuery(sql, geneIds));
	}

	private String buildInClause(List<Long> ids) {
		StringBuilder sb = new StringBuilder("(");
		for (int i = 0; i < ids.size(); i++) {
			if (i > 0) {
				sb.append(",");
			}
			sb.append(ids.get(i));
		}
		sb.append(")");
		return sb.toString();
	}
}
