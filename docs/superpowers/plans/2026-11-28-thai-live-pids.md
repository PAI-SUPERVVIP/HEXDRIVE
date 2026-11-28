# Thai Live Sensor Labels Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show the live-sensor list with Thai labels in a fixed, familiar order, without ever displaying a value the vehicle did not say it supports.

**Architecture:** A `TH_NAMES` map beside `PID_LIST` in `Pids.kt` feeds a new `Pid.display` property; a `LIVE_ORDER` list plus a pure `orderLive()` function order the live screen without touching the vehicle's supported-bitmap filter. The Live screen and gauge picker switch to `display`, and one fixed MIL row sits above the list.

**Tech Stack:** Kotlin, Jetpack Compose, JUnit 4, Gradle 9.8.1 / AGP 9.4.1, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-11-28-thai-live-pids-design.md`

## Global Constraints

- `minSdk = 23`, `targetSdk = 35`, `compileSdk = 37` — do not change.
- `Pid.name` stays English and keeps feeding the CSV header (`Session.kt:370`), the freeze-frame panel (`CodesScreen.kt:132`), the share report (`CodesScreen.kt:301`) and monitor names (`CodesScreen.kt:306`).
- What appears on the live screen is decided only by `session.supported`, filled in `Session.kt:131`. Do not widen that filter.
- No invented PIDs and no Honda manufacturer PIDs. Seven rows of the reference list have no standard PID and are absent from `LIVE_ORDER` — nothing is substituted for them.
- No new dependencies.
- Thai label strings are copy: use them exactly as given, character for character.

## Review Focus

1. **A vehicle reports a PID OpenOBD has no definition for** — `pidInfo()` must still show raw bytes under an English `PID NN` name, with no Thai label. *Test: `undefinedPidStaysRaw` in Task 1.*
2. **`readiness` is null** (codes not yet scanned) — no MIL row may render, because a fabricated `เปิด`/`ปิด` would be a lie. *Test: `milTextIsNullWhenReadinessIsUnknown` in Task 1.*
3. **A Thai label leaking into the CSV or the mechanic's report** — `name` must remain English while `display` is Thai. *Test: `englishNameSurvivesForReports` in Task 1.*
4. **Ordering dropping, duplicating or inventing a PID** — `orderLive` must be a permutation of its input. *Test: `orderLiveIsAPermutationOfItsInput` in Task 1.*
5. **A supported set that only partly overlaps `LIVE_ORDER`** — listed ids first in declared order, everything else after in ascending PID order, and nothing outside the input. *Test: `orderLiveSortsListedFirstThenAscending` in Task 1.*

---

### Task 1: Thai labels, live ordering and MIL text (data layer)

**Files:**
- Modify: `app/src/main/java/io/github/foadsf/openobd/obd/Pids.kt` — add `TH_NAMES`, `isKnownPid`, `LIVE_ORDER`, `orderLive`, and the `Pid.display` property
- Modify: `app/src/main/java/io/github/foadsf/openobd/obd/Monitors.kt` — add `milText` beside `Readiness`
- Test: `app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt` (new)

**Interfaces:**
- Consumes: `pidInfo(id: Int): Pid`, `Readiness(milOn, dtcCount, compressionIgnition, monitors)`, `hex2(v: Int): String` — all already public in `io.github.foadsf.openobd.obd`
- Produces:
  - `val TH_NAMES: Map<Int, String>` — 15 entries, keys are PIDs in `PID_LIST`
  - `val Pid.display: String` — Thai label, falling back to `name`
  - `fun isKnownPid(id: Int): Boolean`
  - `val LIVE_ORDER: List<Int>` — 15 ids, no duplicates
  - `fun orderLive(supported: Iterable<Int>): List<Int>` — pure, no side effects
  - `fun milText(readiness: Readiness?): String?` — `"เปิด"` / `"ปิด"` / `null`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt`:

