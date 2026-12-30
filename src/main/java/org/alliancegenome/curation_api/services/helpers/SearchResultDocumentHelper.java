package org.alliancegenome.curation_api.services.helpers;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alliancegenome.curation_api.model.document.es.RelatedDataLink;

/** Shared steps for building the public search-result documents read by the agr_java_software indexer. */
public final class SearchResultDocumentHelper {

	private SearchResultDocumentHelper() {
		// Hidden from view, as it is a utility class
	}

	/** Returns the text followed by the species abbreviation in parentheses, or the text alone without one. */
	public static String composeWithSpecies(String text, String speciesAbbreviation) {
		if (text == null) {
			return null;
		}
		return speciesAbbreviation != null ? text + " (" + speciesAbbreviation + ")" : text;
	}

	public static void addIfNotNull(Map<Long, Set<String>> map, Long id, String value) {
		if (value != null) {
			map.computeIfAbsent(id, key -> new HashSet<>()).add(value);
		}
	}

	public static void addRelatedDataLink(List<RelatedDataLink> links, String category, String targetField, String sourceName, Long count) {
		addRelatedDataLink(links, category, targetField, sourceName, count, null);
	}

	/** Adds a link only when there is something to link from and to, so a missing or zero count adds nothing. */
	public static void addRelatedDataLink(List<RelatedDataLink> links, String category, String targetField, String sourceName, Long count, String label) {
		if (sourceName != null && count != null && count > 0) {
			links.add(new RelatedDataLink(category, targetField, sourceName, count, label));
		}
	}
}
