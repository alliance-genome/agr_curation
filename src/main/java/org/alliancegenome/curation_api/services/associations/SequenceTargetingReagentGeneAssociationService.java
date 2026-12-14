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
				// Persisted here rather than by cascade at commit, so its id is known: the load keeps the
				// ids of the associations it loaded and its cleanup removes the others.
				if (association.getId() == null) {
					sequenceTargetingReagentGeneAssociationDAO.persist(association);
				}
				addAssociationToSQTR(association);
				addAssociationToGene(association);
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
		SequenceTargetingReagentGeneAssociation association = sequenceTargetingReagentGeneAssociationDAO.persist(response.getEntity());
		addAssociationToSQTR(association);
		addAssociationToGene(association);
		return new ObjectResponse<>(association);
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
