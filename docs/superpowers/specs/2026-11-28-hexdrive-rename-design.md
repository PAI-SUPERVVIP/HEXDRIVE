# Rename the app to HEXDRIVE

Date: 2026-11-28 · Status: awaiting approval

## Intent

This repo is a heavily modified fork of **Foadsf/OpenOBD** (GPL-3.0, uploaded
as the first commit). The maintainer wants their own name on it: the display
name, every user-visible string, and the package namespace — everything that
still says OpenOBD or points at `io.github.foadsf`.

## Approaches considered

- **Full rename (chosen): display name + in-app strings + package/application
  id, one pass.** Nothing of the old owner remains in the working tree; the
  only traces left are git history (not user-visible, not worth a force-push
  rewrite) and the GPL LICENSE file (legally required to stay — see below).
- **Display name only (rejected):** quick, but `io.github.foadsf.openobd`
  stays in 27 files and the directory tree — exactly what the maintainer asked
  to remove. A later package rename would be a second disruptive pass
  (applicationId change resets app identity anyway).

## License constraint (what must stay, and why)

GPL-3.0 explicitly allows modified works and rebranding. It requires two
things, both already true and kept: the **LICENSE file stays** and the
**source stays public** (this repo). There are no copyright headers in the
source files, so nothing else carries the author's notice. Renaming package,
class and string identifiers does not touch these obligations.

## Goals

- The phone shows **HEXDRIVE** everywhere the app names itself.
- Package and applicationId become `io.github.paisupervip.hexdrive`
  (same `io.github.<user>.<app>` convention as the original, new owner).
- CI green; a final repo-wide grep finds zero `openobd` / `foadsf` matches
  outside `.git`.

## Non-goals / anti-goals

- No git-history rewrite (old names stay in history; invisible to app users).
- No feature, behaviour, or dependency changes; `minSdk 23 / targetSdk 35 /
  compileSdk 37` untouched.
- LICENSE untouched.

## Design (the exact changes)

1. **Display name** — `res/values/strings.xml`: `app_name` → `HEXDRIVE`.
2. **Package** — `io.github.foadsf.openobd` → `io.github.paisupervip.hexdrive`:
   `package` declarations and `import` lines in every Kotlin file (main +
   test), the directory tree `app/src/{main,test}/java/…`, and Gradle
   `namespace` + `applicationId`. No runtime code reads the applicationId
   (verified: no `BuildConfig.APPLICATION_ID` / `packageName` references).
3. **Class and style names** — `OpenObdApp` → `HexdriveApp` (file rename,
   `MainActivity` ×2, `Session` KDoc, Manifest `android:name`);
   `Theme.OpenOBD` → `Theme.HEXDRIVE` (`themes.xml` + Manifest).
4. **In-app strings** (literal "OpenOBD" → "HEXDRIVE", meaning unchanged) —
   share subject `รายงาน HEXDRIVE`, report header `HEXDRIVE diagnostic report`,
   the two permission rationales on ConnectScreen, the About line on
   VehicleScreen, its two monitor-test sentences, the two adapter-check
   sentences, and the demo adapter name `HEXDRIVE demo adapter`.
5. **Internal identifiers** — prefs file `openobd` → `hexdrive`, CSV file
   prefix `hexdrive-<stamp>.csv`, Gradle signing property `openobd.signing` →
   `hexdrive.signing` (build file + README).
   ⚠ The maintainer's `~/.gradle/gradle.properties` must rename that property
   too — affects **release signing only**, not CI debug builds.
6. **Repo surface** — README (title, install instructions, `HEXDRIVE-<version>.apk`,
   source-path links, trademark line), CONTRIBUTING, CI workflow name
   `Build HEXDRIVE APK` and artifact `HEXDRIVE-APK`, `rootProject.name`,
   the launcher-icon comment.

## Verification

- **CI** (`testDebugUnitTest assembleDebug`) green — a missed reference is a
  compile error, so the rename fails loudly, not silently.
- **Grep gate:** `grep -ri "openobd\|foadsf" --exclude-dir=.git` → zero lines.
- **On device:** launcher label and About line read HEXDRIVE, demo mode runs
  (handoff to the maintainer; only they have a device).

## What's left to the builder

A plan (writing-plans) over this document: mechanical rename, commit, push,
CI as the gate, grep gate, then the on-device handoff.
