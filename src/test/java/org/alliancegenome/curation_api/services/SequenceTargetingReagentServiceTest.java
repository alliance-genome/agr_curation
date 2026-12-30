package org.alliancegenome.curation_api.services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.alliancegenome.curation_api.constants.EntityFieldConstants;
import org.alliancegenome.curation_api.constants.ValidationConstants;
import org.alliancegenome.curation_api.dao.SequenceTargetingReagentDAO;
import org.alliancegenome.curation_api.dao.associations.AgmSequenceTargetingReagentAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.CassetteGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.CassetteStrAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.ConstructGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.dao.associations.NucleicAcidReagentGenomicEntityAssociationDAO;
import org.alliancegenome.curation_api.dao.base.BaseSQLDAO;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Whether an STR that a bulk load's cleanup drops is deprecated or deleted. The DAOs are mocked, so this covers the
 * decision, not the queries, which the deletion tests in IT_1011 run.
 */
class SequenceTargetingReagentServiceTest {

	private static final Long STR_ID = 1L;
	private static final String BULK_LOAD = "ZFIN STR bulk load";

	private SequenceTargetingReagentService service;
	private SequenceTargetingReagent str;

	@BeforeEach
	void setUp() {
		service = new SequenceTargetingReagentService();
		service.strDAO = mock(SequenceTargetingReagentDAO.class);
		service.agmStrAssociationDAO = mock(AgmSequenceTargetingReagentAssociationDAO.class);
		service.constructGenomicEntityAssociationDAO = mock(ConstructGenomicEntityAssociationDAO.class);
		service.cassetteStrAssociationDAO = mock(CassetteStrAssociationDAO.class);
		service.cassetteGenomicEntityAssociationDAO = mock(CassetteGenomicEntityAssociationDAO.class);
		service.nucleicAcidReagentGenomicEntityAssociationDAO = mock(NucleicAcidReagentGenomicEntityAssociationDAO.class);
		service.personService = mock(PersonService.class);
		service.noteService = mock(NoteService.class);

		str = new SequenceTargetingReagent();
		str.setId(STR_ID);
		str.setPrimaryExternalId("STRSERVICETEST:Str0001");
		str.setObsolete(false);
		when(service.strDAO.find(STR_ID)).thenReturn(str);
	}

	private static Stream<Arguments> uses() {
		return Stream.of(
			Arguments.of("AGM(s)", EntityFieldConstants.AGM_STR_ASSOCIATION_OBJECT),
			Arguments.of("construct(s)", EntityFieldConstants.CONSTRUCT_GENOMIC_ENTITY_ASSOCIATION_OBJECT),
			Arguments.of("cassette(s)", EntityFieldConstants.CASSETTE_STR_ASSOCIATION_OBJECT),
			Arguments.of("cassette(s)", EntityFieldConstants.CASSETTE_GENOMIC_ENTITY_ASSOCIATION_OBJECT),
			Arguments.of("nucleic acid reagent(s)", EntityFieldConstants.NUCLEIC_ACID_REAGENT_GENOMIC_ENTITY_ASSOCIATION_OBJECT)
		);
	}

	private BaseSQLDAO<?> associationDAO(String objectField) {
		return switch (objectField) {
			case EntityFieldConstants.AGM_STR_ASSOCIATION_OBJECT -> service.agmStrAssociationDAO;
			case EntityFieldConstants.CONSTRUCT_GENOMIC_ENTITY_ASSOCIATION_OBJECT -> service.constructGenomicEntityAssociationDAO;
			case EntityFieldConstants.CASSETTE_STR_ASSOCIATION_OBJECT -> service.cassetteStrAssociationDAO;
			case EntityFieldConstants.CASSETTE_GENOMIC_ENTITY_ASSOCIATION_OBJECT -> service.cassetteGenomicEntityAssociationDAO;
			default -> service.nucleicAcidReagentGenomicEntityAssociationDAO;
		};
	}

	@ParameterizedTest
	@MethodSource("uses")
	void strInUseIsDeprecatedWithTheReason(String user, String objectField) {
		when(associationDAO(objectField).findIdsByParams(Map.of(objectField + ".id", STR_ID))).thenReturn(List.of(2L));

		service.deprecateOrDelete(STR_ID, false, BULK_LOAD, false);

		assertTrue(str.getObsolete());
		verify(service.noteService).createDeprecationNote(str.getPrimaryExternalId(), BULK_LOAD, List.of("STR is used by " + user));
		verify(service.strDAO).persist(str);
		verify(service.strDAO, never()).remove(any());
	}

	@Test
	void strWithGeneAssociationsIsDeprecated() {
		str.setSequenceTargetingReagentGeneAssociations(List.of(new SequenceTargetingReagentGeneAssociation()));

		service.deprecateOrDelete(STR_ID, false, BULK_LOAD, false);

		assertTrue(str.getObsolete());
		verify(service.noteService).createDeprecationNote(str.getPrimaryExternalId(), BULK_LOAD, List.of("STR has curated gene association(s)"));
		verify(service.strDAO, never()).remove(any());
	}

	@Test
	void unusedStrIsDeleted() {
		assertNull(service.deprecateOrDelete(STR_ID, false, BULK_LOAD, false));

		assertFalse(str.getObsolete());
		verify(service.strDAO).remove(STR_ID);
	}

	@Test
	void unusedStrIsDeprecatedWhenTheLoadAsksForIt() {
		service.deprecateOrDelete(STR_ID, false, BULK_LOAD, true);

		assertTrue(str.getObsolete());
		verify(service.noteService).createDeprecationNote(str.getPrimaryExternalId(), BULK_LOAD, List.of(ValidationConstants.DEPRECATION_INSTEAD_OF_DELETION_REASON));
		verify(service.strDAO, never()).remove(any());
	}
}
