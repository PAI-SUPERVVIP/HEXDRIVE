# Hide Unresponsive Live PIDs Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The live screen shows only PIDs the ECU actually answers — rows with 3 consecutive misses hide behind a "แสดงที่ซ่อน (n)" toggle, and an answer brings them back on its own.

**Architecture:** A new pure class `Responsiveness` (obd/) learns per-PID miss streaks and drives a `hidden` StateFlow in `Session`; the poll loop sweeps `watched + re-probes`, and `LiveScreen` filters `orderLive(supported)` by `hidden`. `Recording.append` stops discarding rows when the watch set changes. No new dependencies; `session.supported` (the `$0100` bitmap) remains the only source of candidate rows.

**Tech Stack:** Kotlin, Jetpack Compose (M3), kotlinx StateFlow, JUnit4 unit tests, GitHub Actions CI as the authoritative gate.

**Spec:** `docs/superpowers/specs/2026-11-30-hide-unresponsive-pids-design.md` (note: §1 `probes()` is implemented as `sweep(watched)` — same cadence, dedupes watched pids inline; the spec line is amended).

## Global Constraints

- **No new dependencies** of any kind (⇒ no Compose UI tests, no Robolectric — Session/UI wiring is verified by the existing suite + whole-branch review, not by new tests).
- `minSdk 23 / targetSdk 35 / compileSdk 37` unchanged.
- On-screen labels Thai; **CSV export and share report stay English byte-for-byte** (header comes from `pidInfo(id).name`, never `.display`).
- **No invented PIDs**: only `session.supported` adds rows; `hidden` may only remove them.
- Other screens (Codes/Care/Vehicle) keep raw `supported` (e.g. `0xA6 in supported`).
- LICENSE file never modified; 39 existing tests stay green.
- Verification = GitHub CI: `gh run list -R PAI-SUPERVVIP/OBD`, `gh run watch <id>`. Local command: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest` — **when the local Gradle is killed by a server restart (seen repeatedly), the push + CI run is the RED/GREEN evidence**.
- Native in-session execution (subagent tool unavailable); work on `main`.

## Review Focus

1. **CSV columns freeze at recording start** — when hiding shrinks `watched` mid-recording, values must still land under their own header columns (padded cells, never dropped rows). Test: `RecordingTest.recordingPadsCellsWhenTheWatchSetChanges` (Task 2).
2. **CSV header must stay English `name`, never Thai `display`** — a label leak would break the byte-for-byte rule. Test: `RecordingTest.headerUsesEnglishNamesNotThaiLabels` (Task 2).
3. **A re-probe that fails must not drop the connection** — only watched-pid failures count toward the 3-strike link-loss counter; probe failures are neutral (miss only). No unit test possible (Session needs Android Context) ⇒ pinned by Task 5 whole-branch review of the `result.isFailure` branch: `timeouts` increments only for `pid in pids`.
4. **A responsive car never loses rows** — hiding requires 3 *consecutive* misses, a hit resets the streak and unhides. Tests: the 5 cases in `ResponsivenessTest` (Task 1) + existing `DemoCarTest` green (demo answers every advertised pid, so nothing hides there).
5. **Revealed hidden rows cost nothing, hidden gauge slots refill** — reveal affects display only (`watched` uses `ordered`, which always excludes `hidden`), and a saved dashboard choice for a hidden PID survives to regain its slot. Test: `GaugeSlotsTest` (Task 4); the watched/reveal wiring is checked in Task 5 review (Compose, not unit-testable).

---

### Task 1: `Responsiveness` learner

**Files:**
- Create: `app/src/main/java/io/github/paisupervip/hexdrive/obd/Responsiveness.kt`
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/ResponsivenessTest.kt`

