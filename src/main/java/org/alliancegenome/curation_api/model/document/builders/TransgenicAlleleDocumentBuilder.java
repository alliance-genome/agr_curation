package org.alliancegenome.curation_api.model.document.builders;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.alliancegenome.curation_api.model.document.es.TransgenicAlleleDocument;
import org.alliancegenome.curation_api.model.entities.Allele;
import org.alliancegenome.curation_api.model.entities.Cassette;
import org.alliancegenome.curation_api.model.entities.Construct;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.associations.AlleleConstructAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteStrAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteTransgenicToolAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.CassetteComponentSlotAnnotation;
import org.alliancegenome.curation_api.view.CurationView;
import org.apache.commons.collections4.CollectionUtils;
import org.hibernate.Hibernate;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.AnnotatedMember;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.json.JsonMapper;

/**
 * Builds the transgenic allele document: one per allele - construct association.
 *
 * SCRUM-6759: the construct is serialized in the construct model itself (constructCassetteAssociations ->
 * cassette -> cassetteGenomicEntityAssociations / cassetteTransgenicToolAssociations / cassetteStrAssociations /
 * cassetteComponents, with their relatedNotes), with internal and obsolete associations, components and notes
 * left out. The loaded entities are managed (the controller runs without a transaction so lazy loading works
 * during serialization) and their collections cascade with orphan removal, so they are never filtered in place:
 * the document gets unsaved copies of the construct, its construct - cassette associations, the cassettes and
 * their components. The genes, tools and STRs the components point at are the loaded entities, unchanged.
 */
public class TransgenicAlleleDocumentBuilder {

	static final String INTERNAL_NOTE_TYPE = "internal_note";

	// Only used to read which properties the document view serializes; never writes JSON.
	private static final ObjectMapper VIEW_MAPPER = JsonMapper.builder().disable(MapperFeature.DEFAULT_VIEW_INCLUSION).build();

	public TransgenicAlleleDocument buildTransgenicAlleleDocument(AlleleConstructAssociation association) {
		Allele allele = association.getAlleleAssociationSubject();
		Construct loadedConstruct = (Construct) Hibernate.unproxy(association.getAlleleConstructAssociationObject());
		Construct construct = publicCopy(loadedConstruct);

		TransgenicAlleleDocument transgenicAlleleDocument = new TransgenicAlleleDocument();
		transgenicAlleleDocument.setAllele(allele);
		transgenicAlleleDocument.setConstructList(List.of(construct));

		// need disease and phenotype data only for constructs with genes (genomic entities). Constructs still
		// carry old-model genomic entity associations (all MODs, still loaded), and about 20k FB constructs have
		// a gene only there, so both models count until the old one is retired. The old model is not in the
		// document (so not in the copy): read it from the loaded construct.
		if (hasCassetteGenomicEntity(construct) || hasPublicOldModelGenomicEntity(loadedConstruct)) {
			// AlleleDiseaseAnnotations and AGMDiseaseAnnotations with inferred or asserted alleles. Read only: these
			// are the allele's managed collections.
			boolean hasDiseaseAnnotation = anyPublic(allele.getAgmDiseaseAssertedAlleleAnnotations(), allele.getAgmDiseaseInferredAlleleAnnotations(), allele.getAlleleDiseaseAnnotations());
			// AllelePhenotypeAnnotations and AGMPhenotypeAnnotations with inferred or asserted alleles
			boolean hasPhenotypeAnnotation = anyPublic(allele.getAgmPhenotypeAssertedAlleleAnnotations(), allele.getAgmPhenotypeInferredAlleleAnnotations(), allele.getAllelePhenotypeAnnotations());
			transgenicAlleleDocument.setHasDiseaseAnnotations(hasDiseaseAnnotation);
			transgenicAlleleDocument.setHasPhenotypeAnnotations(hasPhenotypeAnnotation);
		}
		return transgenicAlleleDocument;
	}

	// --- public copies ---

	Construct publicCopy(Construct construct) {
		if (construct == null) {
			return null;
		}
		Construct copy = viewCopy(construct, Construct::new);
		copy.setConstructCassetteAssociations(publicOnly(construct.getConstructCassetteAssociations())
			.map(this::publicCopy)
			.filter(Objects::nonNull)
			.toList());
		return copy;
	}

	private ConstructCassetteAssociation publicCopy(ConstructCassetteAssociation association) {
		Cassette cassette = (Cassette) Hibernate.unproxy(association.getConstructCassetteAssociationObject());
		if (cassette == null || Boolean.TRUE.equals(cassette.getObsolete())) {
			return null;
		}
		ConstructCassetteAssociation copy = viewCopy(association, ConstructCassetteAssociation::new);
		copy.setConstructCassetteAssociationObject(publicCopy(cassette));
		return copy;
	}

