package org.alliancegenome.curation_api.interfaces.crud.associations;

import java.util.HashMap;

import org.alliancegenome.curation_api.interfaces.base.BaseIdCrudInterface;
import org.alliancegenome.curation_api.model.entities.associations.NucleicAcidReagentGenomicEntityAssociation;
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
@Path("/nucleicacidreagentgenomicentityassociation")
@Tag(name = "CRUD - Nucleic Acid Reagent Genomic Entity Associations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface NucleicAcidReagentGenomicEntityAssociationCrudInterface extends BaseIdCrudInterface<NucleicAcidReagentGenomicEntityAssociation> {

	@Override
	@POST
	@Path("/find")
	@Tag(name = "Relational Database Browsing Endpoints")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	SearchResponse<NucleicAcidReagentGenomicEntityAssociation> find(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@POST
	@Path("/search")
	@Tag(name = "Elastic Search Browsing Endpoints")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	SearchResponse<NucleicAcidReagentGenomicEntityAssociation> search(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@GET
	@Path("/{id}")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> getById(@PathParam("id") Long id);

	@Override
	@PUT
	@Path("/")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> update(NucleicAcidReagentGenomicEntityAssociation entity);

	@Override
	@POST
	@Path("/")
	@JsonView(CurationView.NucleicAcidReagentView.class)
	ObjectResponse<NucleicAcidReagentGenomicEntityAssociation> create(NucleicAcidReagentGenomicEntityAssociation entity);

}
