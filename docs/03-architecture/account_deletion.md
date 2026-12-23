# Account Deletion

How an [optional account](../02-product/optional_account.md) ends and what stays.
Extends the [identity lifecycle](account_lifecycle.md) and follows the
[privacy contract](commercial_privacy.md).

## At once

One transaction, in the lock order of the other stores, does all of this or
nothing:

1. locks the User, which must hold an ordinary, not deleted account;
2. refuses with `409 hosted_data` if the User owns a hosted Property. Hosted
   deletion is slice C44; nothing half-deleted is ever reported as done;
3. removes the Google identity, every session, link, proof and message;
4. replaces the e-mail with `deleted-<user id>@deleted.invalid`, empties the name,
   closes the row and writes `deleted_at`;
5. writes the audit fact `account_deleted`.

A deleted User never becomes active again and staff do not see it in lists or
counts. The same Google Account may enter later and becomes a new User.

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
used for nothing else and are not shown to staff.

## Other ways to ask

- The public page explains the way in the app and an e-mail to the privacy address,
  sent from the address of the account.
- The operator runs `account-delete find -email ADDRESS`, which lists id, creation,
  last access and state, confirms with the person, and runs
  `account-delete erase -id ID`. The stored e-mail may be an old one, so the e-mail
  alone never chooses the User. Staff and Users with hosted data are refused.
- `account-delete inactive -months 24` erases accounts nobody used for that long.
  The operator schedules it. Entering or renewing a session counts as use.

## After restoring a backup

`account-delete deleted` prints the ids and instants of the deleted Users. The operator
keeps its output apart from the backups, refreshed at least every hour. After a restore,
`account-delete replay -file FILE` erases them again **before** the service is opened.
The file holds random ids and instants only.

## In the app

The app marks the saved session before asking. If the answer is lost, the next
access tells the truth: a session that no longer exists means the account was
deleted, and the app says so instead of asking the person to enter again.

The confirmation in the app is enough while the account holds only identity.
Before it holds a subscription or hosted data, deletion must ask Google again.
