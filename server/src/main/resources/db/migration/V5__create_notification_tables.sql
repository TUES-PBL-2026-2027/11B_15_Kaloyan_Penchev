CREATE TABLE email_notifications (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_user_id UUID         REFERENCES users (id) ON DELETE SET NULL,
    recipient_email   VARCHAR(254) NOT NULL,
    type              VARCHAR(32)  NOT NULL,
    dedup_key         VARCHAR(255) NOT NULL UNIQUE,
    status            VARCHAR(12)  NOT NULL DEFAULT 'PENDING',
    attempt_count     INTEGER      NOT NULL DEFAULT 0,
    scheduled_at      TIMESTAMPTZ  NOT NULL,
    sent_at           TIMESTAMPTZ,
    last_error        VARCHAR(500),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_email_notifications_status_scheduled ON email_notifications (status, scheduled_at);
