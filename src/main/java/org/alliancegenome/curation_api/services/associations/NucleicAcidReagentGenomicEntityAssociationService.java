package org.alliancegenome.curation_api.services.associations;

import org.alliancegenome.curation_api.dao.associations.NucleicAcidReagentGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.model.entities.associations.NucleicAcidReagentGenomicEntityAssociation;
import org.alliancegenome.curation_api.services.base.BaseEntityCrudService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * SCRUM-6942. create and update persist the entity as submitted: the curator validators come with the
 * nucleic-acid vocabularies (SCRUM-6943).
 * The table's CHECK still requires exactly one subject. Loading is not implemented yet.
 */
@RequestScoped
public class NucleicAcidReagentGenomicEntityAssociationService extends BaseEntityCrudService<NucleicAcidReagentGenomicEntityAssociation, NucleicAcidReagentGenomicEntityAssociationDAO> {

	@Inject NucleicAcidReagentGenomicEntityAssociationDAO nucleicAcidReagentGenomicEntityAssociationDAO;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(nucleicAcidReagentGenomicEntityAssociationDAO);
	}
}
