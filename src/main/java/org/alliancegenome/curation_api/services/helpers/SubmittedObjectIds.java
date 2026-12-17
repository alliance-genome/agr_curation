package org.alliancegenome.curation_api.services.helpers;

/**
 * SCRUM-6944: the database id of a submitted object with the two identifiers a direct (LinkML)
 * submission matches it by, so a load can resolve the records of a file to ids without one query
 * per record.
 */
public record SubmittedObjectIds(Long id, String primaryExternalId, String modInternalId) {
}
