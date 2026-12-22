package org.alliancegenome.curation_api.model.document.builders;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.alliancegenome.curation_api.model.document.es.TransgenicAlleleDocument;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.Cassette;
import org.alliancegenome.curation_api.model.entities.Construct;
import org.alliancegenome.curation_api.model.entities.associations.AlleleConstructAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
import org.alliancegenome.curation_api.view.FilterPrivateData;
import org.hibernate.Hibernate;

/**
 * Builds the transgenic allele document: one per allele, with the constructs of all its allele - construct associations
 * (SCRUM-6759).
 *
 * SCRUM-6759: the construct is serialized in the construct model itself (constructCassetteAssociations -> cassette ->
 * cassetteGenomicEntityAssociations / cassetteTransgenicToolAssociations / cassetteStrAssociations / cassetteComponents,
 * with their relatedNotes). The document holds the loaded entities: internal and obsolete associations, components and
 * notes are left out while the document is serialized, by {@link FilterPrivateData} on those lists. The loaded entities
 * are managed (the controller runs without a transaction so lazy loading works during serialization) and their
 * collections cascade with orphan removal, so this builder only reads them and must never modify them.
 */
public class TransgenicAlleleDocumentBuilder {

	/**
	 * @param associations one allele's allele - construct associations, in the order its constructs are listed
	 * @return the allele's document
	 */
	public TransgenicAlleleDocument buildTransgenicAlleleDocument(List<AlleleConstructAssociation> associations) {
		Allele allele = associations.getFirst().getAlleleAssociationSubject();
		List<Construct> constructs = associations.stream()
			.map(association -> (Construct) Hibernate.unproxy(association.getAlleleConstructAssociationObject()))
			.toList();

		TransgenicAlleleDocument transgenicAlleleDocument = new TransgenicAlleleDocument();
		transgenicAlleleDocument.setAllele(allele);
		transgenicAlleleDocument.setConstructList(constructs);

		// need disease and phenotype data only for constructs with genes (genomic entities). Constructs still carry
		// old-model genomic entity associations (all MODs, still loaded), and about 20k FB constructs have a gene only
		// there, so both models count until the old one is retired. Only genes the document shows count.
		if (constructs.stream().anyMatch(construct -> hasPublicCassetteGenomicEntity(construct) || hasPublicOldModelGenomicEntity(construct))) {
			// AlleleDiseaseAnnotations and AGMDiseaseAnnotations with inferred or asserted alleles. Read only: these
			// are the allele's managed collections.
			boolean hasDiseaseAnnotation = anyPublic(allele.getAgmDiseaseAssertedAlleleAnnotations(), allele.getAgmDiseaseInferredAlleleAnnotations(), allele.getAlleleDiseaseAnnotations());
			// AllelePhenotypeAnnotations and AGMPhenotypeAnnotations with inferred or asserted alleles
			boolean hasPhenotypeAnnotation = anyPublic(allele.getAgmPhenotypeAssertedAlleleAnnotations(), allele.getAgmPhenotypeInferredAlleleAnnotations(), allele.getAllelePhenotypeAnnotations());
			transgenicAlleleDocument.setHasDiseaseAnnotations(hasDiseaseAnnotation);
			transgenicAlleleDocument.setHasPhenotypeAnnotations(hasPhenotypeAnnotation);
		}
		return transgenicAlleleDocument;
	}

	// A public cassette genomic entity association on a public construct - cassette association: one the document shows.
	private static boolean hasPublicCassetteGenomicEntity(Construct construct) {
		return construct != null && FilterPrivateData.publicItems(construct.getConstructCassetteAssociations()).stream()
			.map(ConstructCassetteAssociation::getConstructCassetteAssociationObject)
			.map(cassette -> (Cassette) Hibernate.unproxy(cassette))
			.anyMatch(cassette -> !FilterPrivateData.publicItems(cassette.getCassetteGenomicEntityAssociations()).isEmpty());
	}

	private static boolean hasPublicOldModelGenomicEntity(Construct construct) {
		return construct != null && !FilterPrivateData.publicItems(construct.getConstructGenomicEntityAssociations()).isEmpty();
	}

	@SafeVarargs
	private static boolean anyPublic(Collection<? extends AuditedObject>... annotationLists) {
		return Stream.of(annotationLists).filter(Objects::nonNull).flatMap(Collection::stream).anyMatch(AuditedObject::isNotInternalOrObsolete);
	}
}
