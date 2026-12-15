package org.alliancegenome.curation_api.services.associations;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.dao.associations.SequenceTargetingReagentGeneAssociationDAO;
import org.alliancegenome.curation_api.enums.BackendBulkDataProvider;
import org.alliancegenome.curation_api.exceptions.ValidationException;
import org.alliancegenome.curation_api.interfaces.crud.BaseUpsertServiceInterface;
import org.alliancegenome.curation_api.model.entities.Gene;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.VocabularyTerm;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.ingest.dto.associations.StrGeneAssociationDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.SequenceTargetingReagentFmsDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.base.BaseEntityCrudService;
import org.alliancegenome.curation_api.services.validation.dto.associations.StrGeneAssociationDTOValidator;
import org.alliancegenome.curation_api.services.validation.dto.fms.SequenceTargetingReagentGeneAssociationFmsDTOValidator;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@RequestScoped
public class SequenceTargetingReagentGeneAssociationService extends BaseEntityCrudService<SequenceTargetingReagentGeneAssociation, SequenceTargetingReagentGeneAssociationDAO>
	implements BaseUpsertServiceInterface<SequenceTargetingReagentGeneAssociation, StrGeneAssociationDTO> {
	
	@Inject
	SequenceTargetingReagentGeneAssociationDAO sequenceTargetingReagentGeneAssociationDAO;
	@Inject
	SequenceTargetingReagentGeneAssociationFmsDTOValidator sequenceTargetingReagentGeneAssociationFmsDTOValidator;
	@Inject
	StrGeneAssociationDTOValidator strGeneAssociationDtoValidator;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(sequenceTargetingReagentGeneAssociationDAO);
	}

	@Transactional
	public List<Long> loadGeneAssociations(SequenceTargetingReagentFmsDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {

		List<SequenceTargetingReagentGeneAssociation> associations = sequenceTargetingReagentGeneAssociationFmsDTOValidator
				.validateSQTRGeneAssociationFmsDTO(dto, dataProvider);

		for (SequenceTargetingReagentGeneAssociation association : associations) {
			if (association != null) {
				save(association);
			}
		}

		return associations.stream().map(SequenceTargetingReagentGeneAssociation::getId)
				.collect(Collectors.toList());
	}

	/** SCRUM-6718: one association from a direct (LinkML) submission (str_gene_association_ingest_set). */
	@Override
	@Transactional
	public ObjectResponse<SequenceTargetingReagentGeneAssociation> upsert(StrGeneAssociationDTO dto, BackendBulkDataProvider dataProvider) throws ValidationException {
		ObjectResponse<SequenceTargetingReagentGeneAssociation> response = strGeneAssociationDtoValidator.validateStrGeneAssociationDTO(dto, dataProvider);
		return new ObjectResponse<>(save(response.getEntity()));
	}

	/**
	 * The association between this STR, relation and gene, or a new, unsaved one if there is none. Both
	 * the FMS SQTR load and the direct load use it, so they reuse the same record and the associations
	 * keep their ids: with duplicates left by earlier loads (SCRUM-6685), the first one.
	 */
	public SequenceTargetingReagentGeneAssociation findOrCreate(SequenceTargetingReagent sqtr, VocabularyTerm relation, Gene gene) {
		if (sqtr.getId() != null && relation.getId() != null && gene.getId() != null) {
			Map<String, Object> params = new HashMap<>();
			params.put("sequenceTargetingReagentAssociationSubject.id", sqtr.getId());
			params.put("relation.id", relation.getId());
			params.put("sequenceTargetingReagentGeneAssociationObject.id", gene.getId());
			SearchResponse<SequenceTargetingReagentGeneAssociation> existing = sequenceTargetingReagentGeneAssociationDAO.findByParams(params);
			if (existing != null && existing.getSingleResult() != null) {
				return existing.getSingleResult();
			}
		}

		SequenceTargetingReagentGeneAssociation association = new SequenceTargetingReagentGeneAssociation();
		association.setSequenceTargetingReagentAssociationSubject(sqtr);
		association.setRelation(relation);
		association.setSequenceTargetingReagentGeneAssociationObject(gene);
		return association;
	}

	// A new association is persisted here rather than by cascade at commit, so its id is known: a load
	// keeps the ids of the associations it loaded and its cleanup removes the others.
	private SequenceTargetingReagentGeneAssociation save(SequenceTargetingReagentGeneAssociation association) {
		if (association.getId() == null) {
			sequenceTargetingReagentGeneAssociationDAO.persist(association);
		}
		addAssociationToSQTR(association);
		addAssociationToGene(association);
		return association;
	}

	private void addAssociationToSQTR(SequenceTargetingReagentGeneAssociation association) {
		SequenceTargetingReagent sqtr = association.getSequenceTargetingReagentAssociationSubject();
		List<SequenceTargetingReagentGeneAssociation> currentAssociations = sqtr
				.getSequenceTargetingReagentGeneAssociations();
		if (currentAssociations == null) {
			currentAssociations = new ArrayList<>();
			sqtr.setSequenceTargetingReagentGeneAssociations(currentAssociations);
		}

		List<Long> currentAssociationIds = new ArrayList<>();
		for (SequenceTargetingReagentGeneAssociation sqtrga : currentAssociations) {
			currentAssociationIds.add(sqtrga.getId());
		}

		if (!currentAssociationIds.contains(association.getId())) {
			currentAssociations.add(association);
		}
	}

	private void addAssociationToGene(SequenceTargetingReagentGeneAssociation association) {
		Gene gene = association.getSequenceTargetingReagentGeneAssociationObject();
		List<SequenceTargetingReagentGeneAssociation> currentAssociations = gene
				.getSequenceTargetingReagentGeneAssociations();
		if (currentAssociations == null) {
			currentAssociations = new ArrayList<>();
			gene.setSequenceTargetingReagentGeneAssociations(currentAssociations);
		}

		List<Long> currentAssociationIds = new ArrayList<>();
		for (SequenceTargetingReagentGeneAssociation sqtrga : currentAssociations) {
			currentAssociationIds.add(sqtrga.getId());
		}

		if (!currentAssociationIds.contains(association.getId())) {
			currentAssociations.add(association);
		}

	}

	public List<Long> getIdsByDataProvider(BackendBulkDataProvider dataProvider) {
		Map<String, Object> params = new HashMap<>();
		params.put(EntityFieldConstants.SQTR_ASSOCIATION_SUBJECT_DATA_PROVIDER, dataProvider.sourceOrganization);
		List<Long> ids = sequenceTargetingReagentGeneAssociationDAO.findIdsByParams(params);
		ids.removeIf(Objects::isNull);
		return ids;
	}

	public ObjectResponse<SequenceTargetingReagentGeneAssociation> getAssociation(Long sqtrId, String relationName, Long geneId) {
		SequenceTargetingReagentGeneAssociation association = null;

		Map<String, Object> params = new HashMap<>();
		params.put("sequenceTargetingReagentAssociationSubject.id", sqtrId);
		params.put("relation.name", relationName);
		params.put("sequenceTargetingReagentGeneAssociationObject.id", geneId);

		SearchResponse<SequenceTargetingReagentGeneAssociation> resp = sequenceTargetingReagentGeneAssociationDAO.findByParams(params);
		if (resp != null && resp.getSingleResult() != null) {
			association = resp.getSingleResult();
		}

		ObjectResponse<SequenceTargetingReagentGeneAssociation> response = new ObjectResponse<>();
		response.setEntity(association);

		return response;
	}

}
