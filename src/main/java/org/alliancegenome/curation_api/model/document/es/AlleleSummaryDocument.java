package org.alliancegenome.curation_api.model.document.es;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.Variant;
import org.alliancegenome.curation_api.view.CurationView;

import com.fasterxml.jackson.annotation.JsonView;

import lombok.Data;

@Data
@JsonView(CurationView.AlleleSummaryDocument.class)
public class AlleleSummaryDocument extends AVSParentDocument {

	{
		category = "allele_summary";
	}

	private String description;
	private Map<String, Object> additionalInformation;
	private Gene alleleOfGene;
	private CrossReference crossReference;
	private List<Variant> variantList;
	private Set<String> diseases;
	private Set<String> diseasesWithParents;
	private Set<String> diseasesAgrSlim;
	private Set<String> constructs;
	private Set<String> constructExpressedComponents;
	private Set<String> constructRegulatoryRegions;
	private Set<String> constructKnockdownComponents;
	private Set<String> constructTaggedWithComponents;
	private Set<String> constructOtherComponents;
	private Set<String> geneCrossReferences;
	private Set<String> geneSynonyms;
	private String geneSystematicName;
	private Set<String> phenotypeStatements;
	private Set<String> models;
	private Set<String> modelIds;
	private Set<String> diseaseIdsWithParents;
	private List<RelatedDataLink> relatedData;

	public void setAlleleOfGene(Gene alleleOfGene) {
		this.alleleOfGene = alleleOfGene;
		if (geneIds == null) {
			geneIds = new HashSet<>();
		}
		geneIds.add(alleleOfGene.getPrimaryExternalId());
	}

	public void removeTransportFields() {
		diseases = null;
		diseasesWithParents = null;
		diseasesAgrSlim = null;
		constructs = null;
		constructExpressedComponents = null;
		constructRegulatoryRegions = null;
		constructKnockdownComponents = null;
		constructTaggedWithComponents = null;
		constructOtherComponents = null;
		geneCrossReferences = null;
		geneSynonyms = null;
		geneSystematicName = null;
		phenotypeStatements = null;
		models = null;
		modelIds = null;
		diseaseIdsWithParents = null;
		relatedData = null;
		dereferenceGeneCrossReferences();
		dereferenceVariantAssociationSubjectReferences();
	}

	private void dereferenceVariantAssociationSubjectReferences() {
		if (variantList == null) {
			return;
		}
		for (Variant variant : variantList) {
			if (variant == null) {
				continue;
			}
			if (variant.getCuratedVariantGenomicLocations() == null) {
				continue;
			}
			variant.getCuratedVariantGenomicLocations().forEach(cvgla -> {
				if (cvgla == null) {
					return;
				}
				Variant subject = cvgla.getVariantAssociationSubject();
				if (subject != null) {
					subject.setReferences(null);
				}
			});
		}
	}

	private void dereferenceGeneCrossReferences() {
		if (alleleOfGene != null) {
			alleleOfGene.setCrossReferences(null);
		}
		if (variantList == null) {
			return;
		}
		for (Variant variant : variantList) {
			if (variant == null || variant.getCuratedVariantGenomicLocations() == null) {
				continue;
			}
			variant.getCuratedVariantGenomicLocations().forEach(cvgla -> {
				if (cvgla == null || cvgla.getPredictedVariantConsequences() == null) {
					return;
				}
				cvgla.getPredictedVariantConsequences().forEach(pvc -> {
					if (pvc == null || pvc.getVariantTranscript() == null
							|| pvc.getVariantTranscript().getTranscriptGeneAssociations() == null) {
						return;
					}
					pvc.getVariantTranscript().getTranscriptGeneAssociations().forEach(tga -> {
						Gene gene = tga.getTranscriptGeneAssociationObject();
						if (gene != null) {
							gene.setCrossReferences(null);
						}
					});
				});
			});
		}
	}
}

