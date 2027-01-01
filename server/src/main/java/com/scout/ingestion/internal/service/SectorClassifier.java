package com.scout.ingestion.internal.service;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.scout.company.api.Sector;

final class SectorClassifier {

	private static final Map<Sector, Pattern> PATTERNS = new EnumMap<>(Sector.class);

	static {
		PATTERNS.put(Sector.AI, anyOf(
				"ai\\b", "artificial intelligence", "machine learning", "deep learning", "computer vision",
				"natural language processing", "neural network", "language model", "chatbot"));
		PATTERNS.put(Sector.SOFTWARE_DATA, anyOf(
				"software", "saas\\b", "information technology", "it company", "it service", "it support",
				"it infrastructure", "ict\\b", "cloud", "data", "web design", "web develop", "web hosting", "web portal", "hosting", "app\\b", "apps\\b", "mobile app",
				"programming", "computer industry", "computing", "analytics", "business intelligence", "internet",
				"platform", "blockchain", "digital transformation", "digitali[sz]ation", "open source",
				"developer tool", "tech company", "tech startup", "technology company", "technology industry",
				"telecom", "virtual reality", "mobile phone industry", "digital agency", "managed services",
				"speech recognition"));
		PATTERNS.put(Sector.CYBERSECURITY, anyOf(
				"cyber", "computer security", "information security", "data security", "network security",
				"encryption", "identity verification", "data protection"));
		PATTERNS.put(Sector.HARDWARE_ROBOTICS, anyOf(
				"robot", "hardware", "electronic", "electrical", "semiconductor", "microchip", "3d print",
				"sensor", "drone", "manufactur", "mechanical engineering", "electrical engineering",
				"industrial automation", "industrial equipment", "industrial design", "quantum", "photonic",
				"laser", "internet of things", "iot\\b", "machine industry", "machinery", "optics", "metal",
				"steel", "chemical", "plastic", "nanotechnology", "wearable", "arms industry", "defen[cs]e",
				"automation", "electric motor"));
		PATTERNS.put(Sector.FINTECH, anyOf(
				"fintech", "financ", "bank", "payment", "insur", "investment", "investor", "investing", "crypto",
				"bitcoin", "stablecoin", "trading platform", "algorithmic trading", "venture capital",
				"private equity", "asset management", "credit", "lending", "loan", "mortgage", "wealth", "money",
				"crowdfunding", "regulatory technology", "hedge fund"));
		PATTERNS.put(Sector.COMMERCE_RETAIL, anyOf(
				"e-commerce", "ecommerce", "retail", "online shop", "online store", "shop", "store\\b",
				"stores\\b", "wholesale", "marketplace", "fashion", "clothing", "cosmetic", "skin ?care", "beauty",
				"perfume", "jewel", "watchmak", "horology", "furniture", "apparel", "footwear", "shoe", "leather",
				"textile", "consumer goods", "luxury", "trade\\b", "seller", "boutique", "toy\\b", "toys\\b",
				"household", "eyewear", "merchandise", "product distribution", "bookselling", "office supply"));
		PATTERNS.put(Sector.MARKETING_MEDIA, anyOf(
				"marketing", "market research", "lead generation", "advertis", "media\\b", "publish", "video",
				"game", "film", "music", "phonographic", "entertainment", "broadcast", "journalis", "news",
				"public relations", "social network", "podcast", "streaming", "television", "creative", "creator",
				"audiovisual", "animation", "event\\b", "events\\b", "design agency", "design studio", "graphic",
				"content creat", "record label", "esport", "photograph", "communications\\b", "magazine",
				"printing", "branding", "brand design", "seo\\b", "search engine optimi[sz]",
				"generative engine optimi[sz]", "reputation management"));
		PATTERNS.put(Sector.HEALTH_BIOTECH, anyOf(
				"health", "biotech", "biolog", "biomed", "biopharma", "bioscience", "medic", "medtech", "pharma",
				"drug", "therap", "clinic", "dental", "dentist", "diagnos", "wellness", "hospital", "life science",
				"dietary supplement", "food supplement", "nutrition", "psycholog", "fitness", "genetic", "genom",
				"veterinar", "patient", "cancer", "vaccine", "assistive technology", "telemedicine",
				"bioinformatics", "physiotherap", "home care"));
		PATTERNS.put(Sector.CLIMATE_ENERGY, anyOf(
				"energy", "climate", "renewable", "solar", "photovolt", "wind power", "wind farm", "electricity",
				"electric power", "battery", "batteries", "recycl", "cleantech", "clean tech", "environmental",
				"sustainab", "waste", "hydrogen", "water treatment", "water supply", "carbon", "nuclear",
				"heat pump", "heating", "petroleum", "oil and gas", "natural gas", "power plant",
				"circular economy", "charging station", "emissions", "co2", "gas industry"));
		PATTERNS.put(Sector.FOOD_AGRICULTURE, anyOf(
				"food", "agricult", "agri", "agro", "farm", "restaurant", "caf[eé]", "beverage", "drink", "brew",
				"beer", "wine", "coffee", "baker", "catering", "meat", "grocer", "distill", "alcohol", "spirits",
				"chocolate", "confection", "dairy", "gastronom", "tea\\b", "vegan", "fishing", "aquaculture",
				"horticultur", "forestry", "lumber", "gin\\b", "whisk", "cuisine", "pizza", "culinary"));
		PATTERNS.put(Sector.MOBILITY_SPACE, anyOf(
				"automotive", "automobile", "car\\b", "cars\\b", "carsharing", "motor vehicle", "electric vehicle",
				"transport", "logistic", "mobility", "aerospace", "spaceflight", "spacecraft", "space industry",
				"space technology", "space company", "aviation", "airline", "aircraft", "satellite", "rail",
				"bicycle", "bike", "scooter", "shipping", "freight", "delivery", "courier", "motorcycle", "rocket",
				"shipbuilding", "maritime", "boat", "yacht", "parking", "taxi", "truck", "supply chain",
				"warehous", "bus operator", "train operat", "moving company", "vehicle rental",
				"autonomous driving"));
		PATTERNS.put(Sector.PROPERTY_CONSTRUCTION, anyOf(
				"real estate", "real-estate", "property manag", "property dev", "property tech", "construction",
				"building material", "building industry", "architect", "housing", "proptech", "interior design",
				"facility manag", "renovation", "plumb", "roofing", "home improvement", "coworking", "carpent",
				"flooring", "civil engineering", "scaffold", "self storage", "real property", "building services"));
		PATTERNS.put(Sector.EDUCATION, anyOf(
				"educat", "e-learning", "edtech", "learning platform", "online learning", "training", "tutor",
				"language learning", "teaching", "course\\b", "courses\\b", "school", "coaching", "student",
				"professional development", "leadership development"));
		PATTERNS.put(Sector.TRAVEL_LEISURE, anyOf(
				"travel", "touris", "tour operator", "hospitality", "hotel", "accommodation", "leisure",
				"nightlife", "sport", "recreation", "vacation", "holiday", "outdoor", "amusement", "escape room",
				"ticket", "gambling", "betting", "casino", "camping", "nightclub"));
		PATTERNS.put(Sector.BUSINESS_SERVICES, anyOf(
				"consult", "advisory", "recruit", "executive search", "human resource", "legal", "law\\b",
				"business service", "business support", "business management", "outsourc", "staffing",
				"professional service", "employment", "translation", "security service", "private security",
				"accounting", "accountan", "customer service", "cleaning", "auditing", "temporary work",
				"startup accelerator", "business incubator", "notary", "regulatory compliance", "tax advi",
				"payroll", "risk management", "project management", "talent management", "staff augmentation",
				"call center", "procurement"));
	}

	private SectorClassifier() {
	}

	static Set<Sector> classify(String industries, String description) {
		Set<Sector> sectors = findSectors(industries);
		if (sectors.isEmpty()) {
			sectors = findSectors(description);
		}
		return sectors.isEmpty() ? EnumSet.of(Sector.OTHER) : sectors;
	}

	private static Set<Sector> findSectors(String text) {
		Set<Sector> sectors = EnumSet.noneOf(Sector.class);
		if (text != null) {
			PATTERNS.forEach((sector, pattern) -> {
				if (pattern.matcher(text).find()) {
					sectors.add(sector);
				}
			});
		}
		return sectors;
	}

	private static Pattern anyOf(String... wordStarts) {
		return Pattern.compile("\\b(?:" + String.join("|", wordStarts) + ")",
				Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
	}

}