**Interfaces:**
- Consumes: nothing.
- Produces (Task 3 relies on these exact names):
  - `class Responsiveness(val missLimit: Int = 3, val probeEvery: Int = 5)`
  - `val hiddenIds: Set<Int>` — currently hidden PIDs
  - `fun miss(pid: Int): Boolean` — true ⇔ this miss hid it
  - `fun hit(pid: Int): Boolean` — true ⇔ this answer unhid it
  - `fun sweep(watched: List<Int>): List<Int>` — returns `watched` plus (on every `probeEvery`-th call) any hidden pid not in `watched`; advances the cadence counter every call
  - `fun reset()` — forgets misses, hidden set, and cadence

- [ ] **Step 1: Write the failing test**

```kotlin
package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.Responsiveness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsivenessTest {
    private val r = Responsiveness()

    @Test fun hidesOnTheThirdConsecutiveMissNotTheSecond() {
        assertFalse(r.miss(0x49))
        assertFalse(r.miss(0x49))
        assertTrue(r.miss(0x49))
        assertEquals(setOf(0x49), r.hiddenIds)
    }

    @Test fun aHitResetsTheMissStreak() {
        assertFalse(r.miss(0x49)); assertFalse(r.miss(0x49))
        r.hit(0x49)
        assertFalse(r.miss(0x49)); assertFalse(r.miss(0x49))
        assertEquals(emptySet<Int>(), r.hiddenIds)
    }

    @Test fun anAnswerBringsAHiddenPidBack() {
        repeat(3) { r.miss(0x4A) }
        assertEquals(setOf(0x4A), r.hiddenIds)
        assertTrue(r.hit(0x4A))
        assertEquals(emptySet<Int>(), r.hiddenIds)
        assertFalse(r.hit(0x4A)) // already visible: nothing changed
    }

    @Test fun sweepReprobesHiddenPidsEveryFifthCallAndSkipsWatchedOnes() {
        val watched = listOf(0x0C, 0x0D)
        repeat(3) { r.miss(0x49) }
        // r.miss above did not advance the cadence: first four sweeps pass through
        assertEquals(watched, r.sweep(watched)) // 1
        assertEquals(watched, r.sweep(watched)) // 2
        assertEquals(watched, r.sweep(emptyList())) // 3: cadence holds with nothing watched
        assertEquals(watched, r.sweep(emptyList())) // 4
        assertEquals(watched + 0x49, r.sweep(watched)) // 5: re-probe frame
        assertEquals(watched, r.sweep(watched)) // 6: quiet again
        // a hidden pid that is already watched is never duplicated
        repeat(4) { r.sweep(watched) }
        assertEquals(watched, r.sweep(listOf(0x0C, 0x0D, 0x49)))
    }

    @Test fun resetForgetsEverything() {
        repeat(3) { r.miss(0x49) }
        r.reset()
        assertEquals(emptySet<Int>(), r.hiddenIds)
        assertFalse(r.miss(0x49)) // streak restarted from zero
    }
}
```

- [ ] **Step 2: Run to verify RED**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: compile failure `unresolved reference: Responsiveness`. If local Gradle is killed, `git add` the test, commit `Add Responsiveness tests (red)`, push, and confirm the CI run fails with the same unresolved reference — that is the RED evidence.

- [ ] **Step 3: Implement `Responsiveness` in `obd/Responsiveness.kt`**

State: `misses: MutableMap<Int, Int>`, `hidden: MutableSet<Int>`, `sweepCount: Int`. `miss`/`hit` maintain the per-pid consecutive streak (hit clears the entry and removes from `hidden`); `sweep` increments `sweepCount` and appends `hiddenIds - watched.toSet()` when `sweepCount % probeEvery == 0`; `reset()` clears all three. Plain Kotlin, no Android imports.

