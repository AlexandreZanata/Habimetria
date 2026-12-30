# Android and iOS compatibility contract

The reference is the shipping [journey](../02-product/capture-flow.md),
[concluded Inspection](../02-product/concluded_inspection.md) and
[navigation](../02-product/local_navigation_ux.md). One implementation in
`commonMain` owns screens, routes, validation, database, transactions and
export formats. The [iOS host](../../app/iosApp/README.md) compiles them
to ARM64 with Kotlin/Native. Swift and Kotlin iOS adapters call Apple APIs.

## User-visible contract

| Capability | Shared invariant | Native boundary on iPhone and iPad |
|---|---|---|
| Startup and theme | First launch and full erase start light. Preserve any explicit appearance. | Marfim launch screen, UIKit style follows selection. System removes the override. |
| Navigation | Same three destinations, four steps, action labels and Back rules | Scene and safe areas, keyboard, edge swipe, compact bar or wide rail |
| Property, Tenancy, Inspection | Same drafts, technical, entry, exit, archive, cover, removal, Occurrence and comparison rules | Photos grants access only to a chosen cover |
| Capture | User-named Rooms, category coverage, optional notes and Findings. Commit before showing local success. | AVFoundation viewfinder, focus, flash, retry, private pending JPEG and optional foreground Core Location |
| Review and seal | Shared eligibility, professional declarations, ART/RRT and terminal SEALED state | Files picker, available space, Keychain and Secure Enclave when available |
| PDF and history | Same immutable snapshot, plan, fonts, page roles, QR, budget, additional versions and retry behavior | Core Text and UIKit draw on-device. Quick Look opens named copies. |
| Share and verify | Same PDF, ZIP, signed receipt, Share statements, verification and issuer labels | Activity sheet anchored on iPad, bounded file copy and cleanup |
| Settings | Same profile, presets, problems, help, privacy, licenses and erase semantics | Local private files excluded from backup. Signing key survives data erase. |
| Optional account | No sign-in on the local path. Same devices, logout, revocation and deletion API. | System browser, nonce, PKCE, isolated Keychain session and iOS device identity |
| Google Drive | Same explicit consent, account check, Wi-Fi option, durable queue, retry and cancellation | URLSession, network path monitoring, foreground retry and discretionary background processing |

Google options appear only in [configured builds](../../app/iosApp/README.md#optional-google-setup).
A person may select different Google Accounts for the two functions.
iOS controls background execution. Neither a request nor elapsed time
proves a successful transfer.

## Bytes and state

- Both platforms use [the same migrations](local-store.md), schema and
  repository guards. A path to a sandbox is never an interchange identifier.
  A ZIP is for verification. Importing it does not restore editable rows.
- Preserve original bytes and their hashes. Generate only derivatives for
  display and [print](local_pdf_contract.md). A new drawing gets a new Report
  ID. Across platforms compare the meaning of the plan, not binary equality
  of two newly rendered PDFs. A transferred READY PDF must match byte for byte.
- Preserve the existing Manifest and receipt encodings. The public installation
  key is an uncompressed 65-byte P-256 point. Signatures are 64-byte R || S.
  Convert Apple's X9.62 DER at the Security boundary. Compare against the public
  JVM vector in `SealSignerTest`. Never export a private key.
- Verify the declaration and its signed index against the precise Report and
  Manifest hashes. Unknown issuer, device time and absent revocation evidence
  retain their separate meanings. See [authorship](report_authorship_contract.md).
- [Account](../03-architecture/google_sign_in.md) and
  [Drive](../03-architecture/drive_export.md) are the only optional network
  paths. Neither can mutate a SEALED Inspection or imply a server timestamp.

## Regression checks

`make verify-mobile` covers host structure, configuration combinations, JVM
and Android tests, iOS compilation and the Android debug build.
`make verify-ios-macos` links the framework, compiles Swift and checks the
simulator bundle. The macOS workflow also launches the simulator app on
iPhone and iPad and checks the rendered appearance with a fresh database
and saved preferences. `make build-ios-device` checks the unsigned device target.
None is approval of a real session.

Manual checks remain unverified until the owner records the device, build
and result. Use synthetic addresses and pictures.

1. Install on a dark iPhone and iPad. Confirm light first launch, both explicit
   themes, a live System change and relaunch. Check VoiceOver, 200% type,
   split view, keyboard, swipe Back, rotation and camera interruption.
2. Offline, create an entry, add Rooms, deny then allow location, take photos,
   rotate one, review, conclude, reopen, add a declaration and share. Check
   the visible status, cold recovery, PDF printing, QR and archive history.
3. Make an exit, compare and add an Occurrence. Exercise a technical Report
   with a PDF attachment, an A1 file and wrong password. Check erasure.
4. Transfer one ZIP in each direction. Verify original, altered and missing
   bytes on the other OS and in the independent Go verifier. Compare the
   issuer on an untrusted phone before and after explicit pinning.
5. With the OAuth clients configured, exercise two accounts, a network change,
   background expiration, offline retry, disconnect and account deletion.
   Check the [queue tests](../../app/iosApp/Background/README.md).
