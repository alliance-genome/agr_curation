package org.alliancegenome.curation_api.dao.associations;

import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.model.entities.associations.NucleicAcidReagentGenomicEntityAssociation;

import jakarta.enterprise.context.ApplicationScoped;

/** SCRUM-6942. */
@ApplicationScoped
public class NucleicAcidReagentGenomicEntityAssociationDAO extends BaseSQLDAO<NucleicAcidReagentGenomicEntityAssociation> {

	protected NucleicAcidReagentGenomicEntityAssociationDAO() {
		super(NucleicAcidReagentGenomicEntityAssociation.class);
	}

}
