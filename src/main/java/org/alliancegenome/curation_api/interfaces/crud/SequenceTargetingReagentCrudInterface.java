package org.alliancegenome.curation_api.interfaces.crud;

import java.util.HashMap;
import java.util.List;

import org.alliancegenome.curation_api.interfaces.base.BaseSubmittedObjectCrudInterface;
import org.alliancegenome.curation_api.model.entities.CrossReference;
import org.alliancegenome.curation_api.model.entities.Note;
import org.alliancegenome.curation_api.model.entities.Reference;
import org.alliancegenome.curation_api.model.entities.SequenceTargetingReagent;
import org.alliancegenome.curation_api.model.entities.associations.SequenceTargetingReagentGeneAssociation;
import org.alliancegenome.curation_api.model.ingest.dto.SequenceTargetingReagentDTO;
import org.alliancegenome.curation_api.model.ingest.dto.fms.SequenceTargetingReagentIngestFmsDTO;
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

@Path("/sqtr")
@Tag(name = "CRUD - SQTR")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface SequenceTargetingReagentCrudInterface extends BaseSubmittedObjectCrudInterface<SequenceTargetingReagent> {

	@Override
	@POST
	@Path("/")
	@JsonView(CurationView.SequenceTargetingReagentView.class)
	ObjectResponse<SequenceTargetingReagent> create(SequenceTargetingReagent entity);

	@Override
	@PUT
	@Path("/")
	@JsonView(CurationView.SequenceTargetingReagentView.class)
	ObjectResponse<SequenceTargetingReagent> update(SequenceTargetingReagent entity);

	@Operation(summary = "Update sequence targeting reagent from its detail page", description = "Update a sequence targeting reagent's own fields, leaving its lists as stored. The lists are read and saved through their own endpoints")
	@PUT
	@Path("/updateDetail")
	@JsonView(CurationView.SequenceTargetingReagentView.class)
	ObjectResponse<SequenceTargetingReagent> updateDetail(SequenceTargetingReagent entity);

	@Operation(summary = "Get synonyms for sequence targeting reagent", description = "Retrieve all synonyms of this sequence targeting reagent")
	@GET
	@Path("/{id}/synonyms")
	@JsonView(CurationView.SequenceTargetingReagentDetailView.class)
	ObjectListResponse<String> getSynonyms(@PathParam("id") Long id);

	@Operation(summary = "Replace synonyms for sequence targeting reagent", description = "Replace this sequence targeting reagent's synonyms with the submitted list, deleting any that are omitted")
	@PUT
	@Path("/{id}/synonyms")
	@JsonView(CurationView.SequenceTargetingReagentDetailView.class)
	ObjectListResponse<String> updateSynonyms(@PathParam("id") Long id, List<String> synonyms);

	@Operation(summary = "Get secondary IDs for sequence targeting reagent", description = "Retrieve all secondary IDs of this sequence targeting reagent")
	@GET
	@Path("/{id}/secondaryids")
	@JsonView(CurationView.SequenceTargetingReagentDetailView.class)
	ObjectListResponse<String> getSecondaryIds(@PathParam("id") Long id);

	@Operation(summary = "Replace secondary IDs for sequence targeting reagent", description = "Replace this sequence targeting reagent's secondary IDs with the submitted list, deleting any that are omitted")
	@PUT
	@Path("/{id}/secondaryids")
	@JsonView(CurationView.SequenceTargetingReagentDetailView.class)
	ObjectListResponse<String> updateSecondaryIds(@PathParam("id") Long id, List<String> secondaryIds);

	@Operation(summary = "Get cross references for sequence targeting reagent", description = "Retrieve all cross references belonging to this sequence targeting reagent")
	@GET
	@Path("/{id}/crossreferences")
	@JsonView(CurationView.CrossReferenceView.class)
	ObjectListResponse<CrossReference> getCrossReferences(@PathParam("id") Long id);

	@Operation(summary = "Replace cross references for sequence targeting reagent", description = "Replace this sequence targeting reagent's cross references with the submitted list, deleting any that are omitted")
	@PUT
	@Path("/{id}/crossreferences")
	@JsonView(CurationView.CrossReferenceView.class)
	ObjectListResponse<CrossReference> updateCrossReferences(@PathParam("id") Long id, List<CrossReference> crossReferences);

	@Operation(summary = "Get related notes for sequence targeting reagent", description = "Retrieve all related notes belonging to this sequence targeting reagent")
	@GET
	@Path("/{id}/relatednotes")
	@JsonView(CurationView.SequenceTargetingReagentDetailView.class)
	ObjectListResponse<Note> getRelatedNotes(@PathParam("id") Long id);

	@Operation(summary = "Replace related notes for sequence targeting reagent", description = "Replace this sequence targeting reagent's related notes with the submitted list, deleting any that are omitted")
	@PUT
	@Path("/{id}/relatednotes")
	@JsonView(CurationView.SequenceTargetingReagentDetailView.class)
	ObjectListResponse<Note> updateRelatedNotes(@PathParam("id") Long id, List<Note> relatedNotes);

	@Operation(summary = "Get references for sequence targeting reagent", description = "Retrieve all references attached to this sequence targeting reagent")
	@GET
	@Path("/{id}/references")
	@JsonView(CurationView.ReferenceView.class)
	ObjectListResponse<Reference> getReferences(@PathParam("id") Long id);

	@Operation(summary = "Replace references for sequence targeting reagent", description = "Replace this sequence targeting reagent's references with the submitted list, detaching any that are omitted")
	@PUT
	@Path("/{id}/references")
	@JsonView(CurationView.ReferenceView.class)
	ObjectListResponse<Reference> updateReferences(@PathParam("id") Long id, List<Reference> references);

	@Operation(summary = "Get targeted genes for sequence targeting reagent", description = "Retrieve this sequence targeting reagent's gene associations, without the sequence targeting reagent on each")
	@GET
	@Path("/{id}/geneassociations")
	@JsonView(CurationView.SequenceTargetingReagentGeneAssociationListView.class)
	ObjectListResponse<SequenceTargetingReagentGeneAssociation> getGeneAssociations(@PathParam("id") Long id);

	@Operation(summary = "Replace targeted genes for sequence targeting reagent", description = "Replace this sequence targeting reagent's gene associations with the submitted list: an entry with an id updates that association, one without creates one, and omitted ones are deleted")
	@PUT
	@Path("/{id}/geneassociations")
	@JsonView(CurationView.SequenceTargetingReagentGeneAssociationListView.class)
	ObjectListResponse<SequenceTargetingReagentGeneAssociation> updateGeneAssociations(@PathParam("id") Long id, List<SequenceTargetingReagentGeneAssociation> geneAssociations);

	@Operation(summary = "Bulk load sequence targeting reagent data (FMS)", description = "Bulk load sequence targeting reagent records from a data provider's FMS submission")
	@POST
	@Path("/bulk/{dataProvider}/sqtrfile")
	@JsonView(CurationView.FieldsAndLists.class)
	APIResponse updateSequenceTargetingReagent(@PathParam("dataProvider") String dataProvider, SequenceTargetingReagentIngestFmsDTO sqtrData);

	@Operation(summary = "Bulk load sequence targeting reagents", description = "Bulk load sequence targeting reagent records from a data provider's direct (LinkML) submission, without cleanup")
	@POST
	@Path("/bulk/{dataProvider}/strs")
	@JsonView(CurationView.FieldsAndLists.class)
	APIResponse updateSequenceTargetingReagents(@PathParam("dataProvider") String dataProvider, List<SequenceTargetingReagentDTO> data);

	@Override
	@POST
	@Path("/find")
	@Tag(name = "Relational Database Browsing Endpoints")
	@JsonView(CurationView.SequenceTargetingReagentView.class)
	SearchResponse<SequenceTargetingReagent> find(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@POST
	@Path("/search")
	@Tag(name = "Elastic Search Browsing Endpoints")
	@JsonView({ CurationView.SequenceTargetingReagentView.class })
	SearchResponse<SequenceTargetingReagent> search(@DefaultValue("0") @QueryParam("page") Integer page, @DefaultValue("10") @QueryParam("limit") Integer limit, HashMap<String, Object> params);

	@Override
	@GET
	@Path("/{identifierString}")
	@JsonView(CurationView.SequenceTargetingReagentDetailView.class)
	ObjectResponse<SequenceTargetingReagent> getByIdentifier(@PathParam("identifierString") String identifierString);
}
