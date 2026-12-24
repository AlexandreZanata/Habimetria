# Account Service

How to run the server with only the [optional account](../02-product/optional_account.md).
Contracts: [Google sign-in](../03-architecture/google_sign_in.md) and
[account deletion](../03-architecture/account_deletion.md). The hosted collection,
the panel and mail are not part of it. [infra/account](../../infra/account/README.md) runs
it on a machine with k3s.

## What it is

The same `/api` program with `API_SURFACE=account`, one PostgreSQL 18.6 database and a
reverse proxy that ends HTTPS. It opens no object storage, no panel and no mail.
These routes exist and every other path is `404` or `405`:

| Route | Use |
|---|---|
| GET `/healthz`, `/readyz`, `/api/v1/ping` | Operation, and the question of the app before a renewal |
| POST `/api/v1/account/sessions/google` | Entry |
| POST `/api/v1/account/sessions/refresh` | Renewal |
| GET `/api/v1/account/profile`, GET `/api/v1/account/sessions` | Own data and phones |
| DELETE `/api/v1/account/sessions/current` | Sign out |
| DELETE `/api/v1/account/sessions/{id}` | End the session of another phone |
| DELETE `/api/v1/account` | Delete the account |

## Variables

| Variable | Value |
|---|---|
| `API_SURFACE` | `account`. The default, `full`, is for development |
| `GOOGLE_SIGN_IN_CLIENT_ID` | Id of the **Web** client, ending in `.apps.googleusercontent.com`. It is public; there is no client secret |
| `TRUSTED_PROXY` | Address ranges of the proxy, separated by commas, for example `127.0.0.1/32` |
| `DATABASE_URL` | Own database and role, never the development password |
| `APP_ENV` | `production` |
| `PORT` | `8080` when unset |

`HMAC_KEY` and `S3_*` are not used. The process stops before it listens when the client
id is missing or malformed, `PANEL_ORIGIN` or an `ACCOUNT_MAIL_*` setting is present,
a range is invalid or holds every address, or the development password would reach
a database that is not on the same machine. The last rule also holds when `APP_ENV`
was forgotten, and refuses the default database of `infra/docker-compose.yml`: set
`POSTGRES_PASSWORD` to try this surface there.

## Proxy

- It overwrites `X-Real-IP` with the address it verified and never passes on the
  one a client sent. Only one value is accepted.
- `TRUSTED_PROXY` holds the address the server sees as peer. With a container that
  is the gateway of its network, not the loopback of the machine. Keep the range as
  small as possible, and the port of the server closed to everybody else.
- When `TRUSTED_PROXY` is empty the server logs a warning at the start: everybody
  behind the proxy counts as one source, which reaches the limit of 150 attempts in
  15 minutes and records the address of the proxy instead of the one of the person.
- It must not log request bodies or the `Authorization` header.

The server needs to reach `www.googleapis.com` over HTTPS to read Google's keys. While
it cannot and has no valid key in memory, entries answer `503`. Sessions that already
exist, sign-out and deletion do not depend on Google.

## Health

- `/healthz` answers `200` while the process runs and says `unreachable` when the
  database does not answer. The reason goes only to the log.
- `/readyz` answers `503` in that case. Use it for monitoring.

Migrations run at the start, before the server listens.

## Commands

`/account-delete` is in the same image and needs `DATABASE_URL`. Options, output
and exit codes: [its README](../../backend/cmd/account-delete/README.md).

| When | Command |
|---|---|
| A person asks by e-mail | `find -email ADDRESS`, confirm, then `erase -id ID` |
| Every day | `inactive -months 24`, which also ends access records older than six months |
| At least every hour | `deleted`, kept apart from the backups |
| After a restore | `replay -file FILE` |

Exit 3 of `inactive` means that some account needs a decision: hosted data or a team
role. Alert on every exit other than 0.

## Backups and restore

Backups hold e-mails and access records. Keep them encrypted and at most 30 days,
which is what the privacy policy says.

A failed `deleted` must never replace the last good list:

```sh
account-delete deleted > deleted.new && mv deleted.new deleted.txt
```

To restore:

1. stop the service, so that nobody enters a copy that still has deleted accounts;
2. restore the database;
3. run `account-delete replay -file deleted.txt`. It brings the copy to the version
   of the program and refuses an empty or cut file. When nobody was ever deleted the
   list is empty and there is nothing to replay;
4. start the service only after exit 0.

Deletions made after the last list was written are lost with the database, for at
most the interval between two lists. A session that ended after the copy was made
comes back with it until its own deadline. When the restore follows an intrusion, end
every session before opening:
`UPDATE account_device_sessions SET revoked_at=now(),revoke_reason='identity_changed' WHERE revoked_at IS NULL`.

## To stop offering the account

Close the route in the proxy or stop the service. Local work in the app continues. Keep
the database: deletions, the audit and the access records stay under their own terms.
Migration `0015` is not reversed.

## Checks

- `cmd/api/surface_account_test.go`: what each surface answers and opens;
- `internal/httpapi/account_router_test.go`: the exact inventory of the routes;
- `internal/config/account_surface_test.go`: every refusal of the variables;
- `cmd/account-delete/run_test.go` and `replay_test.go`: the commands.

Running it on a real server, the proxy, the backups and the first real entry are
operator steps, not proved by these tests.
