# Injector Pulse Width (INJ ms) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show the factory-derived injector pulse duration (INJ, ms) at idle on the live screen for a Honda PCX150 2020 (ECU K97F-T01), auto-detect the ECU's fuel table from its calibration ID, and log the value as a CSV column.

**Architecture:** A generated Kotlin file embeds the p022.bin IAP fuel table (35×25 µs) verbatim; a pure `Inj.kt` does bilinear RPM×MAP lookup + the factory-derived 0.916 ms dead time, the idle gate, and cal-ID → model resolution. `Session` reads `0904` once per connection (fire-and-forget), forces `$0C`/`$0B` into the sweep while active, computes `InjReading` per sweep, and passes an `inj` flag to `Recording`. The Compose layer adds one row, one picker dialog, and one Vehicle-screen line.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), kotlinx-coroutines StateFlow, JUnit4. No new dependencies.

**Spec:** `docs/superpowers/specs/2026-12-02-inj-pulse-width-design.md` — the plan argues from the spec; executors read both.

## Global Constraints

- `minSdk 23 / targetSdk 35 / compileSdk 37`.
- **No new dependencies** (no Robolectric, no Compose UI tests). Anything needing an Android `Context` or Compose gets no unit test; it is verified by the CI suite plus named Review Focus checks.
- On-screen labels **Thai**; CSV export content stays **English byte-for-byte** (header cell exactly `"INJ (ms)"`).
- Existing **57 tests stay green**; target **82** (25 new: 4 table + 5 lookup + 4 gate + 7 cal-ID + 1 demo-car + 4 recording).
- GitHub CI (repo `PAI-SUPERVVIP/OBD`, workflow `Build HEXDRIVE APK`) is the authoritative gate — local Gradle is repeatedly killed. **RED = push test-only commit, watch CI fail with the named cause; GREEN = push impl, watch CI succeed.** Evidence path: `git push origin main && gh run watch <id> -R PAI-SUPERVVIP/OBD --exit-status`.
- Factory numbers come **only** from `/home/รวมรุ่น/p022.bin` via the extraction command in Task 1. If that file is missing, **stop and ask** — never invent or hand-tune a value. Unit rule: table µs ÷ 1000 + `DEAD_TIME_MS` (0.916); no other corrections exist.
- The source bin and xdf are **not** committed to the repo (large, third-party); only the generated Kotlin is.
- No `INTERNET` permission exists and none may be added.
- Work on `main`; final review is a disclosed author self-review (no subagent reviewer).

## Review Focus

Each line is a failure mode no unit test can reach (Session/Compose wiring); each is pinned by a named check in the task that owns the code.

1. **RF1 — the INJ row/hint must not flash before the cal-ID read finishes, and an unmatched car must get the picker, not a wrong table.** Initial state is `Off` (`read = false`); `Unmatched` appears only after a completed read. → Task 6 check; resolver pinned in Task 3.
2. **RF2 — the `0904` read must never delay or fail the connection.** `detectInj()` is a `scope.launch` called from `publish()`, never awaited; a failed request lands as `calId = null → Unmatched`. → Task 6.
3. **RF3 — CSV column count stays consistent for the whole file.** Header flag and append flag are the same constructor `val inj`; PIDs in a row beyond the fixed column list are ignored. → Task 5 tests.
4. **RF4 — forcing `$0C`/`$0B` into the sweep must not change watch-identity or link-loss semantics.** `watched !== pids` still compares the original snapshot; only the derived sweep list gets the extra PIDs; forced PIDs count as `probed` misses (they never trigger `linkLost`). → Task 6.
5. **RF5 — the duplicated 9600 rpm axis rows must not divide by zero.** Interpolation forces `t = 0` when the bracketing axis values are equal; pinned by an equality assertion (NaN ≠ NaN) in Task 2.
6. **RF6 — a non-PCX car (incl. Demo, cal `HEXDRIVE-DEMOCAL`) reaches the picker and shows no INJ row.** Resolver pinned in Task 3; UI arm pinned in Task 7 check.

---

### Task 1: Factory table data (`Pcx150FuelTable.kt`)

