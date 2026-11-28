# Thai Labels Everywhere (Phase 2) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Every label a person reads on the phone's screen becomes Thai (PIDs, readiness monitors, DTC descriptions, kind/area labels, freeze-frame and status rows), while CSV export and the mechanic's share report stay English.

**Architecture:** Extend the phase-1 display-layer pattern: Thai maps beside each English data set plus a `.display` accessor per type. English fields (`Pid.name`, `Monitor.name`, `Dtc.description`, `DtcKind.title/note`) are never touched, so report sites are isolated by construction. Copy comes from the approved appendix, transcribed exactly.

**Tech Stack:** Kotlin, JUnit 4, Jetpack Compose (wiring only), GitHub Actions CI.

**Specs:**
- `docs/superpowers/specs/2026-11-28-thai-labels-everywhere-design.md` (design, approved)
- `docs/superpowers/specs/2026-11-28-thai-copy-appendix.md` (all copy, approved — transcribe exactly, never paraphrase)

## Global Constraints

- `minSdk = 23`, `targetSdk = 35`, `compileSdk = 37` — unchanged.
- No new dependencies of any kind (this rules out Compose UI tests).
- Report/CSV English sites must remain English, byte-for-byte: `Session.kt:370`, `CodesScreen.kt:295`, `:296`, `:301`, `:306`.
- Thai strings are copy from the appendix file — exact transcription, no "improvements" en route.
- The 15 phase-1 labels in appendix §A are frozen (incl. `0x06` = `การปรับชดเชยการฉีดน้ำมันระยะสั้น (STFT)`).
- What appears on the live screen stays decided only by `session.supported`; ordering (`LIVE_ORDER`/`orderLive`) is untouched.
- Work on `main`, commit per task, push; CI (`.github/workflows/build.yml`, runs `testDebugUnitTest assembleDebug`) is the authoritative gate.
- Verification command: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`. If a local run is interrupted (server restart precedent from phase 1), push the commit and use the CI run as the RED/GREEN evidence instead.
- First commit of the work: the two spec files plus this plan (docs only).

## Review Focus

Input classes/failure modes no single task's tests fully exercise — checked here, with the test or gate that pins each:

1. **A future PID definition added without a Thai label** (label set drifts behind the data) → Task 1 test `everyDefinedPidHasAThaiLabel` asserts the definition→label direction, not just label→definition.
2. **Approved phase-1 copy overwritten while transcribing 86 new labels** → Task 1 test `approvedPhaseOneLabelsUnchanged` pins `0x06` and `0x44` strings.
3. **Diesel readiness variant** (different monitor-name set, `Reserved` names skipped) missing labels → Task 2 test builds `Readiness` for both spark and diesel and requires a label for every monitor produced.
4. **Thai leaking into the report or CSV** → Task 3 tests pin English beside Thai for the same object (`dtc.display` vs `dtc.description`, `displayTitle` vs `title`); Task 4 must not touch the four report lines — the whole-branch review re-checks all six report sites by name.
5. **Generated DTC sentences** (per-cylinder P0301–P0312/P0201–P0212, unknown-code fallback) staying English because only the 208-entry map was translated → Task 3 test `generatedDtcSentencesAreThai`.

The 6 on-screen wiring lines in Task 4 are Compose and carry no unit test (spec: no new dependencies); the gate is compilation + the full suite + the whole-branch review, which checks each wired site against the spec's site table.

---

### Task 1: Every defined PID gets a Thai label

**Files:**
- Modify: `app/src/main/java/io/github/foadsf/openobd/obd/Pids.kt` (`TH_NAMES` at :200, new `knownPidIds()` beside `isKnownPid` at :240)
- Test: `app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt`

**Interfaces:**
- Consumes: `TH_NAMES`, `isKnownPid`, `pidInfo`, `hex2` (existing); copy from appendix §B (86 rows) and §A (frozen 15).
- Produces: `val TH_NAMES: Map<Int, String>` with exactly 101 entries; `fun knownPidIds(): List<Int>` (every id defined by `PID_LIST`, in list order).
- Downstream: Task 4 relies on `pidInfo(id).display` being Thai for every defined PID; Task 1's tests rely on `knownPidIds()`.

- [ ] **Step 1: Write the failing tests**

Add to `PidLabelTest.kt`, together with `import org.junit.Assert.assertNotEquals` (the file's other Assert imports stay):

```kotlin
@Test
fun everyDefinedPidHasAThaiLabel() {
    val ids = knownPidIds()
    assertEquals(ids.size, TH_NAMES.size)
    ids.forEach { assertTrue("PID ${hex2(it)} missing Thai label", it in TH_NAMES) }
    TH_NAMES.forEach { (id, label) ->
        assertTrue("PID ${hex2(id)} has no definition", isKnownPid(id))
        assertTrue("PID ${hex2(id)} label is blank", label.isNotBlank())
    }
}

