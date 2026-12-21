-- IF NOT EXISTS: the postgis/postgis Docker image already enables the extension in its default
-- database, a plain PostgreSQL server does not. The migration has to work on both.
CREATE EXTENSION IF NOT EXISTS postgis;
