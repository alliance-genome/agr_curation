package org.alliancegenome.curation_api.config;

import org.hibernate.search.backend.elasticsearch.analysis.ElasticsearchAnalysisConfigurationContext;
import org.hibernate.search.backend.elasticsearch.analysis.ElasticsearchAnalysisConfigurer;

import io.quarkus.hibernate.search.orm.elasticsearch.SearchExtension;

@SearchExtension
public class AnalysisConfigurer implements ElasticsearchAnalysisConfigurer {

	@Override
	public void configure(ElasticsearchAnalysisConfigurationContext context) {
		context.analyzer("autocompleteAnalyzer").custom().tokenizer("whitespace").charFilters("superscript_open_filter", "superscript_close_filter").tokenFilters("punctuation_delimiter_filter", "flatten_graph", "asciifolding", "lowercase", "edge_ngram_filter");
		context.analyzer("autocompleteSearchAnalyzer").custom().tokenizer("whitespace").charFilters("superscript_open_filter", "superscript_close_filter").tokenFilters("asciifolding", "lowercase");
		context.analyzer("ngramAnalyzer").custom().tokenizer("ngram_tokenizer").tokenFilters("asciifolding", "lowercase");
		context.normalizer("sortNormalizer").custom().tokenFilters("asciifolding", "lowercase");
		context.charFilter("superscript_open_filter").type("pattern_replace").param("pattern", "<(sup|sub)>|\\[").param("replacement", "<").param("flags", "CASE_INSENSITIVE");
		context.charFilter("superscript_close_filter").type("pattern_replace").param("pattern", "</(sup|sub)>|\\]").param("replacement", ">").param("flags", "CASE_INSENSITIVE");
		context.tokenFilter("punctuation_delimiter_filter").type("word_delimiter_graph").param("preserve_original", true).param("split_on_case_change", false).param("split_on_numerics", false);
		context.tokenFilter("edge_ngram_filter").type("edge_ngram").param("min_gram", 1).param("max_gram", 32).param("preserve_original", true);
		context.tokenizer("ngram_tokenizer").type("ngram").param("min_gram", 1).param("max_gram", 64).param("token_chars", "punctuation", "letter", "digit");
		context.tokenFilter("ngram_filter").type("ngram").param("min_gram", 1).param("max_gram", 64);
	}
}