**Files:**
- Create: `app/src/main/java/io/github/paisupervip/hexdrive/obd/Pcx150FuelTable.kt` (generated)
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/Pcx150FuelTableTest.kt`

**Interfaces:**
- Produces (Tasks 2/3/5/7 rely on), top-level in package `io.github.paisupervip.hexdrive.obd`:
  - `val RPM_AXIS: IntArray` — 35 entries, ascending, 900…9600 (9600 repeats at the tail).
  - `val MAP_AXIS: IntArray` — 25 entries, kPa, 9…98.
  - `val IAP_US: IntArray` — 875 entries, little-endian u16 read from `@0x196AC`, **microseconds**, row-major (row = RPM index × 25 + MAP index).
  - `const val DEAD_TIME_MS: Double = 0.916`
  - `const val CAL_ID_PREFIX: String = "010299"`
  - `const val PCX150_LABEL: String = "PCX150 2020 (K97F-T01)"`

- [ ] **Step 1: Write the failing test**

```kotlin
package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.CAL_ID_PREFIX
import io.github.paisupervip.hexdrive.obd.DEAD_TIME_MS
import io.github.paisupervip.hexdrive.obd.IAP_US
import io.github.paisupervip.hexdrive.obd.MAP_AXIS
import io.github.paisupervip.hexdrive.obd.PCX150_LABEL
import io.github.paisupervip.hexdrive.obd.RPM_AXIS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Pcx150FuelTableTest {
    @Test
    fun axesMatchTheFactoryBin() {
        assertEquals(35, RPM_AXIS.size)
        assertEquals(listOf(900, 1100, 1300, 1400, 1700), listOf(RPM_AXIS[0], RPM_AXIS[1], RPM_AXIS[2], RPM_AXIS[3], RPM_AXIS[7]))
        assertEquals(9600, RPM_AXIS[34])
        assertEquals(25, MAP_AXIS.size)
        assertEquals(listOf(9, 39, 98), listOf(MAP_AXIS[0], MAP_AXIS[5], MAP_AXIS[24]))
    }

    @Test
    fun tableIsThirtyFiveRowsOfTwentyFiveColumns() {
        assertEquals(875, IAP_US.size)
    }

    @Test
    fun idleAnchorsAreIntact() {
        assertEquals(1484, IAP_US[0])          // 900 rpm, first column
        assertEquals(1454, IAP_US[2 * 25])     // 1300
        assertEquals(1382, IAP_US[3 * 25])     // 1400
        assertEquals(1209, IAP_US[6 * 25])     // 1650
        assertEquals(1190, IAP_US[7 * 25])     // 1700
    }

    @Test
    fun constantsAreFactoryDerived() {
        assertEquals(0.916, DEAD_TIME_MS, 1e-9)
        assertEquals("010299", CAL_ID_PREFIX)
        assertEquals("PCX150 2020 (K97F-T01)", PCX150_LABEL)
        assertTrue("table cells are sane microseconds", IAP_US.all { it in 0..20_000 })
    }
}
```

- [ ] **Step 2: Run to verify RED**

Run: `git add app/src/test/java/io/github/paisupervip/hexdrive/Pcx150FuelTableTest.kt && git commit -m "Add factory fuel table tests (red)" && git push origin main`, then `gh run watch <id> -R PAI-SUPERVVIP/OBD --exit-status`.
Expected: **failure** with `Unresolved reference 'RPM_AXIS'`.

- [ ] **Step 3: Generate `Pcx150FuelTable.kt` from the bin**

Run exactly this (offsets fixed by the spec; the asserts abort on any wrong file):

```bash
python3 - <<'EOF'
import struct

BIN = '/home/รวมรุ่น/p022.bin'
OUT = '/home/OBD/app/src/main/java/io/github/paisupervip/hexdrive/obd/Pcx150FuelTable.kt'
b = open(BIN, 'rb').read()

rpm = list(struct.unpack('<35H', b[0x19666:0x19666 + 70]))
mapax = [round(x * 100 / 255) for x in b[0x1961B:0x1961B + 25]]
tbl = list(struct.unpack('<875H', b[0x196AC:0x196AC + 1750]))

assert len(rpm) == 35 and rpm[0] == 900 and rpm[7] == 1700 and rpm[-1] == 9600
assert len(mapax) == 25 and mapax[0] == 9 and mapax[5] == 39 and mapax[24] == 98
assert len(tbl) == 875 and tbl[0] == 1484 and tbl[7 * 25] == 1190 and tbl[6 * 25] == 1209

def arr(name, vals):
    return 'val %s = intArrayOf(%s)' % (name, ', '.join(str(v) for v in vals))

rows = []
for i, r in enumerate(rpm):
    row = tbl[i * 25:(i + 1) * 25]
    rows.append('    ' + ', '.join(str(v) for v in row) + ', // %d rpm' % r)

