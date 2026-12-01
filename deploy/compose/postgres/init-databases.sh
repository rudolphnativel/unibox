#!/bin/sh
# Creates one database and one owner role per service, so that no service can read another one's tables.
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
  -v auth_password="$AUTH_DB_PASSWORD" \
  -v mail_password="$MAIL_DB_PASSWORD" <<'SQL'
CREATE ROLE auth_service LOGIN PASSWORD :'auth_password';
CREATE DATABASE unibox_auth OWNER auth_service;
REVOKE ALL ON DATABASE unibox_auth FROM PUBLIC;

CREATE ROLE mail_service LOGIN PASSWORD :'mail_password';
CREATE DATABASE unibox_mail OWNER mail_service;
REVOKE ALL ON DATABASE unibox_mail FROM PUBLIC;
SQL
