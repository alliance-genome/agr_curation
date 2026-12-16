package org.alliancegenome.curation_api.services.helpers;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.hibernate.Hibernate;

/** Replaces an AGM's STR associations, taking deleted rows off any loaded STR list that still holds them. */
public final class AgmStrAssociationListHelper {

	private AgmStrAssociationListHelper() {
	}

	/**
	 * Replaces the AGM's STR associations with the validated rows. Rows the list omits are deleted with the AGM's list
	 * (orphan removal). When such a row's STR has its own list of associations loaded, the row is taken off it too, as
	 * the loaded list would otherwise save it again; an STR list that is not loaded is left unloaded. Each row's own STR
	 * reference is what is stored, so new and moved rows are not added to their STR's list.
	 *
	 * @param agm the AGM whose list is replaced
	 * @param validated the rows the list is to hold, each assigned to the AGM
	 */
	public static void replace(AffectedGenomicModel agm, List<AgmSequenceTargetingReagentAssociation> validated) {
		Set<Long> keptIds = validated.stream().map(AgmSequenceTargetingReagentAssociation::getId).filter(Objects::nonNull).collect(Collectors.toSet());
		if (agm.getAgmSequenceTargetingReagentAssociations() != null) {
			for (AgmSequenceTargetingReagentAssociation row : agm.getAgmSequenceTargetingReagentAssociations()) {
				if (!keptIds.contains(row.getId())) {
					removeFromStr(row);
				}
			}
		}

		SubResourceListHelper.replaceList(agm, validated, AffectedGenomicModel::getAgmSequenceTargetingReagentAssociations, AffectedGenomicModel::setAgmSequenceTargetingReagentAssociations);
	}

	private static void removeFromStr(AgmSequenceTargetingReagentAssociation row) {
		SequenceTargetingReagent str = row.getAgmSequenceTargetingReagentAssociationObject();
		if (str == null) {
			return;
		}
		List<AgmSequenceTargetingReagentAssociation> strAssociations = str.getAgmSequenceTargetingReagentAssociations();
		if (strAssociations != null && Hibernate.isInitialized(strAssociations)) {
			strAssociations.removeIf(held -> Objects.equals(held.getId(), row.getId()));
		}
	}
}
