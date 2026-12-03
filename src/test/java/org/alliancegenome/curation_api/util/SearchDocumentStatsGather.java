package org.alliancegenome.curation_api.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.util.Timeout;
import org.opensearch.client.json.jackson.JacksonJsonpMapper;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.core.ClearScrollResponse;
import org.opensearch.client.opensearch.core.ScrollResponse;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.Hit;
import org.opensearch.client.transport.OpenSearchTransport;
import org.opensearch.client.transport.httpclient5.ApacheHttpClient5TransportBuilder;

public class SearchDocumentStatsGather {

	HashMap<String, Integer> sizeMap = new HashMap<String, Integer>();

	public static void main(String[] args) throws Exception {
		new SearchDocumentStatsGather();
	}

	public SearchDocumentStatsGather() throws Exception {

		// OpenSearchTransport transport = createTransport("olin-dev.alliancegenome.org");
		OpenSearchTransport transport = createTransport("alpha.cluster01.alliancegenome.org");
		OpenSearchClient client = new OpenSearchClient(transport);

		SearchResponse<Map> searchResponse = client.search(s -> s.index("allele-000001").size(1000).scroll(t -> t.time("60s")), Map.class);
		String scrollId = searchResponse.scrollId();

		List<Hit<Map>> searchHits = searchResponse.hits().hits();

		int c = searchHits.size();

		while (searchHits != null && searchHits.size() > 0) {

			for (Hit<Map> hit : searchHits) {
				processHit("", hit.source());
			}

			String currentScrollId = scrollId;
			ScrollResponse<Map> scrollResponse = client.scroll(s -> s.scrollId(currentScrollId).scroll(t -> t.time("60s")), Map.class);
			scrollId = scrollResponse.scrollId();
			c += searchHits.size();
			searchHits = scrollResponse.hits().hits();
			// System.out.println(searchHits);
		}

		String lastScrollId = scrollId;
		ClearScrollResponse clearScrollResponse = client.clearScroll(cs -> cs.scrollId(lastScrollId));
		boolean succeeded = clearScrollResponse.succeeded();

		transport.close();
	}

	private void processHit(String path, Map<String, Object> map) {

		for (String key : map.keySet()) {
			Object value = map.get(key);
			int size = String.valueOf(value).length();

			// if(value != null) System.out.println(value.getClass());

			String newKey = path + "." + key;

			if (value instanceof Map) {
				processHit(newKey, (Map<String, Object>) value);
			}

			// System.out.println(value.getClass());
			// System.out.println("Size: " + size + " Key: " + key + " -> " + value);

			if (sizeMap.containsKey(newKey)) {
				int currentSize = sizeMap.get(newKey);
				sizeMap.put(newKey, currentSize + size);
			} else {
				sizeMap.put(newKey, size);
			}

		}

	}

	// Used if APP needs to have multiple clients
	private OpenSearchTransport createTransport(String hostName) {

		long hours = 2 * (60 * 60 * 1000);
		return ApacheHttpClient5TransportBuilder.builder(new HttpHost("http", hostName, 9200))
			.setMapper(new JacksonJsonpMapper())
			// Timeout after 60 * 60 * 1000 milliseconds = 1 hour
			// Needed for long running snapshots
			.setConnectionConfigCallback(connectionConfigBuilder -> connectionConfigBuilder.setConnectTimeout(Timeout.ofMilliseconds(5000)).setSocketTimeout(Timeout.ofMilliseconds(hours)))
			.setRequestConfigCallback(requestConfigBuilder -> requestConfigBuilder.setConnectionRequestTimeout(Timeout.ofMilliseconds(hours)))
			.build();
	}

}
