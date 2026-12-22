package org.alliancegenome.curation_api.jobs.executors;

import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.ALLELE;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CASSETTE;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CONSTRUCT;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.CONSTRUCT_ASSOCIATION;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.FULL_INGEST;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.GENE;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.NUCLEIC_ACID_LIBRARY;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.STR;
import static org.alliancegenome.curation_api.enums.BackendBulkLoadType.STR_GENE_ASSOCIATION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.alliancegenome.curation_api.model.ingest.dto.ConstructDTO;
import org.alliancegenome.curation_api.model.ingest.dto.IngestDTO;
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
import org.alliancegenome.curation_api.model.ingest.dto.SequenceTargetingReagentDTO;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Pins which executors a content dispatched load reaches.
 *
 * The constructs model arrives as a family of files split over two load types, so CONSTRUCT
 * (entities) and CONSTRUCT_ASSOCIATION (their associations) have to fan out the way FULL_INGEST
 * does. Getting the scope wrong is silent in both directions: too
 * narrow and a submitted ingest set is skipped while the load still reports success, too wide
 * and a CONSTRUCT submission starts running gene or allele executors over a file that has
 * nothing for them.
 */
class BulkLoadJobExecutorFanOutTest {

	private static final List<String> CONSTRUCT_SETS = List.of(
		"construct_ingest_set", "cassette_ingest_set", "transgenic_tool_ingest_set");

	private static final List<String> CONSTRUCT_ASSOCIATION_SETS = List.of(
		"construct_cassette_association_ingest_set", "construct_genomic_entity_association_ingest_set",
		"cassette_genomic_entity_association_ingest_set", "cassette_transgenic_tool_association_ingest_set",
		"cassette_str_association_ingest_set", "transgenic_tool_transgenic_tool_association_ingest_set");

	private final BulkLoadJobExecutor executor = new BulkLoadJobExecutor();

	@Test
	void constructAndFullIngestAreTheContentDispatchedTypes() {
		assertTrue(executor.fansOut(FULL_INGEST));
		assertTrue(executor.fansOut(CONSTRUCT));
		assertTrue(executor.fansOut(CONSTRUCT_ASSOCIATION));
		assertFalse(executor.fansOut(CASSETTE), "single type loads keep their own explicit check");
		assertFalse(executor.fansOut(GENE));
	}

