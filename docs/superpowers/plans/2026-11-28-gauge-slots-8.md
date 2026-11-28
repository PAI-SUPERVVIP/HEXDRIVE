# Gauge Dashboard 8 Slots Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Raise the live gauge dashboard's cap from 4 to 8 user-chosen gauges so tuning-relevant values can be watched at once.

**Architecture:** One file-private constant (`MAX_GAUGES = 8`) replaces the two hardcoded `4`s in `LiveScreen.kt`'s `slots` block. The picker dialog, gap auto-fill, grid chunking and `session.watch` are already written generically over the slot list, so they need no changes — the whole feature is two literals plus a declaration.

**Tech Stack:** Kotlin, Jetpack Compose, GitHub Actions CI.

**Spec:** `docs/superpowers/specs/2026-11-28-gauge-slots-8-design.md` (approved) — the plan argues from the spec; executors read both.

## Global Constraints

- `minSdk = 23`, `targetSdk = 35`, `compileSdk = 37` — unchanged.
- No new dependencies of any kind; no Compose UI tests (project constraint carried from phase 2).
- Exactly one source file changes: `app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt`. Reports, CSV, the sensors tab, `PID_LIST`, `LIVE_ORDER`/`orderLive`, `session.supported`, and `Session.kt` stay untouched.
- No new PIDs — every added slot is filled from the existing `gaugeable ∩ supported` set.
- Work on `main`, commit, push; CI (`.github/workflows/build.yml`, runs `testDebugUnitTest assembleDebug`) is the authoritative gate.
- Verification command: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`. If a local run is killed by a server restart (4× precedent in phases 1–2), push and take the evidence from the CI run instead.
- No new unit test for this change: the cap lives inside a `@Composable`'s `remember` block, and the approved spec pins verification as CI (compile + existing 39-test suite) plus review and an on-device check — same class of change as phase-2 Task 4 (wiring, no new test by project constraint).

## Review Focus

Inputs/failure modes no task's tests exercise — checked here, with the step or review action that pins each:

1. **Only one of the two cap sites updated** (auto-fill `:134` vs `take` `:135`) → compiles green but the user silently still sees 4 gauges. Pinned by Task 1 Step 2's grep (constant used exactly twice, no bare `take(4)`/`size < 4` left) and by the whole-branch review re-reading the `slots` block.
2. **Picker swap logic with slots 5–8** (`next[existing] = next[slot]`, `if (slot < next.size) next[slot] = pid else next += pid`) misbehaving at higher indices → the whole-branch review reads the dialog block and confirms it indexes by position only (valid 0..7) and is byte-identical to before (Task 1 Step 4 diff-scope check).
3. **Narrow-screen grid** with 8 items → `chunked(2)` = 4 rows that must scroll, `chunked(4)` on wide = 2 rows; a fixed-height assumption would clip. Pinned by review confirming `items(slots.chunked(columns))` and the `repeat(columns - row.size)` spacer lines are untouched.
4. **`session.watch` receiving a stale/capped list** → gauges 5–8 would render but never refresh. Pinned by review confirming `watched = if (showAll) ordered else slots` is untouched and `slots` is what feeds it.
5. **Car supports fewer than 8 gaugeable PIDs** → `slots` shorter than 8; must not crash or leave a broken row. Pinned by review confirming the existing fill loop (`chosen.size < MAX_GAUGES`) and spacer padding handle short lists exactly as they do today for <4.

---

### Task 1: Raise the gauge cap to 8

**Files:**
- Modify: `app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt` (constant after the import block at :53; cap sites at :134–135)

**Interfaces:**
- Consumes: existing `slots` block locals (`dashboard`, `gaugeable`, `chosen`) and the file's generic picker/grid/watch code — no new APIs.
- Produces: `private const val MAX_GAUGES = 8` (file-private; nothing downstream depends on it).

- [ ] **Step 1: Add the constant and switch both cap sites**

Three edits in one file.

(a) Immediately after the last import (`import kotlinx.coroutines.delay`, :53) and the blank line, before the first top-level declaration:

```kotlin
/** How many gauges the dashboard holds; the picker dialog fills these slots. */
private const val MAX_GAUGES = 8
```

(b) Replace the auto-fill bound (:134):

```kotlin
        for (p in gaugeable) if (chosen.size < MAX_GAUGES && p !in chosen) chosen += p
```

(c) Replace the cap (:135):

```kotlin
        chosen.take(MAX_GAUGES)
```

Nothing else in the file changes — the dialog, grid, `watched` and prefs-default code are already generic over the list length.

- [ ] **Step 2: Verify both sites switched**

Run:
```bash
grep -n "MAX_GAUGES" app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt
grep -n "take(4)\|size < 4" app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt
```
Expected: first grep → 3 lines (declaration + the two uses at the former :134/:135); second grep → no matches.

- [ ] **Step 3: Commit, push, watch CI**

```bash
git add docs/superpowers/specs/2026-11-28-gauge-slots-8-design.md docs/superpowers/plans/2026-11-28-gauge-slots-8.md
git commit -m "Add gauge-slots-8 design and plan"
git add app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt
git commit -m "Raise the gauge dashboard from 4 slots to 8"
git push origin main
```
Then `gh run watch <id> -R PAI-SUPERVVIP/OBD --exit-status` → green run with `> Task :app:testDebugUnitTest` and `BUILD SUCCESSFUL` (this is the compile + existing-suite gate; there is no RED cycle — see Global Constraints). If a local `./gradlew` run is killed by a server restart first, skip straight to the push and use the CI run as the evidence.

- [ ] **Step 4: Diff-scope self-check**

Run:
```bash
git diff 4eb2da0..HEAD --stat
git diff HEAD~1..HEAD -- app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt
```
Expected: only `LiveScreen.kt` changes in the code commit (+ the two docs); the LiveScreen diff is exactly the declaration and the two literals — picker, `chunked`, `watched`, and the Session prefs default untouched (Review Focus items 2–4).

- [ ] **Step 5: Hand off the on-device check**

Tell the human partner: install the new APK artifact (CI run `OpenOBD-APK`), open the live screen's "มากระแตรวัด" tab, and confirm — 8 dials render (2 rows wide / 4 rows scrolled narrow), tapping a dial swaps its slot, choices survive leaving the screen, and the "เซนเซอร์ทั้งหมด" tab looks unchanged (spec's Verification section; only they have a device).

## Self-review record

- Spec coverage: Goals (8 slots, picker/auto-fill unchanged, grid flows, CI green) → Task 1 Steps 1–3; Non-goals (no new PIDs, no polling change, no sensors/report/CSV change, no deps) → Global Constraints + Step 4 diff check; Verification (CI + manual) → Steps 3 and 5. Covered.
- Step scan: each step is one action with a checkable result; the only code block is the exact three-line edit the spec fixes — no bodies the reader could derive wrong.
- Type consistency: `MAX_GAUGES` spelled identically in declaration, both uses, greps, and Review Focus.
- Review Focus: five items, each with its pin in Step 2/Step 4 or the whole-branch review/Step 5 handoff; none needs a new unit test (none is unit-testable without a refactor the approved spec explicitly excludes).
- Proportion: plan ≈ spec in length; one small change, one task — proportional.
