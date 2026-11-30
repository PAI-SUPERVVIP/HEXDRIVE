# Hide live rows the car never answers

Date: 2026-11-30 · Status: awaiting approval

## Intent

The live screen shows every PID the car's `$0100` bitmap *claims* to support.
Cheap and motorcycle ECUs report optimistic or garbage bitmaps, so a bike can
list "แป้นเร่ง D" (accelerator pedal D) — rows that never get a value and sit
there as "…". The maintainer wants the screen to show only PIDs the ECU
actually answers.

Approach **ก** was chosen in discussion: learn responsiveness from the reads
the app already performs; no allowlist, no extra connect delay.

## Approaches considered

- **ก — Learn from real reads (chosen):** keep polling as today; a PID with 3
  consecutive non-answers is hidden from the live screen; a single real answer
  brings it back. Hidden PIDs are re-probed every 5th sweep, so a PID that
  starts answering later (warm engine, different session) returns on its own.
- **ข — Probe before showing:** clean list from the first frame, but adds
  5-10 s to every connection, and while probing progressively the list grows
  instead of settling. Rejected.
- **ค — Static motorcycle allowlist:** hardcodes vehicle knowledge the app
  refuses to guess; breaks the project rule that `session.supported` alone
  decides the live rows, and fails for the next vehicle. Rejected.

## Goals

- Rows, gauges, and the gauge picker contain only PIDs that have answered
  recently; the rest are one toggle away under "แสดงที่ซ่อน (n)".
- Self-healing in both directions: hide after 3 consecutive misses, unhide on
  the first real answer. Nothing persists across connections — a different car
  learns fresh.
- Polling gets cheaper on garbage bitmaps (hidden PIDs leave the watch set),
  with a bounded cost for re-probing.
- CI green: new unit tests written first (RED), then implementation (GREEN);
  the existing 39 tests stay green; CSV export and the mechanic's share report
  stay English byte-for-byte.

## Non-goals / anti-goals

- No new PIDs, no new protocol services, no change to the `$0100` bitmap
  semantics — `supported` stays the raw claim; `hidden` is a separate layer.
- Other screens (Codes/Care/Vehicle) keep using raw `supported` — e.g.
  `0xA6 in supported` for the odometer action must not be filtered.
- No persistence of hidden IDs (no prefs/DB), no per-vehicle profiles.
- No Compose UI tests (no new dependencies), `minSdk 23 / targetSdk 35 /
  compileSdk 37` unchanged, LICENSE untouched.

## Design

### 1. `obd/Responsiveness.kt` — pure learner (new file)

```kotlin
class Responsiveness(private val missLimit: Int = 3, private val probeEvery: Int = 5) {
    val hiddenIds: Set<Int>                       // currently hidden
    fun miss(pid: Int): Boolean                    // true ⇔ this miss hid it
    fun hit(pid: Int): Boolean                     // true ⇔ this answer unhid it
    fun sweep(watched: List<Int>): List<Int>       // watched + hidden to re-check, deduped;
                                                  // hidden extras appear only every probeEvery-th call
    fun reset()                                    // new connection = new car
}
```

- Misses are consecutive per PID; any hit resets that PID's counter.
- A hidden PID that gets a hit unhides immediately; it must again miss 3 times
  to be hidden.
- `sweep(watched)` advances the cadence and is called exactly once per poll
  sweep (also when nothing is watched, so cadence holds). Amended from the
  original `probes()` sketch: folding the watched-dedup into the same call
  keeps the poll loop a single expression.

### 2. `Session.kt` — wiring

- New state: `_hidden = MutableStateFlow<Set<Int>>`, exposed as
  `val hidden: StateFlow<Set<Int>>`; mirrored from `responsiveness.hiddenIds`
  whenever it changes (or exposed via a callback updating the flow).
- `responsiveness.reset()` and `_hidden.value = emptySet()` on connect and
  disconnect, next to `_supported` being set/cleared.
- Poll loop, per sweep:
  1. `val probes = responsiveness.probes()`; the swept set is
     `watched + probes` (probes excluded if already watched).
  2. For every swept PID: answer → `hit(pid)`, miss (null result **or**
     `ElmTimeoutException`) → `miss(pid)`; on hide/unhide update `_hidden`.
  3. **Probe failures never count toward the link-loss `timeouts` counter** —
     only watched-PID failures do, exactly as today. A dead adapter is still
     detected by the watched set; a slow ECU on a re-probe must not drop the
     connection.
  4. `_recording.value?.append(sweep, row)` — the recording's column set is
     fixed at start (see §4).

### 3. `LiveScreen.kt` — display

```kotlin
val hidden by session.hidden.collectAsState()
val ordered = orderLive(supported).filter { it !in hidden }   // visible rows
val gaugeable = ordered.filter { pidInfo(it).gaugeable }
val slots = remember(dashboard, supported, hidden) { … }      // hidden added to keys
```

- Segmented-button row gains one small text button, shown only when
  `hidden.isNotEmpty()`: **"แสดงที่ซ่อน (n)"**. Toggling it appends the hidden
  rows to the displayed list in "เซนเซอร์ทั้งหมด" (revealed rows are *not*
  watched, so they cost nothing per sweep; their value may read "…" or stale).
- Count label shows the visible count: `เซนเซอร์ทั้งหมด (n)`.
- Gauge slots: a hidden PID drops out of `gaugeable`, its slot refills from
  what the car does answer; if it later unhides, the user's saved dashboard
  choice is still in `prefs.dashboard` and takes its slot back.
- The picker dialog lists only visible gaugeable PIDs.

### 4. `Session.kt` `Recording` — tolerate a changed watch set

Today `append` drops every row when `polled != pids`; hiding changes `watched`
mid-recording, which would silently truncate the CSV. Change:

- Signature → `append(row: Map<Int, Reading>)`; drop the `polled != pids`
  guard, keep `row.isEmpty()`.
- Cells are already built from the recording's own `pids`, so a changed or
  larger watch set simply pads empty cells — columns never move. Header code
  untouched (English byte-for-byte).

### 5. Tests (written first, pushed to CI as RED)

New `ResponsivenessTest` (pure JVM):
1. hides on the 3rd consecutive miss, not on the 2nd;
2. a hit resets the miss counter (miss·miss·hit·miss·miss → still visible);
3. a hit unhides a hidden PID;
4. `probes()` returns the hidden set on every 5th call, empty otherwise;
5. `reset()` forgets everything.

New `RecordingTest`: `append` writes a row (padding empty cells) when the
watch set changed after the recording started; empty row is skipped.

Existing 39 tests are the behaviour net (incl. CSV English header and label
coverage). Demo mode advertises and answers the same PID set, so nothing hides
in the demo — unchanged demo expectations.

## Constraints recap

No new dependencies · Thai on-screen labels, English CSV/report · no invented
PIDs (`supported` remains the only source of rows) · GitHub CI is the
authoritative gate (local Gradle is unreliable on this box).

## Left to the builder

- Exact composable placement/copy of the toggle button; wiring details in the
  poll loop (`responsiveness` state updates → `_hidden` flow).
- Running the new tests RED-first through CI, then implementing GREEN.