@Test
fun approvedPhaseOneLabelsUnchanged() {
    assertEquals("การปรับชดเชยการฉีดน้ำมันระยะสั้น (STFT)", pidInfo(0x06).display)
    assertEquals("ส่วนผสมระหว่างอากาศต่อน้ำมันเชื้อเพลิง", pidInfo(0x44).display)
    assertEquals("สถานะของเกียร์", pidInfo(0xA4).display)
}
```

- [ ] **Step 2: Run tests, expect RED**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: compile failure `Unresolved reference 'knownPidIds'` (and the size assertion would fail — only 15 of 101 labels exist).

- [ ] **Step 3: Implement**

In `Pids.kt`: transcribe the 86 rows of appendix §B into `TH_NAMES` after the existing 15 (keys ascending is fine; do not reorder or edit the original 15). Add beside `isKnownPid`:

```kotlin
/** Every id defined by [PID_LIST], in list order — for tests that check label coverage. */
fun knownPidIds(): List<Int> = PID_LIST.map { it.id }
```

- [ ] **Step 4: Run tests, expect GREEN (whole suite)**

Run: same command. Expected: `BUILD SUCCESSFUL`, 33 tests, 0 failures (31 existing + 2 new).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/foadsf/openobd/obd/Pids.kt app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt
git commit -m "Add Thai labels for every defined PID"
```

---

### Task 2: Readiness monitor labels

**Files:**
- Modify: `app/src/main/java/io/github/foadsf/openobd/obd/Monitors.kt` (beside `Monitor` at :6; `decodeReadiness` at :33)
- Test: `app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt`

**Interfaces:**
- Consumes: `Monitor` data class, `decodeReadiness(b: IntArray): Readiness`; copy from appendix §C (16 rows, keyed by the exact English `Monitor.name`).
- Produces: `val MONITOR_TH: Map<String, String>`; `val Monitor.display: String` (falls back to `name`).
- Downstream: Task 4 wires `CodesScreen.kt:281` to `m.display`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun everyReadinessMonitorHasAThaiLabel() {
    val spark = decodeReadiness(intArrayOf(0x00, 0x00, 0xFF, 0xFF))
    val diesel = decodeReadiness(intArrayOf(0x00, 0x08, 0xFF, 0xFF))
    val monitors = (spark.monitors + diesel.monitors).distinctBy { it.name }
    assertTrue("expected the full monitor set", monitors.size >= 16)
    monitors.forEach { m ->
        assertTrue("monitor ${m.name} missing Thai label", m.name in MONITOR_TH)
        assertNotEquals("monitor ${m.name} label fell back to English", m.name, m.display)
    }
}
```

- [ ] **Step 2: Run tests, expect RED**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: compile failure `Unresolved reference 'MONITOR_TH'` / `'display'`.

- [ ] **Step 3: Implement**

In `Monitors.kt`: add `MONITOR_TH` with the 16 appendix §C rows (keys = English names verbatim, including `EGR / VVT system`), and on `Monitor`:

```kotlin
/** Thai label for on-screen readiness lists; [name] stays English for the report. */
val display: String get() = MONITOR_TH[name] ?: name
```

- [ ] **Step 4: Run tests, expect GREEN (whole suite)**

Run: same command. Expected: `BUILD SUCCESSFUL`, 34 tests, 0 failures.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/foadsf/openobd/obd/Monitors.kt app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt
git commit -m "Add Thai labels for readiness monitors"
```

