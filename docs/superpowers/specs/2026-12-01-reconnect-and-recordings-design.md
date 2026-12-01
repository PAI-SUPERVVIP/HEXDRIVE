# Design: Auto-reconnect + Recording library

Date: 2026-12-01
Status: reviewed by an independent builder pass; awaiting approval
Scope: two changes to HEXDRIVE, shipped together because they touch the same code path

## Why

Both changes fix the same failure mode from different sides: **a short Bluetooth
hiccup currently destroys user work.**

What the code does today (`Session.kt`):

1. `linkLost()` (BT drop, or 3 consecutive poll timeouts) does three things at
   once: cancels polling, **calls `stopRecording()`**, and closes the link.
2. `stopRecording()` with rows > 0 sets `finishedLog` → `LogSaver` in
   `App.kt` immediately launches the SAF "save document" picker — a system
   dialog appearing unannounced while the car may be moving.
3. `logHandled()` calls `file.delete()` **on both branches**, including the
   cancel branch. Pressing "ยกเลิก" in that dialog destroys the recording.
4. The recording file lives in `context.cacheDir`, which Android may purge at
   any time, and there is no screen anywhere that lists past recordings.

Net effect: a 3-second link drop mid-trip ends the recording, pops a dialog,
and if the user dismisses it the data is gone permanently. Even a saved file
is only reachable through that one-shot dialog.

## Goals

- **G1** A dropped link recovers on its own; the user only sees a status
  line and a cancel button.
- **G2** A recording survives a link drop and keeps recording across a
  successful reconnect (the CSV shows a real-time gap, which is truthful).
- **G3** Every recording with data is kept until the user deletes it, in a
  location Android will not purge.
- **G4** Past recordings are browsable, shareable, exportable and deletable
  from inside the app.

## Non-goals

- **N1** No automatic retry of the *initial* connect. That failure is
  user-initiated and visible; retrying it silently could mask a wrong-device
  or permission problem the user needs to see.
- **N2** No reconnect when the user pressed disconnect. Explicit intent wins.
- **N3** No automatic pruning of the recording library. Silently deleting
  user data is precisely the bug being fixed; the library shows its size and
  the user deletes what they want.
- **N4** No background/foreground service, no foreground notification. The
  app already runs polling in a process-scoped `Session`.
- **N5** No change to `retryCar`/`scanProtocols` behaviour.
- **N6** No new dependencies. `androidx.core` (already a dependency) provides
  `FileProvider`.

## Constraints

- `minSdk 23 / targetSdk 35 / compileSdk 37`.
- No Robolectric or Compose UI tests — anything needing an Android `Context`
  is verified by the CI unit-test suite plus named review checks.
- Thai on-screen labels; CSV export stays English byte-for-byte.
- Existing 50 tests stay green; GitHub CI (workflow `Build HEXDRIVE APK`,
  artifact `HEXDRIVE-APK`) is the gate. Local Gradle runs are unreliable on
  this server, so RED/GREEN evidence comes from pushed CI runs.
- Codes/Care/Vehicle screens, LICENSE and share-report paths are untouched.

## Approaches considered

### Reconnect

**A. Reconnect inside `Session` with exponential backoff.** Add a
`Conn.Reconnecting` state; on `linkLost`, schedule attempts at 1s, 2s, 4s, 8s,
16s, 16s, 16s, 16s (8 attempts ≈ 79s), then fall back to `Conn.Failed`. The
retry lives in the process-scoped `Session`, so it survives screen changes and
screen-off. The status bar shows the attempt count with a cancel button.

**B. Fixed 3s retry, forever.** Simpler, but hammers the adapter indefinitely
while the user walks away from the car, and never tells them it gave up.

**C. Let the Compose layer observe `Conn.Failed` and call `connect()`.**
Smallest diff, but the retry only lives as long as the composable does —
navigating away or the screen turning off silently stops it. Also `connect()`
calls `disconnect()` first, which wipes `supported`, `hidden` and
`readings`.

**Chosen: A.** It is the only option that keeps retrying while the user isn't
looking at the phone, and the only one where the UI state and the retry state
are the same thing.

### Recording library

**A. Durable library + a list screen.** Write to `filesDir/recordings/`,
never delete on cancel, add a list UI with share/export/delete.

**B. Minimal: move `cacheDir` → `filesDir` and fix the cancel-deletes bug.**
Survives purging and no longer destroys data, but past files remain
unreachable — G4 unmet.

**C. Keep the one-shot SAF dialog as the only surface, fix cancel.** Same
shortfall as B.

**Chosen: A.** B and C fix the data loss but leave the user unable to find a
recording they saved yesterday.

## Design

### 1. Reconnect

**State.** Add to `sealed interface Conn`:

```kotlin
data class Reconnecting(val target: Target, val attempt: Int, val max: Int, val reason: String?) : Conn
```

`max` = 8. Backoff delays are a pure list `1s, 2s, 4s, 8s, 16s, 16s, 16s, 16s`
(≈79s total). 31s was rejected: a Bluetooth dropout while the phone is in a
pocket routinely lasts longer, and the status line plus cancel button mean a
longer tail costs the user nothing.

