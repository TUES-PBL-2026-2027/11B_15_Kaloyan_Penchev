package com.scout.company.api;

/** The business areas of a company. The database stores the constant name, such as FINTECH. */
public enum Sector {

	AI("AI"),
	SOFTWARE_DATA("Software & Data"),
	CYBERSECURITY("Cybersecurity"),
	HARDWARE_ROBOTICS("Hardware & Robotics"),
	FINTECH("Fintech"),
	COMMERCE_RETAIL("Commerce & Retail"),
	MARKETING_MEDIA("Marketing & Media"),
	HEALTH_BIOTECH("Health & Biotech"),
	CLIMATE_ENERGY("Climate & Energy"),
	FOOD_AGRICULTURE("Food & Agriculture"),
	MOBILITY_SPACE("Mobility & Space"),
	PROPERTY_CONSTRUCTION("Property & Construction"),
	EDUCATION("Education"),
	TRAVEL_LEISURE("Travel & Leisure"),
	BUSINESS_SERVICES("Business Services"),
	OTHER("Other");

	private final String displayName;

	Sector(String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return displayName;
	}

}
