#!/bin/sh
(
    set -eu

    APP_DB_PASSWORD="$(cat /run/secrets/db_app_password)"
    MIGRATION_DB_PASSWORD="$(cat /run/secrets/db_migration_password)"
    test -n "$APP_DB_PASSWORD"
    test -n "$MIGRATION_DB_PASSWORD"
    export APP_DB_PASSWORD MIGRATION_DB_PASSWORD

    psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set ON_ERROR_STOP=1 <<'SQL'
\getenv app_password APP_DB_PASSWORD
\getenv migration_password MIGRATION_DB_PASSWORD
BEGIN;
CREATE ROLE backend_app LOGIN PASSWORD :'app_password';
CREATE ROLE backend_migrator LOGIN PASSWORD :'migration_password';
REVOKE CONNECT, TEMPORARY ON DATABASE backend_learning FROM PUBLIC;
GRANT CONNECT ON DATABASE backend_learning TO backend_app, backend_migrator;
GRANT USAGE ON SCHEMA public TO backend_app;
GRANT USAGE, CREATE ON SCHEMA public TO backend_migrator;
ALTER DEFAULT PRIVILEGES FOR ROLE backend_migrator IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO backend_app;
ALTER DEFAULT PRIVILEGES FOR ROLE backend_migrator IN SCHEMA public
    GRANT USAGE, SELECT ON SEQUENCES TO backend_app;
COMMIT;
SQL
)
