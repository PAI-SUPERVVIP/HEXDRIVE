# Auto-reconnect + Recording Library Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Recover from a dropped Bluetooth link automatically while keeping every CSV recording durable, browsable, shareable and never silently deleted.

**Architecture:** `Session` gains a `Conn.Reconnecting` state driven by a pure `ReconnectPolicy` (backoff schedule, no state) and an `openLink()`/`probe()` split so a retry reuses the transport setup without running `disconnect()`'s state resets. Recordings move from `cacheDir` to `filesDir/recordings/` managed by a pure `RecordingLibrary` (unique names, newest-first listing, header-only pruning); the SAF picker fires only on an explicit user stop.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), kotlinx-coroutines StateFlow, `androidx.core.content.FileProvider`, JUnit4. No new dependencies.

**Spec:** `docs/superpowers/specs/2026-12-01-reconnect-and-recordings-design.md` — the plan argues from the spec; executors read both.

## Global Constraints

- `minSdk 23 / targetSdk 35 / compileSdk 37`.
- **No new dependencies** (no Robolectric, no Compose UI tests). Anything needing an Android `Context` gets no unit test; it is verified by the CI suite plus named Review Focus checks.
- On-screen labels **Thai**; CSV export content stays **English byte-for-byte** (header from `pidInfo(p).name`, never `.display`).
- Existing **50 tests stay green**; target **57** (7 new: 4 policy + 3 library).
- GitHub CI (repo `PAI-SUPERVVIP/OBD`, workflow `Build HEXDRIVE APK`, artifact `HEXDRIVE-APK`) is the authoritative gate — local Gradle is repeatedly killed by server restarts. **RED = push test-only commit, watch CI fail with the named cause; GREEN = push impl, watch CI succeed.**
- `git push origin main && gh run watch <id> -R PAI-SUPERVVIP/OBD` is the evidence path for every RED/GREEN pair.
- No `INTERNET` permission exists and none may be added. LICENSE, Codes/Care/Vehicle share-report paths untouched.
- FileProvider entry must carry `android:exported="false"` and `android:grantUriPermissions="true"`.
- Keep the SDD ledger at `.superpowers/sdd/2026-12-01-reconnect-and-recordings/progress.md`; append a completion line per task.
- Work on `main`; final review is a disclosed author self-review (no subagent reviewer available at Task 7).

## Review Focus

Each line is a failure mode no task's tests can reach (Context-bound wiring); each is pinned by a named check in the task that owns the code.

1. **RF1 — explicit disconnect must not end up offering a save dialog or starting a retry.** `linkLost` must not call `stopRecording`; `disconnect` and user-stop still do. → Task 4.
2. **RF2 — a retry must not wipe learned state.** `supported`, `hidden`, `readings`, `responsiveness` survive a reconnect (retry path never calls `disconnect()`-style resets). → Task 4.
3. **RF3 — an in-flight request failing *because* the user pressed disconnect must not trigger a reconnect (N2).** `disconnect()` sets `_conn = Idle` **before** `closeLink()`; `linkLost` early-returns unless `_conn is Conn.Ready`; `disconnect()` cancels `reconnectJob`. → Task 4.
4. **RF4 — no path deletes a recording except the user's confirmed delete (G3).** `logHandled()` contains no `delete()`; `stopRecording(offerSave = false)` on disconnect/give-up; header-only files deleted only inside `RecordingLibrary.list`. → Tasks 3, 6.
5. **RF5 — the previous feature's guarantees hold.** `watched` built from `ordered`/`slots` only; reveal is display-only; CSV header uses `pidInfo(p).name`. → Task 6.
6. **RF6 — a failed retry attempt changes no state.** `_supported.value = …` guarded by `probe.online`, identical to `connect()`. → Task 4.
7. **RF7 — the Dashboard stays on screen during a retry.** `LiveScreen` renders Dashboard for `Conn.Reconnecting` (stop button still reachable, `watched` unaffected); `startRecording` calls `mkdirs()` + unique-name helper. → Tasks 3, 5.
8. **RF8 — the SAF picker fires only when the user pressed stop.** Grep `_finishedLog.value =` — every non-user-stop caller passes `offerSave = false`. → Tasks 3, 6.

