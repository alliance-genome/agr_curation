package org.alliancegenome.curation_api.services.associations;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.entities.DNAClone;
import org.alliancegenome.curation_api.model.entities.NucleicAcidSequenceRecord;
import org.alliancegenome.curation_api.model.entities.PrimerPair;
import org.alliancegenome.curation_api.model.entities.associations.NucleicAcidReagentGenomicEntityAssociation;
import org.junit.jupiter.api.Test;

/**
 * SCRUM-6942: the association has exactly one of its three subject columns set. create/update refuse an
 * association with none or several (a 400 naming the field, before the table's CHECK would fail the insert
 * with a 500).
 */
class NucleicAcidReagentGenomicEntityAssociationServiceTest {

	@Test
	void oneSubjectOfAnyTypeIsAccepted() {
		NucleicAcidReagentGenomicEntityAssociation reagent = new NucleicAcidReagentGenomicEntityAssociation();
		reagent.setNucleicAcidReagentSubject(new DNAClone());
		NucleicAcidReagentGenomicEntityAssociation primerPair = new NucleicAcidReagentGenomicEntityAssociation();
		primerPair.setPrimerPairSubject(new PrimerPair());
		NucleicAcidReagentGenomicEntityAssociation sequenceRecord = new NucleicAcidReagentGenomicEntityAssociation();
		sequenceRecord.setSequenceRecordSubject(new NucleicAcidSequenceRecord());

		for (NucleicAcidReagentGenomicEntityAssociation association : List.of(reagent, primerPair, sequenceRecord)) {
			assertDoesNotThrow(() -> NucleicAcidReagentGenomicEntityAssociationService.requireOneSubject(association, "create"));
		}
	}

	@Test
	void noSubjectIsRefused() {
		NucleicAcidReagentGenomicEntityAssociation association = new NucleicAcidReagentGenomicEntityAssociation();

		ApiErrorException e = assertThrows(ApiErrorException.class, () -> NucleicAcidReagentGenomicEntityAssociationService.requireOneSubject(association, "create"));

		assertEquals(ValidationConstants.REQUIRED_MESSAGE, e.getObjectResponse().getErrorMessages().get(NucleicAcidReagentGenomicEntityAssociationService.SUBJECT_FIELD));
		assertEquals("Could not create Nucleic Acid Reagent Genomic Entity Association", e.getObjectResponse().getErrorMessage());
	}

	@Test
	void severalSubjectsAreRefused() {
		NucleicAcidReagentGenomicEntityAssociation association = new NucleicAcidReagentGenomicEntityAssociation();
		association.setNucleicAcidReagentSubject(new DNAClone());
		association.setPrimerPairSubject(new PrimerPair());

		ApiErrorException e = assertThrows(ApiErrorException.class, () -> NucleicAcidReagentGenomicEntityAssociationService.requireOneSubject(association, "update"));

		assertEquals(NucleicAcidReagentGenomicEntityAssociationService.SEVERAL_SUBJECTS_MESSAGE, e.getObjectResponse().getErrorMessages().get(NucleicAcidReagentGenomicEntityAssociationService.SUBJECT_FIELD));
	}
}
