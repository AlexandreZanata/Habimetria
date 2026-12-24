# Account Deletion

How an [optional account](../02-product/optional_account.md) ends and what stays.
Extends the [identity lifecycle](account_lifecycle.md) and follows the
[privacy contract](commercial_privacy.md).

## At once

One transaction, in the lock order of the other stores, does all of this or
nothing:

1. locks the User, which must hold an ordinary, not deleted account. When the
   person asks from the app, checks again that the session still holds it: a
   suspension or a sign-out that came first wins, with `401 session_ended`;
2. refuses with `409 hosted_data` if the User owns a hosted Property. Hosted
   deletion is slice C44; nothing half-deleted is ever reported as done;
3. removes the Google identity, every session, link, proof and message;
4. replaces the e-mail with `deleted-<user id>@deleted.invalid`, empties the name,
   closes the row and writes `deleted_at`;
5. writes the audit fact `account_deleted`.

A deleted User never becomes active again and staff do not see it in lists or
counts. The same Google Account may enter later and becomes a new User.

PostgreSQL keeps the former version of an erased row in its files until a `VACUUM`,
which the daily command runs. No query returns it, but a copy of the volume would
have it: copies are made only with `pg_dump`.

A suspended person cannot enter and asks by e-mail. Erasing, on request or after 24
months, ends the suspension too: the same Google Account may enter again as a new
User. Nothing is kept to recognize the person, because that is what was promised.
`find` shows `suspended`, so the operator knows it before erasing.

## What stays

| What | Why | How long |
|---|---|---|
| A row with a random id, the creation and the deletion instant, and audit facts that point to it | The audit is immutable. It has no name, e-mail or Google id | While the service exists |
| Access records: instant, IP address, random User id, kind of access | Brazilian law asks companies that offer internet applications to keep them (Marco Civil, art. 15; art. 7, X excepts them from deletion) | 6 months, then erased |
| Copies in the backups of the server | Recovery from a failure | Up to 30 days |

The privacy policy, the public page and the question in the app state this table in
plain words. Whether art. 15 applies to the publisher is a question for the
[legal review](../06-roadmap/commercial/store_compliance.md); until it is answered,
the records are kept.

Access records are written with each entry, renewal, sign-out and deletion, are
used for nothing else and are not shown to staff. Ending the session of another phone
is a sign-out too; repeating one that already ended writes nothing. The audit does
not repeat an entry, because it would keep its date after the record is erased.

The phone of a session that ended stays in the database until the 30 days of that
session are over, so that an old secret is still recognized, and is then erased.

## Other ways to ask

- The public page explains the way in the app and an e-mail to the privacy address,
  sent from the address of the account.
- The operator runs `account-delete find -email ADDRESS`, which lists id, creation,
  last access and state, confirms with the person, and runs
  `account-delete erase -id ID`. The stored e-mail may be an old one, so the e-mail
  alone never chooses the User. Staff and Users with hosted data are refused.
- `account-delete inactive -months 24` erases accounts nobody used for that long,
  and every row that passed its deadline. The operator schedules it once a day.
  Entering or renewing a session counts as use.
- `account-delete export -id ID` writes everything held of one person, for somebody
  who asks for the data and not for the deletion.

## After restoring a backup

`account-delete deleted` prints the ids and instants of the deleted Users. The operator
adds its output, at least every hour, to a list kept apart from the backups. The list
only grows: a restored database does not know the last deletions. After a restore,
`account-delete replay -file FILE` erases them again **before** the service is opened.
The file holds random ids and instants only.

## In the app

The app marks the saved session before asking. If the answer is lost, the next
**renewal** tells the truth. Only then the app says that the account was deleted:

| Answer to the renewal of a marked session | Meaning |
|---|---|
| `200` | The account exists; the deletion did not happen |
| `401 session_ended` | The account exists, but this session ended: enter again to delete |
| `401 authentication_required`, before the session's own deadline | The account was deleted |
| The same after that deadline | Nothing is known: enter again |

A `401` of any other route says only that the access ended. A renewal works once: when
the phone is locked before its answer is saved, the answer waits in memory.

The confirmation in the app is enough while the account holds only identity.
Before it holds a subscription or hosted data, deletion must ask Google again.
