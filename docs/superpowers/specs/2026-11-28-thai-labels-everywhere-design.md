# Thai labels on every on-screen surface (phase 2)

Date: 2026-11-28 · Status: awaiting approval

## Intent

Phase 1 (same day) put Thai on the live sensor list: 15 reference labels, a
fixed order, and the MIL row. Everything else the app shows still falls back
to English — on a Thai-first app read by one maintainer. This phase finishes
the job: every label a person reads **on the phone's screen** becomes Thai,
while everything read **by someone else** (CSV export, the mechanic's share
report) stays English.

The maintainer picked scope "1–5" explicitly: the six-point survey was 1) PIDs
beyond the original 15, 2) gauge caption/picker, 3) readiness monitors, 4)
freeze-frame labels, 5) DTC descriptions — and 6) CSV/report, which they chose
to leave English.

## Goals

- All 101 defined PIDs carry a Thai label; `Pid.display` never falls back to
  English for a known PID.
- Readiness monitor names, DTC descriptions, DTC category labels and the
  freeze-frame/status PID labels are Thai on screen.
- CSV export, the mechanic's share report, and every other machine-readable
  output stay byte-for-byte English.
- Unit tests prove coverage (a label set that drifts out of sync with the data
  it labels fails the suite); CI runs them.

## Non-goals / anti-goals

- **Reading values are not labels.** The value column keeps whatever `decode`
  produced — `Closed loop`, `λ 1.002`, `Code 4`, `Gear 3 · ratio 0.952`,
  `OBD-II (CARB)`. Those are readings, not ป้าย; translating them is a
  separate request if ever wanted.
- **Undefined PIDs keep `PID NN`** as both name and display — there is no
  real name to translate.
- **No change to ordering, the `session.supported` filter, the MIL row, SDK
  levels, dependencies, or ProGuard.**
- No manufacturer-specific PIDs, nothing invented.

## Constraints

- English must remain reachable at exactly these report sites:
  `Session.kt:370` (CSV header), `CodesScreen.kt:295` (kind title),
  `:296` (DTC description), `:301` (freeze-frame PID names),
  `:306` (monitor names). The word "English" here means `Pid.name`,
  `Dtc.description`, `DtcKind.title`, `Monitor.name` — all unchanged.
- `dtcArea()` and `DtcKind.note` are rendered on screen only (verified by
  grep: no report/CSV call site) — they may be translated in place.- The 15 phase-1 labels are approved copy and must not change; in particular
  `0x06` stays `การปรับชดเชยการฉีดน้ำมันระยะสั้น (STFT)` (approved ruling).

## Approaches

1. **Extend the phase-1 display layer** — more Thai maps + a `.display`
   accessor per type, English fields untouched. *Chosen:* same pattern the
   codebase already proves, report/CSV isolation is structural (they keep
   calling the English field), each set is unit-testable against its source
   data.
2. **Translate at the source data** — smaller diff, but the report needs the
   SAE J2012 English wording, so the English set would have to be kept
   anyway; net more churn and it breaks the existing English-pinning tests.
   *Rejected.*
3. **Translate only motorcycle-common PIDs** — the maintainer asked for
   "ทั้งหมด"; an uncommon PID on another vehicle would still render English.
   *Rejected.*

## Design

Copy lives in `2026-11-28-thai-copy-appendix.md` (committed alongside this
doc): 86 new PID labels, 16 monitor labels, 208 DTC descriptions + 2
per-cylinder templates + 1 fallback sentence, 3 kind titles + 3 kind notes,
14 area phrases — reviewed by the maintainer as they start using the app.

- `TH_NAMES` grows from 15 → 101 entries (one per `PID_LIST` definition);
  `Pid.display` itself does not change.
- New `MONITOR_TH: Map<String, String>` keyed by the English `Monitor.name`,
  exposed as `val Monitor.display: String`.
- New `DTC_TH: Map<String, String>` keyed by code, exposed as
  `Dtc.display` = `DTC_TH[code] ?: describeDtcTh(code)` where the
  per-cylinder templates (P0201–P0212, P0301–P0312) and the
  not-in-the-list sentence have Thai forms. `Dtc.description` keeps calling
  `describeDtc()` — English untouched.
- `DtcKind` gains `titleTh`/`noteTh` constructor values and
  `displayTitle`/`displayNote`; the report keeps `title`.
- `dtcArea()` returns Thai in place (screen-only, see Constraints).
- Test accessors: `knownPidIds(): List<Int>` and `knownDtcCodes(): List<String>`
  (the source lists are private today; tests need to enumerate them).

Screen call sites switch to the display form (7 lines total):

| Site | Today | After |
|---|---|---|
| `CodesScreen.kt:116` | `kind.title` | `kind.displayTitle` |
| `CodesScreen.kt:118` | `kind.note` | `kind.displayNote` |
| `CodesScreen.kt:132` | `pid.name` | `pid.display` |
| `CodesScreen.kt:231` | `dtc.description` | `dtc.display` |
| `CodesScreen.kt:281` | `m.name` | `m.display` |
| `VehicleScreen.kt:98` | `pidInfo(pid).name` | `pidInfo(pid).display` |
| `Dtc.kt:44` (area) | English phrases | Thai in place |

Live list, gauge caption and gauge picker already call `.display` from phase 1.

## Tests

Extends `PidLabelTest` (or a sibling class, same package):

- completeness in both directions: `TH_NAMES.keys == knownPidIds().size` and
  every key is a known PID; every label non-blank (phase-1 test stays).
- monitor coverage: build `Readiness` via `decodeReadiness` for spark (byte B
  = 0x00) and diesel (byte B = 0x08) with C/D = 0xFF, then assert every
  returned monitor name resolves in `MONITOR_TH`.
- DTC coverage: `DTC_TH.keys == knownDtcCodes().toSet()`; samples for a direct
  hit, a per-cylinder template (P0305), an unknown code (fallback sentence);
  all Thai non-blank; `describeDtc()`'s English outputs unchanged (pin one).
- kind: every `titleTh`/`noteTh` non-blank and different from its English
  counterpart; `dtcArea("P0171")` returns the Thai phrase.
- the 7 screen-site wirings are Compose — no UI-test dependency may be added
  (phase-1 ruling stands); they are verified by compilation, the full suite,
  and the whole-branch review.

## What's left for the builder

Follow `docs/superpowers/plans/` plan; every translation in the appendix is
copy — transcribe exactly, no "improvements" en route.