**Trigger.** `linkLost(reason)` becomes:

```kotlin
private fun linkLost(reason: String?) {
    // Guard: only a live Ready link may start a retry. disconnect() flips _conn
    // to Idle BEFORE closeLink(), so the LinkLostException that an in-flight
    // request throws during an explicit disconnect never reaches here (N2).
    if (_conn.value !is Conn.Ready) return
    val target = (_conn.value as Conn.Ready).info.target
    pollJob?.cancel()
    closeLink()
    startReconnect(target, reason)          // does NOT touch recording, readings,
}                                           // supported, hidden or responsiveness
```

Every call site of `linkLost` is a genuine link loss (`LinkLostException`
from a transport, or 3 consecutive watched-pid timeouts). User-initiated
`disconnect()` cannot reach it: it sets `Conn.Idle` **before** closing the
link, and the guard above drops anything arriving in any other state.

**Retry loop.** A `reconnectJob` in `Session.scope`:

```kotlin
private fun startReconnect(target: Target, reason: String?) {
    reconnectJob?.cancel()                              // never two loops at once
    reconnectJob = scope.launch {
        for (attempt in 1..ReconnectPolicy.MAX) {
            _conn.value = Conn.Reconnecting(target, attempt, MAX, reason)  // BEFORE the delay
            delay(ReconnectPolicy.delayMs(attempt))
            if (openLink(target) && probeAndPublish()) {
                _conn.value = Ready(...); startPolling(); return@launch
            }
        }
        _conn.value = Conn.Failed(target, "Connection lost${reason…}")
    }
}
```

Two invariants the review demanded:

- `Reconnecting` is assigned **before** the first delay, so no window exists
  where `_conn` claims `Ready` while `pollJob` is dead.
- `startReconnect` cancels any existing `reconnectJob`, so a stray
  `LinkLostException` from `retryCar`/`sendRaw`/`scanProtocols` cannot spawn a
  second loop fighting over `transport`/`obd`.

Each attempt is bounded by the existing connect timeouts, so one hung attempt
costs at most one timeout window before the next delay.

**Success criterion — the ECU must actually answer.** An attempt succeeds
only when `probe.online == true`. Opening the transport while the car stays
silent is *not* success: the app would sit in `Ready(carOnline=false)` forever,
the poll loop would never poll again, and the recording would grow an endless
gap only `retryCar` could break. With this rule retries continue until data
flows or the budget is spent.

**`supported` on a silent attempt.** `_supported.value = …` is written
**only when `probe.online`** — exactly the condition the current `connect()`
uses. A failed attempt never widens, narrows or clears the row set: RF2 and
the "no invented PIDs" rule both hold.

**Why `openLink` and not `connect()`.** `connect()` begins with
`disconnect()`, which wipes `supported`, `hidden`, `readings` and the
recording. The retry path therefore reuses the transport/`Elm327`/`Obd`
setup extracted into a private `openLink(target)` (shared with `connect()`),
and does **not** reset any of that state — this is the same car on the same
link, which is the rule already applied to `retryCar`/`scanProtocols`.

What the retry *does* re-run: `resetAdapter()` and `probe()` — because a fresh
transport needs the adapter re-initialised, and `Conn.Ready` needs
`carOnline`/protocol.

**Recording survives.** `stopRecording()` is removed from `linkLost`. It is
called only by: the user pressing stop, `disconnect()`, and reconnect giving
up (G3 keeps the file either way). While reconnecting the poll loop is not
running, so no rows are written; when polling resumes the next row's `time_s`
is computed from `Recording.start`, so the gap is visible and accurate.

**Cancellation.** The `Conn.Reconnecting` status row offers `ยกเลิก`, which
calls a new `cancelReconnect()`: cancels `reconnectJob` and lands in
`Conn.Failed`. It must **not** be `disconnect()` — that lands in `Conn.Idle`
and calls `stopRecording()`, ending the recording the user is watching.
`disconnect()` cancels `reconnectJob` too (N2/RF3).

**UI.** `App.kt` status bar gains a `is Conn.Reconnecting` branch: spinner,
device name, `กำลังเชื่อมต่อใหม่… (n/8)`, cancel button.

`LiveScreen.kt` routes every non-`Ready` state to the device list, which would
swap the Dashboard — stop button and its
`onDispose { session.watch(emptyList()) }` — off screen during a retry. The
route changes so `Reconnecting` renders the **Dashboard** with the status
line on top: the user can still stop the recording and `watched` is unaffected.
`ConnectScreen`'s `busy` check includes `Reconnecting` so the scanner doesn't
run during retries.

### 2. Recording library

**Location.** `startRecording()` writes to
`File(context.filesDir, "recordings/hexdrive-<stamp>.csv")`. Two hardening
steps the review demanded, because `filesDir` has no guaranteed `recordings/`
child (the old `cacheDir` parent always existed):

- `file.parentFile?.mkdirs()` before constructing `Recording` — its `init`
  calls `writeText`, which throws if the parent is missing.
