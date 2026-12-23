package org.alliancegenome.curation_api.interfaces.document;

import java.util.HashMap;
import java.util.List;

import org.alliancegenome.curation_api.model.document.es.AlleleSummaryDocument;
import org.alliancegenome.curation_api.model.document.es.TransgenicAlleleDocument;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import com.fasterxml.jackson.annotation.JsonView;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/allele/document")
@Tag(name = "Public Document Endpoints")
@Produces(MediaType.APPLICATION_JSON)
public interface AlleleDocumentInterface {

	@GET
	@Path("/ids")
	@JsonView(CurationView.AlleleSummaryDocument.class)
	SearchResponse<Long> getAllIds();

	@POST
	@Path("/summary/byids")
	@Consumes(MediaType.APPLICATION_JSON)
	@JsonView(CurationView.AlleleSummaryDocument.class)
	SearchResponse<AlleleSummaryDocument> findSummaryByIds(@RequestBody List<Long> ids);

	@POST
	@Path("/transgenic")
	@Operation(summary = "Transgenic allele documents", description = "One document per public allele that has a matching allele - construct association, holding the constructs of all its matching associations. Pages and totalResults count alleles. The body can filter on internal and obsolete (of the association) and alleleAssociationSubject.primaryExternalId; any other key is rejected.")
	@Consumes(MediaType.APPLICATION_JSON)
	@JsonView(CurationView.TransgenicAllelesDocument.class)
	SearchResponse<TransgenicAlleleDocument> findDocuments(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, @RequestBody HashMap<String, Object> params);

}