kotlin = '''package io.github.paisupervip.hexdrive.obd

/**
 * Factory IAP fuel table extracted verbatim from p022.bin (Honda PCX150 2020,
 * ECU K97F-T01): RPM axis @0x19666, MAP axis @0x1961B, table @0x196AC —
 * 35x25 little-endian u16 in microseconds. Generated by plan Task 1; do not hand-edit.
 */
%s

%s

val IAP_US = intArrayOf(
%s
)

/** Injector dead time derived from the factory xdf: 2.400 ms - 1.484 ms (row 900). */
const val DEAD_TIME_MS = 0.916

/** First six characters of the calibration ID ($0904) that select this table. */
const val CAL_ID_PREFIX = "010299"

const val PCX150_LABEL = "PCX150 2020 (K97F-T01)"
''' % (arr('RPM_AXIS', rpm), arr('MAP_AXIS', mapax), '\n'.join(rows))

open(OUT, 'w').write(kotlin)
print('wrote', OUT)
EOF
```

If `/home/รวมรุ่น/p022.bin` does not exist, **stop and ask the maintainer** — do not reconstruct values from memory.

- [ ] **Step 4: Run to verify GREEN**

Same push-and-watch. Expected: **success, 61/61**.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/paisupervip/hexdrive/obd/Pcx150FuelTable.kt
git commit -m "Embed the PCX150 factory fuel table"
```

---

### Task 2: `injMs` bilinear lookup

**Files:**
- Create: `app/src/main/java/io/github/paisupervip/hexdrive/obd/Inj.kt`
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/InjLookupTest.kt`

**Interfaces:**
- Consumes: `RPM_AXIS`, `MAP_AXIS`, `IAP_US`, `DEAD_TIME_MS` (Task 1).
- Produces (Tasks 3/5/6 rely on): `fun injMs(rpm: Double, mapKpa: Double): Double` in package `io.github.paisupervip.hexdrive.obd` — returns milliseconds; never throws; never returns NaN; clamps both inputs to the axes.

- [ ] **Step 1: Write the failing test**

```kotlin
package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.injMs
import org.junit.Assert.assertEquals
import org.junit.Test

class InjLookupTest {
    @Test
    fun idleAt1700MatchesTheFactoryNote() {
        // xdf: "idle 2.1-2.3 ms @1700rpm" — 1.190 ms table + 0.916 ms dead time.
        assertEquals(2.106, injMs(1700.0, 40.0), 0.001)
    }

    @Test
    fun idleAnchorsFollowTheTable() {
        assertEquals(2.125, injMs(1650.0, 40.0), 0.001)  // 1209 us
        assertEquals(2.370, injMs(1300.0, 40.0), 0.001)  // 1454 us
        assertEquals(2.298, injMs(1400.0, 40.0), 0.001)  // 1382 us
    }

    @Test
    fun interpolatesBetweenRpmRows() {
        assertEquals(2.1155, injMs(1675.0, 40.0), 0.001) // midpoint of 1209 and 1190
    }

    @Test
    fun interpolatesBetweenMapColumns() {
        assertEquals(1.3355, injMs(8000.0, 13.0), 0.001) // midpoint of 346 and 493
    }

    @Test
    fun clampsOutsideTheAxes() {
        assertEquals(2.400, injMs(500.0, 40.0), 0.001)   // low rpm -> row 900 (1484 us)
        assertEquals(7.044, injMs(1700.0, 200.0), 0.001) // high map -> col 24 (6128 us)
        // Duplicated 9600 rows: bracket width is zero; t is forced to 0, never NaN.
        assertEquals(injMs(9600.0, 40.0), injMs(20_000.0, 40.0), 0.0)
    }
}
```

- [ ] **Step 2: Run to verify RED**

Push test-only, watch CI. Expected: **failure** with `Unresolved reference 'injMs'`.

- [ ] **Step 3: Implement `injMs` in `Inj.kt`**

```kotlin
fun injMs(rpm: Double, mapKpa: Double): Double
```

Cell rule (the part the signature does not determine — the axis has duplicate 9600 entries, so "the containing cell" is ambiguous): for each axis, `hi` = first index whose value is `> v`, or `last index` when none; `lo = hi - 1` (never below 0); `t = (v - axis[lo]) / (axis[hi] - axis[lo])` **clamped to 0..1, and forced to 0 when the two axis values are equal**. Bilinear blend of the four `IAP_US` cells with the two `t` values, ÷ 1000, `+ DEAD_TIME_MS`.

- [ ] **Step 4: Run to verify GREEN**

Push, watch CI. Expected: **success, 66/66**.

- [ ] **Step 5: Commit**

`git add …/obd/Inj.kt && git commit -m "Look up injector pulse width from the factory table"`

---

### Task 3: Idle gate, `injFrom`, and cal-ID resolution

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/obd/Inj.kt` (append)
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/InjGateTest.kt`
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/CalIdMatchTest.kt`

