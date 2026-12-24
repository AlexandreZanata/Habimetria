# Account Service on the Owner's Machine

Puts the [account service](../../docs/04-backend/account_service.md) on a machine with
k3s and Caddy that already serves other sites. That document says what the service
is, its variables and what to do after a restore; this folder is one way to run it.

```sh
export GOOGLE_SIGN_IN_CLIENT_ID=…          # Web client of the production project
BACKUP_CERT=… infra/account/server.sh publish HOST   # the certificate only the first time
infra/account/server.sh status HOST
infra/account/server.sh back HOST          # the version before
infra/account/server.sh stop HOST          # nobody enters; data and care stay
```

`HOST` is a name of `~/.ssh/config`. No name, address or key of the machine belongs in
this public repository.

## Files

| File | What it is |
|---|---|
| `service.yaml` | Namespace, database, API and who may talk to whom |
| `server.sh` | Builds the last commit, sends the image, applies and checks |
| `care.sh` | Copy of the database, list of deleted accounts, unused accounts |
| `habimetria-account@.service`, `*.timer` | When the machine runs `care.sh` |

The proxy is the [site file](../../store/site/habimetria.caddy): it passes only
`/api/v1/` to `127.0.0.1:30260` and overwrites `X-Real-IP`.

## What holds

- The API listens only on the loopback of the machine; `publish` refuses a k3s that
  opens node ports to everybody. No other workload of the cluster reaches it.
- The passwords of the database are made on the machine and never leave it.
- The volume is a folder with `Retain`: removing the namespace does not erase it.
- Containers run without root, without privileges and with a read-only disk.

## Care

| Timer | When | What |
|---|---|---|
| `backup` | Every day | `pg_dump`, closed with the owner's certificate, in `/var/backups/habimetria-account`. Copies end after 29 days |
| `deleted` | Every hour | Adds to `/var/lib/habimetria-account/deleted.txt`, which never shrinks |
| `unused` | Every day | Ends accounts nobody used for 24 months, and access records older than six |

The certificate and its private key are made once, away from the machine:

```sh
openssl req -x509 -newkey rsa:3072 -sha256 -days 3650 -nodes \
  -subj "/CN=Habimetria account copies" -keyout account-backup.key -out account-backup.crt
```

Without the private key no copy opens. Keep it, and a second copy of it, away from
the machine. To open one:

```sh
openssl cms -decrypt -binary -inform DER -in FILE.dump.cms \
  -inkey account-backup.key -recip account-backup.crt -out FILE.dump
```

## Known limits

- The copies stay on the same disk as the database. Losing the machine loses both;
  people would enter again and get a new account.
- A failed care task appears in `server.sh status` and in the journal. Nobody is
  called: look at it at least once a week.
