ALTER TABLE mail_accounts
    ADD COLUMN uid_validity BIGINT,
    ADD COLUMN last_uid     BIGINT NOT NULL DEFAULT 0;

CREATE TABLE inbox_messages (
    id            UUID         PRIMARY KEY,
    user_id       UUID         NOT NULL,
    account_id    UUID         NOT NULL REFERENCES mail_accounts (id) ON DELETE CASCADE,
    uid_validity  BIGINT       NOT NULL,
    uid           BIGINT       NOT NULL,
    from_address  VARCHAR(254),
    from_name     VARCHAR(200),
    to_addresses  TEXT,
    subject       VARCHAR(998),
    preview       VARCHAR(200),
    text_body     TEXT,
    html_body     TEXT,
    received_at   TIMESTAMPTZ  NOT NULL,
    seen          BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_inbox_messages_uid UNIQUE (account_id, uid_validity, uid)
);

CREATE INDEX ix_inbox_messages_user_received ON inbox_messages (user_id, received_at DESC);

-- Lock table used by ShedLock so that only one replica runs the scheduled synchronisation.
CREATE TABLE shedlock (
    name       VARCHAR(64)  PRIMARY KEY,
    lock_until TIMESTAMPTZ  NOT NULL,
    locked_at  TIMESTAMPTZ  NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