**Interfaces:**
- Consumes: `injMs` (Task 2), `CAL_ID_PREFIX`, `PCX150_LABEL` (Task 1), `Reading` (existing).
- Produces (Tasks 5/6/7 rely on), package `io.github.paisupervip.hexdrive.obd`:
  - `fun inIdleWindow(rpm: Double): Boolean` — true for 1300≤rpm≤1400 or 1600≤rpm≤1700, bounds inclusive.
  - `data class InjReading(val ms: Double, val atIdle: Boolean)`
  - `fun injFrom(row: Map<Int, Reading>): InjReading?` — reads PID `0x0C` (rpm) and `0x0B` (kPa) from `row`; null if either is absent or its `value` is null; otherwise `InjReading(injMs(rpm, map), inIdleWindow(rpm))`.
  - `data class InjModel(val id: String, val label: String)`; `val PCX150_K97F: InjModel` = `InjModel("pcx150", PCX150_LABEL)`.
  - `sealed interface InjState` with `data class Active(val model: InjModel)`, `data object Unmatched`, `data object Off`.
  - `fun resolveInj(override: String?, calId: String?, read: Boolean): InjState` — precedence: `"off"` → `Unmatched` (no row, picker still reachable); known model id → `Active`; unknown override → auto; auto: `!read` → `Off`, match → `Active(PCX150_K97F)`, else → `Unmatched`.

- [ ] **Step 1: Write the failing tests**

`InjGateTest.kt`:

```kotlin
package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.InjReading
import io.github.paisupervip.hexdrive.obd.Reading
import io.github.paisupervip.hexdrive.obd.inIdleWindow
import io.github.paisupervip.hexdrive.obd.injFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InjGateTest {
    @Test
    fun idleWindowsAreInclusive() {
        listOf(1300.0, 1400.0, 1600.0, 1700.0).forEach { assertTrue("$it must be idle", inIdleWindow(it)) }
    }

    @Test
    fun everythingOutsideIdleIsGatedOff() {
        listOf(1000.0, 1299.0, 1401.0, 1599.0, 1701.0, 3000.0).forEach { assertFalse("$it must be gated", inIdleWindow(it)) }
    }

    @Test
    fun injFromNeedsBothReadings() {
        assertNull(injFrom(emptyMap()))
        assertNull(injFrom(mapOf(0x0C to Reading(1650.0, "1650"))))
        assertNull(injFrom(mapOf(0x0B to Reading(40.0, "40"))))
        assertNull(injFrom(mapOf(0x0C to Reading(null, "…"), 0x0B to Reading(40.0, "40"))))
    }

    @Test
    fun injFromCarriesTheIdleFlag() {
        val idle = injFrom(mapOf(0x0C to Reading(1650.0, "1650"), 0x0B to Reading(40.0, "40")))!!
        assertEquals(InjReading(2.125, true), idle)
        val load = injFrom(mapOf(0x0C to Reading(3000.0, "3000"), 0x0B to Reading(40.0, "40")))!!
        assertFalse(load.atIdle)
        assertTrue(load.ms > 0.0)
    }
}
```

`CalIdMatchTest.kt`:

```kotlin
package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.resolveInj
import org.junit.Assert.assertEquals
import org.junit.Test

class CalIdMatchTest {
    @Test
    fun calIdMatchActivatesThePcx150Table() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj(null, "0102990D01", read = true))
    }

    @Test
    fun otherPcxCalIdsDoNotMatch() {
        listOf("0101990D01", "0102180D01", "HEXDRIVE-DEMOCAL").forEach {
            assertEquals("$it must not match", InjState.Unmatched, resolveInj(null, it, read = true))
        }
    }

    @Test
    fun beforeTheReadNothingIsShown() {
        assertEquals(InjState.Off, resolveInj(null, null, read = false))
        assertEquals(InjState.Off, resolveInj("bogus", null, read = false))
    }

    @Test
    fun unansweredCalIdOpensThePicker() {
        assertEquals(InjState.Unmatched, resolveInj(null, null, read = true))
    }

    @Test
    fun offOverrideShowsNoRowButKeepsThePicker() {
        assertEquals(InjState.Unmatched, resolveInj("off", "0102990D01", read = true))
    }

    @Test
    fun manualOverrideWorksWithoutACalId() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("pcx150", null, read = false))
    }

    @Test
    fun unknownOverrideFallsBackToAuto() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("bogus", "0102990D01", read = true))
        assertEquals(InjState.Unmatched, resolveInj("bogus", null, read = true))
    }
}
```

