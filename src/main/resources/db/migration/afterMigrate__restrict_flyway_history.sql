DO $$
BEGIN
    IF current_user = 'backend_migrator' AND to_regrole('backend_app') IS NOT NULL THEN
        REVOKE ALL PRIVILEGES ON flyway_schema_history FROM backend_app;
    END IF;
END
$$;