---

### Task 1: `ReconnectPolicy` (pure backoff schedule)

**Files:**
- Create: `app/src/main/java/io/github/paisupervip/hexdrive/ReconnectPolicy.kt`
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/ReconnectPolicyTest.kt`

**Interfaces:**
- Produces (Task 4 relies on): `object ReconnectPolicy` in package `io.github.paisupervip.hexdrive` with `const val MAX: Int = 8` and `fun delayMs(attempt: Int): Long?` — `attempt` is 1-based; returns the delay to wait *before* that attempt; returns `null` when `attempt` is out of range (`< 1` or `> MAX`), which the caller reads as "budget spent, give up". The object holds **no mutable state** — `Session` owns the attempt counter.

- [ ] **Step 1: Write the failing test**

```kotlin
package io.github.paisupervip.hexdrive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReconnectPolicyTest {
    @Test
    fun delayFollowsTheDocumentedSchedule() {
        assertEquals(
            listOf(1_000L, 2_000L, 4_000L, 8_000L, 16_000L, 16_000L, 16_000L, 16_000L),
            (1..8).map { ReconnectPolicy.delayMs(it) },
        )
    }

    @Test
    fun maxAttemptsIsEight() {
        assertEquals(8, ReconnectPolicy.MAX)
    }

    @Test
    fun delayIsNullOutsideTheBudget() {
        assertNull(ReconnectPolicy.delayMs(0))
        assertNull(ReconnectPolicy.delayMs(ReconnectPolicy.MAX + 1))
    }

    @Test
    fun budgetTotalsSeventyNineSeconds() {
        assertEquals(79_000L, (1..ReconnectPolicy.MAX).sumOf { ReconnectPolicy.delayMs(it)!! })
    }
}
```

- [ ] **Step 2: Run to verify RED**

Run: `git add app/src/test/java/io/github/paisupervip/hexdrive/ReconnectPolicyTest.kt && git commit -m "Add ReconnectPolicy tests (red)" && git push origin main`, then `gh run watch <id> -R PAI-SUPERVVIP/OBD --exit-status`.
Expected: **failure** with `Unresolved reference 'ReconnectPolicy'`.

- [ ] **Step 3: Implement `ReconnectPolicy` in `ReconnectPolicy.kt`**

A `object` with `MAX = 8` and `delayMs(attempt: Int): Long?` returning the schedule above (the list is a private `val`; index `attempt - 1`, `null` when out of range). No state, no `var`.

- [ ] **Step 4: Run to verify GREEN**

Same push-and-watch command. Expected: **success, 54/54**.

- [ ] **Step 5: Ledger**

Append to the ledger: `Task 1: complete (commits <a>..<b>, tests: CI RED <id> → Unresolved reference 'ReconnectPolicy', GREEN <id> → success, 54/54)`.

---

### Task 2: `RecordingLibrary` (pure file operations)

**Files:**
- Create: `app/src/main/java/io/github/paisupervip/hexdrive/RecordingLibrary.kt`
- Test: `app/src/test/java/io/github/paisupervip/hexdrive/RecordingLibraryTest.kt`

**Interfaces:**
- Consumes: nothing from Task 1.
- Produces (Tasks 3 and 6 rely on), package `io.github.paisupervip.hexdrive`:
  - `object RecordingLibrary`
  - `fun uniqueFile(dir: File, stamp: String): File` — creates `dir` (`mkdirs`) and returns a not-yet-existing file named `hexdrive-<stamp>.csv`; if that name is taken, returns `hexdrive-<stamp>-1.csv`, then `-2`, … **never** returns a path that exists (so `Recording.init`'s `writeText` can never truncate an earlier recording).
  - `fun list(dir: File): List<File>` — recordings newest-first (by `lastModified()`, descending). Matches only `hexdrive-<stamp>(-n)?.csv`; **deletes** any matched file that has no data row (≤1 line, i.e. header-only — orphaned by process death) and skips it; returns an empty list for a missing or empty dir.

- [ ] **Step 1: Write the failing test**

```kotlin
package io.github.paisupervip.hexdrive

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RecordingLibraryTest {
    private fun dir(): File =
        File.createTempFile("hexdrive-lib", "").apply { delete(); mkdirs() }

    @Test
    fun listsNewestFirstAndDropsHeaderOnlyFiles() {
        val d = dir()
        val withData = File(d, "hexdrive-20261130-090000.csv").apply {
            writeText("\"time_s\",\"Engine RPM (rpm)\"\n0.00,820.000\n")
            setLastModified(1_000L)
        }
        val headerOnly = File(d, "hexdrive-20261130-080000.csv").apply {
            writeText("\"time_s\",\"Engine RPM (rpm)\"\n")
            setLastModified(500L)
        }
        File(d, "notes.txt").writeText("not a recording")

        val listed = RecordingLibrary.list(d)

        assertEquals(listOf(withData), listed)
        assertFalse("header-only orphan must be removed, not listed", headerOnly.exists())
    }

    @Test
    fun suffixesACollidingStampInsteadOfOverwriting() {
        val d = dir()
        RecordingLibrary.uniqueFile(d, "20261201-101500").writeText("first")

        val second = RecordingLibrary.uniqueFile(d, "20261201-101500")

        assertEquals("hexdrive-20261201-101500-1.csv", second.name)
        assertEquals("first", File(d, "hexdrive-20261201-101500.csv").readText())
        assertFalse("the returned path must be free for a new recording", second.exists())
    }

    @Test
    fun emptyDirectoryYieldsEmptyList() {
        assertEquals(emptyList<File>(), RecordingLibrary.list(dir()))
        assertEquals(emptyList<File>(), RecordingLibrary.list(File(dir(), "missing")))
    }
}
```

- [ ] **Step 2: Run to verify RED**

Push test-only, watch CI. Expected: **failure** with `Unresolved reference 'RecordingLibrary'`.

- [ ] **Step 3: Implement `RecordingLibrary` in `RecordingLibrary.kt`**

Signatures exactly as in Interfaces. Regex for matching: `hexdrive-\d{8}-\d{6}(-\d+)?\.csv`. Header-only detection: one pass over the first two lines (do not read the whole file). Sort by `lastModified()` descending.

- [ ] **Step 4: Run to verify GREEN**

Push, watch CI. Expected: **success, 57/57**.

- [ ] **Step 5: Ledger**

Append: `Task 2: complete (…, GREEN <id> → success, 57/57)`.

---

### Task 3: Durable recordings in `Session` (no delete-on-cancel, unique names)

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/Session.kt` — `startRecording()` (~:332), `stopRecording()` (~:344), `logHandled()` (~:350)
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/ui/LiveScreen.kt:286` — stop button callback

**Interfaces:**
- Consumes: `RecordingLibrary.uniqueFile(dir, stamp)` (Task 2).
- Produces (Tasks 4/6 rely on): `fun stopRecording(offerSave: Boolean = false)` — sets `_finishedLog` **only** when `offerSave` is true *and* `rows > 0`; deletes the file when `rows == 0` (header-only carries no data). `logHandled()` clears `_finishedLog` and **never** calls `delete()`.

- [ ] **Step 1: Rewrite `startRecording`, `stopRecording`, `logHandled`**

```kotlin
fun startRecording() {
    val pids = watched.ifEmpty { return }
    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    val file = RecordingLibrary.uniqueFile(File(context.filesDir, "recordings"), stamp)
    _recording.value = Recording(file, pids)
}