	/** A CONSTRUCT_<MOD> submission reaches the constructs model entities, not their associations. */
	@Test
	void constructReachesTheConstructsModelEntities() {
		for (String ingestSet : CONSTRUCT_SETS) {
			assertTrue(executor.loadTypeOwnsIngestSet(CONSTRUCT, ingestSet), ingestSet + " should run under CONSTRUCT");
		}
		for (String ingestSet : CONSTRUCT_ASSOCIATION_SETS) {
			assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT, ingestSet), ingestSet + " should run under CONSTRUCT_ASSOCIATION, not CONSTRUCT");
		}
	}

	/** A CONSTRUCT_ASSOCIATION_<MOD> submission reaches every association in the constructs model, and no entity. */
	@Test
	void constructAssociationReachesTheConstructsModelAssociations() {
		for (String ingestSet : CONSTRUCT_ASSOCIATION_SETS) {
			assertTrue(executor.loadTypeOwnsIngestSet(CONSTRUCT_ASSOCIATION, ingestSet), ingestSet + " should run under CONSTRUCT_ASSOCIATION");
		}
		for (String ingestSet : CONSTRUCT_SETS) {
			assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT_ASSOCIATION, ingestSet), ingestSet + " should run under CONSTRUCT, not CONSTRUCT_ASSOCIATION");
		}
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT_ASSOCIATION, "allele_construct_association_ingest_set"), "allele construct associations stay with ALLELE_ASSOCIATION");
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT_ASSOCIATION, "gene_ingest_set"));
	}

	/**
	 * The point of scoping CONSTRUCT rather than treating it as a second FULL_INGEST: a
	 * construct submission must not start loading genes, alleles or disease annotations.
	 */
	@Test
	void constructDoesNotStrayOutsideItsModel() {
		assertTrue(executor.loadTypeOwnsIngestSet(CONSTRUCT, "construct_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT, "gene_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT, "allele_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT, "disease_gene_ingest_set"));

		// FULL_INGEST does reach all of them.
		assertTrue(executor.loadTypeOwnsIngestSet(FULL_INGEST, "gene_ingest_set"));
		assertTrue(executor.loadTypeOwnsIngestSet(FULL_INGEST, "allele_ingest_set"));
	}

	/**
	 * SCRUM-6713: a construct submission doesn't own STRs. Nor does a FULL_INGEST in practice: the
	 * dispatch loads str_ingest_set for the STR load type only, whatever this returns.
	 */
	@Test
	void constructSubmissionsDoNotOwnStrs() {
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT, "str_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT_ASSOCIATION, "str_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(STR, "str_ingest_set"), "STR is a single type load with its own check");
	}

	/**
	 * SCRUM-6718: likewise for the STR-gene associations, which the dispatch loads for the
	 * STR_GENE_ASSOCIATION load type only.
	 */
	@Test
	void constructSubmissionsDoNotOwnStrGeneAssociations() {
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT, "str_gene_association_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT_ASSOCIATION, "str_gene_association_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(STR_GENE_ASSOCIATION, "str_gene_association_ingest_set"), "STR_GENE_ASSOCIATION is a single type load with its own check");
	}

	/** Single type loads never reach this path; they are gated by their own equality check. */
	@Test
	void singleTypeLoadsAreNotContentDispatched() {
		assertFalse(executor.loadTypeOwnsIngestSet(CASSETTE, "cassette_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(ALLELE, "allele_ingest_set"));
	}

	/**
	 * The dispatcher names ingest sets as strings, matched against CONSTRUCT_INGEST_SETS and
	 * CONSTRUCT_ASSOCIATION_INGEST_SETS, so a misspelt name would silently keep that executor out of a load.
	 */
	@Test
	void everySetTheDispatcherNamesIsAnIngestDtoProperty() throws IOException {
		Set<String> properties = new HashSet<>();
		for (Field field : IngestDTO.class.getDeclaredFields()) {
			JsonProperty property = field.getAnnotation(JsonProperty.class);
			if (property != null) {
				properties.add(property.value());
			}
		}

		String dispatcher = Files.readString(Path.of("src/main/java/org/alliancegenome/curation_api/jobs/executors/BulkLoadJobExecutor.java"));
		Matcher names = Pattern.compile("\"(\\w+_ingest_set)\"").matcher(dispatcher);
		int checked = 0;
		while (names.find()) {
			assertTrue(properties.contains(names.group(1)), names.group(1) + " is not an IngestDTO property");
			checked++;
		}
		assertTrue(checked > 20, "expected the dispatcher's ingest set names, found " + checked);
	}

	/** SCRUM-6944: libraries load under NUCLEIC_ACID_LIBRARY only, never as part of a content dispatched load. */
	@Test
	void nucleicAcidLibrariesAreASingleTypeLoad() {
		assertFalse(executor.fansOut(NUCLEIC_ACID_LIBRARY));
		assertFalse(executor.loadTypeOwnsIngestSet(CONSTRUCT, "nucleic_acid_library_ingest_set"));
		assertFalse(executor.loadTypeOwnsIngestSet(NUCLEIC_ACID_LIBRARY, "nucleic_acid_library_ingest_set"), "NUCLEIC_ACID_LIBRARY has its own explicit check");
	}

	/** SCRUM-7009: a NUCLEIC_ACID_LIBRARY file carries libraries and nothing else. */
	@Test
	void aLibraryLoadRefusesAnyOtherIngestSet() {
		IngestDTO ingest = new IngestDTO();
		ingest.setNucleicAcidLibraryIngestSet(List.of(new NucleicAcidLibraryDTO()));
		assertTrue(executor.unexpectedIngestSets(NUCLEIC_ACID_LIBRARY, ingest).isEmpty());

		ingest.setConstructIngestSet(List.of(new ConstructDTO()));
		ingest.setStrIngestSet(List.of(new SequenceTargetingReagentDTO()));
		assertEquals(Set.of("construct_ingest_set", "str_ingest_set"), new HashSet<>(executor.unexpectedIngestSets(NUCLEIC_ACID_LIBRARY, ingest)));
	}

	/** Absent and empty sets are not unexpected, and nor is a file without any libraries. */
	@Test
	void emptyIngestSetsAreNotUnexpected() {
		IngestDTO ingest = new IngestDTO();
		ingest.setConstructIngestSet(List.of());
		assertTrue(executor.unexpectedIngestSets(NUCLEIC_ACID_LIBRARY, ingest).isEmpty());
	}

	/** Every other load type keeps accepting what it did, including files carrying several sets. */
	@Test
	void otherLoadTypesAreNotChecked() {
		IngestDTO ingest = new IngestDTO();
		ingest.setConstructIngestSet(List.of(new ConstructDTO()));
		ingest.setNucleicAcidLibraryIngestSet(List.of(new NucleicAcidLibraryDTO()));
		assertTrue(executor.unexpectedIngestSets(FULL_INGEST, ingest).isEmpty());
		assertTrue(executor.unexpectedIngestSets(CONSTRUCT, ingest).isEmpty());
		assertTrue(executor.unexpectedIngestSets(STR, ingest).isEmpty());
	}
}