- [ ] **Step 4: Run to verify GREEN**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: 44 tests pass (39 existing + 5 new). Fallback: push and watch CI.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/paisupervip/hexdrive/obd/Responsiveness.kt app/src/test/java/io/github/paisupervip/hexdrive/ResponsivenessTest.kt
git commit -m "Learn which PIDs the ECU actually answers"
```

### Task 2: `Recording.append` survives a changed watch set

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/Session.kt:374-379` (`Recording.append`) and its sole caller at `:266`
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/RecordingTest.kt`

**Interfaces:**
- Consumes: `Reading(val value: Double?, val text: String)` (obd/Pids.kt:10), `pidInfo(id).name` (English).
- Produces (Task 3 relies on): `fun append(row: Map<Int, Reading>)` — the `polled` parameter is gone.

- [ ] **Step 1: Write the failing test**

```kotlin
package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.Reading
import io.github.paisupervip.hexdrive.Recording
import io.github.paisupervip.hexdrive.obd.pidInfo
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingTest {
    private fun file(): File = File.createTempFile("hexdrive-test", ".csv").apply { deleteOnExit() }

    @Test fun headerUsesEnglishNamesNotThaiLabels() {
        val f = file()
        Recording(f, listOf(0x0C, 0x0D))
        val header = f.readLines().first()
        assertEquals(
            "\"time_s\",\"${pidInfo(0x0C).name} (rpm)\",\"${pidInfo(0x0D).name} (km/h)\"",
            header,
        )
        assertFalse(header.contains("รอบเครื่อง")) // Thai display must never reach the CSV
    }

    @Test fun recordingPadsCellsWhenTheWatchSetChanges() {
        val f = file()
        val rec = Recording(f, listOf(0x0C, 0x0D))
        rec.append(mapOf(0x0C to Reading(820.0, "820"), 0x0D to Reading(30.0, "30")))
        // The watch set changes mid-recording (a pid hid): only 0x0C answers this sweep.
        rec.append(mapOf(0x0C to Reading(850.0, "850")))
        val lines = f.readLines()
        assertEquals(3, lines.size)
        assertEquals("\"0.00\",\"820.000\",\"30.000\"", lines[1])
        assertTrue(lines[2].startsWith("\""))
        assertTrue(lines[2].endsWith(",\"\"")) // 0x0D cell padded, column order unchanged
        assertEquals(2, rec.rows)
    }

    @Test fun emptySweepsAreStillSkipped() {
        val f = file()
        val rec = Recording(f, listOf(0x0C))
        rec.append(emptyMap())
        assertEquals(1, f.readLines().size)
        assertEquals(0, rec.rows)
    }
}
```

- [ ] **Step 2: Run to verify RED**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: compile failure on `Recording(f, listOf(...))`… no — the constructor is unchanged; the failures are **assertion failures**: `append(emptyMap())` still compiles only if the old 2-arg signature stays… it does not: the new test calls the 1-arg `append(row)`, so expect `compile error: too many arguments` / `unresolved reference`. That IS the RED. (Fallback: push the test-only commit and watch CI fail.)

- [ ] **Step 3: Change `Recording.append` and its caller**

- Signature → `fun append(row: Map<Int, Reading>)`; body: `if (row.isEmpty()) return`, cells unchanged (`pids` map). Drop the `polled != pids` guard.
- Caller (`Session.kt:266`) → `_recording.value?.append(row)`.

- [ ] **Step 4: Run to verify GREEN**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: 47 tests pass. Fallback: push + CI.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/paisupervip/hexdrive/Session.kt app/src/test/java/io/github/paisupervip/hexdrive/RecordingTest.kt
git commit -m "Keep CSV rows flowing when the watch set changes"
```

