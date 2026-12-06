#!/bin/sh
set -eu

backup=${1:?Pass a PostgreSQL backup made by deploy/backup.sh}
test -s "$backup"
database="backend_restore_$(date -u +%Y%m%d%H%M%S)_$$"

docker compose exec -T db createdb -U postgres --template=template0 "$database"
trap 'docker compose exec -T db dropdb -U postgres --if-exists "$database"' EXIT
docker compose exec -T db pg_restore -U postgres --exit-on-error --single-transaction -d "$database" < "$backup"
docker compose exec -T db psql -U postgres -v ON_ERROR_STOP=1 -d "$database" <<'SQL'
SELECT count(*) AS customers FROM customers;
SELECT count(*) AS invoices FROM invoices;
SELECT count(*) AS payments FROM payments;
SQL
