package org.alliancegenome.curation_api.constants;


public class LinkMLSchemaConstants {
	private LinkMLSchemaConstants() {
		// Hidden from view, as it is a utility class
	}
	public static final String LATEST_RELEASE = "2.22.0";
	// SCRUM-7071: first release whose HTP dataset/sample DTO slot names (SCRUM-7070) match the Java ingest DTOs.
	public static final String HTP_DIRECT_SUBMISSION_MIN_RELEASE = "2.22.0";
	public static final String MIN_ONTOLOGY_RELEASE = "1.2.4";
	public static final String MAX_ONTOLOGY_RELEASE = LATEST_RELEASE;

}
