package org.alliancegenome.curation_api.services.helpers;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.model.entities.base.AuditedObject;
import org.hibernate.Hibernate;

/**
 * Replaces one of an entity's lists of associations, such as an AGM's STR associations, taking deleted rows off the
 * other side's list when that list is loaded.
 */
public final class AssociationListHelper {

	private AssociationListHelper() {
	}

	/**
	 * Replaces the owner's associations with the validated rows. Rows the list omits are deleted with the owner's list
	 * (orphan removal). When such a row's other entity has its own list of these associations loaded, the row is taken
	 * off it too, as the loaded list would otherwise save it again; a list that is not loaded is left unloaded. Each
	 * row's own reference to the other entity is what is stored, so new and moved rows are not added to its list.
	 *
	 * @param owner the entity whose list is replaced
	 * @param validated the rows the list is to hold, each assigned to the owner
	 * @param getList reads the owner's list
	 * @param setList sets the owner's list
	 * @param getOtherEntity reads a row's other entity, such as an AGM STR association's STR
	 * @param getOtherList reads the other entity's list of these associations
	 */
	public static <O, A extends AuditedObject, T> void replace(O owner, List<A> validated, Function<O, List<A>> getList, BiConsumer<O, List<A>> setList,
			Function<A, T> getOtherEntity, Function<T, List<A>> getOtherList) {
		Set<Long> keptIds = validated.stream().map(AuditedObject::getId).filter(Objects::nonNull).collect(Collectors.toSet());
		List<A> stored = getList.apply(owner);
		if (stored != null) {
			for (A row : stored) {
				if (!keptIds.contains(row.getId())) {
					removeFromOtherList(row, getOtherEntity, getOtherList);
				}
			}
		}

		SubResourceListHelper.replaceList(owner, validated, getList, setList);
	}

	private static <A extends AuditedObject, T> void removeFromOtherList(A row, Function<A, T> getOtherEntity, Function<T, List<A>> getOtherList) {
		T otherEntity = getOtherEntity.apply(row);
		if (otherEntity == null) {
			return;
		}
		List<A> otherList = getOtherList.apply(otherEntity);
		if (otherList != null && Hibernate.isInitialized(otherList)) {
			otherList.removeIf(held -> Objects.equals(held.getId(), row.getId()));
		}
	}
}