---

### Task 3: Thai DTC descriptions, kind labels, area phrases

**Files:**
- Modify: `app/src/main/java/io/github/foadsf/openobd/obd/Dtc.kt` (`DtcKind` at :11, `Dtc` at :17, `dtcArea` at :23, `describeDtc` at :47, `DTC_TEXT` at :59)
- Test: `app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt`

**Interfaces:**
- Consumes: `DTC_TEXT` (private, 208 codes), `Dtc`, `DtcKind`, `dtcArea`; copy from appendix §D (208 + 3 sentences), §E (3 kinds), §F (14 phrases).
- Produces:
  - `val DTC_TH: Map<String, String>` (208 keys) + `fun knownDtcCodes(): List<String>`
  - `fun describeDtcTh(code: String): String` — mirrors `describeDtc`'s three branches with Thai sentences from §D
  - `val Dtc.display: String`
  - `DtcKind(val title, val service, val note, val titleTh, val noteTh)` + `val displayTitle` / `val displayNote`
  - `dtcArea()` returns Thai (in place — screen-only, per spec)
- Downstream: Task 4 wires `CodesScreen.kt:116/118/231` to `displayTitle`/`displayNote`/`display`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun everyKnownDtcHasAThaiDescription() {
    val codes = knownDtcCodes()
    assertEquals(codes.size, DTC_TH.size)
    codes.forEach { code ->
        assertTrue("DTC $code missing Thai description", code in DTC_TH)
        assertTrue("DTC $code Thai description blank", DTC_TH[code]!!.isNotBlank())
    }
}

@Test
fun thaiAndEnglishDtcDescriptionsCoexist() {
    val d = Dtc("P0171", DtcKind.STORED, "ECU1")
    assertEquals("ส่วนผสมบางเกินไป (ธนาคาร 1)", d.display)
    assertEquals("System too lean (bank 1)", d.description)
}

@Test
fun generatedDtcSentencesAreThai() {
    assertEquals("ตรวจพบการติดสะดุดของกระบอกสูบ 5", describeDtcTh("P0305"))
    assertEquals("วงจรหัวฉีดกระบอกสูบ 7 ทำงานผิดพลาด", describeDtcTh("P0207"))
    assertTrue("fallback must be Thai", describeDtcTh("P9999").startsWith("ไม่มีคำอธิบาย"))
    // English side untouched
    assertEquals("Cylinder 5 misfire detected", describeDtc("P0305"))
    assertEquals("No description in the built-in list. Look it up online or in the workshop manual.", describeDtc("P9999"))
}

@Test
fun kindLabelsAreThaiOnScreenAndEnglishInReports() {
    assertEquals("Stored", DtcKind.STORED.title)
    assertEquals("จัดเก็บแล้ว", DtcKind.STORED.displayTitle)
    DtcKind.entries.forEach { k ->
        assertTrue("${k.title} missing Thai title", k.displayTitle.isNotBlank())
        assertNotEquals(k.note, k.displayNote)
    }
}

@Test
fun areaIsThai() {
    assertEquals("มาตรฐานสากล · การวัดเชื้อเพลิงและอากาศ", dtcArea("P0171"))
}
```

- [ ] **Step 2: Run tests, expect RED**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`
Expected: compile failure `Unresolved reference 'knownDtcCodes'` / `'describeDtcTh'` / `'display'` / `'displayTitle'`, plus the `areaIsThai` assertion failing against the English phrases.

- [ ] **Step 3: Implement**

In `Dtc.kt`, in this order:

1. `DtcKind` — append `titleTh`/`noteTh` as the 4th/5th constructor params with appendix §E copy, plus `val displayTitle get() = titleTh` and `val displayNote get() = noteTh`. Existing `title`/`service`/`note` untouched.
2. `Dtc` — add `val display: String get() = DTC_TH[code] ?: describeDtcTh(code)`; `description` untouched.
3. `dtcArea()` — replace the English phrases with appendix §F verbatim (structure `$owner · $system` unchanged).
4. `describeDtcTh(code)` — copy `describeDtc`'s control flow: `DTC_TH[code]`, then per-cylinder `P03`/`P02` branches with the §D template sentences, then the §D fallback sentence.
5. `DTC_TH` map — transcribe the 208 appendix §D rows.
6. `fun knownDtcCodes(): List<String> = DTC_TEXT.keys.toList()` beside `describeDtc`.

