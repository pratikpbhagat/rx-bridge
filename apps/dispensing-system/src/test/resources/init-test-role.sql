-- Same reasoning as infra/dispensing-db-init/01-create-runtime-role.sh:
-- the container's bootstrap user is a superuser and can't strip its own
-- SUPERUSER bit, and superusers bypass RLS regardless of FORCE. Tests must
-- run as this separate, ordinary role to actually exercise RLS.
CREATE ROLE dispensing_test_runtime LOGIN PASSWORD 'dispensing_pw' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
GRANT ALL PRIVILEGES ON DATABASE dispensing_db_test TO dispensing_test_runtime;
GRANT ALL ON SCHEMA public TO dispensing_test_runtime;