/** Stops logging. Only an explicit user stop ([offerSave]) offers the file for export. */
fun stopRecording(offerSave: Boolean = false) {
    val r = _recording.value ?: return
    _recording.value = null
    if (r.rows == 0) { r.file.delete(); return }
    if (offerSave) _finishedLog.value = r.file
}

/** Clears the pending-export prompt; the file itself always stays in the library. */
fun logHandled() { _finishedLog.value = null }
```

- [ ] **Step 2: Update the two remaining call sites**

- `LiveScreen.kt:286`: `onClick = { session.stopRecording(offerSave = true) }` (a plain `session::stopRecording` reference would silently pass the default `false`).
- `Session.kt` `disconnect()`: `stopRecording(offerSave = false)` (explicit, so RF8 reads clearly).

- [ ] **Step 3: Verify the suite**

Push, watch CI. Expected: **success, 57/57** (wiring only — Context-bound, pinned later by RF4/RF7/RF8).

- [ ] **Step 4: Commit and ledger**

```bash
git add app/src/main/java/io/github/paisupervip/hexdrive/Session.kt app/src/main/java/io/github/paisupervip/hexdrive/ui/LiveScreen.kt
git commit -m "Keep recordings in filesDir and never delete on cancel"
```
Ledger: `Task 3: complete (…, GREEN <id> → success, 57/57)`.

---

### Task 4: Reconnect in `Session`

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/Session.kt` — `Conn` (:50-56), `connect()` (:110-154), `disconnect()` (:203-215), `linkLost()` (:239-245), new `startReconnect`/`cancelReconnect`/`openLink`/`probe`

