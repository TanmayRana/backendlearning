# Single-host production deployment

Nginx terminates HTTPS and balances requests across two Spring Boot replicas. The replicas share PostgreSQL and Redis. Docker publishes only the Nginx HTTPS port. A failure of the host, Nginx, or the PostgreSQL volume still affects the whole deployment.

## Configure the host

Use a Linux host with Docker Engine and Compose v2. Point the domain at the host, allow HTTPS on the firewall, and put the matching trusted certificate chain and private key in `deploy/tls/fullchain.pem` and `deploy/tls/privkey.pem`. Reload Nginx after certificate renewal with `docker compose exec nginx nginx -s reload`.

Copy `.env.example` to `.env` and set the issuer URL and audience from your OIDC provider. Issue signed JWT access tokens with `backend.read` for reads and `backend.write` for writes. Grant both scopes to clients that need both. These scopes apply across the deployment's records. Use this access model for trusted clients of a single organization.

Generate the initial secrets on the target host:

```sh
install -d -m 0700 deploy/secrets
for secret in postgres_password db_app_password db_migration_password redis_password; do
  if [ ! -e "deploy/secrets/$secret" ]; then
    openssl rand -hex 32 | tr -d '\n' > "deploy/secrets/$secret"
    chmod 0444 "deploy/secrets/$secret"
  fi
done
```

Directory permissions protect the secret files on the host. Compose mounts each file only in the services that use it, and file permissions allow the non-root service users to read their mounts. PostgreSQL reads these files to create the database administrator, migration role, and application role when the volume is initialized. Change passwords in PostgreSQL as part of a later rotation before recreating the affected containers.

## Start and verify

```sh
docker compose config --quiet
docker compose up -d --build --wait
docker compose ps
docker compose exec nginx nginx -t
```

For authenticated requests, put a staging token in the `TOKEN` shell variable. The unauthenticated request should return 401, and the authenticated read should return 200.

```sh
curl -o /dev/null -s -w '%{http_code}\n' https://api.example.com/api/v1/products/1
curl -o /dev/null -s -w '%{http_code}\n' \
  -H "Authorization: Bearer $TOKEN" https://api.example.com/api/v1/products
docker compose logs --tail=30 nginx
```

Repeat the authenticated list request and check the Nginx logs for two different `upstream` addresses. In staging, keep sending requests while removing one app container, then run `docker compose up -d --no-deps --wait app` to recreate it. Confirm the surviving replica serves traffic and the replacement's address appears in the logs. Nginx uses Docker DNS and passive upstream failure handling. Compose health checks gate startup, and Nginx retries eligible requests on upstream connection failures and selected gateway errors. Keep retries disabled for requests already sent to the backend when replay could duplicate a write.

For payment creation, send a client-generated UUID in `Idempotency-Key` and reuse it for retries of the same invoice and request. A replay returns the existing payment, including any subsequent status change. Reusing the same key on the same invoice with different input returns 409. Clients that omit the header can still create payments.

## Backups and releases

Run `sh deploy/backup.sh` from the project root. Schedule it according to your acceptable data-loss window and copy the dumps off the Docker host. On a staging host running the stack, run `sh deploy/check-restore.sh backups/<file>.dump` to restore to a temporary database, query core tables, and remove the temporary database. Protect dumps as production data.

Monitor HTTPS availability, request error rates and latency, application container health, and PostgreSQL disk usage and connection counts. When increasing the replica count, budget up to ten application database connections per replica plus migration and maintenance connections.

For releases, publish an immutable app image tag or digest and set `APP_IMAGE` to that reference. Take a backup before changing the image. Keep the previous image reference for rollback and verify that the previous app can run with the new schema. Compose recreations can interrupt traffic during a deployment. Verify releases and rollback on staging before changing the production host.

Fresh production databases get schema migrations without demo rows. Flyway validates the original seed migration on databases that already ran it. Existing demo records require an explicit cleanup or a separate clean production database. The initialization script runs only on a new PostgreSQL volume. To adopt an existing database, first provision the application and migration roles and review ownership and grants in staging.

The previous base configuration contained a database credential. Treat it as exposed and rotate it at the database provider.