```kotlin
package io.github.foadsf.openobd

import io.github.foadsf.openobd.obd.LIVE_ORDER
import io.github.foadsf.openobd.obd.Monitor
import io.github.foadsf.openobd.obd.Readiness
import io.github.foadsf.openobd.obd.TH_NAMES
import io.github.foadsf.openobd.obd.hex2
import io.github.foadsf.openobd.obd.isKnownPid
import io.github.foadsf.openobd.obd.milText
import io.github.foadsf.openobd.obd.orderLive
import io.github.foadsf.openobd.obd.pidInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PidLabelTest {
    @Test
    fun thaiLabelsAreBackedByRealPids() {
        assertEquals(15, TH_NAMES.size)
        TH_NAMES.forEach { (id, label) ->
            assertTrue("PID ${hex2(id)} has no definition", isKnownPid(id))
            assertTrue("PID ${hex2(id)} label is blank", label.isNotBlank())
        }
    }

    @Test
    fun displayFallsBackToEnglishName() {
        assertEquals("รอบเครื่องยนต์", pidInfo(0x0C).display)
        assertEquals("Engine load", pidInfo(0x04).display)
        assertEquals(pidInfo(0x04).name, pidInfo(0x04).display)
    }

    @Test
    fun englishNameSurvivesForReports() {
        assertEquals("Engine speed", pidInfo(0x0C).name)
        assertEquals("Engine load", pidInfo(0x04).name)
        assertEquals("Short-term fuel trim B1", pidInfo(0x06).name)
    }

    @Test
    fun undefinedPidStaysRaw() {
        assertFalse(isKnownPid(0x69))
        assertEquals("PID 69", pidInfo(0x69).name)
        assertEquals("PID 69", pidInfo(0x69).display)
    }

    @Test
    fun liveOrderHasNoUnknownOrDuplicateIds() {
        assertEquals(15, LIVE_ORDER.size)
        assertEquals(LIVE_ORDER.toSet().size, LIVE_ORDER.size)
        LIVE_ORDER.forEach { assertTrue("PID ${hex2(it)} has no definition", isKnownPid(it)) }
    }

    @Test
    fun orderLiveIsAPermutationOfItsInput() {
        val given = listOf(0x0D, 0x04, 0x0C, 0x69)
        assertEquals(given.size, orderLive(given).size)
        assertEquals(given.toSet(), orderLive(given).toSet())
        assertEquals(emptyList<Int>(), orderLive(emptyList()))
    }

    @Test
    fun orderLiveSortsListedFirstThenAscending() {
        val supported = listOf(0x69, 0x0D, 0x04, 0x0C, 0x05)
        assertEquals(listOf(0x0C, 0x05, 0x0D, 0x04, 0x69), orderLive(supported))
    }

    @Test
    fun milTextIsNullWhenReadinessIsUnknown() {
        assertNull(milText(null))
    }

    @Test
    fun milTextReportsTheLamp() {
        val on = Readiness(true, 2, false, listOf(Monitor("Misfire", true, true)))
        val off = Readiness(false, 0, false, emptyList())
        assertEquals("เปิด", milText(on))
        assertEquals("ปิด", milText(off))
    }

    @Test
    fun decodeSmoke() {
        assertEquals(2000.0, pidInfo(0x0C).decode(intArrayOf(0x1F, 0x40)).value!!, 0.0)
        assertEquals(83.0, pidInfo(0x05).decode(intArrayOf(0x7B)).value!!, 0.0)
        assertEquals(100.0, pidInfo(0x11).decode(intArrayOf(0xFF)).value!!, 0.0)
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: FAIL — `unresolved reference: TH_NAMES`, `LIVE_ORDER`, `orderLive`, `milText`, `isKnownPid`, `display`

- [ ] **Step 3: Add `isKnownPid` and `LIVE_ORDER`'s companion functions to `Pids.kt`**

Next to `pidInfo` (around line 199), add:

```kotlin
fun isKnownPid(id: Int): Boolean = id in BY_ID
```

Beside `PID_LIST` (around line 191), add `TH_NAMES` with the fifteen entries from the spec's table, `LIVE_ORDER` in the reference list's order, and:

```kotlin
fun orderLive(supported: Iterable<Int>): List<Int> {
    val given = supported.toSet()
    return LIVE_ORDER.filter { it in given } + given.filter { it !in LIVE_ORDER }.sorted()
}
```

Add to the `Pid` body (line ~25), beside `gaugeable`:

```kotlin
/** Thai label for the live screen; [name] stays English for CSV and reports. */
val display: String get() = TH_NAMES[id] ?: name
```

- [ ] **Step 4: Add `milText` to `Monitors.kt`**

Beside `Readiness` (around line 20). It lives in `obd` rather than `ui` on purpose: no Compose dependency, so the unit test can call it.

```kotlin
/** Thai label for the malfunction-indicator lamp, or null when codes have not been read yet. */
fun milText(readiness: Readiness?): String? = readiness?.let { if (it.milOn) "เปิด" else "ปิด" }
```

- [ ] **Step 5: Run the test to verify it passes**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: PASS — 10 tests in `PidLabelTest`, plus the 21 existing ones

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/io/github/foadsf/openobd/obd/Pids.kt \
        app/src/main/java/io/github/foadsf/openobd/obd/Monitors.kt \
        app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt
git commit -m "Add Thai live-PID labels, live ordering and MIL text"
```