**Interfaces:**
- Consumes: `ReconnectPolicy.MAX`, `ReconnectPolicy.delayMs` (Task 1).
- Produces (Task 5 relies on): `Conn.Reconnecting(val target: Target, val attempt: Int, val max: Int, val reason: String?) : Conn`; `fun cancelReconnect()` — cancels the retry and lands in `Conn.Failed(target, message)` without touching the recording.

- [ ] **Step 1: Add the state + job**

In `Conn`: `data class Reconnecting(val target: Target, val attempt: Int, val max: Int, val reason: String?) : Conn`.
In `Session`: `private var reconnectJob: Job? = null` beside `pollJob`.

- [ ] **Step 2: Extract `openLink` / `probe` from `connect()`**

Move the transport construction + `open()` + `Elm327` + `Obd` + `resetAdapter()` + `voltage()` block (current `connect()` lines 116-134) into:

```kotlin
private suspend fun openLink(target: Target, onStep: (String) -> Unit): Link
private suspend fun runProbe(link: Link): Probe
private fun publish(link: Link, probe: Probe)   // sets _supported only if probe.online, then Conn.Ready
private data class Link(val target: Target, val version: String, val description: String, val layout: String?)
```

- `onStep` lets `connect()` keep its `Conn.Busy(...)` narration while a retry passes a no-op (so the status bar stays on `Reconnecting`).
- `publish` is the single place that writes `_supported.value = o.supported(1).filter(::isLivePid)` — guarded by `probe.online`, exactly as today (RF6). It also builds `Conn.Ready(AdapterInfo(...))` with `probe.protocol.ifEmpty { PROTOCOLS.first { it.first == prefs.protocol }.second }`.
- `connect()` becomes: `openLink(target) { step -> _conn.value = Conn.Busy(target, step) }` → `publish(link, runProbe(link))` → `startPolling()`, in its existing `try/catch` with the same `Conn.Failed` fallback. The `responsiveness.reset()` / `_hidden.value = emptySet()` lines stay in `connect()` only (new connection = possibly a different car), **not** in `openLink`.

- [ ] **Step 3: Guard `linkLost`, add `startReconnect` + `cancelReconnect`**

```kotlin
private fun linkLost(reason: String?) {
    val ready = _conn.value as? Conn.Ready ?: return   // RF3: not Ready → no retry
    pollJob?.cancel()
    closeLink()
    startReconnect(ready.info.target, reason)
}

private fun startReconnect(target: Target, reason: String?) {
    reconnectJob?.cancel()                             // never two loops
    reconnectJob = scope.launch {
        var attempt = 1
        while (true) {
            val wait = ReconnectPolicy.delayMs(attempt) ?: break
            _conn.value = Conn.Reconnecting(target, attempt, ReconnectPolicy.MAX, reason)
            delay(wait)
            val ok = runCatching {
                val link = openLink(target) { /* stay on Reconnecting */ }
                val probe = runProbe(link)
                if (!probe.online) throw LinkLostException("car silent")   // RF-success rule
                publish(link, probe)
            }.isSuccess
            if (ok) { startPolling(); return@launch }
            closeLink()
            attempt++
        }
        _conn.value = Conn.Failed(target, "Connection lost${reason?.let { ": $it" } ?: ""}")
    }
}

fun cancelReconnect() {
    reconnectJob?.cancel()
    val r = _conn.value as? Conn.Reconnecting ?: return
    _conn.value = Conn.Failed(r.target, "Connection lost${r.reason?.let { ": $it" } ?: ""}")
}
```

