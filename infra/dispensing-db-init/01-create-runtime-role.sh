#!/bin/bash
# See infra/patient-db-init/01-create-runtime-role.sh for the full
# explanation: the bootstrap POSTGRES_USER can never lose SUPERUSER (Postgres
# rejects it outright), and superusers bypass RLS regardless of FORCE. So a
# separate, ordinary role is created here for Flyway/the app to connect as.
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    CREATE ROLE dispensing_runtime LOGIN PASSWORD '$POSTGRES_PASSWORD' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    GRANT ALL PRIVILEGES ON DATABASE $POSTGRES_DB TO dispensing_runtime;
    GRANT ALL ON SCHEMA public TO dispensing_runtime;
EOSQL
