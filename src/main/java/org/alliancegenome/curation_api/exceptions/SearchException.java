package org.alliancegenome.curation_api.exceptions;

import java.util.Map;

import org.alliancegenome.curation_api.model.input.Pagination;

import lombok.Data;

@Data
public class SearchException extends RuntimeException {

	private Pagination pagination;
	private Map<String, Object> params;
	private Boolean debug = false;

	public SearchException(String message) {
	    super(message);
	}
}