	// An internal cassette is kept: its internal flag is in the document and the public site hides its symbol.
	private Cassette publicCopy(Cassette cassette) {
		Cassette copy = viewCopy(cassette, Cassette::new);
		copy.setRelatedNotes(publicNotes(cassette.getRelatedNotes()));
		copy.setCassetteGenomicEntityAssociations(publicOnly(cassette.getCassetteGenomicEntityAssociations())
			.filter(a -> isPublic(a.getCassetteGenomicEntityAssociationObject()))
			.map(a -> withPublicNotes(viewCopy(a, CassetteGenomicEntityAssociation::new), a.getRelatedNotes(), CassetteGenomicEntityAssociation::setRelatedNotes))
			.toList());
		copy.setCassetteTransgenicToolAssociations(publicOnly(cassette.getCassetteTransgenicToolAssociations())
			.filter(a -> isPublic(a.getCassetteTransgenicToolAssociationObject()))
			.map(a -> withPublicNotes(viewCopy(a, CassetteTransgenicToolAssociation::new), a.getRelatedNotes(), CassetteTransgenicToolAssociation::setRelatedNotes))
			.toList());
		copy.setCassetteStrAssociations(publicOnly(cassette.getCassetteStrAssociations())
			.filter(a -> isPublic(a.getCassetteStrAssociationObject()))
			.map(a -> withPublicNotes(viewCopy(a, CassetteStrAssociation::new), a.getRelatedNotes(), CassetteStrAssociation::setRelatedNotes))
			.toList());
		copy.setCassetteComponents(publicOnly(cassette.getCassetteComponents())
			.map(c -> withPublicNotes(viewCopy(c, CassetteComponentSlotAnnotation::new), c.getRelatedNotes(), CassetteComponentSlotAnnotation::setRelatedNotes))
			.toList());
		return copy;
	}

	private static <T> T withPublicNotes(T copy, List<Note> notes, BiConsumer<T, List<Note>> setter) {
		setter.accept(copy, publicNotes(notes));
		return copy;
	}

	/**
	 * A new, unsaved instance with every property the transgenic allele document serializes copied from source
	 * (through the getters, so lazy fields load). The copy's collections can then be replaced without touching the
	 * managed source. Driven by the view, so a field that gains the view later is copied too.
	 */
	static <T> T viewCopy(T source, Supplier<T> constructor) {
		T copy = constructor.get();
		BeanDescription description = VIEW_MAPPER.getSerializationConfig().introspect(VIEW_MAPPER.constructType(source.getClass()));
		for (BeanPropertyDefinition property : description.findProperties()) {
			AnnotatedMember accessor = property.getAccessor();
			AnnotatedMember mutator = property.getMutator();
			if (accessor == null || mutator == null || !inDocumentView(property)) {
				continue;
			}
			mutator.fixAccess(true);
			mutator.setValue(copy, accessor.getValue(source));
		}
		return copy;
	}

	private static boolean inDocumentView(BeanPropertyDefinition property) {
		Class<?>[] views = property.findViews();
		return views != null && Arrays.stream(views).anyMatch(view -> view.isAssignableFrom(CurationView.TransgenicAllelesDocument.class));
	}

	// --- filters ---

	static List<Note> publicNotes(List<Note> notes) {
		return publicOnly(notes)
			.filter(note -> note.getNoteType() == null || !INTERNAL_NOTE_TYPE.equals(note.getNoteType().getName()))
			.toList();
	}

	private static boolean isPublic(AuditedObject object) {
		return object != null && object.isNotInternalOrObsolete();
	}

	// Non-null, public elements in a stable order (by database id), whatever order the collection loaded in.
	private static <T extends AuditedObject> Stream<T> publicOnly(List<T> list) {
		if (CollectionUtils.isEmpty(list)) {
			return Stream.empty();
		}
		return list.stream().filter(Objects::nonNull).filter(AuditedObject::isNotInternalOrObsolete)
			.sorted(Comparator.comparing(AuditedObject::getId, Comparator.nullsLast(Comparator.naturalOrder())));
	}

	@SafeVarargs
	private static boolean anyPublic(Collection<? extends AuditedObject>... annotationLists) {
		return Stream.of(annotationLists).filter(Objects::nonNull).flatMap(Collection::stream).anyMatch(AuditedObject::isNotInternalOrObsolete);
	}

	private static boolean hasCassetteGenomicEntity(Construct construct) {
		return construct != null && construct.getConstructCassetteAssociations().stream()
			.map(ConstructCassetteAssociation::getConstructCassetteAssociationObject)
			.anyMatch(cassette -> CollectionUtils.isNotEmpty(cassette.getCassetteGenomicEntityAssociations()));
	}

	private static boolean hasPublicOldModelGenomicEntity(Construct construct) {
		return construct != null && publicOnly(construct.getConstructGenomicEntityAssociations()).findAny().isPresent();
	}
}
