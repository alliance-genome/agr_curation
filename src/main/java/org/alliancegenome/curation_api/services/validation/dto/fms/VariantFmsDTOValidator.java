package org.alliancegenome.curation_api.services.validation.dto.fms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VariantConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.AssemblyComponentDAO;
import org.alliancegenome.curation_api.dao.NoteDAO;
import org.alliancegenome.curation_api.dao.VariantDAO;
import org.alliancegenome.curation_api.dao.associations.AlleleVariantAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.CuratedVariantGenomicLocationAssociationDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ObjectValidationException;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.AssemblyComponent;
import org.alliancegenome.curation_api.model.entities.ChromosomeAccession;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.Variant;
import org.alliancegenome.curation_api.model.entities.associations.AlleleVariantAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CuratedVariantGenomicLocationAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.model.ingest.dto.fms.CrossReferenceFmsDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.PublicationRefFmsDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.VariantFmsDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.AlleleService;
import org.alliancegenome.curation_api.services.ChromosomeAccessionService;
import org.alliancegenome.curation_api.services.CrossReferenceService;
import org.alliancegenome.curation_api.services.CurieMintService;
import org.alliancegenome.curation_api.services.OrganizationService;
import org.alliancegenome.curation_api.services.ReferenceService;
import org.alliancegenome.curation_api.services.VocabularyTermService;
import org.alliancegenome.curation_api.services.VocabularyTermSetService;
import org.alliancegenome.curation_api.services.associations.AlleleVariantAssociationService;
import org.alliancegenome.curation_api.services.associations.CuratedVariantGenomicLocationAssociationService;
import org.alliancegenome.curation_api.services.helpers.HgvsIdentifierHelper;
import org.alliancegenome.curation_api.services.helpers.NoteIdentityHelper;
import org.alliancegenome.curation_api.services.helpers.VariantSequenceChangeHelper;
import org.alliancegenome.curation_api.services.helpers.VariantSequenceChangeHelper.SequenceChange;
import org.alliancegenome.curation_api.services.helpers.VariantUniqueIdHelper;
import org.alliancegenome.curation_api.services.ontology.NcbiTaxonTermService;
import org.alliancegenome.curation_api.services.ontology.SoTermService;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class VariantFmsDTOValidator {

	@Inject VariantDAO variantDAO;
	@Inject CurieMintService curieMintService;
	@Inject NoteDAO noteDAO;
	@Inject AlleleService alleleService;
	@Inject AssemblyComponentDAO assemblyComponentDAO;
	@Inject ChromosomeAccessionService chromosomeAccessionService;
	@Inject CuratedVariantGenomicLocationAssociationDAO curatedVariantGenomicLocationAssociationDAO;
	@Inject CuratedVariantGenomicLocationAssociationService curatedVariantGenomicLocationAssociationService;
	@Inject AlleleVariantAssociationDAO alleleVariantAssociationDAO;
	@Inject AlleleVariantAssociationService alleleVariantAssociationService;
	@Inject SoTermService soTermService;
	@Inject OrganizationService organizationService;
	@Inject NcbiTaxonTermService ncbiTaxonTermService;
	@Inject VocabularyTermService vocabularyTermService;
	@Inject VocabularyTermSetService vocabularyTermSetService;
	@Inject CrossReferenceFmsDTOValidator crossReferenceFmsDtoValidator;
	@Inject CrossReferenceService crossReferenceService;
	@Inject VariantNoteFmsDTOValidator variantNoteFmsDtoValidator;
	@Inject ReferenceService referenceService;

	@Transactional
	public Long validateVariant(VariantFmsDTO dto, List<Long> idsAdded, BackendBulkDataProvider dataProvider) throws ValidationException {

		ObjectResponse<Variant> variantResponse = new ObjectResponse<Variant>();
		Variant variant = new Variant();

		if (dto.getStart() == null) {
			variantResponse.addErrorMessage("start", ValidationConstants.REQUIRED_MESSAGE);
		}

		if (dto.getEnd() == null) {
			variantResponse.addErrorMessage("end", ValidationConstants.REQUIRED_MESSAGE);
		}

		if (StringUtils.isBlank(dto.getSequenceOfReferenceAccessionNumber())) {
			variantResponse.addErrorMessage("sequenceOfReferenceAccessionNumber", ValidationConstants.REQUIRED_MESSAGE);
		}

		SOTerm variantType = null;
		if (StringUtils.isBlank(dto.getType())) {
			variantResponse.addErrorMessage("type", ValidationConstants.REQUIRED_MESSAGE);
		} else if (Objects.equals(dto.getType(), VariantConstants.SUBSTITUTION) || Objects.equals(dto.getType(), VariantConstants.POINT_MUTATION)
				|| Objects.equals(dto.getType(), VariantConstants.INSERTION) || Objects.equals(dto.getType(), VariantConstants.DELETION)
				|| Objects.equals(dto.getType(), VariantConstants.MNV) || Objects.equals(dto.getType(), VariantConstants.DELINS)) {
			variantType = soTermService.findByCurieOrSecondaryId(dto.getType());
			if (variantType == null) {
				variantResponse.addErrorMessage("type", ValidationConstants.INVALID_MESSAGE + " (" + dto.getType() + ")");
			} else {
				if (StringUtils.isBlank(dto.getGenomicReferenceSequence()) && !Objects.equals(dto.getType(), VariantConstants.DELETION)
						&& !Objects.equals(dto.getType(), VariantConstants.DELINS)) {
					variantResponse.addErrorMessage("genomicReferenceSequence", ValidationConstants.REQUIRED_MESSAGE + " for variant type " + dto.getType());
				}
				if (StringUtils.isBlank(dto.getGenomicVariantSequence()) && !Objects.equals(dto.getType(), VariantConstants.INSERTION)
						&& !Objects.equals(dto.getType(), VariantConstants.DELINS)) {
					variantResponse.addErrorMessage("genomicVariantSequence", ValidationConstants.REQUIRED_MESSAGE + " for variant type " + dto.getType());
				}
			}
		} else {
			variantResponse.addErrorMessage("type", ValidationConstants.INVALID_MESSAGE + " for FMS submissions (" + dto.getType() + ")");
		}

		String hgvs = HgvsIdentifierHelper.getHgvsIdentifier(dto);
		String modInternalId = hgvs == null ? null : DigestUtils.md5Hex(hgvs);

		if (StringUtils.isNotBlank(hgvs) && !variantResponse.hasErrors()) {
			SearchResponse<Variant> searchResponse = variantDAO.findByField("modInternalId", modInternalId);
			if (searchResponse != null && searchResponse.getSingleResult() != null) {
				variant = searchResponse.getSingleResult();
			}
		}

		variant.setModInternalId(modInternalId);
		variant.setVariantType(variantType);
		variant.setDataProvider(organizationService.getByAbbr(dataProvider.name()).getEntity());
		variant.setTaxon(ncbiTaxonTermService.getByCurie(dataProvider.canonicalTaxonCurie).getEntity());

		SOTerm consequence = null;
		if (StringUtils.isNotBlank(dto.getConsequence())) {
			consequence = soTermService.findByCurieOrSecondaryId(dto.getConsequence());
			if (consequence == null) {
				variantResponse.addErrorMessage("consequence", ValidationConstants.INVALID_MESSAGE + " (" + dto.getConsequence() + ")");
			}
		}
		variant.setSourceGeneralConsequence(consequence);

		if (CollectionUtils.isNotEmpty(dto.getSynonyms())) {
			List<String> existingSynonyms = variant.getSynonyms();
			if (CollectionUtils.isEmpty(existingSynonyms)) {
				existingSynonyms = new ArrayList<>();
			}
			// remove synonyms that are no longer in the submitted file
			List<String> toBeRemoved = existingSynonyms.stream()
				.filter(synonym -> !dto.getSynonyms().contains(synonym))
				.toList();
			existingSynonyms.removeIf(toBeRemoved::contains);
			// add missing synonyms
			final List<String> synonymStrings = existingSynonyms;
			List<String> toBeAdded = dto.getSynonyms().stream()
				.filter(synonym -> !synonymStrings.contains(synonym))
				.toList();
			existingSynonyms.addAll(toBeAdded);
			variant.setSynonyms(existingSynonyms);
		} else {
			variant.setSynonyms(null);
		}

		List<CrossReference> validatedXrefs = new ArrayList<>();
		if (CollectionUtils.isNotEmpty(dto.getCrossReferences())) {
			for (CrossReferenceFmsDTO xrefDto : dto.getCrossReferences()) {
				ObjectResponse<List<CrossReference>> xrefResponse = crossReferenceFmsDtoValidator.validateCrossReferenceFmsDTO(xrefDto);
				if (xrefResponse.hasErrors()) {
					variantResponse.addErrorMessage("cross_references", xrefResponse.errorMessagesString());
					break;
				} else {
					validatedXrefs.addAll(xrefResponse.getEntity());
				}
			}
		}
		List<CrossReference> xrefs = crossReferenceService.getUpdatedXrefList(validatedXrefs, variant.getCrossReferences());
		if (variant.getCrossReferences() != null) {
			variant.getCrossReferences().clear();
		}
		if (xrefs != null) {
			if (variant.getCrossReferences() == null) {
				variant.setCrossReferences(new ArrayList<>());
			}
			variant.getCrossReferences().addAll(xrefs);
		}

		if (CollectionUtils.isNotEmpty(dto.getReferences())) {
			Set<Reference> validatedReferences = new HashSet<>();
			for (PublicationRefFmsDTO refDto : dto.getReferences()) {
				if (ObjectUtils.isNotEmpty(refDto.getPublicationId())) {
					Reference reference = referenceService.retrieveFromDbOrLiteratureService(refDto.getPublicationId());
					if (reference == null) {
						variantResponse.addErrorMessage("references - publicationId", ValidationConstants.INVALID_MESSAGE + " (" + refDto.getPublicationId() + ")");
					} else {
						validatedReferences.add(reference);
					}
				}
			}
			if (CollectionUtils.isNotEmpty(validatedReferences)) {
				if (variant.getReferences() == null) {
					variant.setReferences(new ArrayList<>());
				} else {
					variant.getReferences().clear();
				}
				variant.getReferences().addAll(validatedReferences);
			}
		} else {
			variant.setReferences(null);
		}

		if (variant.getRelatedNotes() != null) {
			variant.getRelatedNotes().clear();
		}

		List<Note> validatedNotes = new ArrayList<Note>();
		List<String> noteIdentities = new ArrayList<String>();
		Boolean allNotesValid = true;
		if (CollectionUtils.isNotEmpty(dto.getNotes())) {
			for (int ix = 0; ix < dto.getNotes().size(); ix++) {
				ObjectResponse<Note> noteResponse = variantNoteFmsDtoValidator.validateVariantNoteFmsDTO(dto.getNotes().get(ix));
				if (noteResponse.hasErrors()) {
					allNotesValid = false;
					variantResponse.addErrorMessages("notes", ix, noteResponse.getErrorMessages());
				} else {
					String noteIdentity = NoteIdentityHelper.variantNoteFmsDtoIdentity(dto.getNotes().get(ix));
					if (!noteIdentities.contains(noteIdentity)) {
						noteIdentities.add(noteIdentity);
						validatedNotes.add(noteDAO.persist(noteResponse.getEntity()));
					}
				}
			}
		}
		if (!allNotesValid) {
			variantResponse.convertMapToErrorMessages("notes");
		}
		if (CollectionUtils.isNotEmpty(validatedNotes) && allNotesValid) {
			if (variant.getRelatedNotes() == null) {
				variant.setRelatedNotes(new ArrayList<>());
			}
			variant.getRelatedNotes().addAll(validatedNotes);
		}

		if (variantResponse.hasErrors()) {
			variantResponse.convertErrorMessagesToMap();
			throw new ObjectValidationException(dto, variantResponse.errorMessagesString());
		}

		curieMintService.mintCurieIfAbsent(variant);
		variant.setUniqueId(VariantUniqueIdHelper.getVariantUniqueId(variant));
		variant = variantDAO.persist(variant);
		if (variant != null) {
			idsAdded.add(variant.getId());
		}

		return variant.getId();
	}

	@Transactional
	public void validateCuratedVariantGenomicLocationAssociation(VariantFmsDTO dto, List<Long> idsAdded, Long variantId) throws ValidationException {

		CuratedVariantGenomicLocationAssociation association = new CuratedVariantGenomicLocationAssociation();
		ObjectResponse<CuratedVariantGenomicLocationAssociation> cvglaResponse = new ObjectResponse<CuratedVariantGenomicLocationAssociation>();
		AssemblyComponent chromosome = null;

		if (dto.getStart() == null) {
			cvglaResponse.addErrorMessage("start", ValidationConstants.REQUIRED_MESSAGE);
		}

		if (dto.getEnd() == null) {
			cvglaResponse.addErrorMessage("end", ValidationConstants.REQUIRED_MESSAGE);
		}

		if (StringUtils.isBlank(dto.getSequenceOfReferenceAccessionNumber())) {
			cvglaResponse.addErrorMessage("sequenceOfReferenceAccessionNumber", ValidationConstants.REQUIRED_MESSAGE);
		} else {
			ChromosomeAccession cae = chromosomeAccessionService.getChromosomeAccessionByAccession(dto.getSequenceOfReferenceAccessionNumber());
			if (cae != null) {
				Map<String, Object> params = new HashMap<>();
				params.put("name", cae.getChromosomeName());
				params.put("genomeAssembly.primaryExternalId", cae.getAssemblyIdentifier());
				SearchResponse<AssemblyComponent> acResponse = assemblyComponentDAO.findByParams(params);
				if (acResponse != null) {
					chromosome = acResponse.getSingleResult();
				}
			}
			if (chromosome == null) {
				cvglaResponse.addErrorMessage("sequenceOfReferenceAccessionNumber", ValidationConstants.INVALID_MESSAGE + " ("
						+ dto.getSequenceOfReferenceAccessionNumber() + ")");
			}
		}

		String hgvs = HgvsIdentifierHelper.getHgvsIdentifier(dto);

		Variant variant = null;
		if (variantId != null) {
			variant = variantDAO.find(variantId);
		}
		if (variant != null && StringUtils.isNotBlank(hgvs) && !cvglaResponse.hasErrors() && CollectionUtils.isNotEmpty(variant.getCuratedVariantGenomicLocations())) {
			for (CuratedVariantGenomicLocationAssociation existingLocationAssociation : variant.getCuratedVariantGenomicLocations()) {
				if (Objects.equals(hgvs, existingLocationAssociation.getHgvs())) {
					association = curatedVariantGenomicLocationAssociationDAO.find(existingLocationAssociation.getId());
					break;
				}
			}
		}

		association.setHgvs(hgvs);
		association.setVariantAssociationSubject(variant);
		association.setVariantGenomicLocationAssociationObject(chromosome);
		association.setStart(dto.getStart());
		association.setEnd(dto.getEnd());
		if (StringUtils.isNotEmpty(dto.getPaddedBase())) {
			if (!dto.getPaddedBase().matches("[ACGTacgt]+")) {
				cvglaResponse.addErrorMessage("paddedBase", ValidationConstants.INVALID_MESSAGE + " (" + dto.getPaddedBase() + ") does contain invalid characters");
			} else {
				association.setPaddedBase(dto.getPaddedBase().toUpperCase());
			}
		}
		association.setRelation(vocabularyTermService.getTermInVocabulary(VocabularyConstants.LOCATION_ASSOCIATION_RELATION_VOCABULARY, "located_on").getEntity());

		if (StringUtils.isNotBlank(dto.getGenomicReferenceSequence()) && !Objects.equals(dto.getGenomicReferenceSequence(), "N/A")) {
			association.setReferenceSequence(StringUtils.deleteWhitespace(dto.getGenomicReferenceSequence()));
		} else {
			association.setReferenceSequence(null);
		}

		if (StringUtils.isNotBlank(dto.getGenomicVariantSequence()) && !Objects.equals(dto.getGenomicVariantSequence(), "N/A")) {
			association.setVariantSequence(StringUtils.deleteWhitespace(dto.getGenomicVariantSequence()));
		} else {
			association.setVariantSequence(null);
		}

		setDerivedLocationFields(association, variant);

		if (variantId == null) {
			cvglaResponse.addErrorMessage("variant", ValidationConstants.INVALID_MESSAGE);
		}

		if (cvglaResponse.hasErrors()) {
			throw new ObjectValidationException(dto, cvglaResponse.errorMessagesString());
		}

		association = curatedVariantGenomicLocationAssociationDAO.persist(association);
		if (association != null) {
			idsAdded.add(association.getId());
			curatedVariantGenomicLocationAssociationService.addAssociationToSubject(association);
		}

	}

	/**
	 * SCRUM-5755: the location fields that come from the variant record rather than from a location field of the
	 * submission. They are all set (or cleared) on every load, so a reload replaces values that no longer apply.
	 * <ul>
	 * <li>Strand: always "+", since FMS coordinates and sequences are on the forward strand of the assembly.</li>
	 * <li>DNA mutation type and evidence: the variant's type and references.</li>
	 * <li>Curated consequence: the variant's submitted consequence, which the MOD's curators assigned (agreed with the
	 * Variants curators).</li>
	 * <li>Inserted/deleted sequences and counts: see {@link VariantSequenceChangeHelper}.</li>
	 * </ul>
	 * The consequence field is not set here: it is kept for a consequence derived from VEP. The gene localization type
	 * also comes from the VEP load.
	 */
	static void setDerivedLocationFields(CuratedVariantGenomicLocationAssociation association, Variant variant) {
		SOTerm variantType = variant == null ? null : variant.getVariantType();

		association.setVariationStrand("+");
		association.setDnaMutationType(variantType);
		association.setCuratedConsequence(variant == null ? null : variant.getSourceGeneralConsequence());

		List<Reference> references = variant == null ? null : variant.getReferences();
		if (CollectionUtils.isEmpty(references)) {
			association.setEvidence(null);
		} else {
			if (association.getEvidence() == null) {
				association.setEvidence(new ArrayList<>());
			} else {
				association.getEvidence().clear();
			}
			association.getEvidence().addAll(references);
		}

		SequenceChange change = VariantSequenceChangeHelper.getSequenceChange(variantType == null ? null : variantType.getCurie(),
			association.getReferenceSequence(), association.getVariantSequence(), association.getStart(), association.getEnd());
		association.setInsertedSequence(change.insertedSequence());
		association.setNumberAdditionalDnaBasePairs(change.numberAdditionalDnaBasePairs());
		association.setDeletedSequence(change.deletedSequence());
		association.setNumberRemovedDnaBasePairs(change.numberRemovedDnaBasePairs());
	}

	@Transactional
	public void validateAlleleVariantAssociation(VariantFmsDTO dto, List<Long> idsAdded, Long variantId) throws ValidationException {

		AlleleVariantAssociation association = new AlleleVariantAssociation();
		ObjectResponse<AlleleVariantAssociation> avaResponse = new ObjectResponse<AlleleVariantAssociation>();

		Variant variant = null;
		if (variantId == null) {
			avaResponse.addErrorMessage("variant", ValidationConstants.INVALID_MESSAGE);
		} else {
			variant = variantDAO.find(variantId);
		}
		if (StringUtils.isBlank(dto.getAlleleId())) {
			avaResponse.addErrorMessage("alleleId", ValidationConstants.REQUIRED_MESSAGE);
		} else {
			if (association.getId() == null) {
				Allele allele = alleleService.findByIdentifierString(dto.getAlleleId());
				if (allele == null) {
					avaResponse.addErrorMessage("alleleId", ValidationConstants.INVALID_MESSAGE + " (" + dto.getAlleleId() + ")");
				} else {
					if (CollectionUtils.isNotEmpty(allele.getAlleleVariantAssociations())) {
						for (AlleleVariantAssociation existingAssociation : allele.getAlleleVariantAssociations()) {
							if (Objects.equals(variantId, existingAssociation.getAlleleVariantAssociationObject().getId())) {
								association = alleleVariantAssociationDAO.find(existingAssociation.getId());
								break;
							}
						}
					}
					association.setAlleleAssociationSubject(allele);
				}
			}
		}

		association.setAlleleVariantAssociationObject(variant);
		association.setRelation(vocabularyTermService.getTermInVocabularyTermSet(VocabularyConstants.ALLELE_VARIANT_RELATION_VOCABULARY_TERM_SET, "has_variant").getEntity());

		if (variant == null) {
			avaResponse.addErrorMessage("variant", ValidationConstants.INVALID_MESSAGE);
		}

		if (avaResponse.hasErrors()) {
			throw new ObjectValidationException(dto, avaResponse.errorMessagesString());
		}

		association = alleleVariantAssociationDAO.persist(association);
		if (association != null) {
			idsAdded.add(association.getId());
			alleleVariantAssociationService.addAssociationToAllele(association);
			alleleVariantAssociationService.addAssociationToVariant(association);
		}
	}
}
