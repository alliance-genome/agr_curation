package org.alliancegenome.curation_api.services.associations;

import java.util.Objects;
import java.util.stream.Stream;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.dao.associations.NucleicAcidReagentGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.associations.NucleicAcidReagentGenomicEntityAssociation;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.services.base.BaseEntityCrudService;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * SCRUM-6942. create and update persist the entity as submitted: the curator validators, which check the
 * vocabulary slots against their term sets, are not written yet. Loading is not implemented yet.
 *
 * The one check made here is the subject: exactly one of the three subject columns must be set. It is the
 * table's CHECK too, but a request that breaks it gets a 400 naming the field rather than a 500 from the
 * database.
 */
@RequestScoped
public class NucleicAcidReagentGenomicEntityAssociationService extends BaseEntityCrudService<NucleicAcidReagentGenomicEntityAssociation, NucleicAcidReagentGenomicEntityAssociationDAO> {

	static final String SUBJECT_FIELD = "subject";
	static final String SEVERAL_SUBJECTS_MESSAGE = ValidationConstants.INVALID_MESSAGE
		+ " - only one of nucleicAcidReagentSubject, primerPairSubject and sequenceRecordSubject may be set";

	@Inject NucleicAcidReagentGenomicEntityAssociationDAO nucleicAcidReagentGenomicEntityAssociationDAO;

	@Override
	@PostConstruct
	protected void init() {
		setSQLDao(nucleicAcidReagentGenomicEntityAssociationDAO);
	}

	@Override
	@Transactional
	public ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> create(NucleicAcidReagentGenomicEntityAssociation entity) {
		requireOneSubject(entity, "create");
		return super.create(entity);
	}

	@Override
	@Transactional
	public ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> update(NucleicAcidReagentGenomicEntityAssociation entity) {
		requireOneSubject(entity, "update");
		return super.update(entity);
	}

	/** @throws ApiErrorException (400) when no subject or more than one is set */
	static void requireOneSubject(NucleicAcidReagentGenomicEntityAssociation association, String operation) {
		long subjects = Stream.of(association.getNucleicAcidReagentSubject(), association.getPrimerPairSubject(), association.getSequenceRecordSubject())
			.filter(Objects::nonNull)
			.count();
		if (subjects == 1) {
			return;
		}
		ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> response = new ObjectResponse<>(association);
		response.setErrorMessage("Could not " + operation + " Nucleic Acid Reagent Genomic Entity Association");
		response.addErrorMessage(SUBJECT_FIELD, subjects == 0 ? ValidationConstants.REQUIRED_MESSAGE : SEVERAL_SUBJECTS_MESSAGE);
		throw new ApiErrorException(response);
	}
}