### Task 3: Wire `Responsiveness` into the Session poll loop

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/Session.kt` (state ~`:70`, connect `:131`/`:155`/`:177`, disconnect `:201`, poll loop `:237-268`)

**Interfaces:**
- Consumes: Task 1's `Responsiveness` (`hiddenIds`/`miss`/`hit`/`sweep`/`reset`), Task 2's `append(row)`.
- Produces (Task 4 relies on): `val hidden: StateFlow<Set<Int>>` on `Session`.

- [ ] **Step 1: Add state and resets**

Next to `_supported`: `private val responsiveness = Responsiveness()`, `private val _hidden = MutableStateFlow<Set<Int>>(emptySet())`, `val hidden = _hidden.asStateFlow()`. In `connect()` right after `_supported.value = …` (line 131) **and** in `disconnect()` right after `_supported.value = emptyList()` (line 201): `responsiveness.reset(); _hidden.value = emptySet()`. (`retryCar`/`scanProtocols` keep their learnings — same car, same link.)

- [ ] **Step 2: Rewrite the sweep in `startPolling`**

Rules the code must express (per spec §2):
- `if (!online) { delay(300); continue }` — never probe a car that is offline.
- `val sweep = responsiveness.sweep(pids)` — runs even when `pids` is empty (hidden rows must heal while the list looks empty).
- If `sweep` is empty → `delay(300)`; else poll each pid of `sweep` with the existing `watched !== pids` break guard.
- Per pid: `val probed = pid !in pids`.
  - `result.isFailure`: as today (`obd == null` → `return@launch`; `++timeouts >= 3` → `linkLost`) **but the `timeouts` increment happens only when `!probed`**; then `responsiveness.miss(pid)` (all failures) and update `_hidden` — no `continue`-side effects change for the watched case.
  - Success: `timeouts = 0` (unchanged), then `hit` if `result.getOrNull() != null` else `miss`, updating `_hidden.value = responsiveness.hiddenIds` after either when it changed (`hit`/`miss` return booleans ⇒ only then assign).
  - Null result still `continue`s before decoding, as today.
- `_recording.value?.append(row)` (Task 2 signature).
- Voltage poll block untouched, still outside the sweep.

- [ ] **Step 3: Run the full suite**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: 47 tests pass (no new tests — Session needs Android Context; wiring is covered by Review Focus #3 in Task 5). Fallback: push + CI.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/io/github/paisupervip/hexdrive/Session.kt
git commit -m "Hide live PIDs the ECU stops answering"
```

### Task 4: Live screen filters hidden PIDs + gauge-slot helper

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/ui/LiveScreen.kt:123-166` (Dashboard state, segmented row, list items)
- Create: `gaugeSlots(...)` in `app/src/main/java/io/github/paisupervip/hexdrive/obd/Pids.kt` (next to `orderLive`)
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/GaugeSlotsTest.kt`

**Interfaces:**
- Consumes: `Session.hidden` (Task 3), `orderLive`, `pidInfo`, `MAX_GAUGES` (existing).
- Produces: `fun gaugeSlots(dashboard: List<Int>, gaugeable: List<Int>, max: Int): List<Int>` — the body currently inline in `LiveScreen.kt:136-139`, unchanged semantics.

- [ ] **Step 1: Write the failing test**

```kotlin
package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.gaugeSlots
import org.junit.Assert.assertEquals
import org.junit.Test

class GaugeSlotsTest {
    @Test fun dropsChoicesTheCarNoLongerAnswers() {
        // 0x49 hid ⇒ it left `gaugeable`; the saved choice must not block the slot.
        assertEquals(listOf(0x0C, 0x05), gaugeSlots(listOf(0x49, 0x0C), listOf(0x0C, 0x05), 8))
    }

    @Test fun fillsGapsInGaugeableOrderAndCapsAtMax() {
        assertEquals(listOf(0x0C, 0x05, 0x46), gaugeSlots(listOf(0x0C), listOf(0x0C, 0x05, 0x46, 0x10), 3))
    }

    @Test fun survivesAnUnhidingRecomputingTheSameChoices() {
        // 0x49 answers again ⇒ gaugeable regrows, the saved choice leads the new list.
        assertEquals(listOf(0x49, 0x0C), gaugeSlots(listOf(0x49, 0x0C), listOf(0x0C, 0x05, 0x49), 8))
    }
}
```

