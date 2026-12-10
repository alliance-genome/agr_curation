package org.alliancegenome.curation_api.interfaces;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * SCRUM-7071: on a top-level ingest DTO, makes the bulk loader fail any record whose JSON (at any
 * nesting depth) has a property the DTO doesn't recognise. Ingest DTOs without this annotation only
 * get a warning in the load history for such records.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RejectUnknownProperties {
}
