package org.alliancegenome.curation_api.services;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.dao.CrossReferenceDAO;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.GenomicEntity;
import org.alliancegenome.curation_api.model.entities.ResourceDescriptorPage;
import org.alliancegenome.curation_api.model.ingest.dto.fms.CrossReferenceFmsDTO;
import org.alliancegenome.curation_api.response.ObjectListResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.base.BaseEntityCrudService;
import org.alliancegenome.curation_api.services.validation.CrossReferenceValidator;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class CrossReferenceService extends BaseEntityCrudService<CrossReference, CrossReferenceDAO> {
	HashMap<String, CrossReference> crossReferenceCache = new HashMap<>();

	@Inject
	CrossReferenceDAO crossReferenceDAO;
	@Inject
	ResourceDescriptorPageService resourceDescriptorPageService;
	@Inject
	CrossReferenceValidator crossReferenceValidator;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(crossReferenceDAO);
	}

	// Validates without writing the cross reference, and stays non-@Transactional like the other validate
	// endpoints. Auditing still reaches PersonService, which commits a Person of its own when the payload
	// names one that is not stored yet. It holds the cross reference to the rules an allele's are held to,
	// the one caller it has.
	public ObjectResponse<CrossReference> validate(CrossReference uiEntity) {
		return crossReferenceValidator.validateCrossReference(uiEntity, true, false, true);
	}

	/**
	 * Checks the ids in a submitted cross reference list against the ones the owner holds, and returns an error
	 * message for each entry index that can't be applied: an id the owner doesn't hold, or one given twice. An
	 * entry without an id is a new cross reference and passes; a null entry is reported as missing.
	 *
	 * <p>Nothing on a cross reference row records its owner, so an unchecked id would attach another entity's
	 * row to this one, and whichever of the two dropped it next would delete it (the lists are orphanRemoval).
	 * The same row twice would leave the owner holding it under two join rows, so every later read returns it
	 * twice.
	 */
	public Map<Integer, String> findUnaddressableXrefs(List<CrossReference> ownedXrefs, List<CrossReference> incomingXrefs) {
		Map<Integer, String> errors = new TreeMap<>();
		if (incomingXrefs == null) {
			return errors;
		}

		Set<Long> ownedIds = ownedXrefs == null ? Set.of() : ownedXrefs.stream().map(CrossReference::getId).collect(Collectors.toSet());
		Set<Long> seenIds = new HashSet<>();
		for (int ix = 0; ix < incomingXrefs.size(); ix++) {
			CrossReference incomingXref = incomingXrefs.get(ix);
			if (incomingXref == null) {
				errors.put(ix, ValidationConstants.REQUIRED_MESSAGE);
				continue;
			}

			Long incomingId = incomingXref.getId();
			if (incomingId == null) {
				continue;
			}

			if (!ownedIds.contains(incomingId)) {
				errors.put(ix, ValidationConstants.INVALID_MESSAGE);
			} else if (!seenIds.add(incomingId)) {
				errors.put(ix, ValidationConstants.DUPLICATE_MESSAGE);
			}
		}
		return errors;
	}

	/**
	 * Replaces the owner's cross references with the given list, deleting any that are no longer present.
	 * An empty list is a valid payload and clears them all; a null list is rejected, so a malformed request
	 * cannot be read as a deletion.
	 *
	 * <p>An entry carrying an id must already belong to this owner, and must appear once. Cross reference rows
	 * are addressed by a join table shared with references, ontology terms and vocabulary terms, and nothing on
	 * the row records its owner, so an unchecked id would re-parent another entity's row onto this one and leave
	 * the previous owner's next save to orphan-delete it.
	 *
	 * <p>Every entry must have a display name and name a resource descriptor page, and its curie match that
	 * page's descriptor.
	 */
	@Transactional
	public ObjectListResponse<CrossReference> replaceForOwner(GenomicEntity owner, List<CrossReference> incomingXrefs) {
		ObjectResponse<List<CrossReference>> validationResponse = new ObjectResponse<>();
		String errorTitle = "Could not update CrossReferences for: [" + owner.getId() + "]";

		if (incomingXrefs == null) {
			validationResponse.addErrorMessage("crossReferences", ValidationConstants.REQUIRED_MESSAGE);
			validationResponse.setErrorMessage(errorTitle);
			throw new ApiErrorException(validationResponse);
		}

		if (owner.getCrossReferences() == null) {
			owner.setCrossReferences(new ArrayList<>());
		}

		Map<Integer, String> idErrors = findUnaddressableXrefs(owner.getCrossReferences(), incomingXrefs);
		if (!idErrors.isEmpty()) {
			idErrors.forEach((ix, message) -> validationResponse.addErrorMessages("crossReferences", ix, Map.of("id", message)));
			validationResponse.convertMapToErrorMessages("crossReferences");
			validationResponse.setErrorMessage(errorTitle);
			throw new ApiErrorException(validationResponse);
		}

		List<CrossReference> validatedXrefs = crossReferenceValidator.validateCrossReferences(incomingXrefs, "crossReferences", validationResponse, true);
		if (validatedXrefs == null) {
			validationResponse.setErrorMessage(errorTitle);
			throw new ApiErrorException(validationResponse);
		}

		owner.getCrossReferences().clear();
		owner.getCrossReferences().addAll(validatedXrefs);

		return new ObjectListResponse<>(new ArrayList<>(owner.getCrossReferences()));
	}

	public List<CrossReference> getMergedFmsXrefList(List<CrossReferenceFmsDTO> fmsCrossReferences, List<CrossReference> existingXrefs) {
		List<CrossReference> incomingXrefs = new ArrayList<>();
		if (CollectionUtils.isNotEmpty(fmsCrossReferences)) {
			for (CrossReferenceFmsDTO fmsXref : fmsCrossReferences) {
				String xrefCurie = fmsXref.getCurie();
				if (CollectionUtils.isEmpty(fmsXref.getPages())) {
					fmsXref.getPages().add("default");
				}
				for (String xrefPage : fmsXref.getPages()) {
					CrossReference xref = new CrossReference();
					xref.setReferencedCurie(xrefCurie);
					xref.setDisplayName(xrefCurie);
					String prefix = xrefCurie.indexOf(":") == -1 ? xrefCurie : xrefCurie.substring(0, xrefCurie.indexOf(":"));
					ResourceDescriptorPage rdp = resourceDescriptorPageService.getPageForResourceDescriptor(prefix, xrefPage);
					if (rdp != null) {
						xref.setResourceDescriptorPage(rdp);
						incomingXrefs.add(xref);
					}
				}
			}
		}

		return getUpdatedXrefList(incomingXrefs, existingXrefs);
	}

	@Transactional
	public List<CrossReference> getUpdatedXrefList(List<CrossReference> incomingXrefs, List<CrossReference> existingXrefs) {
		return getUpdatedXrefList(incomingXrefs, existingXrefs, false);
	}
	
	@Transactional
	public List<CrossReference> getUpdatedXrefList(List<CrossReference> incomingXrefs, List<CrossReference> existingXrefs, Boolean keepAllExisting) {
		Map<String, CrossReference> existingXrefMap = new HashMap<>();
		if (CollectionUtils.isNotEmpty(existingXrefs)) {
			for (CrossReference existingXref : existingXrefs) {
				existingXrefMap.put(getCrossReferenceUniqueId(existingXref), existingXref);
			}
		}

		List<CrossReference> finalXrefs = new ArrayList<>();
		List<String> addedXrefUniqueIds = new ArrayList<>();
		
		List<CrossReference> combinedXrefs = new ArrayList<>();
		combinedXrefs.addAll(incomingXrefs);
		if (keepAllExisting && CollectionUtils.isNotEmpty(existingXrefs)) {
			combinedXrefs.addAll(existingXrefs);
		}
		
		if (CollectionUtils.isNotEmpty(combinedXrefs)) {
			for (CrossReference xref : combinedXrefs) {
				String incomingXrefUniqueId = getCrossReferenceUniqueId(xref);
				if (!addedXrefUniqueIds.contains(incomingXrefUniqueId)) {
					if (existingXrefMap.containsKey(incomingXrefUniqueId)) {
						finalXrefs.add(updateCrossReference(existingXrefMap.get(incomingXrefUniqueId), xref));
					} else {
						finalXrefs.add(crossReferenceDAO.persist(xref));
					}
					addedXrefUniqueIds.add(incomingXrefUniqueId);
				}
			}
		}

		return finalXrefs;
	}

	/**
	 * SCRUM-6823: makes an orphanRemoval cross reference list hold exactly the given cross references, changing
	 * the list in place: Hibernate deletes the ones dropped from it, rather than leaving them orphaned, only
	 * while the entity keeps the collection it loaded.
	 *
	 * @return the list to set back on the entity: existingXrefs itself, or a new list when it was null
	 */
	public List<CrossReference> replaceInPlace(List<CrossReference> existingXrefs, List<CrossReference> xrefs) {
		// Copied first, so clearing the list can't empty xrefs when it's the same list or a view of it
		List<CrossReference> incoming = xrefs == null ? List.of() : new ArrayList<>(xrefs);
		List<CrossReference> replaced = existingXrefs == null ? new ArrayList<>() : existingXrefs;
		replaced.clear();
		replaced.addAll(incoming);
		return replaced;
	}

	public CrossReference updateCrossReference(CrossReference oldXref, CrossReference newXref) {
		oldXref.setDisplayName(newXref.getDisplayName());
		oldXref.setCreatedBy(newXref.getCreatedBy());
		oldXref.setUpdatedBy(newXref.getUpdatedBy());
		oldXref.setDateCreated(newXref.getDateCreated());
		oldXref.setDateUpdated(newXref.getDateUpdated());
		oldXref.setInternal(newXref.getInternal());
		oldXref.setObsolete(newXref.getObsolete());

		return oldXref;
	}

	public String getCrossReferenceUniqueId(CrossReference xref) {
		if (xref == null) {
			return null;
		}
		if (xref.getResourceDescriptorPage() == null) {
			return xref.getReferencedCurie();
		}
		return StringUtils.join(List.of(xref.getReferencedCurie(), xref.getResourceDescriptorPage().getId()), "|");
	}
}
