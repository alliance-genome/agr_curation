package org.alliancegenome.curation_api.interfaces.crud;

import java.util.HashMap;
import java.util.List;

import org.alliancegenome.curation_api.interfaces.base.BaseSubmittedObjectCrudInterface;
import org.alliancegenome.curation_api.interfaces.base.BaseUpsertControllerInterface;
import org.alliancegenome.curation_api.interfaces.base.crud.BaseReadIdentifierControllerInterface;
import org.alliancegenome.curation_api.model.entities.AffectedGenomicModel;
import org.alliancegenome.curation_api.model.entities.associations.AgmSequenceTargetingReagentAssociation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSecondaryIdSlotAnnotation;
import org.alliancegenome.curation_api.model.entities.slotAnnotations.AgmSynonymSlotAnnotation;
import org.alliancegenome.curation_api.model.ingest.dto.AffectedGenomicModelDTO;
import org.alliancegenome.curation_api.response.APIResponse;
import org.alliancegenome.curation_api.response.ObjectListResponse;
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
import org.eclipse.microprofile.openapi.annotations.Operation;

@Path("/agm")
@Tag(name = "CRUD - Affected Genomic Models")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface AffectedGenomicModelCrudInterface extends BaseSubmittedObjectCrudInterface<AffectedGenomicModel>,
	BaseReadIdentifierControllerInterface<AffectedGenomicModel>,
	BaseUpsertControllerInterface<AffectedGenomicModel, AffectedGenomicModelDTO> {

	@Operation(summary = "Update AGM from its detail page", description = "Update an AGM, leaving its synonyms, secondary IDs and STR associations as they are stored")
	@PUT
	@Path("/updateDetail")
	@JsonView(CurationView.AffectedGenomicModelDetailView.class)
	ObjectResponse<AffectedGenomicModel> updateDetail(AffectedGenomicModel entity);

	@Operation(summary = "Get synonyms for AGM", description = "Retrieve all synonyms belonging to this AGM")
	@GET
	@Path("/{id}/synonyms")
	@JsonView(CurationView.AffectedGenomicModelDetailView.class)
	ObjectListResponse<AgmSynonymSlotAnnotation> getSynonyms(@PathParam("id") Long id);

	@Operation(summary = "Replace synonyms for AGM", description = "Replace this AGM's synonyms with the submitted list, deleting any that are omitted")
	@PUT
	@Path("/{id}/synonyms")
	@JsonView(CurationView.AffectedGenomicModelDetailView.class)
	ObjectListResponse<AgmSynonymSlotAnnotation> updateSynonyms(@PathParam("id") Long id, List<AgmSynonymSlotAnnotation> synonyms);

	@Operation(summary = "Get secondary IDs for AGM", description = "Retrieve all secondary IDs belonging to this AGM")
	@GET
	@Path("/{id}/secondaryids")
	@JsonView(CurationView.AffectedGenomicModelDetailView.class)
	ObjectListResponse<AgmSecondaryIdSlotAnnotation> getSecondaryIds(@PathParam("id") Long id);

	@Operation(summary = "Replace secondary IDs for AGM", description = "Replace this AGM's secondary IDs with the submitted list, deleting any that are omitted")
	@PUT
	@Path("/{id}/secondaryids")
	@JsonView(CurationView.AffectedGenomicModelDetailView.class)
	ObjectListResponse<AgmSecondaryIdSlotAnnotation> updateSecondaryIds(@PathParam("id") Long id, List<AgmSecondaryIdSlotAnnotation> secondaryIds);

	@Operation(summary = "Get STR associations for AGM", description = "The AGM's sequence targeting reagent associations")
	@GET
	@Path("/{id}/strassociations")
	@JsonView(CurationView.AffectedGenomicModelView.class)
	ObjectListResponse<AgmSequenceTargetingReagentAssociation> getStrAssociations(@PathParam("id") Long id);

	@Operation(summary = "Replace STR associations for AGM", description = "Replace the AGM's sequence targeting reagent associations with the submitted list: an entry with an id updates that row, one without creates one, and rows the list omits are deleted")
	@PUT
	@Path("/{id}/strassociations")
	@JsonView(CurationView.AffectedGenomicModelView.class)
	ObjectListResponse<AgmSequenceTargetingReagentAssociation> updateStrAssociations(@PathParam("id") Long id, List<AgmSequenceTargetingReagentAssociation> rows);

	@Operation(summary = "Bulk load affected genomic model data", description = "Bulk load affected genomic model records from a data provider submission")
	@POST
	@Path("/bulk/{dataProvider}/agms")
	@JsonView(CurationView.FieldsAndLists.class)
	APIResponse updateAGMs(@PathParam("dataProvider") String dataProvider, List<AffectedGenomicModelDTO> agmData);

	@Override
	@GET
	@Path("/{identifierString}")
	@JsonView(CurationView.AffectedGenomicModelDetailView.class)
	ObjectResponse<AffectedGenomicModel> getByIdentifier(@PathParam("identifierString") String identifierString);

	@Override
	@PUT
	@Path("/")
	@JsonView(CurationView.AffectedGenomicModelView.class)
	ObjectResponse<AffectedGenomicModel> update(AffectedGenomicModel entity);
	
	@Override
	@POST
	@Path("/")
	@JsonView(CurationView.AffectedGenomicModelView.class)
	ObjectResponse<AffectedGenomicModel> create(AffectedGenomicModel entity);

	@Override
	@POST
	@Path("/find")
	@Tag(name = "Relational Database Browsing Endpoints")
	@JsonView(CurationView.AffectedGenomicModelView.class)
	SearchResponse<AffectedGenomicModel> find(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@POST
	@Path("/search")
	@Tag(name = "Elastic Search Browsing Endpoints")
	@JsonView({ CurationView.AffectedGenomicModelView.class })
	SearchResponse<AffectedGenomicModel> search(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

}