---

### Task 2: Wire the labels into the live screen

**Files:**
- Modify: `app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt:55-56` (signature), `:117-118` (`Dashboard`), `:126`, `:133`, `:148`, `:183-186`, `:216`
- Modify: `app/src/main/java/io/github/foadsf/openobd/ui/App.kt:112`
- Modify: `app/src/main/java/io/github/foadsf/openobd/ui/Components.kt:186`

**Interfaces:**
- Consumes: `orderLive`, `Pid.display`, `milText` from Task 1; `Results` from `App.kt:72`
- Produces: `fun LiveScreen(session: Session, results: Results)` and `private fun Dashboard(session: Session, results: Results)`

- [ ] **Step 1: Pass `Results` down to `Dashboard`**

Change `LiveScreen(session)` to take `results: Results` and forward it to `Dashboard`. Update the single call site at `App.kt:112` to `Tab.LIVE -> LiveScreen(session, results)`.

- [ ] **Step 2: Order and label the list**

Inside `Dashboard`, introduce `val ordered = orderLive(supported)` and use it wherever the list is iterated or sampled: `gaugeable`, `watched` in the `showAll` branch, and the `supported.forEachIndexed` loop at line 183. Leave the "เซนเซอร์ทั้งหมด (${supported.size})" counter reading `supported.size` — it reports what the vehicle supports, not how the rows are sorted.

- [ ] **Step 3: Switch the three display sites to `display`**

`Text(info.name, ...)` in the list (`LiveScreen.kt:186`), the picker row (`LiveScreen.kt:216`), and the gauge caption (`Components.kt:186`). The CSV, freeze frame and report sites are not in this list — leave them alone.

- [ ] **Step 4: Add the fixed MIL row**

At the top of the `showAll` panel, render one row from `milText(results.readiness)`, skipping the whole row when it returns null. Label the row `หลอดไฟแสดงสถานะความผิดปกติ`, value in `Palette.sky`, `mono` number style to match the rows below.

- [ ] **Step 5: Build and run the suite**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest assembleDebug`
Expected: PASS — 31 tests, `BUILD SUCCESSFUL`

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt \
        app/src/main/java/io/github/foadsf/openobd/ui/App.kt \
        app/src/main/java/io/github/foadsf/openobd/ui/Components.kt
git commit -m "Show Thai labels, reference ordering and the MIL row on the live screen"
```

---

### Task 3: Run the unit tests in CI

**Files:**
- Modify: `.github/workflows/build.yml:48`

**Interfaces:**
- Consumes: the suite from Tasks 1–2
- Produces: a workflow that fails when a unit test fails

- [ ] **Step 1: Add `testDebugUnitTest` to the Build step**

Change the step's `run` from `./gradlew --no-daemon assembleDebug` to `./gradlew --no-daemon testDebugUnitTest assembleDebug`.

- [ ] **Step 2: Push and confirm the run is green**

```bash
git add .github/workflows/build.yml
git commit -m "Run unit tests in CI"
git push origin main
gh run watch --exit-status
```

Expected: `Build OpenOBD APK` completes with every step green, including `Build Debug APK`.

- [ ] **Step 3: Confirm the artifact still uploads**

Run: `gh api repos/PAI-SUPERVVIP/OBD/actions/runs/<run-id>/artifacts -q '.artifacts[].name'`
Expected: `OpenOBD-APK`
