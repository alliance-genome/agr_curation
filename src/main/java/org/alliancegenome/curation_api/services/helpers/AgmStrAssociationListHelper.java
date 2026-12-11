package org.alliancegenome.curation_api.services.helpers;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;

/** Replaces an AGM's STR associations, keeping each STR's own list of them in step. */
public final class AgmStrAssociationListHelper {

	private AgmStrAssociationListHelper() {
	}

	/**
	 * Replaces the AGM's STR associations with the validated rows. Rows the list omits are deleted with the AGM's list
	 * (orphan removal) and taken off their STR's list, which would otherwise save them again; new rows are added to
	 * their STR's list. A kept row whose STR changed stays on its former STR's list, as taking it off would delete it
	 * (orphan removal); the row's own STR reference is what is stored.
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
		for (AgmSequenceTargetingReagentAssociation row : validated) {
			if (row.getId() == null) {
				addToStr(row);
			}
		}

		SubResourceListHelper.replaceList(agm, validated, AffectedGenomicModel::getAgmSequenceTargetingReagentAssociations, AffectedGenomicModel::setAgmSequenceTargetingReagentAssociations);
	}

	private static void removeFromStr(AgmSequenceTargetingReagentAssociation row) {
		SequenceTargetingReagent str = row.getAgmSequenceTargetingReagentAssociationObject();
		if (str != null && str.getAgmSequenceTargetingReagentAssociations() != null) {
			str.getAgmSequenceTargetingReagentAssociations().removeIf(held -> Objects.equals(held.getId(), row.getId()));
		}
	}

	private static void addToStr(AgmSequenceTargetingReagentAssociation row) {
		SequenceTargetingReagent str = row.getAgmSequenceTargetingReagentAssociationObject();
		if (str.getAgmSequenceTargetingReagentAssociations() == null) {
			str.setAgmSequenceTargetingReagentAssociations(new ArrayList<>());
		}
		str.getAgmSequenceTargetingReagentAssociations().add(row);
	}
}