- [ ] **Step 4: Run tests, expect GREEN (whole suite)**

Run: same command. Expected: `BUILD SUCCESSFUL`, 39 tests, 0 failures.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/foadsf/openobd/obd/Dtc.kt app/src/test/java/io/github/foadsf/openobd/PidLabelTest.kt
git commit -m "Add Thai DTC descriptions, kind titles and area phrases"
```

---

### Task 4: Wire the display form into the on-screen sites

**Files:**
- Modify: `app/src/main/java/io/github/foadsf/openobd/ui/CodesScreen.kt:116` (`kind.title`), `:118` (`kind.note`), `:132` (`pid.name`), `:231` (`dtc.description`), `:281` (`m.name`)
- Modify: `app/src/main/java/io/github/foadsf/openobd/ui/VehicleScreen.kt:98` (`pidInfo(pid).name`)

**Interfaces:**
- Consumes: `Pid.display` (Task 1), `Monitor.display` (Task 2), `Dtc.display`, `DtcKind.displayTitle/displayNote` (Task 3).
- Produces: nothing — leaf wiring. Report lines `CodesScreen.kt:295/296/301/306` and `Session.kt:370` are explicitly out of scope.

- [ ] **Step 1: Switch the six sites**

One-line edits per site, exactly:

| Site | From | To |
|---|---|---|
| `CodesScreen.kt:116` | `kind.title` | `kind.displayTitle` |
| `CodesScreen.kt:118` | `kind.note` | `kind.displayNote` |
| `CodesScreen.kt:132` | `pid.name` | `pid.display` |
| `CodesScreen.kt:231` | `dtc.description` | `dtc.display` |
| `CodesScreen.kt:281` | `m.name` | `m.display` |
| `VehicleScreen.kt:98` | `pidInfo(pid).name` | `pidInfo(pid).display` |

`CodesScreen.kt:132` sits inside the freeze-frame panel; confirm from surrounding code that it is the on-screen `KeyValue` loop, not the share-report builder at `:301` before editing.

- [ ] **Step 2: Compile + full suite**

Run: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest assembleDebug`
Expected: `BUILD SUCCESSFUL`, 39 tests, 0 failures, APK at `app/build/outputs/apk/debug/app-debug.apk`. If interrupted by a server restart, push first and take this evidence from the CI run instead (Global Constraints).

- [ ] **Step 3: Self-check the four report sites are untouched**

Run: `grep -n "kind.title\|dtc.description\|pid.name\|m.name" app/src/main/java/io/github/foadsf/openobd/ui/CodesScreen.kt`
Expected: matches remain only at `:295`, `:296`, `:301`, `:306`.

- [ ] **Step 4: Commit, push, watch CI**

```bash
git add app/src/main/java/io/github/foadsf/openobd/ui/CodesScreen.kt app/src/main/java/io/github/foadsf/openobd/ui/VehicleScreen.kt
git commit -m "Show Thai labels on the codes, freeze-frame and status screens"
git push origin main
```

Then `gh run watch <id> -R PAI-SUPERVVIP/OBD --exit-status` → green run with `> Task :app:testDebugUnitTest` and `BUILD SUCCESSFUL`.

---

## Self-review record

- Spec coverage: goals 1–4 → Tasks 1, 2, 3, 4+CI; the design's site table (7 rows) → Task 3 owns `dtcArea`, Task 4 owns the other 6; report-isolation constraint → Task 3 tests + Task 4 Step 3; test accessors → Tasks 1 and 3.
- Copy is referenced from the appendix by section, never re-typed into the plan (the appendix is the copy's single source of truth).
- Type/name consistency: `display` on all three types; `displayTitle`/`displayNote` on `DtcKind` (matching `display`, not `titleTh` as a call site).
- Test counts: 31 existing → +2 (T1) → +1 (T2) → +5 (T3) = 39.
