package org.alliancegenome.curation_api.dao.base;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.alliancegenome.curation_api.document.base.BaseDocument;
import org.alliancegenome.curation_api.exceptions.ApiErrorException;
import org.alliancegenome.curation_api.model.input.Pagination;
import org.alliancegenome.curation_api.response.ObjectResponse;
import org.alliancegenome.curation_api.response.SearchResponse;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.SortOrder;
import org.opensearch.client.opensearch._types.query_dsl.BoolQuery;
import org.opensearch.client.opensearch._types.query_dsl.Operator;
import org.opensearch.client.opensearch.core.SearchRequest;
import org.opensearch.client.opensearch.core.search.Hit;
import org.opensearch.client.opensearch.core.search.HitsMetadata;

import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.logging.Log;
import jakarta.inject.Inject;
import lombok.extern.jbosslog.JBossLog;

@JBossLog
public class BaseESDAO<E extends BaseDocument> extends BaseDocumentDAO<E> {

	@Inject
	protected OpenSearchClient openSearchClient;
	@Inject
	protected MeterRegistry registry;

	protected BaseESDAO(Class<E> myClass, String index) {
		super(myClass, index);
		log.debug("OpenSearchClient: " + openSearchClient);
		log.debug("MeterRegistry: " + registry);
	}

	public SearchResponse<E> searchAllCount() {
		Pagination pagination = new Pagination(0, 0);
		Map<String, Object> params = new HashMap<String, Object>();
		return searchByParams(pagination, params);
	}

	public SearchResponse<E> searchByParams(Pagination pagination, Map<String, Object> params) {
		// log.info("BaseESDAO: searching with: " + params);

		BoolQuery.Builder bool = new BoolQuery.Builder();

		if (params.containsKey("searchFilters")) {
			HashMap<String, HashMap<String, HashMap<String, Object>>> searchFilters = (HashMap<String, HashMap<String, HashMap<String, Object>>>) params.get("searchFilters");
			for (String filterName : searchFilters.keySet()) {
				BoolQuery.Builder innerBool = new BoolQuery.Builder();
				int boost = 0;
				for (String field : searchFilters.get(filterName).keySet()) {
					float value = (float) (100 / Math.pow(10, boost));
					float fieldBoost = value >= 1 ? value : 1;
					Operator op = Operator.And;
					if (((String) searchFilters.get(filterName).get(field).get("tokenOperator")).toUpperCase().equals("OR")) {
						op = Operator.Or;
					}
					Operator defaultOperator = op;
					String queryString = searchFilters.get(filterName).get(field).get("queryString").toString();

					innerBool.should(s -> s.simpleQueryString(sq -> sq
						.query(queryString)
						.fields(field + "^" + fieldBoost)
						.defaultOperator(defaultOperator)
						.boost(fieldBoost)));
					boost++;
				}

				bool.must(m -> m.bool(innerBool.build()));
			}
		}

		SearchRequest.Builder searchRequestBuilder = new SearchRequest.Builder().index(esIndex).query(q -> q.bool(bool.build()));

		if (params.containsKey("sortOrders")) {
			ArrayList<HashMap<String, Object>> sortOrders = (ArrayList<HashMap<String, Object>>) params.get("sortOrders");
			if (sortOrders != null) {

				for (HashMap<String, Object> map : sortOrders) {
					String key = (String) map.get("field");

					int value = (int) map.get("order");
					if (value == 1) {
						searchRequestBuilder.sort(so -> so.field(f -> f.field(key + ".keyword").order(SortOrder.Asc)));
					}
					if (value == -1) {
						searchRequestBuilder.sort(so -> so.field(f -> f.field(key + ".keyword").order(SortOrder.Desc)));
					}
				}
			}
		}

		searchRequestBuilder.from(pagination.getPage() * pagination.getLimit());
		searchRequestBuilder.size(pagination.getLimit());
		searchRequestBuilder.trackTotalHits(t -> t.enabled(true));

		SearchRequest searchRequest = searchRequestBuilder.build();

		boolean debug = "true".equals(String.valueOf(params.get("debug")));

		if (debug) {
			Log.info(searchRequest.toJsonString());
		} else {
			Log.debug(searchRequest.toJsonString());
		}

		// TODO: implement aggregations

		try {
			HitsMetadata<E> hits = openSearchClient.search(searchRequest, myClass).hits();
			List<E> results = new ArrayList<>(hits.hits().size());
			for (Hit<E> hit : hits.hits()) {
				results.add(hit.source());
			}
			SearchResponse<E> resp = new SearchResponse<E>(results);
			resp.setTotalResults(hits.total().value());
			return resp;
		} catch (Exception e) {
			// @cmpich the reason we do not throw an error here is because
			// This connection is used to connect to the blue teams ES and
			// if its down we want to return no search results vs error.
			// And this is always the case during integration tests.
			Log.error(e.getLocalizedMessage() + " " + e.getMessage());
			return new SearchResponse<E>();
		}

	}

}
