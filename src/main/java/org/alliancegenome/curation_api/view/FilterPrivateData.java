package org.alliancegenome.curation_api.view;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.alliancegenome.curation_api.constants.VocabularyConstants;
import org.alliancegenome.curation_api.model.entities.Cassette;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.associations.CassetteGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteStrAssociation;
import org.alliancegenome.curation_api.model.entities.associations.CassetteTransgenicToolAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructCassetteAssociation;
import org.alliancegenome.curation_api.model.entities.associations.ConstructGenomicEntityAssociation;
import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
import org.apache.commons.collections4.CollectionUtils;
import org.hibernate.Hibernate;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;

/**
 * Leaves non-public items out of a list when it is serialized for a public document.
 *
 * Put it on a list property with {@code @JsonSerialize(using = FilterPrivateData.class)}. When the active JSON view is a
 * document view (its name ends in {@code Document}, see {@link CurationView}), only the public items are written, in
 * database id order. Under any other view, or without a view, the list is written in full, so curators still see
 * internal and obsolete items.
 *
 * An item is public when it is neither internal nor obsolete, and:
 * <ul>
 * <li>a note is not of type {@code internal_note} (some of those are not flagged internal);</li>
 * <li>a cassette association's gene / allele, transgenic tool or STR, or an (old model) construct genomic entity
 * association's genomic entity, is itself public;</li>
 * <li>a construct - cassette association's cassette is not obsolete (an internal cassette is kept: its internal flag
 * is in the document and the public site hides its symbol).</li>
 * </ul>
 *
 * The list itself is never modified: the filtered items are written from a new list.
 */
public class FilterPrivateData extends StdSerializer<List<? extends AuditedObject>> {

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public FilterPrivateData() {
		super((Class) List.class);
	}

	@Override
	public void serialize(List<? extends AuditedObject> items, JsonGenerator gen, SerializerProvider provider) throws IOException {
		// Writes the list with its type's own serializer and the same active view; this serializer is not applied again.
		provider.defaultSerializeValue(isDocumentView(provider) ? publicItems(items) : items, gen);
	}

	// Under NON_EMPTY, a list with no public items is left out of a document, as an empty list would be.
	@Override
	public boolean isEmpty(SerializerProvider provider, List<? extends AuditedObject> items) {
		return CollectionUtils.isEmpty(isDocumentView(provider) ? publicItems(items) : items);
	}

	static boolean isDocumentView(SerializerProvider provider) {
		Class<?> view = provider.getActiveView();
		return view != null && view.getSimpleName().endsWith("Document");
	}

	/** The non-null, public items, in database id order. */
	public static <T extends AuditedObject> List<T> publicItems(List<T> items) {
		if (CollectionUtils.isEmpty(items)) {
			return List.of();
		}
		return items.stream()
			.filter(Objects::nonNull)
			.filter(FilterPrivateData::isPublic)
			.sorted(Comparator.comparing(AuditedObject::getId, Comparator.nullsLast(Comparator.naturalOrder())))
			.toList();
	}

	public static boolean isPublic(AuditedObject item) {
		if (item == null || !item.isNotInternalOrObsolete()) {
			return false;
		}
		if (item instanceof Note note) {
			return note.getNoteType() == null || !VocabularyConstants.INTERNAL_NOTE_TYPE.equals(note.getNoteType().getName());
		}
		if (item instanceof ConstructCassetteAssociation association) {
			Cassette cassette = (Cassette) Hibernate.unproxy(association.getConstructCassetteAssociationObject());
			return cassette != null && !Boolean.TRUE.equals(cassette.getObsolete());
		}
		if (item instanceof CassetteGenomicEntityAssociation association) {
			return isPublicTarget(association.getCassetteGenomicEntityAssociationObject());
		}
		if (item instanceof CassetteTransgenicToolAssociation association) {
			return isPublicTarget(association.getCassetteTransgenicToolAssociationObject());
		}
		if (item instanceof CassetteStrAssociation association) {
			return isPublicTarget(association.getCassetteStrAssociationObject());
		}
		if (item instanceof ConstructGenomicEntityAssociation association) {
			return isPublicTarget(association.getConstructGenomicEntityAssociationObject());
		}
		return true;
	}

	private static boolean isPublicTarget(AuditedObject target) {
		AuditedObject object = (AuditedObject) Hibernate.unproxy(target);
		return object != null && object.isNotInternalOrObsolete();
	}
}
