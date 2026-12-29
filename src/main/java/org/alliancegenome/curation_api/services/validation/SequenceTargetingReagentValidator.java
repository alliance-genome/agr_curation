package org.alliancegenome.curation_api.services.validation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.dao.SequenceTargetingReagentDAO;
import org.alliancegenome.curation_api.dao.ontology.SoTermDAO;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.entities.ontology.SOTerm;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.CurieMintService;
import org.alliancegenome.curation_api.services.helpers.SubResourceListHelper;
import org.alliancegenome.curation_api.services.validation.associations.SequenceTargetingReagentGeneAssociationValidator;
import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6704: validates a sequence targeting reagent submitted from the curation UI, and the lists its detail page saves. */
@RequestScoped
public class SequenceTargetingReagentValidator extends GenomicEntityValidator<SequenceTargetingReagent> {

	private static final String SYNONYMS_FIELD = "synonyms";
	private static final String REFERENCES_FIELD = "references";
	private static final String GENE_ASSOCIATIONS_FIELD = "sequenceTargetingReagentGeneAssociations";
	private static final Function<SequenceTargetingReagentGeneAssociation, String> GENE_ASSOCIATION_IDENTITY = SequenceTargetingReagentGeneAssociationValidator::identity;

	@Inject SequenceTargetingReagentDAO strDAO;
	@Inject SoTermDAO soTermDAO;
	@Inject CurieMintService curieMintService;
	@Inject SequenceTargetingReagentGeneAssociationValidator strGeneAssociationValidator;

	private String errorMessage;

	/**
	 * Validates an update of a stored STR.
	 *
	 * @param uiEntity the submitted STR
	 * @param manageSubResourceFields whether the endpoint replaces the STR's related notes, synonyms, secondary IDs,
	 *        references and cross references with the submitted ones, so that a missing or empty list clears them.
	 *        The detail page's save passes false and leaves them as stored, as it writes them through the STR's
	 *        sub-resources. Gene associations are never managed here: they are only written through their
	 *        sub-resource.
	 * @return the updated STR
	 * @throws ApiErrorException when the STR is unknown or any field is rejected
	 */
	public SequenceTargetingReagent validateStrUpdate(SequenceTargetingReagent uiEntity, boolean manageSubResourceFields) {
		response = new ObjectResponse<>(uiEntity);
		errorMessage = "Could not update SequenceTargetingReagent: [" + uiEntity.getIdentifier() + "]";

		Long id = uiEntity.getId();
		if (id == null) {
			addMessageResponse("No SequenceTargetingReagent ID provided");
			throw new ApiErrorException(response);
		}

		SequenceTargetingReagent dbEntity = strDAO.find(id);
		if (dbEntity == null) {
			addMessageResponse("id", ValidationConstants.INVALID_MESSAGE);
			throw new ApiErrorException(response);
		}

		return validateStr(uiEntity, dbEntity, manageSubResourceFields);
	}

	/**
	 * Validates a new STR, with its related notes, synonyms, secondary IDs, references and cross references, and mints
	 * its AGRKB curie.
	 *
	 * @param uiEntity the submitted STR
	 * @return the created STR
	 * @throws ApiErrorException when any field is rejected
	 */
	public SequenceTargetingReagent validateStrCreate(SequenceTargetingReagent uiEntity) {
		response = new ObjectResponse<>(uiEntity);
		errorMessage = "Could not create SequenceTargetingReagent";

		return validateStr(uiEntity, new SequenceTargetingReagent(), true);
	}

	public List<String> validateSynonymReplacement(SequenceTargetingReagent dbEntity, List<String> incomingSynonyms) {
		return validateStringListReplacement(dbEntity.getId(), incomingSynonyms, SYNONYMS_FIELD, "synonym", "Synonyms");
	}

	public List<String> validateSecondaryIdReplacement(SequenceTargetingReagent dbEntity, List<String> incomingSecondaryIds) {
		return validateSecondaryIdListReplacement(dbEntity.getId(), incomingSecondaryIds);
	}

	public List<Note> validateRelatedNoteReplacement(SequenceTargetingReagent dbEntity, List<Note> incomingNotes) {
		return validateRelatedNoteReplacement(dbEntity, incomingNotes, VocabularyConstants.STR_NOTE_TYPES_VOCABULARY_TERM_SET);
	}

	public List<Reference> validateReferenceReplacement(SequenceTargetingReagent dbEntity, List<Reference> incomingReferences) {
		return validateReferenceReplacement(dbEntity.getId(), incomingReferences, dbEntity.getReferences());
	}

