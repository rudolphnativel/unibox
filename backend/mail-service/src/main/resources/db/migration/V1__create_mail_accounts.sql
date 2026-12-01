CREATE TABLE mail_accounts (
    id                 UUID         PRIMARY KEY,
    user_id            UUID         NOT NULL,
    label              VARCHAR(60)  NOT NULL,
    email_address      VARCHAR(254) NOT NULL,
    display_name       VARCHAR(100),
    provider           VARCHAR(20)  NOT NULL,
    smtp_host          VARCHAR(253) NOT NULL,
    smtp_port          INTEGER      NOT NULL,
    smtp_security      VARCHAR(10)  NOT NULL,
    imap_host          VARCHAR(253) NOT NULL,
    imap_port          INTEGER      NOT NULL,
    imap_security      VARCHAR(10)  NOT NULL,
    username           VARCHAR(254) NOT NULL,
    encrypted_password TEXT         NOT NULL,
    last_sync_at       TIMESTAMPTZ,
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_mail_accounts_user_email UNIQUE (user_id, email_address)
);

CREATE INDEX ix_mail_accounts_user ON mail_accounts (user_id);
