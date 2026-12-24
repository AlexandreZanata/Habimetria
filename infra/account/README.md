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
infra/account/server.sh start HOST         # the way back
```

`stop` takes the API away from its address and keeps it running, because the care and a
replay run inside it. `publish` opens it again too.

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
| `backup` | Every day | `pg_dump`, closed with the owner's certificate, in `/var/backups/habimetria-account`. Copies end after 29 days, also when the new one fails |
| `deleted` | Every hour | Adds to `/var/lib/habimetria-account/deleted.txt`, which never shrinks and refuses a cut line |
| `unused` | Every day | Ends accounts nobody used for 24 months, and every row past its deadline |

`python3 -m unittest infra/test/account_care_test.py` runs `care.sh` over a false machine.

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

## Restore

The steps of the [service](../../docs/04-backend/account_service.md), on this machine and
as root, with `FILE.dump` already open:

```sh
alias kube='k3s kubectl -n habimetria-account'
systemctl stop 'habimetria-account-*.timer'                 # after server.sh stop HOST
cp /var/lib/habimetria-account/deleted.txt /root/deleted.txt
kube scale deployment/api --replicas=0 && kube wait --for=delete pod -l app=api --timeout=60s
kube exec -i db-0 -- psql -U postgres -v ON_ERROR_STOP=1 <<'SQL'
ALTER DATABASE habimetria RENAME TO habimetria_before;
CREATE DATABASE habimetria OWNER habimetria;
REVOKE ALL ON DATABASE habimetria FROM PUBLIC;
SQL
kube exec -i db-0 -- pg_restore -U postgres --exit-on-error --single-transaction -d habimetria < FILE.dump
kube scale deployment/api --replicas=1 && kube rollout status deployment/api
kube exec -i deploy/api -- /account-delete replay -file /dev/stdin < /root/deleted.txt
```

After exit 0: `systemctl start` the three timers, `server.sh start HOST`, and drop
`habimetria_before`, which holds personal data, as soon as nobody needs it. The SQL,
`pg_restore` and `replay` were rehearsed with the image in Docker, not on k3s.

## Known limits

- The copies stay on the same disk as the database. Losing the machine loses both;
  people would enter again and get a new account.
- A failed care task appears in `server.sh status` and in the journal. Nobody is
  called: look at it at least once a week.
