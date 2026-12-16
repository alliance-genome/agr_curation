package org.alliancegenome.curation_api.exceptions;

import org.alliancegenome.curation_api.response.APIResponse;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.hibernate.search.util.common.SearchException;

import io.quarkus.logging.Log;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class SearchExceptionMapper implements ExceptionMapper<SearchException> {

	@Override
	@Produces(MediaType.APPLICATION_JSON)
	public Response toResponse(SearchException e) {
		Log.error("Hibernate Search request failed", e);
		APIResponse response = new APIResponse();
		response.setErrorMessage(ExceptionUtils.getRootCauseMessage(e));
		return Response.status(Response.Status.INTERNAL_SERVER_ERROR).type(MediaType.APPLICATION_JSON).entity(response).build();
	}
}
