# HEXDRIVE Rename Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebrand the app from OpenOBD (the forked upstream's name) to HEXDRIVE — display name, all user-visible strings, package/applicationId, class and style names, and the repo surface — leaving zero `openobd`/`foadsf` references outside `.git`.

**Architecture:** One ordered table of literal replacements applied to every tracked text file, plus two directory moves and one file rename. The replacements run most-specific-first so broader rules never corrupt the narrower ones. A repo-wide grep gate is the test; the existing 39-test suite (via CI compile) is the behaviour net — a rename is behaviour-preserving, so any missed reference fails compilation rather than silently shipping.

**Tech Stack:** Kotlin, Jetpack Compose, Gradle Kotlin DSL, GitHub Actions CI.

**Spec:** `docs/superpowers/specs/2026-11-28-hexdrive-rename-design.md` (approved) — the plan argues from the spec; executors read both.

## Global Constraints

- **LICENSE stays untouched** (GPL-3.0 obligation) and the source stays public — both are requirements of the spec, not optional.
- New identifiers, exact values: display name `HEXDRIVE`; package/applicationId/namespace `io.github.paisupervip.hexdrive`; application class `HexdriveApp` (file `HexdriveApp.kt`); style `Theme.HEXDRIVE`; Gradle property `hexdrive.signing`; prefs file `hexdrive`; CSV prefix `hexdrive-`; CI workflow `Build HEXDRIVE APK`; CI artifact `HEXDRIVE-APK`; `rootProject.name = "HEXDRIVE"`.
- `minSdk = 23`, `targetSdk = 35`, `compileSdk = 37` — unchanged; no dependency or behaviour changes of any kind.
- No git-history rewrite; old names may remain in history (out of scope by spec).
- Work on `main`, commit, push; CI (`.github/workflows/build.yml`, runs `testDebugUnitTest assembleDebug`) is the authoritative gate.
- Verification command if run locally: `ANDROID_HOME=/root/android-sdk ./gradlew --no-daemon testDebugUnitTest`; server-restart precedent (4×) means the push + CI run is the expected evidence path.
- No new unit test: this is a behaviour-preserving rename — the spec pins verification as CI + the grep gate + an on-device handoff.

## Review Focus

Inputs/failure modes no task's tests exercise — checked here, with the step that pins each:

1. **A half-applied rename** (a file or rule missed) → app compiles but still says OpenOBD somewhere, or fails to compile. Pinned by Task 1 Step 4's grep gate (`git grep -i -e openobd -e foadsf` → zero lines) and Step 5's CI compile.
2. **Replacement order corrupting an identifier** (broad `OpenOBD`→`HEXDRIVE` rule running before the package rules) → mangled package strings. Pinned by the fixed rule order in Step 2 (specific first) plus Step 6's diff-scope read of `build.gradle.kts`, `AndroidManifest.xml`, `strings.xml`, `Session.kt` prefs/CSV lines.
3. **Test sources left on the old package** (imports `io.github.foadsf.openobd.*`) → suite fails to compile. Pinned by Step 5 CI (test compilation is part of `testDebugUnitTest`).
4. **applicationId change side effects** (no runtime code reads it — verified in the spec; prefs reset is expected). Pinned by the full suite staying green (39/39) and the Step 7 on-device handoff (demo mode + label).
5. **README/CI surface left stale** (source-path links after the directory move, artifact name). Pinned by the grep gate (Step 4 — `foadsf` paths cannot survive it) and Step 6's README spot-check.

---

### Task 1: Rename everything to HEXDRIVE

**Files:**
- Modify: every tracked text file matching `openobd`/`foadsf` — file types `*.kt`, `*.kts`, `*.xml`, `*.yml`, `*.md` (37 files at plan time: all of `app/src/**`, `app/build.gradle.kts`, `settings.gradle.kts`, `AndroidManifest.xml`, `res/values/*`, `res/drawable/ic_launcher_foreground.xml`, `.github/workflows/build.yml`, `README.md`, `CONTRIBUTING.md`)
- Move: `app/src/main/java/io/github/foadsf/openobd/` → `app/src/main/java/io/github/paisupervip/hexdrive/`
- Move: `app/src/test/java/io/github/foadsf/openobd/` → `app/src/test/java/io/github/paisupervip/hexdrive/`
- Rename: `app/src/main/java/…/openobd/OpenObdApp.kt` → `…/hexdrive/HexdriveApp.kt`
- Untouched by design: `LICENSE`, git history, everything under `.git`

**Interfaces:**
- Consumes: nothing from earlier tasks (single-task plan).
- Produces: nothing downstream — the whole deliverable is the renamed tree; CI green and a zero-match grep are its contract.

- [ ] **Step 1: RED — record the baseline the gate must eliminate**

Run:
```bash
git grep -i -e openobd -e foadsf | wc -l
git grep -il -e openobd -e foadsf | wc -l
```
Expected: nonzero on both (plan time: 37 files, ~230 lines). This is the failing state of the gate test: the final Expected at Step 4 is **0 on both**.

- [ ] **Step 2: Apply the replacement table, most specific first**

Run from the repo root, in exactly this order (order is load-bearing — Review Focus item 2):

