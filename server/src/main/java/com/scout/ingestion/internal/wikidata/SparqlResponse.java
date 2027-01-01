package com.scout.ingestion.internal.wikidata;

import java.util.List;
import java.util.Map;

record SparqlResponse(Results results) {

	record Results(List<Map<String, Value>> bindings) {
	}

	record Value(String value) {
	}

}
