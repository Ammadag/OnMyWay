#!/usr/bin/env bash
# Runs all migrations on a throwaway Postgres database and plays the scenario.
# Usage: PGHOST=localhost PGPORT=5432 PGUSER=postgres ./supabase/tests/run_local_test.sh
set -euo pipefail
cd "$(dirname "$0")"
DB=omw_migration_test
psql -v ON_ERROR_STOP=1 -q -c "drop database if exists $DB" -c "create database $DB"
psql -v ON_ERROR_STOP=1 -q -d "$DB" -f 00_supabase_stub.sql
for f in ../migrations/*.sql; do
  # PostGIS is replaced by the stand-in from the stub file.
  sed -e 's/^create extension if not exists postgis with schema extensions;//' \
      -e 's/extensions.geography(point, 4326)/extensions.geography/g' \
      -e 's/using gist (\(.*\))/(\1)/' "$f" | psql -v ON_ERROR_STOP=1 -q -d "$DB" -f - >/dev/null
  echo "applied $(basename "$f")"
done
psql -q -d "$DB" -f scenario.sql
for s in scenario_[0-9]*.sql; do psql -q -d "$DB" -f "$s"; done
psql -q -c "drop database $DB"
