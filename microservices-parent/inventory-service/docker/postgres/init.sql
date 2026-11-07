-- ============================================================================
-- Runs once, on the first start of postgres-inventory (only when the data volume
-- is empty). Executed as the POSTGRES_USER (admin) against POSTGRES_DB.
--
-- Creates the least-privilege application account used by inventory-service, so
-- the app never connects as the superuser.
--
-- To re-run after changing this file, the volume must be recreated:
--   docker compose rm -sf postgres-inventory
--   docker volume rm comp3095-f2026_postgres_inventory_data
-- ============================================================================

\echo '=================================================='
\echo 'Running PostgreSQL initialization script for inventory-service...'
\echo '=================================================='

-- Must match SPRING_DATASOURCE_USERNAME / SPRING_DATASOURCE_PASSWORD in compose.yaml
CREATE ROLE inventory_user WITH LOGIN PASSWORD 'inventory_password';

-- Postgres 15+ no longer lets ordinary users CREATE in the public schema.
-- Making inventory_user the database owner also makes it owner of the public schema
-- (via pg_database_owner), so Flyway can create its history table and our tables.
ALTER DATABASE inventory_service OWNER TO inventory_user;

\echo '=================================================='
\echo 'PostgreSQL initialization script completed successfully.'
\echo '=================================================='