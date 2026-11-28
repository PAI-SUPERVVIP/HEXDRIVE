# Gauge dashboard: 4 slots → 8

Date: 2026-11-28 · Status: awaiting approval

## Intent

The live screen's gauge dashboard shows at most 4 dials
(`LiveScreen.kt`, `slots` = `chosen.take(4)`). The maintainer wants to see
more values at once — the set that matters for analysis/tuning/remap (fuel
trims, MAF, timing advance, rail pressure, intake air, …). Every one of those
PIDs already exists and is already gaugeable (57 of 65 defined PIDs have a
gauge range); nothing new needs inventing. This change raises the cap so the
existing picker can hold more slots.

## Approaches considered

- **ก (chosen): raise the cap 4 → 8.** Two literals in `slots` become one
  shared constant. The existing picker, auto-fill and grid logic are already
  written generically over the slot list — they need no changes. Tradeoff:
  dials occupy more rows (scroll on narrow screens) and the sequential poll
  cycle roughly doubles (~0.6–1.2 s per full refresh on a typical adapter);
  the maintainer accepted this when picking the approach.
- **ข (rejected): keep 4 dials + a compact key-values strip below.** Better
  refresh for the dials, but the maintainer chose the direct reading of the
  request — more gauges on the gauge page, pickable as today.

## Goals

- The dashboard holds up to **8** user-chosen gauges, still filtered to what
  the car supports (`gaugeable ∩ session.supported` semantics unchanged).
- The tap-to-pick dialog, gap auto-fill, and saved-preferences behaviour keep
  working exactly as now, just over a longer list.
- Layout flows without special cases: wide screens (≥560 dp) 4 columns × 2
  rows; narrow screens 2 columns × 4 rows, scrolled.
- CI stays green (compile + full unit suite).

## Non-goals / anti-goals

- No new PIDs, no change to `PID_LIST`, ordering, or `session.supported`.
- No polling redesign — sequential reads stay as they are; no refresh-rate
  optimisation in this change.
- No change to the "เซนเซอร์ทั้งหมด" tab, the reports, or the CSV export.
- No new dependencies, no SDK-level changes, no Compose UI tests (project
  constraint carried from phase 2).

## Design

In `app/src/main/java/io/github/foadsf/openobd/ui/LiveScreen.kt`:

1. Add a single constant, e.g. `private const val MAX_GAUGES = 8`.
2. In `Dashboard`'s `slots` block replace both `4`s with it:
   - `if (chosen.size < MAX_GAUGES && p !in chosen)` (auto-fill)
   - `chosen.take(MAX_GAUGES)` (cap)
3. Nothing else: the picker (`picking`/swap logic), `items(slots.chunked(columns))`
   grid, `session.watch(watched)`, and the prefs default
   (`Session.kt` → `listOf(0x0C, 0x0D, 0x05, 0x04)`, gaps auto-filled) are
   already generic over the list length.

Edge cases that need no code: a car supporting < 8 gaugeable PIDs fills only
what exists (existing behaviour); a saved prefs list longer than 8 is capped
by `take`; the swap-in-dialog logic indexes by slot position, valid 0..7.

## Verification

- CI: `testDebugUnitTest assembleDebug` green (the existing suite — the cap
  is UI wiring inside a `@Composable`, same class of change as phase-2 Task 4,
  which carried no new unit test by project constraint).
- Manual on device/emulator (demo link suffices): 8 dials render in both grid
  widths, tapping a dial swaps its slot, saved choices survive re-entry, and
  the sensors tab is untouched.

## What's left to the builder

Implementation follows this document via a plan (writing-plans). One small
change, one commit, CI as the gate.
