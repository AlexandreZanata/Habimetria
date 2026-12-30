# Drive Export — One-Way Copy to the User's Google Drive

Behavior: [Google Drive](../02-product/google_drive.md). Code: `vault.drive` in
`app/shared`, its platform adapters in `app/composeApp`. Facts below were read in
Google's documentation in December 2026.

## Authority and trust

- The phone stays the authority. Nothing is read back into local rows, and a
  Drive copy never changes an Inspection, a Manifest, a Report or a receipt.
- `queued | uploading | confirmed | failed` keep meaning server sync with
  Habimetria. The Drive has its own words and its own state.
- A file counts as saved only when Drive returns the expected ID, the same
  size and the same SHA-256 (MD5 when Drive does not inform SHA-256). The local
  PDF and originals are verified against their stored digests before sending.
- There is no hosted component: phone and Google talk directly over HTTPS.

## Permission

- Scope `https://www.googleapis.com/auth/drive.file`: only files created by
  this app. It is non-sensitive, so it needs no security assessment.
- Android asks through `AuthorizationClient` of Google Identity Services. The
  OAuth client is matched by application id and signing SHA-1: no client ID,
  secret or key exists in the code or in the repository.
- The initial connection checks the token returned by consent with
  `about.get`. It requires Google's [Drive user permission ID](https://developers.google.com/workspace/drive/api/reference/rest/v3/User).
  The email is optional. A failed lookup leaves the previous queue untouched.
- Each run requests an access token silently, keeps it only in memory and
  never logs it. A 401 during delivery discards the token and asks once more.
  A second refusal requires a new connection.
- Every new token must match the stored permission ID before any Report data
  leaves the phone. This also applies after a crash between a credential
  change and a state write. An older queue without an ID can adopt one only
  when Google confirms the same known email.
- Switching accounts clears earlier Drive IDs and links. Pending Reports stay
  stopped across restarts and reconnects until the user explicitly retries
  each one. Disconnect and full erase cancel outstanding consent requests
  and wait for their cleanup. Late answers cannot restore the connection.
- That the permission stopped working is stored with the state, and only a
  sending finds it out.
- Android never requests a refresh token. `Desconectar` revokes the grant: by
  account when Google informed the e-mail, by token when it did not. Without the
  e-mail only a revoked token counts as told: Google asking for the person may
  only mean that the phone has more than one account.
- Google forbids using the Drive API to back up app content without written
  consent. Every upload therefore starts with the user's tap on one Report.

## Ports

`DriveExport` is what the interface sees. `DriveAccess` (permission) and
`DriveSchedule` (run later) are the two platform ports.

## State

`vault/drive/state.json`, written whole and replaced atomically, outside the
database: account, options, folder and file IDs with what was confirmed, and
one entry per Report. Names and digests are rebuilt from the frozen Manifest on
each run. It holds no token and no upload address. An unreadable file means "not
connected"; files in the Drive are not affected. The full erase removes it with
the rest of `vault/`.

## Sending

1. A tap adds the Report to the queue with its contents and asks the platform
   for a run.
2. Drive IDs come from `files.generateIds` and are stored before the first
   attempt. Repeating a create with the same ID never makes a duplicate: `409`
   is answered by reading the file and comparing its digest.
3. Folders are created before files and found again by stored ID. A folder in
   the trash or gone gets a new ID; an item inside it is sent again. A file
   saved by an earlier tap is checked again by ID, size and digest. It is sent
   again when gone, trashed or changed. Missing verification metadata waits
   for another run.
4. Every file uses a resumable session. An interrupted one restarts from the
   first byte with the same ID: files are small and this needs no extra state.
5. Progress is saved after each file, so a run may stop at any point.

One run at a time per process. `403` is decided by its reason, not by its
number: full storage, rate limit, company policy and missing scope are
different situations. Rate limits and `5xx` wait with exponential backoff.

## Android

- `DriveUploadJob` is a plain `JobScheduler` job with a network condition (any,
  or unmetered) and exponential retry, kept across restarts of the phone. No
  foreground service, no notification permission and no extra library. A long
  set of photos continues in the next run.
- The build needs `INTERNET`, `ACCESS_NETWORK_STATE` and
  `RECEIVE_BOOT_COMPLETED`, all granted at install. Cleartext stays forbidden.
- Forcing the app to stop erases its job but not the queue. Opening the app
  asks for a run again while something waits.
- Requests go through the platform HTTPS stack (`ktor-client-android`).
- `vault.googleDrive=false` builds without the feature. Phones without Google
  services hide it.
- The [optional account](google_sign_in.md) shares only the HTTPS stack. Leaving it
  never revokes anything at Google, which would end this permission too.

## iOS

- A [configured iOS client](../../store/google_drive_setup.md#ios) enables
  [Google consent](../../app/composeApp/src/iosMain/kotlin/vault/google/README.md).
  The system sheet requests only `drive.file`, independently from account entry,
  using an authorization code with PKCE. No Google client secret is used.
- The refresh token is provisional until the current request has a confirmed
  Drive identity. Store it and the permission ID together in a device-only
  Keychain item, available after first unlock. A failed queue write restores
  the previous credential. A new installation purges it before use. Disconnect
  deletes it locally even offline. If a crash left a different permission ID
  in the queue, do not revoke the other account's grant. Account sign-out
  and deletion leave the Drive connection alone.
- [iOS background delivery](../../app/iosApp/Background/README.md) uses
  `BGProcessingTaskRequest`. iOS chooses whether and when to run it.
  Foreground activation inspects the queue again and retries with backoff.
  `NWPathMonitor` requires Wi-Fi without an expensive path when requested.
  URLSession also disallows expensive and cellular paths for these uploads.
- An interrupted run resumes from shared per-file progress. Only a tap may
  request consent. Background renewal never opens the browser.

## Owner setup

Google Cloud projects, OAuth clients, brand verification and the public pages
are in [store/google_drive_setup.md](../../store/google_drive_setup.md). Without
them, connecting fails with a message that says this version is not enabled.
