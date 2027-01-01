package com.scout.company.api;

/** The countries Scout covers, ordered by name. The database stores the two-letter code. */
public enum Country {

	AL("Albania"),
	AD("Andorra"),
	AT("Austria"),
	BY("Belarus"),
	BE("Belgium"),
	BA("Bosnia and Herzegovina"),
	BG("Bulgaria"),
	HR("Croatia"),
	CY("Cyprus"),
	CZ("Czechia"),
	DK("Denmark"),
	EE("Estonia"),
	FI("Finland"),
	FR("France"),
	GE("Georgia"),
	DE("Germany"),
	GR("Greece"),
	HU("Hungary"),
	IS("Iceland"),
	IE("Ireland"),
	IT("Italy"),
	XK("Kosovo"),
	LV("Latvia"),
	LI("Liechtenstein"),
	LT("Lithuania"),
	LU("Luxembourg"),
	MT("Malta"),
	MD("Moldova"),
	MC("Monaco"),
	ME("Montenegro"),
	NL("Netherlands"),
	MK("North Macedonia"),
	NO("Norway"),
	PL("Poland"),
	PT("Portugal"),
	RO("Romania"),
	SM("San Marino"),
	RS("Serbia"),
	SK("Slovakia"),
	SI("Slovenia"),
	ES("Spain"),
	SE("Sweden"),
	CH("Switzerland"),
	UA("Ukraine"),
	GB("United Kingdom");

	private final String displayName;

	Country(String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return displayName;
	}

}
