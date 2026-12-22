package org.alliancegenome.curation_api.dao.associations;

import org.alliancegenome.curation_api.constants.VariantConstants;
import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.model.entities.associations.CuratedVariantGenomicLocationAssociation;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.Query;

@ApplicationScoped
public class CuratedVariantGenomicLocationAssociationDAO extends BaseSQLDAO<CuratedVariantGenomicLocationAssociation> {

	/**
	 * SCRUM-5755: a location's gene localization type, from the VEP consequence terms of all its transcripts
	 * (the stored VEP results have no exon or intron numbers):
	 * <ul>
	 * <li>exon if any term is, or descends in SO from, one of {@link VariantConstants#EXONIC_CONSEQUENCES};</li>
	 * <li>otherwise intron if any term is, or descends from, one of {@link VariantConstants#INTRONIC_CONSEQUENCES};</li>
	 * <li>otherwise, and for a location without VEP results, none.</li>
	 * </ul>
	 * Intergenic isn't set: the VEP load skips intergenic_variant results, so they are never stored.
	 * Only the locations of one data provider's variants are worked out ({@code %s} is the RGD taxon
	 * filter), and only rows whose value changes are written.
	 */
	private static final String UPDATE_GENE_LOCALIZATION_TYPES = """
		WITH locations AS (
			SELECT l.id
			FROM curatedvariantgenomiclocation l
			JOIN biologicalentity b ON b.id = l.variantassociationsubject_id
			JOIN organization o ON o.id = b.dataprovider_id
			WHERE o.abbreviation = :dataProvider %s
		),
		exonic_terms AS (
			SELECT id FROM ontologyterm WHERE curie IN (:exonicConsequences)
			UNION
			SELECT c.closuresubject_id FROM ontologytermclosure c
				JOIN ontologyterm a ON a.id = c.closureobject_id
				WHERE a.curie IN (:exonicConsequences)
		),
		intronic_terms AS (
			SELECT id FROM ontologyterm WHERE curie IN (:intronicConsequences)
			UNION
			SELECT c.closuresubject_id FROM ontologytermclosure c
				JOIN ontologyterm a ON a.id = c.closureobject_id
				WHERE a.curie IN (:intronicConsequences)
		),
		computed AS (
			SELECT p.variantgenomiclocation_id AS location_id,
				CASE
					WHEN bool_or(e.id IS NOT NULL) THEN :exon
					WHEN bool_or(i.id IS NOT NULL) THEN :intron
				END AS localization_curie
			FROM locations loc
			JOIN predictedvariantconsequence p ON p.variantgenomiclocation_id = loc.id AND p.obsolete = false
			JOIN predictedvariantconsequence_ontologyterm pt ON pt.predictedvariantconsequence_id = p.id
			LEFT JOIN exonic_terms e ON e.id = pt.vepconsequences_id
			LEFT JOIN intronic_terms i ON i.id = pt.vepconsequences_id
			GROUP BY p.variantgenomiclocation_id
		),
		target AS (
			SELECT loc.id, so.id AS localization_id
			FROM locations loc
			LEFT JOIN computed c ON c.location_id = loc.id
			LEFT JOIN ontologyterm so ON so.curie = c.localization_curie AND so.ontologytermtype = 'SOTerm'
		)
		UPDATE curatedvariantgenomiclocation l
			SET genelocalizationtype_id = target.localization_id
			FROM target
			WHERE target.id = l.id
				AND l.genelocalizationtype_id IS DISTINCT FROM target.localization_id
		""";

	private static final String TAXON_FILTER = "AND b.taxon_id = (SELECT id FROM ontologyterm WHERE curie = :taxon)";

	protected CuratedVariantGenomicLocationAssociationDAO() {
		super(CuratedVariantGenomicLocationAssociation.class);
	}

	/**
	 * Sets the gene localization type of a data provider's variant locations from their VEP results; see
	 * {@link #UPDATE_GENE_LOCALIZATION_TYPES}.
	 *
	 * @param dataProvider the abbreviation of the variants' data provider
	 * @param taxonCurie the variants' taxon, or null for all of the provider's variants
	 * @return the number of locations changed
	 */
	public int updateGeneLocalizationTypes(String dataProvider, String taxonCurie) {
		Query query = entityManager.createNativeQuery(String.format(UPDATE_GENE_LOCALIZATION_TYPES, taxonCurie == null ? "" : TAXON_FILTER));
		query.setParameter("dataProvider", dataProvider);
		if (taxonCurie != null) {
			query.setParameter("taxon", taxonCurie);
		}
		query.setParameter("exonicConsequences", VariantConstants.EXONIC_CONSEQUENCES);
		query.setParameter("intronicConsequences", VariantConstants.INTRONIC_CONSEQUENCES);
		query.setParameter("exon", VariantConstants.EXON);
		query.setParameter("intron", VariantConstants.INTRON);
		return query.executeUpdate();
	}

}
