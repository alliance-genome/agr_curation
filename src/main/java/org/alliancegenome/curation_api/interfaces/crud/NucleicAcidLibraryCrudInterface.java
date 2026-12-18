package org.alliancegenome.curation_api.interfaces.crud;

import java.util.HashMap;
import java.util.List;

import org.alliancegenome.curation_api.interfaces.base.BaseSubmittedObjectCrudInterface;
import org.alliancegenome.curation_api.model.entities.NucleicAcidLibrary;
import org.alliancegenome.curation_api.model.ingest.dto.NucleicAcidLibraryDTO;
import org.alliancegenome.curation_api.response.APIResponse;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.view.CurationView;
import org.eclipse.microprofile.openapi.annotations.Operation;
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

/** SCRUM-6942. SCRUM-6944: /bulk/{dataProvider}/libraries loads a direct (LinkML) submission. */
@Path("/nucleic-acid-library")
@Tag(name = "CRUD - Nucleic Acid Libraries")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface NucleicAcidLibraryCrudInterface extends BaseSubmittedObjectCrudInterface<NucleicAcidLibrary> {

	@Operation(summary = "Bulk load nucleic acid libraries", description = "Bulk load nucleic acid library records from a data provider's direct (LinkML) submission, without cleanup")
	@POST
	@Path("/bulk/{dataProvider}/libraries")
	@JsonView(CurationView.FieldsAndLists.class)
	APIResponse updateNucleicAcidLibraries(@PathParam("dataProvider") String dataProvider, List<NucleicAcidLibraryDTO> data);

	@Override
	@POST
	@Path("/find")
	@Tag(name = "Relational Database Browsing Endpoints")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	SearchResponse<NucleicAcidLibrary> find(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@POST
	@Path("/search")
	@Tag(name = "Elastic Search Browsing Endpoints")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	SearchResponse<NucleicAcidLibrary> search(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@GET
	@Path("/{identifierString}")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<NucleicAcidLibrary> getByIdentifier(@PathParam("identifierString") String identifierString);

	@Override
	@PUT
	@Path("/")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<NucleicAcidLibrary> update(NucleicAcidLibrary entity);

	@Override
	@POST
	@Path("/")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<NucleicAcidLibrary> create(NucleicAcidLibrary entity);

}
