package com.scout.ingestion.internal.wikidata;

import java.util.Map;
import java.util.stream.Collectors;

import com.scout.company.api.Country;

public final class WikidataCountries {

	private static final Map<String, Country> COUNTRIES_BY_ID = Map.ofEntries(
			Map.entry("Q222", Country.AL),
			Map.entry("Q228", Country.AD),
			Map.entry("Q40", Country.AT),
			Map.entry("Q184", Country.BY),
			Map.entry("Q31", Country.BE),
			Map.entry("Q225", Country.BA),
			Map.entry("Q219", Country.BG),
			Map.entry("Q224", Country.HR),
			Map.entry("Q229", Country.CY),
			Map.entry("Q213", Country.CZ),
			Map.entry("Q35", Country.DK),
			Map.entry("Q191", Country.EE),
			Map.entry("Q33", Country.FI),
			Map.entry("Q142", Country.FR),
			Map.entry("Q230", Country.GE),
			Map.entry("Q183", Country.DE),
			Map.entry("Q41", Country.GR),
			Map.entry("Q28", Country.HU),
			Map.entry("Q189", Country.IS),
			Map.entry("Q27", Country.IE),
			Map.entry("Q38", Country.IT),
			Map.entry("Q1246", Country.XK),
			Map.entry("Q211", Country.LV),
			Map.entry("Q347", Country.LI),
			Map.entry("Q37", Country.LT),
			Map.entry("Q32", Country.LU),
			Map.entry("Q233", Country.MT),
			Map.entry("Q217", Country.MD),
			Map.entry("Q235", Country.MC),
			Map.entry("Q236", Country.ME),
			Map.entry("Q55", Country.NL),
			Map.entry("Q29999", Country.NL),
			Map.entry("Q221", Country.MK),
			Map.entry("Q20", Country.NO),
			Map.entry("Q36", Country.PL),
			Map.entry("Q45", Country.PT),
			Map.entry("Q218", Country.RO),
			Map.entry("Q238", Country.SM),
			Map.entry("Q403", Country.RS),
			Map.entry("Q214", Country.SK),
			Map.entry("Q215", Country.SI),
			Map.entry("Q29", Country.ES),
			Map.entry("Q34", Country.SE),
			Map.entry("Q39", Country.CH),
			Map.entry("Q212", Country.UA),
			Map.entry("Q145", Country.GB));

	private WikidataCountries() {
	}

	public static boolean contains(String wikidataId) {
		return COUNTRIES_BY_ID.containsKey(wikidataId);
	}

	static String asQueryValues() {
		return COUNTRIES_BY_ID.entrySet().stream()
				.map(entry -> "(wd:%s \"%s\")".formatted(entry.getKey(), entry.getValue().name()))
				.collect(Collectors.joining(" "));
	}

}