- [ ] **Step 2: Run to verify RED**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: compile failure `unresolved reference: gaugeSlots`. (Fallback: push test-only commit, watch CI red.)

- [ ] **Step 3: Extract `gaugeSlots` and filter the screen**

- Move the `slots` body verbatim from `LiveScreen.kt:136-139` into `fun gaugeSlots(dashboard: List<Int>, gaugeable: List<Int>, max: Int): List<Int>` in `obd/Pids.kt`, with a KDoc line: the caller computes `gaugeable` from the *visible* ordered list, so a hidden PID simply isn't offered.
- `LiveScreen` Dashboard changes:
  - collect `val hidden by session.hidden.collectAsState()`;
  - `val ordered = orderLive(supported).filter { it !in hidden }`;
  - `val slots = remember(dashboard, supported, hidden) { gaugeSlots(dashboard, gaugeable, MAX_GAUGES) }` (hidden in the keys);
  - `val watched = if (showAll) ordered else slots` — **unchanged, already excludes hidden**;
  - segmented label → `เซนเซอร์ทั้งหมด (${ordered.size})`;
  - add `var revealHidden by rememberSaveable { mutableStateOf(false) }` and, in the segmented `Row` after `SingleChoiceSegmentedButtonRow`, a `TextButton("แสดงที่ซ่อน (${hidden.size}")` shown only when `hidden.isNotEmpty()`; onClick toggles `revealHidden` **and sets `showAll = true`** so the effect is visible from the gauges tab;
  - in the `showAll` branch, render `val displayed = if (revealHidden) orderLive(supported) else ordered` (iterate `displayed`, not `ordered`) — display only; `watched` never uses `displayed`.

- [ ] **Step 4: Run to verify GREEN**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: 50 tests pass. Fallback: push + CI (the CI `assembleDebug` also proves the Compose changes compile).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/paisupervip/hexdrive/obd/Pids.kt app/src/main/java/io/github/paisupervip/hexdrive/ui/LiveScreen.kt app/src/test/java/io/github/paisupervip/hexdrive/GaugeSlotsTest.kt
git commit -m "Show only PIDs that answer on the live screen"
```

### Task 5: CI gate + whole-branch review

**Files:** none new.

- [ ] **Step 1: Push and watch CI**

Run: `git push origin main && gh run list -R PAI-SUPERVVIP/OBD --limit 3` then `gh run watch <id>`.
Expected: green run; artifact `HEXDRIVE-APK`; tests `50 passed`.

- [ ] **Step 2: Review Focus pass (author self-review — disclosed)**

Check in the diff, each line from the plan's Review Focus:
- `Session.kt` failure branch: `timeouts` increments **only** for `pid in pids`; probe failure reaches `miss` but not the link-loss counter (#3).
- `LiveScreen.kt`: `watched` built from `ordered`/`slots` only; `displayed` used for rendering only (#5); Thai strings only on screen; `pidInfo(...).name` untouched for CSV (#2).
- `git diff` touches no `LICENSE`, no `CodesScreen` share-report paths, no `supported` semantics (#1/#4 constraints).

- [ ] **Step 3: Close out**

Run: `git status --short` (clean), report: commits, CI run id, test count, Review-Focus results, and the disclosure that self-review (no subagent reviewer available) was the review used.

---

## Self-Review Notes (plan author)

- **Spec coverage:** spec §1 → Task 1 (`probes()` refactored to `sweep(watched)`, spec line amended); §2 → Task 3; §3 → Task 4; §4 → Task 2; §5 tests → Tasks 1/2/4 (identical case lists); goals/non-goals/constraints → Global Constraints + Task 5.
- **Uncovered-by-test items** are only the two Compose/Android-Context wirings (Review Focus #3 and the watched/reveal half of #5), both pinned by Task 5's named review checks — the spec forbids the tooling (Robolectric/Compose tests) that would pin them otherwise.
