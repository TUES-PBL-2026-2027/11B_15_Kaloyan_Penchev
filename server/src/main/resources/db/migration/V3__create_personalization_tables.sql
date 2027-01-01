CREATE TABLE user_interests (
    user_id UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type    VARCHAR(10) NOT NULL,
    value   VARCHAR(32) NOT NULL,
    PRIMARY KEY (user_id, type, value)
);

CREATE INDEX idx_user_interests_type_value ON user_interests (type, value);

CREATE TABLE company_follows (
    user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    company_id  UUID        NOT NULL REFERENCES companies (id) ON DELETE CASCADE,
    followed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, company_id)
);

CREATE INDEX idx_company_follows_company ON company_follows (company_id);
