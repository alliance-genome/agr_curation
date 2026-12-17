package org.alliancegenome.curation_api.exceptions;

import org.alliancegenome.curation_api.response.APIResponse;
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
		response.setSupplementalData(e.getParams());
		// The message of the exception Hibernate Search threw. For a query OpenSearch rejects, its root cause only says
		// the response indicates a failure, and the reason is in this message's copy of the response.
		response.setErrorMessage(e.getMessage());
		return Response.status(Response.Status.INTERNAL_SERVER_ERROR).type(MediaType.APPLICATION_JSON).entity(response).build();
	}
}