- **Unique names.** The stamp has 1-second resolution, so a second recording
  started in the same second would hit the same path and `writeText` would
  **truncate** the earlier file — permanent loss of exactly what G3 exists to
  prevent. Names are made unique by appending `-1`, `-2`, … before `.csv`.

Already-pending files in `cacheDir` are not migrated (they were either
already saved or already purged).

**No delete-on-cancel.** `logHandled()` clears `_finishedLog` only. The file
stays in the library. The SAF picker fires **only after an explicit user
stop** — never on `disconnect()` and never when reconnect gives up — as an
"export a copy where you choose" affordance. Cancelling it means "don't
export", not "delete". Firing it on disconnect/give-up would put the very
dialog the design's *Why* section calls a bug back on screen ~79s into a
drive.

**Empty recording.** A stop with `rows == 0` deletes the header-only file —
it carries no data and the library shows only real recordings. The same rule
is applied at list time to files orphaned by process death: `_recording` and
`rows` are in-memory only, so a recording killed mid-drive leaves a file the
normal stop path never saw. Any library file whose size equals its header
(0 data rows) is removed when the list is built, and is never presented as a
recording.

**List UI.** A `TextButton` on the Live screen (`ไฟล์บันทึก (n)`) opens an
`AlertDialog` listing recordings newest-first: filename, local date/time
(parsed from the stamp), and size. Per row: แชร์, บันทึกสำเนา (SAF export),
ลบ (with confirmation). Header shows total count and total size.

**Share.** Requires a `FileProvider` — none exists in the manifest today.
Add to `AndroidManifest.xml`:

```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data android:name="android.support.FILE_PROVIDER_PATHS"
               android:resource="@xml/file_paths" />
</provider>
```

with `res/xml/file_paths.xml` containing
`<paths><files-path name="recordings" path="recordings/"/></paths>`.
Share uses `ACTION_SEND` + `EXTRA_STREAM` with a `content://` URI.
`files-path` needs no storage permission on minSdk 23.

**Only a user stop opens the picker.** `stopRecording()` is called from three
places (user stop, `disconnect`, reconnect give-up) but only the first may set
`_finishedLog`. The flag therefore moves to a parameter:
`stopRecording(offerSave: Boolean)` — user stop passes `true`, the other two
`false`. `disconnect()` and give-up leave the file in the library, silent.

**Deletion.** Manual only (N3), behind a confirm dialog.

### 3. Test strategy

New pure logic gets unit tests; `Context`-bound wiring does not (constraint).

| Unit under test | Tests |
|---|---|
| Backoff schedule + attempt/reconnect/give-up transitions (`ReconnectPolicy`, pure object) | delay for each attempt index, MAX = 8, delay list exhausted → give up, no policy state of its own |
| Library listing/sorting/size/formatting (`RecordingLibrary`, pure over `File`) | newest-first ordering, size formatting, parses stamp to date, unique-name suffix generation, skips non-matching names, header-only file dropped, empty dir → empty list |

Expected test count: 50 → **57** (7 new).

Review Focus for the `Context`-bound half (Task 5, disclosed self-review):

- **RF1** `linkLost` no longer calls `stopRecording`; `disconnect` and
  user-stop still do.
- **RF2** The retry path never calls `disconnect()`-style resets: `supported`,
  `hidden`, `readings`, `responsiveness` all survive a reconnect.
- **RF3** `disconnect()` sets `_conn = Idle` **before** `closeLink()`, cancels
  `reconnectJob`, and `linkLost` early-returns unless `_conn is Ready` — no
  retry after an explicit disconnect (N2).
- **RF4** `logHandled()` contains no `delete()`; the only `delete()` in the
  library path is the user's confirmed delete plus the two header-only cases
  (G3).
- **RF5** `watched`/reveal behaviour and CSV header (`pidInfo(p).name`)
  unchanged from the previous feature.
- **RF6** `_supported.value = …` in the retry path is guarded by
  `probe.online`, identical to `connect()` — a failed attempt changes no state.
- **RF7** `LiveScreen` renders the Dashboard for `Reconnecting`, not the
  device list; `startRecording` calls `mkdirs()` and the unique-name helper.
- **RF8** The SAF picker fires only when the user pressed stop — grep for
  `_finishedLog.value = ` and confirm every non-user-stop caller passes
  `offerSave = false`.

## Decisions settled during review

Recorded so the builder need not re-litigate them:

- **Reconnect success = ECU answers** (`probe.online`), not merely a live
  transport — otherwise the poll loop stalls in a silent-`Ready` state.
- **SAF picker only on explicit user stop** — disconnect and give-up are
  silent; the file is in the library either way.
- **Budget is 8 attempts ≈ 79s**, not 5 ≈ 31s.
- `RecordingLibrary.kt` lives beside `Session.kt`, package
  `io.github.paisupervip.hexdrive` (`obd` holds no `File` logic today).
- `ReconnectPolicy` is a `object` of pure functions — `Session` owns the
  mutable attempt counter, keeping the policy trivially testable.
- Thai strings as proposed inline: `กำลังเชื่อมต่อใหม่… (n/8)`,
  `ไฟล์บันทึก (n)`, `แชร์`, `บันทึกสำเนา`, `ลบ`. Builder may shorten for width.
