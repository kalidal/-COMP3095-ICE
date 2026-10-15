-- ============================================================================
-- Runs once, on the first start of postgres-order (only when the data volume
-- is empty). Executed as the POSTGRES_USER (admin) against POSTGRES_DB.
--
-- Creates the least-privilege application account used by order-service, so
-- the app never connects as the superuser.
--
-- To re-run after changing this file, the volume must be recreated:
--   docker compose rm -sf postgres-order
--   docker volume rm comp3095-f2026_postgres_order_data
-- ============================================================================

-- Must match SPRING_DATASOURCE_USERNAME / SPRING_DATASOURCE_PASSWORD in compose.yaml
CREATE ROLE order_user WITH LOGIN PASSWORD 'order_password';

-- Postgres 15+ no longer lets ordinary users CREATE in the public schema.
-- Making order_user the database owner also makes it owner of the public schema
-- (via pg_database_owner), so Flyway can create its history table and our tables.
ALTER DATABASE order_service OWNER TO order_user;
