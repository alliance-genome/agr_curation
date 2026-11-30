package org.alliancegenome.curation_api.controllers.crud.associations;

import org.alliancegenome.curation_api.controllers.base.BaseEntityCrudController;
import org.alliancegenome.curation_api.dao.associations.NucleicAcidReagentGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.interfaces.crud.associations.NucleicAcidReagentGenomicEntityAssociationCrudInterface;
import org.alliancegenome.curation_api.model.entities.associations.NucleicAcidReagentGenomicEntityAssociation;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.associations.NucleicAcidReagentGenomicEntityAssociationService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/** SCRUM-6942. */
@RequestScoped
public class NucleicAcidReagentGenomicEntityAssociationCrudController extends BaseEntityCrudController<NucleicAcidReagentGenomicEntityAssociationService, NucleicAcidReagentGenomicEntityAssociation, NucleicAcidReagentGenomicEntityAssociationDAO> implements NucleicAcidReagentGenomicEntityAssociationCrudInterface {

	@Inject NucleicAcidReagentGenomicEntityAssociationService nucleicAcidReagentGenomicEntityAssociationService;

	@Override
	@PostConstruct
	protected void init() {
		setService(nucleicAcidReagentGenomicEntityAssociationService);
	}

	// Fresh reads after the write's transaction, as for the reagent controllers.
	@Override
	public ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> create(NucleicAcidReagentGenomicEntityAssociation entity) {
		ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> response = nucleicAcidReagentGenomicEntityAssociationService.create(entity);
		return nucleicAcidReagentGenomicEntityAssociationService.getById(response.getEntity().getId());
	}

	@Override
	public ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> update(NucleicAcidReagentGenomicEntityAssociation entity) {
		ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> response = nucleicAcidReagentGenomicEntityAssociationService.update(entity);
		return nucleicAcidReagentGenomicEntityAssociationService.getById(response.getEntity().getId());
	}

}
