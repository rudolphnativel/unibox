CREATE TABLE sent_messages (
    id           UUID         PRIMARY KEY,
    user_id      UUID         NOT NULL,
    account_id   UUID         NOT NULL REFERENCES mail_accounts (id) ON DELETE CASCADE,
    to_addresses TEXT         NOT NULL,
    cc_addresses TEXT,
    subject      VARCHAR(255) NOT NULL,
    sent_at      TIMESTAMPTZ  NOT NULL
);

CREATE INDEX ix_sent_messages_user_sent_at ON sent_messages (user_id, sent_at DESC);
