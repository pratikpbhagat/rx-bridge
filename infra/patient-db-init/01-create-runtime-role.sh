#!/bin/bash
# The official postgres image makes POSTGRES_USER a SUPERUSER at initdb time,
# and Postgres refuses to let the bootstrap role strip its own SUPERUSER bit
# ("The bootstrap user must have the SUPERUSER attribute"). Superusers
# unconditionally bypass Row-Level Security — FORCE ROW LEVEL SECURITY has no
# effect on them — which would silently defeat every policy in
# V2__row_level_security.sql. So instead: create a genuinely separate,
# ordinary role here, and have Flyway/the app connect as *that* role (never
# as the bootstrap superuser). Since this role creates every table itself,
# it's the owner too, which is what FORCE ROW LEVEL SECURITY requires.
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    CREATE ROLE patient_runtime LOGIN PASSWORD '$POSTGRES_PASSWORD' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    GRANT ALL PRIVILEGES ON DATABASE $POSTGRES_DB TO patient_runtime;
    GRANT ALL ON SCHEMA public TO patient_runtime;
EOSQL