- [ ] **Step 2: Run to verify RED**

Push both test files, watch CI. Expected: **failure** with `Unresolved reference 'inIdleWindow'` / `'resolveInj'`.

- [ ] **Step 3: Append the gate, `injFrom`, and the resolver to `Inj.kt`**

Signatures exactly as in Interfaces. The resolver's auto branch is the `when` written in Interfaces; `"off"` maps to `Unmatched` (not `Off`) so the picker stays reachable after the user turns the row off — RF6's counterpart.

- [ ] **Step 4: Run to verify GREEN**

Push, watch CI. Expected: **success, 77/77**.

- [ ] **Step 5: Commit**

`git commit -m "Gate INJ to idle and resolve the fuel table from the cal ID"`

---

### Task 4: `Obd.calibrationId()`

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/obd/Obd.kt` (beside `vehicleInfo()`, ~:265)
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/DemoCarTest.kt`

**Interfaces:**
- Consumes: private `info(pid)` and `ascii()` already in `Obd`.
- Produces (Task 6 relies on): `suspend fun calibrationId(): String?` — service `$0904` only (not the VIN/CVN sweep); first ECU's first 16-byte chunk, ASCII-trimmed; null when nothing answers.

- [ ] **Step 1: Write the failing test**

Append to `DemoCarTest`:

```kotlin
    @Test
    fun readsTheCalibrationIdOnItsOwn() = withCar { obd ->
        obd.probe()
        assertEquals("HEXDRIVE-DEMOCAL", obd.calibrationId())
    }
```

- [ ] **Step 2: Run to verify RED**

Push test-only, watch CI. Expected: **failure** with `Unresolved reference 'calibrationId'`.

- [ ] **Step 3: Implement in `Obd.kt`**

```kotlin
/** The first calibration ID (service $0904) of the first ECU that answers, or null. */
suspend fun calibrationId(): String? =
    info(0x04).values.firstOrNull()?.chunked(16)?.firstOrNull()?.let { ascii(it).trim() }
```

- [ ] **Step 4: Run to verify GREEN**

Push, watch CI. Expected: **success, 78/78**.

- [ ] **Step 5: Commit**

`git commit -m "Read the calibration ID with a dedicated 0904 request"`

---

### Task 5: INJ column in CSV recordings

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/Session.kt` — `class Recording` (:483-500)
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/RecordingTest.kt`

**Interfaces:**
- Consumes: `injMs` (Task 2).
- Produces (Task 6 relies on): `class Recording(val file: File, private val pids: List<Int>, private val inj: Boolean = false)` — default keeps every existing call/test compiling; header appends `"INJ (ms)"` iff `inj`; each `append` appends exactly one more cell iff `inj`, formatted `%.3f` locale US, empty string when `$0C` or `$0B` (or either value) is missing from the row. **Not** idle-gated — the CSV records the computed value whenever both readings exist (spec §3).

- [ ] **Step 1: Write the failing tests**

Append to `RecordingTest`:

```kotlin
    @Test
    fun injColumnAppearsOnlyWhenTheFeatureIsOn() {
        val on = file()
        Recording(on, listOf(0x0C), inj = true)
        assertTrue(on.readLines().first().endsWith(",\"INJ (ms)\""))
        val off = file()
        Recording(off, listOf(0x0C))
        assertFalse(off.readLines().first().contains("INJ"))
    }

    @Test
    fun injCellIsComputedFromTheRowRpmAndMap() {
        val f = file()
        Recording(f, listOf(0x0C, 0x0B), inj = true).append(
            mapOf(0x0C to Reading(1700.0, "1700"), 0x0B to Reading(40.0, "40")),
        )
        assertTrue(f.readLines()[1].endsWith(",2.106"))
    }

    @Test
    fun injCellIsEmptyWhenEitherReadingIsMissing() {
        val f = file()
        Recording(f, listOf(0x0C), inj = true).append(mapOf(0x0C to Reading(1700.0, "1700")))
        assertTrue(f.readLines()[1].matches(Regex("""\d+\.\d{2},1700\.000,""")))
    }

    @Test
    fun injCellIsWrittenOutsideIdleToo() {
        val f = file()
        Recording(f, listOf(0x0C, 0x0B), inj = true).append(
            mapOf(0x0C to Reading(3000.0, "3000"), 0x0B to Reading(40.0, "40")),
        )
        assertTrue("CSV is not idle-gated: ${f.readLines()[1]}", f.readLines()[1].split(",").last().matches(Regex("""\d+\.\d{3}""")))
    }
```