	/**
	 * Validates the gene associations submitted to replace the STR's stored ones: an entry with an id updates that
	 * association, one without is a new one, and no two name the same gene with the same relation.
	 *
	 * @param dbEntity the STR
	 * @param incoming the submitted associations
	 * @return the validated associations, each assigned to the STR
	 * @throws ApiErrorException when the list is missing or any entry is rejected, with each entry's errors keyed by
	 *         its index
	 */
	public List<SequenceTargetingReagentGeneAssociation> validateGeneAssociationReplacement(SequenceTargetingReagent dbEntity, List<SequenceTargetingReagentGeneAssociation> incoming) {
		return validateListReplacement(dbEntity.getId(), dbEntity.getSequenceTargetingReagentGeneAssociations(), incoming, GENE_ASSOCIATIONS_FIELD, "Targeted Genes",
			strGeneAssociationValidator::validateStrGeneAssociation,
			association -> association.setSequenceTargetingReagentAssociationSubject(dbEntity),
			GENE_ASSOCIATION_IDENTITY, EntityFieldConstants.SQTR_GENE_ASSOCIATION_OBJECT);
	}

	private SequenceTargetingReagent validateStr(SequenceTargetingReagent uiEntity, SequenceTargetingReagent dbEntity, boolean manageSubResourceFields) {
		/* An STR created by a curator is identified by its AGRKB curie, so no MOD identifier is required. */
		dbEntity = validateGenomicEntityFields(uiEntity, dbEntity, VocabularyConstants.STR_NOTE_TYPES_VOCABULARY_TERM_SET, false, manageSubResourceFields, manageSubResourceFields);

		String name = validateName(uiEntity);
		dbEntity.setName(name);

		SOTerm strType = validateEntity(soTermDAO, "strType", uiEntity.getStrType(), dbEntity.getStrType());
		dbEntity.setStrType(strType);

		List<String> synonyms = null;
		List<String> secondaryIds = null;
		List<Reference> references = null;
		if (manageSubResourceFields) {
			synonyms = validateStringList(uiEntity.getSynonyms(), SYNONYMS_FIELD, "synonym");
			secondaryIds = validateStringList(uiEntity.getSecondaryIdentifiers(), SECONDARY_IDS_FIELD, SECONDARY_ID_ENTRY_FIELD);
			references = validateReferences(uiEntity, dbEntity);
		}

		response.convertErrorMessagesToMap();

		if (response.hasErrors()) {
			response.setErrorMessage(errorMessage);
			throw new ApiErrorException(response);
		}

		if (manageSubResourceFields) {
			SubResourceListHelper.replaceList(dbEntity, synonyms, SequenceTargetingReagent::getSynonyms, SequenceTargetingReagent::setSynonyms);
			SubResourceListHelper.replaceList(dbEntity, secondaryIds, SequenceTargetingReagent::getSecondaryIdentifiers, SequenceTargetingReagent::setSecondaryIdentifiers);
			SubResourceListHelper.replaceList(dbEntity, references, SequenceTargetingReagent::getReferences, SequenceTargetingReagent::setReferences);
		}

		/*
		 * Mint an AGRKB curie for a new STR that has none, before persist so the insert writes it. The getId() == null
		 * guard matters: validateSubmittedObjectFields copies the payload's curie, so an update without one nulls it,
		 * and an unguarded mint would then replace the STR's AGRKB id.
		 */
		if (dbEntity.getId() == null) {
			curieMintService.mintCurieIfAbsent(dbEntity);
		}

		return strDAO.persist(dbEntity);
	}

	private String validateName(SequenceTargetingReagent uiEntity) {
		String name = StringUtils.trimToNull(uiEntity.getName());
		if (name == null) {
			addMessageResponse("name", ValidationConstants.REQUIRED_MESSAGE);
		}
		return name;
	}

	private List<String> validateStringList(List<String> incomingValues, String field, String entryField) {
		if (incomingValues == null) {
			return new ArrayList<>();
		}
		return validateStringListRows(incomingValues, field, entryField);
	}

	private List<Reference> validateReferences(SequenceTargetingReagent uiEntity, SequenceTargetingReagent dbEntity) {
		if (uiEntity.getReferences() == null) {
			return new ArrayList<>();
		}
		return resolveUniqueReferences(uiEntity.getReferences(), dbEntity.getReferences(), REFERENCES_FIELD);
	}
}
