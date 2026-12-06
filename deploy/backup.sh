#!/bin/sh
set -eu
umask 077

mkdir -p backups
backup="backups/backend-learning-$(date -u +%Y%m%dT%H%M%SZ).dump"
temporary="$(mktemp "${backup}.XXXXXX")"
trap 'rm -f "$temporary"' EXIT
docker compose exec -T db pg_dump -U postgres -d backend_learning -Fc > "$temporary"
test -s "$temporary"
mv "$temporary" "$backup"
printf '%s\n' "$backup"