- [ ] **Step 2: Run to verify RED**

Push test-only, watch CI. Expected: **failure** with `No parameter named 'inj'`.

- [ ] **Step 3: Implement in `Session.kt`**

Add constructor param `private val inj: Boolean = false`. In `init`, header becomes `listOf("time_s") + pids.map { … } + if (inj) listOf("INJ (ms)") else emptyList()`. In `append`, cells gain `+ if (inj) listOf(injCell(row)) else emptyList()`, with:

```kotlin
private fun injCell(row: Map<Int, Reading>): String {
    val rpm = row[0x0C]?.value ?: return ""
    val map = row[0x0B]?.value ?: return ""
    return String.format(Locale.US, "%.3f", injMs(rpm, map))
}
```

Add `import io.github.paisupervip.hexdrive.obd.injMs` to `Session.kt`.

- [ ] **Step 4: Run to verify GREEN**

Push, watch CI. Expected: **success, 82/82** — and note this is the final test count; Tasks 6-7 add none.

- [ ] **Step 5: Commit**

`git commit -m "Log the INJ column to CSV recordings"`

---

### Task 6: Session wiring (detection, sweep, per-sweep value)

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/Session.kt` — `Session` class + `Prefs`

**Interfaces:**
- Consumes: `resolveInj`, `injFrom`, `InjState`, `InjReading`, `PCX150_K97F` (Task 3); `Obd.calibrationId()` (Task 4); `Recording(file, pids, inj)` (Task 5).
- Produces (Task 7 relies on): `val inj: StateFlow<InjState>`, `val injReading: StateFlow<InjReading?>`, `fun setInjOverride(value: String?)`; `Prefs.injOverride: String?` (`null` = auto, `"pcx150"` = force on, `"off"` = force off).

- [ ] **Step 1: State + Prefs**

In `Session`, beside the other flows:

```kotlin
private val _inj = MutableStateFlow(resolveInj(prefs.injOverride, null, read = false))
val inj: StateFlow<InjState> = _inj.asStateFlow()

private val _injReading = MutableStateFlow<InjReading?>(null)
val injReading: StateFlow<InjReading?> = _injReading.asStateFlow()

@Volatile private var lastCalId: String? = null
@Volatile private var calRead = false
```

In `Prefs`, beside `maintenance`:

```kotlin
/** Fuel table for the INJ readout: null = auto-detect, "pcx150" = force on, "off" = never. */
var injOverride: String?
    get() = p.getString("injOverride", null)
    set(v) = p.edit().putString("injOverride", v).apply()
```

- [ ] **Step 2: Detection after probe (RF1/RF2)**

```kotlin
/** Reads the calibration ID once per connection; never blocks the Ready state (RF2). */
private fun detectInj() {
    scope.launch {
        val cal = request { it.calibrationId() }.getOrNull()
        lastCalId = cal
        calRead = true
        _inj.value = resolveInj(prefs.injOverride, cal, read = true)
    }
}
```

Call `detectInj()` as the **last line of `publish()`** (so both `connect()` and the reconnect path run it). It is fire-and-forget: `publish()` must not await it.

```kotlin
fun setInjOverride(value: String?) {
    prefs.injOverride = value
    _inj.value = resolveInj(value, lastCalId, calRead)
}
```

- [ ] **Step 3: Force `$0C`/`$0B` into the sweep (RF4)**

```kotlin
/** INJ needs RPM and MAP every sweep, whether or not the screen watches them. */
private fun withInjPids(pids: List<Int>): List<Int> =
    if (_inj.value !is InjState.Active) pids
    else pids + listOf(0x0C, 0x0B).filterNot { it in pids }
