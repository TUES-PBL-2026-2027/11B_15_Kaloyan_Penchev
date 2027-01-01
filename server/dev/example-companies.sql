-- Made-up companies for trying the API before the real import exists.
-- Loading the file again replaces them. To only remove them, run the two DELETE lines.
BEGIN;

DELETE FROM companies WHERE wikidata_id LIKE 'example-%';
DELETE FROM cities WHERE wikidata_id LIKE 'example-%';

INSERT INTO cities (wikidata_id, name, country_code, latitude, longitude) VALUES
    ('example-berlin', 'Berlin', 'DE', 52.520000, 13.405000),
    ('example-paris',  'Paris',  'FR', 48.856600, 2.352200),
    ('example-sofia',  'Sofia',  'BG', 42.697700, 23.321900),
    ('example-london', 'London', 'GB', 51.507400, -0.127800);

INSERT INTO companies (wikidata_id, domain, name, short_description, website_url, founded_year, country_code, city_id, is_hidden)
SELECT 'example-' || v.key, v.key || '.example.com', v.name, v.description, 'https://' || v.key || '.example.com',
       v.year, v.country, c.id, v.hidden
FROM (VALUES
    ('lumipay',   'Lumipay',         'Payments for small online shops',          2021, 'DE', 'berlin', FALSE),
    ('brightbot', 'Brightbot',       'AI assistant for customer support',        2024, 'DE', 'berlin', FALSE),
    ('verdagrid', 'Verdagrid',       'Software that balances solar energy',      2019, 'FR', 'paris',  FALSE),
    ('medinova',  'Medinova Labs',   'Faster blood tests for clinics',           2018, 'FR', 'paris',  FALSE),
    ('learnly',   'Learnly',         'Personal study plans for students',        2022, 'BG', 'sofia',  FALSE),
    ('robohaul',  'Robohaul',        'Delivery robots for warehouses',           2020, 'BG', 'sofia',  FALSE),
    ('shieldly',  'Shieldly',        'Protects companies from phishing',         2023, 'GB', 'london', FALSE),
    ('farmwise',  'Farmwise Europe', 'Soil sensors for farmers',                 2017, 'GB', 'london', FALSE),
    ('tripnest',  'Tripnest',        'Group travel planning. Its city is unknown', 2025, 'ES', NULL,   FALSE),
    ('hiddenco',  'Hidden Example',  'Must not appear anywhere',                 2026, 'DE', 'berlin', TRUE)
) AS v (key, name, description, year, country, city, hidden)
LEFT JOIN cities c ON c.wikidata_id = 'example-' || v.city;

INSERT INTO company_sectors (company_id, sector)
SELECT c.id, v.sector
FROM (VALUES
    ('lumipay', 'FINTECH'), ('lumipay', 'COMMERCE_RETAIL'), ('brightbot', 'AI'), ('brightbot', 'SOFTWARE_DATA'),
    ('verdagrid', 'CLIMATE_ENERGY'), ('medinova', 'HEALTH_BIOTECH'), ('learnly', 'EDUCATION'), ('learnly', 'AI'),
    ('robohaul', 'HARDWARE_ROBOTICS'), ('shieldly', 'CYBERSECURITY'), ('farmwise', 'FOOD_AGRICULTURE'),
    ('tripnest', 'TRAVEL_LEISURE'), ('hiddenco', 'AI')
) AS v (key, sector)
JOIN companies c ON c.wikidata_id = 'example-' || v.key;

COMMIT;
