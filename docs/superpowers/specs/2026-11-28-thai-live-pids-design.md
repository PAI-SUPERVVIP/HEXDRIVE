# Thai labels and ordering for the live-sensor screen

Date: 2026-11-28 · Status: approved

## Intent

The Live screen's "เซนเซอร์ทั้งหมด" list shows raw SAE J1979 English names
(`Engine speed`, `Coolant temperature`). The maintainer reads a Thai motorcycle
OBD app whose list they want OpenOBD to resemble: Thai labels, in a familiar
order, showing only what the bike actually reports.

## Goals

- Every standard PID OpenOBD decodes gets a Thai label.
- The live list is ordered the way the maintainer's reference list is ordered.
- Nothing appears unless the vehicle said it supports it.
- The malfunction-indicator lamp stays visible even though it is not a live PID.
- Unit tests cover the labels and the ordering, and CI runs them.

## Non-goals / anti-goals

- **No invented PIDs.** Seven rows in the reference list have no standard J1979
  PID (injection duration, idle-air-control valve, fuel pump, radiator fan,
  lean-angle sensor, test connector, and gear status on a manual box). These are
  manufacturer-specific or live outside the ECU. Showing them as a permanent
  `0` / `Off` would be lying to the user.
- **No Honda manufacturer PIDs.** Adding service-`$22` reads needs a real bike
  and a capture to verify against; there is no reference material in the repo.
- **No change to CSV export, the freeze-frame panel, or the mechanic share
  report.** Those stay English on purpose — they are read by someone else.
- No dependency, SDK-level, or ProGuard changes.

## Constraints

- `Pid.name` is read in four places that must stay English:
  `Session.kt:370` (CSV header), `CodesScreen.kt:132` (freeze frame),
  `CodesScreen.kt:301` (share report), `CodesScreen.kt:306` (monitor names).
- What appears is decided solely by `session.supported`, filled from the
  vehicle's `0100`/`0120`/… bitmask in `Session.kt:131`. That filter is correct
  and must not be weakened.
- The reference list the maintainer pasted has OCR-shuffled units; labels are
  the source of truth, units stay whatever each PID defines.

## Approaches

1. **Thai names on the `Pid` itself** — add `nameTh` next to `name`. Labels sit
   with the definition they belong to, so they cannot drift apart. **Rejected
   on inspection:** `decode` is passed as the sixth positional argument in ~49
   call sites and as a trailing lambda in the other 4, so inserting any
   parameter before it breaks one style and inserting after it breaks the
   other. The cost is 83 touched call sites for 15 labels.
2. **A `TH_NAMES: Map<Int, String>` beside `PID_LIST`, exposed as
   `Pid.display`** — same API for callers as approach 1, zero constructor
   churn. The drift risk the first draft worried about is closed by a test
   asserting every key exists in `PID_LIST`. *Chosen.*
3. **Rename `name` to Thai outright** — smallest diff, but breaks the CSV and
   the mechanic's report, which is why it is out.

## Decisions

- `TH_NAMES: Map<Int, String>` in `Pids.kt`, beside `PID_LIST`, holding the
  fifteen Thai labels below. `Pid` gains the computed property
  `val display: String get() = TH_NAMES[id] ?: name` — the constructor is not
  touched, so none of the 83 call sites change.
- The live list, the gauge caption (`Components.kt:186`) and the gauge picker
  (`LiveScreen.kt:216`) switch to `display`. CSV, freeze frame and share report
  keep `name`.
- `LIVE_ORDER: List<Int>` holds the standard PIDs that appear in the reference
  list, in that list's order. Fifteen of the twenty-two rows qualify:

  | Reference row | PID |
  |---|---|
  | รอบเครื่องยนต์ | `0x0C` |
  | อุณหภูมิน้ำหล่อเย็น | `0x05` |
  | อุณหภูมิอากาศภายนอก | `0x46` |
  | ปริมาณอากาศไอดีรอบเดินเบา | `0x10` |
  | แรงดันภายในท่อร่วมไอดี | `0x0B` |
  | ตำแหน่งลิ้นเร่ง | `0x11` |
  | องศาจุดระเบิด | `0x0E` |
  | แรงดันแบตเตอร์รี่ | `0x42` |
  | ส่วนผสมระหว่างอากาศต่อน้ำมันเชื้อเพลิง | `0x44` |
  | การปรับชดเชยการฉีดน้ำมันระยะสั้น (STFT) | `0x06` |
  | การปรับชดเชยการฉีดน้ำมันระยะยาว (LTF) | `0x07` |
  | ความเร็วรถ | `0x0D` |
  | สถานะของเกียร์ | `0xA4` (partial) |
  | วาล์วควบคุมบำบัดไอเสีย | `0x2C` |
  | วาล์วควบคุมไอระเหย | `0x2E` |

  The maintainer's paste wrote row 11 as `...(STF)`; the shipped label is
  `...(STFT)`, the standard OBD-II abbreviation, approved by the maintainer
  during final review. Every other label is the pasted text verbatim.

  The other seven rows have no standard PID and are deliberately absent — see
  non-goals. Nothing is substituted for them.

- Live ordering: sort `supported` by position in `LIVE_ORDER`, then anything
  not listed after it in PID order. The vehicle filter is untouched, so a bike
  that reports eight PIDs still shows eight rows.
- MIL: one fixed row at the top of the live list sourced from
  `results.readiness?.milOn`, showing `เปิด` / `ปิด`. It is rendered only when
  `readiness` is non-null — never a fabricated value.
- CI: put `testDebugUnitTest` back into the Build step alongside
  `assembleDebug`, otherwise the new tests never run.

## Tests

New `app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt`:

- every key of `TH_NAMES` exists in `PID_LIST`, and every one of the fifteen
  has non-blank text; `display` returns the Thai string for those fifteen and
  falls back to `name` for everything else
- `LIVE_ORDER` contains only ids present in `PID_LIST`, and has no duplicates
- ordering: given a supported set, listed ids come first in declared order,
  unlisted ids follow in ascending PID order, and the set is not enlarged
- `pidInfo(0x0C).name == "Engine speed"` while `.display == "รอบเครื่องยนต์"` —
  pins the English/Thai split so a future edit cannot leak Thai into the report
- an undefined pid (`0x69`) still falls back to `"PID 69"` in both fields
- `milText(null)` is null, so the MIL row cannot render a fabricated value
- decode smoke tests on a handful of PIDs, so a label edit that accidentally
  touches a `decode` lambda fails the build

## What's left to the builder

Implement the above, run the suite locally, then push and confirm CI is green.