```

In `startPolling`, change only the sweep line to `val sweep = responsiveness.sweep(withInjPids(pids))`. The `watched !== pids` identity check and `val probed = pid !in pids` stay on the untouched snapshot `pids` (RF4).

- [ ] **Step 4: Per-sweep value + recording flag**

In `startPolling`, immediately before `_recording.value?.append(row)`:

```kotlin
_injReading.value = if (_inj.value is InjState.Active) injFrom(row) else null
```

`startRecording()` becomes:

```kotlin
fun startRecording() {
    val pids = watched.ifEmpty { return }
    val cols = withInjPids(pids)
    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    val file = RecordingLibrary.uniqueFile(File(context.filesDir, "recordings"), stamp)
    _recording.value = Recording(file, cols, inj = _inj.value is InjState.Active)
}
```

In `disconnect()`, add to the resets: `_injReading.value = null`, `lastCalId = null`, `calRead = false`, `_inj.value = resolveInj(prefs.injOverride, null, read = false)` (per-car state must not leak into the next connection).

Imports needed in `Session.kt`: `InjReading`, `InjState`, `injFrom`, `resolveInj` (from `.obd`).

- [ ] **Step 5: Verify the suite**

Push, watch CI. Expected: **success, 82/82** (wiring only — Context-bound; RF1/RF2/RF4 checked at Task 8).

- [ ] **Step 6: Commit**

`git commit -m "Wire INJ detection and per-sweep computation into Session"`

---

### Task 7: UI — INJ row, picker, vehicle line

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/ui/LiveScreen.kt` — `Dashboard` (new items before `RecordButton`, new dialog state)
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/ui/VehicleScreen.kt` — ECU panel (~:104-113)

**Interfaces:**
- Consumes: `session.inj`, `session.injReading`, `session.setInjOverride` (Task 6); `InjState`, `PCX150_K97F`, `PCX150_LABEL`, `fmt` (Tasks 1/3).
- Produces: nothing further.

- [ ] **Step 1: INJ row + picker hint in `Dashboard`**

Collect `val inj by session.inj.collectAsState()` and `val injReading by session.injReading.collectAsState()`; add `var pickingInj by rememberSaveable { mutableStateOf(false) }`.

Insert two `item { … }` blocks **after** the gauge/sensors `if (!showAll) … else …` block and **before** `item { RecordButton(...) }` (visible in both tabs):

```kotlin
if (inj is InjState.Active) item {
    Panel(padding = 0) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("เวลาฉีดน้ำมัน (INJ · ตารางโรงงาน)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                injReading?.let { if (it.atIdle) "${fmt(it.ms, 2)} ms" else "—" } ?: "…",
                style = MaterialTheme.typography.bodyMedium.merge(Numbers),
                color = Palette.sky,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.9f),
            )
        }
    }
}
if (inj is InjState.Unmatched) item {
    TextButton(onClick = { pickingInj = true }, modifier = Modifier.fillMaxWidth()) {
        Text("เลือกตารางเชื้อเพลิงเพื่อแสดงค่า INJ")
    }
}
```

State arms: `Active` → row (gated `—` outside idle, `…` while a reading is missing); `Unmatched` → picker hint only (covers no-match, unanswered `0904`, and user-chosen "off"); `Off` → nothing (RF1).

- [ ] **Step 2: Picker dialog**

`AlertDialog` pattern copied from `SettingsCard`'s protocol dialog. Title `เลือกตารางเชื้อเพลิง`; body text `ระบบอ่านรหัสกล่องควบคุมอัตโนมัติไม่พบตารางที่รองรับ หรือคุณเคยปิดค่า INJ ไว้ — เลือกรุ่นรถเพื่อแสดงค่า`; three radio rows from

```kotlin
val options = listOf(
    null to "ตรวจจับอัตโนมัติ",
    PCX150_K97F.id to PCX150_LABEL,
    "off" to "ปิดการแสดงค่า INJ",
)
```

selected state = `session.prefs.injOverride` captured in `remember` when the dialog opens; on click: `session.setInjOverride(key)` then close. Confirm button `ปิด`. (The "auto" row exists so `"off"` is reversible — without it the picker, once dismissed by choosing "off", would be unreachable.)

- [ ] **Step 3: Vehicle-screen line**

In `VehicleScreen`, collect `val inj by session.inj.collectAsState()`; inside the ECU `Panel`, immediately after `e.calibrations.forEach { KeyValue("รหัสการปรับเทียบ", it, mono = true) }`:

```kotlin
if (inj is InjState.Active) KeyValue("ตารางเชื้อเพลิง (INJ)", PCX150_LABEL, mono = true)
```

Imports: `InjState`, `PCX150_LABEL`, `fmt` (LiveScreen); `InjState`, `PCX150_LABEL` (VehicleScreen).

- [ ] **Step 4: Verify, commit**

Push, watch CI. Expected: **success, 82/82** (Compose compiles via `assembleDebug`).
`git commit -m "Show the INJ row and the fuel-table picker on screen"`

---

### Task 8: Final CI + author self-review (disclosed)

**Files:** none new.

- [ ] **Step 1: Final CI**

`git push origin main && gh run list -R PAI-SUPERVVIP/OBD --limit 3`, then `gh run watch <id> -R PAI-SUPERVVIP/OBD --exit-status`. Expected: green, artifact `HEXDRIVE-APK`, **82 tests**.

- [ ] **Step 2: Review Focus pass (author self-review — disclosed)**

Work through RF1–RF6 in the diff, each as a named check:

- **RF1** `Session` field initializers show `resolveInj(prefs.injOverride, null, read = false)`; `read = true` appears only inside `detectInj`; `InjGateTest`/`CalIdMatchTest` pin `Off` before the read.
- **RF2** grep `detectInj` — exactly one definition, called from `publish()`, body is `scope.launch { … }`, no `await`/`suspend` call in `publish` itself; `request { … }.getOrNull()` swallows a failed read.
- **RF3** `Recording` — one `val inj` drives both the header expression and the append expression; grep shows no other place writes cells; `pids.map` ignores row keys outside the column list.
- **RF4** `startPolling` — `watched !== pids` and `pid !in pids` still reference the untouched `pids` snapshot; only `responsiveness.sweep(withInjPids(pids))` is derived.
- **RF5** `Inj.kt` — the `t` formula has the equal-axis guard (`t = 0`); `InjLookupTest.clampsOutsideTheAxes` equality assertion fails on NaN.
- **RF6** `CalIdMatchTest.otherPcxCalIdsDoNotMatch` includes `HEXDRIVE-DEMOCAL`; `LiveScreen` renders a row only for `is InjState.Active` and the hint only for `is InjState.Unmatched`.

- [ ] **Step 3: Close out**

`git status --short` (clean). Report commits, CI run id, 82 tests, RF results, and the disclosure that author self-review was the review used.

---

## Self-Review Notes (plan author)

- **Spec coverage:** §1 table → Task 1; §2 bilinear+clamp+dead time → Task 2, null path → Task 3; §3 idle gate (display) + ungated CSV → Tasks 3/7 and Task 5 test 4; §4 auto-detect + Thai picker + Prefs precedence → Tasks 3/4/6/7; §5 UI row + optional vehicle line → Task 7; §6 CSV column → Task 5; §7 file list → all tasks; spec Testing section → Tasks 1-5; out-of-scope items touched by nothing.
- **Deviations from the spec, disclosed:** the picker gained a third "ตรวจจับอัตโนมัติ" option (spec listed two) because `"off"` persists and would otherwise make the picker unreachable; `resolveInj` takes an explicit `read: Boolean` so no hint flashes before the cal-ID attempt (spec §4 implies this but does not name it); hint string is neutral (`เลือกตารางเชื้อเพลิงเพื่อแสดงค่า INJ`) because it now also serves the user who chose "off".
- **Decisions the executor cannot make** are pinned: exact offsets and generator command, exact signatures (`injMs`, `inIdleWindow`, `injFrom`, `resolveInj`, `calibrationId`, `Recording(inj)`, `withInjPids`, `setInjOverride`), exact test code with exact numbers (2.106, 2.1155, 1.3355, 7.044…), exact Thai strings, exact state-transition rules, exact CI commands and expected counts (61/66/77/78/82).
- **Bodies appear only** where signature + tests do not determine them: the cell-lookup rule (Task 2, ambiguous because of duplicate 9600 rows) and the resolver `when` (Task 3, spelled out). Everything else is signature + test.
- **Proportion:** 8 tasks, ~560 lines; the spec is ~150 lines — the excess is almost entirely verbatim test code and the extraction command, which are the plan's irreducible copy. No task repeats another's code; cross-task wiring goes through Interfaces blocks.
- **Known gap, accepted:** Session/Compose wiring (Tasks 6/7) has no unit test (no Robolectric allowed); RF1-RF4/RF6 are its substitute, exactly as the spec's constraints require.
