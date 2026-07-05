#!/bin/bash
# Runs once on first container start (mounted into /docker-entrypoint-initdb.d).
# Postgres only lets you specify one database via POSTGRES_DB, but this platform is
# schema-per-service, so we create one database per microservice here.
#
# Kept as a duplicate of infra/docker/postgres-init/init-databases.sh (identical content)
# rather than referenced across directories, because Kustomize's configMapGenerator
# deliberately refuses to read files outside its own kustomization root (a path-traversal
# safeguard) - two small, independently-lifecycled copies is simpler than fighting that.
set -e

for db in userdb claimdb documentdb aidb notificationdb auditdb; do
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    SELECT 'CREATE DATABASE $db' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '$db')\gexec
EOSQL
done
