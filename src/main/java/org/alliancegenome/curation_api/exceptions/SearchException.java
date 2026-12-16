package org.alliancegenome.curation_api.exceptions;

import java.util.Map;

import lombok.Data;

@Data
public class SearchException extends RuntimeException {

	private Map<String, Object> params;

	public SearchException(String message, Throwable cause) {
		super(message, cause);
	}
}