```bash
files=$(git ls-files '*.kt' '*.kts' '*.xml' '*.yml' '*.md')
# 1. package / namespace (dots)
sed -i 's/io\.github\.foadsf\.openobd/io.github.paisupervip.hexdrive/g' $files
# 2. package paths (slashes — README source links)
sed -i 's|io/github/foadsf/openobd|io/github/paisupervip/hexdrive|g' $files
# 3. application class
sed -i 's/OpenObdApp/HexdriveApp/g' $files
# 4. remaining OpenOBD branding (display name, theme, CI, README, rootProject…)
sed -i 's/OpenOBD/HEXDRIVE/g' $files
# 5. remaining lowercase identifiers (openobd.signing, prefs file, CSV prefix)
sed -i 's/openobd/hexdrive/g' $files
```

No other spelling is changed (`Obd` alone, `OBD`, `ELM327` etc. do not match these rules).

- [ ] **Step 3: Move the package directories and rename the application class file**

```bash
mkdir -p app/src/main/java/io/github/paisupervip app/src/test/java/io/github/paisupervip
git mv app/src/main/java/io/github/foadsf/openobd app/src/main/java/io/github/paisupervip/hexdrive
git mv app/src/test/java/io/github/foadsf/openobd app/src/test/java/io/github/paisupervip/hexdrive
git mv app/src/main/java/io/github/paisupervip/hexdrive/OpenObdApp.kt app/src/main/java/io/github/paisupervip/hexdrive/HexdriveApp.kt
git status --short   # expect renames only, no deletions with unmatched adds
```

- [ ] **Step 4: GREEN — the grep gate must read zero**

Run:
```bash
git grep -i -e openobd -e foadsf; echo "exit=$?"
git status --short | grep -c "^D" || true
```
Expected: first command prints nothing with `exit=1` (no matches); second prints `0` (no file lost in the move).

- [ ] **Step 5: Commit, push, watch CI**

```bash
git add -A
git commit -m "Rename the app to HEXDRIVE

Full rebrand of the forked OpenOBD: display name, in-app strings,
package and applicationId become io.github.paisupervip.hexdrive, the
application class becomes HexdriveApp and the theme Theme.HEXDRIVE.
Ordered sed table (specific rules first) plus directory moves; the
grep gate reads zero openobd/foadsf matches. Behaviour-preserving:
LICENSE stays, the suite is the net."
git push origin main
```
Then `gh run watch <id> -R PAI-SUPERVVIP/OBD --exit-status` → green run with `> Task :app:testDebugUnitTest`, `BUILD SUCCESSFUL`, and the artifact-upload step naming `HEXDRIVE-APK` (the workflow rename is part of this commit — if the artifact step still says `OpenOBD-APK`, Step 4's gate missed the file and must be re-run).

- [ ] **Step 6: Diff-scope self-check**

Run:
```bash
git show --stat HEAD | tail -5
git show HEAD -- app/build.gradle.kts app/src/main/AndroidManifest.xml app/src/main/res/values/strings.xml app/src/main/java/io/github/paisupervip/hexdrive/Session.kt README.md .github/workflows/build.yml
```
Expected: `LICENSE` absent from the diff; `build.gradle.kt` shows exactly namespace/applicationId/signing-property changes; Manifest shows `.HexdriveApp` + `Theme.HEXDRIVE` only; `strings.xml` shows `app_name` = `HEXDRIVE`; `Session.kt` shows prefs `hexdrive` + CSV `hexdrive-`; README paths point at `io/github/paisupervip/hexdrive`; workflow shows `Build HEXDRIVE APK` + `HEXDRIVE-APK`. Anything else in these files is a finding — stop and fix before continuing.

- [ ] **Step 7: Hand off the on-device check**

Tell the human partner:
1. Download the APK: `gh run download <id> -R PAI-SUPERVVIP/OBD -n HEXDRIVE-APK -D apk-dist`.
2. The new APK is a **different app** (applicationId changed): uninstall the old OpenOBD install first, then install HEXDRIVE — saved data (service schedule, dashboard picks, units) starts fresh, as the spec accepts.
3. Check: launcher label and About line read **HEXDRIVE**, demo mode runs, codes/live/vehicle screens all render.
4. If release signing is ever used: rename `openobd.signing` → `hexdrive.signing` in `~/.gradle/gradle.properties` (release builds only; CI debug builds unaffected).

## Self-review record

- Spec coverage: Display name + in-app strings + package + class/style + internal identifiers + repo surface → Step 2's five rules; directory/file moves → Step 3; LICENSE/history non-goals → Global Constraints + Step 6 diff check; Verification (CI + grep + on-device) → Steps 4, 5, 7. Covered.
- Step scan: each step is one command-or-action with a stated Expected; the only body given is the sed table, which is exact copy the spec fixes (order matters and is argued). No step carries more than one action.
- Type consistency: identifier spellings (`HexdriveApp`, `Theme.HEXDRIVE`, `hexdrive.signing`, `io.github.paisupervip.hexdrive`, `HEXDRIVE-APK`) are identical across Global Constraints, Step 2's rules, Step 5's commit message, Step 6's expectations and Step 7's handoff.
- Review Focus: five items, each pinned to a specific step (grep gate, CI compile, suite, diff read, handoff); none needs a unit test — the spec's verification section says so explicitly.
- Proportion: plan is one task because a reviewer approves or rejects "the rename" as a whole — README/CI changes are mechanical consequences, not independently rejectable decisions; plan length ≈ spec length.
