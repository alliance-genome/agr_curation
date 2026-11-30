package org.alliancegenome.curation_api.interfaces.crud;

import java.util.HashMap;

import org.alliancegenome.curation_api.interfaces.base.BaseSubmittedObjectCrudInterface;
import org.alliancegenome.curation_api.interfaces.base.BaseUpsertControllerInterface;
import org.alliancegenome.curation_api.model.entities.PCRProduct;
import org.alliancegenome.curation_api.model.ingest.dto.PCRProductDTO;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import com.fasterxml.jackson.annotation.JsonView;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

/** SCRUM-6942. */
@Path("/pcr-product")
@Tag(name = "CRUD - PCR Products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface PCRProductCrudInterface extends BaseSubmittedObjectCrudInterface<PCRProduct>, BaseUpsertControllerInterface<PCRProduct, PCRProductDTO> {

	@Override
	@POST
	@Path("/find")
	@Tag(name = "Relational Database Browsing Endpoints")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	SearchResponse<PCRProduct> find(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@POST
	@Path("/search")
	@Tag(name = "Elastic Search Browsing Endpoints")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	SearchResponse<PCRProduct> search(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@GET
	@Path("/{identifierString}")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<PCRProduct> getByIdentifier(@PathParam("identifierString") String identifierString);

	@Override
	@PUT
	@Path("/")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<PCRProduct> update(PCRProduct entity);

	@Override
	@POST
	@Path("/")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<PCRProduct> create(PCRProduct entity);

}
