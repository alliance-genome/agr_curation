package org.alliancegenome.curation_api.controllers.document;

import java.util.HashMap;
import java.util.List;

import org.alliancegenome.curation_api.interfaces.document.AlleleDocumentInterface;
import org.alliancegenome.curation_api.model.document.builders.AlleleSummaryDocumentBuilder;
import org.alliancegenome.curation_api.model.document.es.AlleleSummaryDocument;
import org.alliancegenome.curation_api.model.document.es.TransgenicAlleleDocument;
import org.alliancegenome.curation_api.model.input.Pagination;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.alliancegenome.curation_api.services.AlleleService;
import org.alliancegenome.curation_api.services.ResourceDescriptorPageService;
import org.alliancegenome.curation_api.services.associations.AlleleConstructAssociationService;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import lombok.extern.jbosslog.JBossLog;

@JBossLog
@RequestScoped
public class AlleleDocumentController implements AlleleDocumentInterface {

	@Inject
	AlleleService alleleService;

	@Inject
	AlleleConstructAssociationService acService;

	@Inject
	ResourceDescriptorPageService resourceDescriptorPageService;

	@Override
	public SearchResponse<Long> getAllIds() {
		List<Long> ids = alleleService.getAllAlleleSummaryIds();
		SearchResponse<Long> response = new SearchResponse<>(ids);
		response.setTotalResults(ids.size());
		return response;
	}

	@Override
	public SearchResponse<AlleleSummaryDocument> findSummaryByIds(List<Long> ids) {
		SearchResponse<AlleleSummaryDocument> resp = alleleService.findAllelesForSummaryByIds(ids);
		if (resp.getResults() != null) {
			AlleleSummaryDocumentBuilder builder = new AlleleSummaryDocumentBuilder();
			for (AlleleSummaryDocument doc : resp.getResults()) {
				builder.finalizeDocument(doc, resourceDescriptorPageService);
			}
		}
		return resp;
	}

	@Override
	public SearchResponse<TransgenicAlleleDocument> findDocuments(Integer page, Integer limit, HashMap<String, Object> params) {
		return acService.findTransgenicAlleleDocuments(new Pagination(page, limit), params);
	}
}
