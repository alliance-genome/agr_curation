package org.alliancegenome.curation_api.model.input;

/**
 * SCRUM-6759: the filters POST /allele/document/transgenic accepts. A null value doesn't filter.
 *
 * @param internal the allele - construct associations' internal flag
 * @param obsolete the allele - construct associations' obsolete flag
 * @param allelePrimaryExternalId the allele's primary external id, to read one allele
 */
public record TransgenicAlleleDocumentFilter(Boolean internal, Boolean obsolete, String allelePrimaryExternalId) {
}
