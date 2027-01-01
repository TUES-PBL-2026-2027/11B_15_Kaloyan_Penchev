CREATE TABLE cities (
    id           UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    wikidata_id  VARCHAR(20)   NOT NULL UNIQUE,
    name         VARCHAR(100)  NOT NULL,
    country_code CHAR(2)       NOT NULL,
    latitude     NUMERIC(8, 6) NOT NULL,
    longitude    NUMERIC(9, 6) NOT NULL
);

CREATE TABLE companies (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    wikidata_id       VARCHAR(20)  NOT NULL UNIQUE,
    domain            VARCHAR(253) NOT NULL,
    name              VARCHAR(160) NOT NULL,
    short_description VARCHAR(300),
    website_url       VARCHAR(500) NOT NULL,
    logo_url          VARCHAR(500),
    linkedin_url      VARCHAR(500),
    founded_year      SMALLINT,
    country_code      CHAR(2)      NOT NULL,
    city_id           UUID         REFERENCES cities (id) ON DELETE SET NULL,
    is_hidden         BOOLEAN      NOT NULL DEFAULT FALSE,
    is_locked         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_companies_country ON companies (country_code);
CREATE INDEX idx_companies_city ON companies (city_id);
CREATE INDEX idx_companies_created_at ON companies (created_at);
-- Supports searching by the start of a name, ignoring upper and lower case
CREATE INDEX idx_companies_name ON companies (LOWER(name) text_pattern_ops);

CREATE TABLE company_sectors (
    company_id UUID        NOT NULL REFERENCES companies (id) ON DELETE CASCADE,
    sector     VARCHAR(32) NOT NULL,
    PRIMARY KEY (company_id, sector)
);

CREATE INDEX idx_company_sectors_sector ON company_sectors (sector);
