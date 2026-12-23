# Account deletion by the operator

Contract: [account deletion](../../../docs/03-architecture/account_deletion.md).
Use with the service: [account service](../../../docs/04-backend/account_service.md).

```sh
account-delete find -email ADDRESS     # id, creation, last access and state
account-delete erase -id ID            # one ordinary account without hosted data
account-delete inactive -months 24     # accounts with Google nobody used
account-delete deleted                 # "id instant" of each deleted User
account-delete replay -file FILE       # erase them again after a restore
```

It needs `DATABASE_URL` and has no default for it. Only `find` prints data of a person: the operator
confirms with that person before `erase`, because the stored e-mail may be an old
one. No command prints a database error, a server name or a credential.

| Exit | Meaning |
|---|---|
| 0 | Done |
| 1 | It could not be done or stopped in the middle; run it again |
| 2 | Invalid options, nothing was tried |
| 3 | It ran, and at least one account was not found or not erased: team, hosted Properties or already deleted |

- `inactive` reads the last entry or renewal, which only an account with Google
  has. It also ends access records older than six months, which otherwise wait for
  the next access. Ids it keeps are printed for a decision.
- `deleted` prints an empty list when nobody was deleted, and `replay` refuses an
  empty or cut file. Write to a temporary file and rename it only after exit 0.
- `replay` reads the whole file first, brings an older copy to this version and
  keeps the first instant of each deletion. Repeating it is harmless.

## Files

- `run.go`: options, database and exit codes; `erase.go`: one account and the
  unused ones; `replay.go`: the list of deletions and its repetition.
- `run_test.go`, `replay_test.go`: each command as the operator runs it, over a real
  database.