`runCatching` must not swallow `CancellationException` into a retry: rethrow it if the job was cancelled (check `coroutineContext.isActive` or catch and rethrow `CancellationException` explicitly).

- [ ] **Step 4: Reorder `disconnect()` (RF1/RF3)**

```kotlin
fun disconnect() {
    _protocolScan.value = null
    connectJob?.cancel()
    reconnectJob?.cancel()
    pollJob?.cancel()
    stopRecording(offerSave = false)
    _conn.value = Conn.Idle          // BEFORE closeLink: in-flight LinkLost then hits the guard
    closeLink()
    ...existing resets...
}
```

- [ ] **Step 5: Verify the suite**

Push, watch CI. Expected: **success, 57/57** (wiring; RF1/RF2/RF3/RF6 checked at Task 7).

- [ ] **Step 6: Commit and ledger**

`git commit -m "Reconnect automatically after a dropped link"` + ledger line.

---

### Task 5: Reconnect UI (status bar, screen routing)

**Files:**
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/ui/App.kt` — status-bar `when (conn)` (:185-227)
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/ui/LiveScreen.kt:64-67`
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/ui/ConnectScreen.kt:117`

**Interfaces:**
- Consumes: `Conn.Reconnecting`, `session.cancelReconnect()` (Task 4).

- [ ] **Step 1: Status-bar branch in `App.kt`**

Add before `is Conn.Failed`:

```kotlin
is Conn.Reconnecting -> {
    Dot(Palette.amber)
    Column(Modifier.padding(start = 12.dp).weight(1f)) {
        Text(conn.target.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "กำลังเชื่อมต่อใหม่… (${conn.attempt}/${conn.max})",
            style = MaterialTheme.typography.bodySmall, color = Palette.muted,
        )
    }
    TextButton(onClick = session::cancelReconnect) { Text("ยกเลิก") }
}
```

- [ ] **Step 2: Keep the Dashboard on screen (RF7)**

`LiveScreen.kt:64-67` becomes:

```kotlin
when (val c = conn) {
    is Conn.Ready -> if (c.info.carOnline) Dashboard(session, results) else CarSilent(session, c.info)
    is Conn.Reconnecting -> Dashboard(session, results)   // stop button + watched stay alive
    else -> ConnectScreen(session, c)
}
```

- [ ] **Step 3: Stop the scanner during retries**

`ConnectScreen.kt:117`: `val busy = conn is Conn.Busy || conn is Conn.Reconnecting`.

- [ ] **Step 4: Verify, commit, ledger**

Push, watch CI → **success, 57/57** (Compose compiles via `assembleDebug`). `git commit -m "Show reconnect progress without leaving the live screen"` + ledger.

---

### Task 6: Recording library UI + FileProvider

**Files:**
- Create: `app/src/main/res/xml/file_paths.xml`
- Modify: `app/src/main/AndroidManifest.xml` — add `<provider>` inside `<application>`
- Modify: `app/src/main/java/io/github/paisupervip/hexdrive/ui/LiveScreen.kt` — beside `RecordButton` (~:240)

**Interfaces:**
- Consumes: `RecordingLibrary.list(File(context.filesDir, "recordings"))` (Task 2); `stopRecording(offerSave = true)` already wired (Task 3).
- Produces: nothing for later tasks.

- [ ] **Step 1: FileProvider**

`res/xml/file_paths.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <files-path name="recordings" path="recordings/" />
</paths>
```

Manifest, inside `<application>`:

```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

- [ ] **Step 2: Library dialog**

A `TextButton("ไฟล์บันทึก (n)")` under `RecordButton`, visible only when `n > 0`. It opens an `AlertDialog` whose list is re-read from `RecordingLibrary.list(...)` on each open, newest first, each row showing the parsed stamp as local `dd/MM/yyyy HH:mm` plus the file size. Header line: total count + total size. Per-row actions:

