# Local Usability — Acceptance Gates

Status: automated subset executed on Linux per run (evidence in the
[acceptance report](acceptance-report.md)); device, window-matrix and
five-user scenarios are unexecuted. Unexecuted scenarios stay unverified.
Scope: [U01–U12](local_usability_plan.md), supplementing the
[existing local acceptance matrix](local_validation_acceptance.md).

## Navigation and comprehension

1. From any Room, Review or report-data screen, `Sair` returns to `Vistorias`
   in one tap; `Continuar` on the card returns to the same step without lost
   notes, photos or Room progress.
2. Switch the three destinations 50 times; no duplicate-root stack growth.
   Re-selecting a destination opens its root. Back follows the table in
   [local navigation](../02-product/local_navigation_ux.md) without replaying
   the switch sequence.
3. Rotate, resize, change theme, force-stop and restart in every step.
   Restore stable IDs and current states, never stale edit routes; typed
   text, open dialogs and list position survive.
4. During photo saving, sealing and PDF generation, attempt rapid taps and
   leave the screen. Preserve committed state; no duplicate writes and no
   unexpected navigation after late completion. Native share and camera
   cancellation is safe.
5. Every concluded entry offers its exit from the card, the Property page and
   the concluded page. An exit without an entry on this device can be made
   and says that there is nothing to compare.
6. Read errors are visible and retryable, never shown as an empty list.

## Property removal and integrity

1. Delete an empty unlinked Property; cancel first, then confirm. Relaunch:
   deletion persists and unrelated Properties/progress remain unchanged.
2. Add a Tenancy between dialog open and confirm: permanent delete is
   rejected by transactional eligibility, preserving all related data.
3. Archive a Property with DRAFT and SEALED Inspections, Findings, Report,
   Occurrence, comparison and optional mirror references. It leaves active
   pickers while remaining discoverable through archived history.
4. Restore after process death: original IDs, drafts, originals, finalized
   Reports and links remain identical. Resume an archived draft; require
   restoration before creating another Inspection.
5. Inject write failure, double taps and interruption after DB commit but
   before navigation refresh. No false success, dangling restored routes
   or file cleanup. Verify migration from v13 preserves all legacy rows.
6. Compare Manifest/Report/original hashes and independently verify a
   sealed package before/after archive/restore. SEALED remains terminal.

## Appearance, accessibility and windows

- Light mode: inspect every destination, header, bar/rail, card, dialog,
  sheet, focus/error state and keyboard transition. White/green is the
  default light palette; no beige/yellow surface overlays remain.
- Dark mode: baseline comparison confirms independent role definitions.
- Verify normal text at 4.5:1 and required non-text indicators at 3:1.
  Check selection by label/shape/semantics, not green alone.
- At default and 200% font scale, every action is readable/reachable,
  contextual titles retain usable Property identification and forms scroll.
- Check all targets at 48 dp or larger; label icons/menus, announce
  save/removal/error results and preserve sensible dialog focus return.
- Execute TalkBack and VoiceOver journeys; selected destinations are
  announced, headings/order are logical and there are no duplicate labels.
- Compact phone, medium/expanded tablet/foldable, portrait/landscape,
  split-screen, cutout, gesture/three-button navigation and keyboard open:
  no double insets, overlaps, hidden actions or lost input.

## Local performance and independence

Use synthetic fixtures with 100 Properties, 200 Inspections and one
100-photo Inspection. Record release-build results on two mid-range
devices, identifying OS, hardware, build and warm/cold conditions.

- Preserve existing budgets: cold start <1.5 s, shutter-to-preview <300 ms,
  capture-to-durable-queue <100 ms, 60 fps thumbnail grids and 100-photo
  PDF <10 s. Record APK/AAB size against the established 15 MB budget.
- New target: warm destination switch to usable cached content p95 <200 ms
  across at least 50 switches. Measure complete UI response, not click dispatch.
- Lists use bounded queries/lazy rendering and thumbnails; navigation
  never decodes full originals, computes hashes or runs filesystem I/O on
  the UI thread. Storage failures show actionable errors.
- Run with API stopped and app HTTP blocked: create/resume/capture/review/
  seal/PDF/share/verify, archive/restore and empty deletion all operate locally.
  Airplane mode alone does not establish zero app network requests.

## Usability and release evidence

Run the [usability sessions](usability_sessions.md) with first-time users from
both audiences, without coaching. Its targets apply here: at least four of
five unaided completions per task and group, and zero lost data or unintended
deletions. This small qualitative gate identifies problems; it is not a
population claim.

Attach commit/build, test logs, measured contrast/performance, screenshots,
screen-reader recordings and independent verification output to the release
report. `make verify` checks Go only; mobile code needs `make verify-mobile`
and applicable macOS/device checks from beta readiness. Unexecuted scenarios
stay unverified. No release with data loss, false confirmation, inaccessible
primary actions or unresolved critical offline regression.
