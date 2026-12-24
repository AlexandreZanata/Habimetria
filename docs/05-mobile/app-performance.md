# App Performance — Budgets and Techniques (2026)

MVP obsession: extremely light, extremely fast. Numbers are binding.

## Budgets

| Metric | Budget |
|---|---|
| Cold start | < 1.5 s (Baseline Profiles) |
| Shutter → preview | < 300 ms |
| Capture → queued offline | < 100 ms |
| Photo upload (hosted builds, 4G) | ≤ 1.5 MB/file after compression |
| Android download (AAB) | < 15 MB |
| iOS overhead vs SwiftUI | ~9 MB (CMP cost, JetBrains 2025 survey) |
| PDF render (100 photos) | < 10 s, background |
| Grid scroll | 60 fps, thumbnails only |

## Stack (pinned in `toolchain.md`, not promised here)

- See `toolchain.md` for audited Kotlin/Compose/AGP/SDK pins.
  Older "2026-current" version claims are not reused unchecked.
- Photos come from the system camera app; no camera library in the package.
- Bounded decoding in the platform `decodeImage`, off the UI thread; lists
  use the 320 px thumbnail, never the original.
- Room KMP (shared SQLite) for everything durable. No second store.
- Ktor serves the Google Drive and the optional account only; both start on demand.
- zxing-core for QR creation; no scanning library.
- Zero ML, zero analytics SDKs, zero push SDKs in MVP.

## Size discipline

- R8 full mode + optimized resource shrinking (AGP 9 default; reported
  25 MB → 13 MB cases). Ref: Android Performance Spotlight Week 2025.
- Baseline Profiles for startup and the Inspection journey.
- AAB + `resourceConfigurations` (pt-BR, en). Vector drawables only.
- No JPEG in APK beyond launcher; Manrope is the only bundled font.

## Speed discipline

- Full-res capture → app cache; downscale + WebP async off the UI thread.
- Never block shutter on network, DB, or hashing. Queue first, ack later.
- Hosted builds only: background uploads with exponential backoff and an
  idempotency key per Evidence. Cap concurrency at 2 on metered links.
- Paginate every grid; thumbnails 320px; full photo loads on demand.