- **แชร์** — `Intent(ACTION_SEND)` with `type = "text/csv"`, `EXTRA_STREAM = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)`, `addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)`, wrapped in `Intent.createChooser`.
- **บันทึกสำเนา** — existing `ActivityResultContracts.CreateDocument("text/csv")` pattern from `LogSaver` (`App.kt:232`); copying out is non-destructive.
- **ลบ** — confirm dialog, then `file.delete()` and refresh the list (RF4: the **only** `delete()` for a data-bearing file).

Refresh after delete/export; the dialog reflects `RecordingLibrary.list` each time it recomposes.

- [ ] **Step 3: Verify, commit, ledger**

Push, watch CI → **success, 57/57**. `git commit -m "Browse, share and delete recordings from the live screen"` + ledger.

---

### Task 7: CI gate + whole-branch review

**Files:** none new.

- [ ] **Step 1: Final CI**

`git push origin main && gh run list -R PAI-SUPERVVIP/OBD --limit 3`, then `gh run watch <id>`. Expected: green, artifact `HEXDRIVE-APK`, **57 tests**.

- [ ] **Step 2: Review Focus pass (author self-review — disclosed)**

Work through RF1–RF8 in the diff, each as a named check:

- **RF1** grep `stopRecording` — `linkLost` contains none; `disconnect` passes `false`.
- **RF2** diff shows the retry path has no `_supported.value = emptyList()`, no `responsiveness.reset()`, no `_readings.value = emptyMap()`.
- **RF3** `disconnect()` sets `_conn = Conn.Idle` above `closeLink()`; `linkLost` first line is the `as? Conn.Ready ?: return` guard; `disconnect` cancels `reconnectJob`.
- **RF4** grep `delete()` — `logHandled` has none; `stopRecording` deletes only `rows == 0`; library deletes only header-only inside `list`; UI delete is behind the confirm dialog.
- **RF5** `watched = if (showAll) ordered else slots`; `displayed` used for rendering only; CSV header still `pidInfo(p).name`.
- **RF6** `_supported.value = …` appears inside `publish`, guarded by `probe.online`.
- **RF7** `LiveScreen` has an `is Conn.Reconnecting -> Dashboard` arm; `startRecording` calls `RecordingLibrary.uniqueFile` (which does `mkdirs`).
- **RF8** grep `_finishedLog.value =` — exactly one assignment, inside `if (offerSave)`.

- [ ] **Step 3: Close out**

`git status --short` (clean). Report commits, CI run id, 57 tests, RF results, ledger line `Final review: self-review (no subagent tool)`, and the disclosure that author self-review was the review used. Delete the workspace only after the review is clean.

---

## Self-Review Notes (plan author)

- **Spec coverage:** G1 → Tasks 4/5; G2 → Task 3 (`offerSave`) + Task 4 (retry keeps recording) + RF1; G3 → Tasks 2/3/4; G4 → Task 6. N1 (no auto-retry of first connect) holds because only `linkLost` calls `startReconnect`, and `linkLost` requires `_conn is Ready`. N2 → RF3. N3 → RF4. N4/N5 → untouched code. N6 → `androidx.core` already a dependency. All 8 RF lines map to an owning task.
- **Decisions the executor cannot make** are pinned: exact signatures (`delayMs`, `MAX`, `uniqueFile`, `list`, `stopRecording(offerSave)`, `cancelReconnect`, `Conn.Reconnecting` fields), exact test code, exact CI commands, exact Thai strings, exact backoff numbers.
- **Bodies appear only** where signature + test don't determine them (regex, one-pass header check, `publish` construction) — and each is named rather than transcribed where already fixed by the existing code.
- **Proportion:** 7 tasks, ~330 lines; the spec is 325. No task repeats another's code — cross-task wiring goes through the Interfaces blocks.
- **Known gap, accepted:** `runProbe`/`publish`/`openLink` are Context/transport-bound and untestable here; RF2/RF6 are their substitute, exactly as the spec's constraint requires.
