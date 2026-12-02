# Injector pulse width (INJ ms) from the factory fuel table

Date: 2026-12-02 · Status: awaiting approval

## Intent

Show the fuel-injection pulse duration (เวลาฉีดน้ำมัน, INJ, ms) on the live screen for the
maintainer's **Honda PCX150 2020 (ECU K97F-T01, cal ID `0102990D01`)**, accurate where it
matters most: **idle, 1300–1400 rpm (manual box) and 1600–1700 rpm (auto/CVT)**.

Hard constraints from the discussion:

- **Only readable ECU signals** (MAP, RPM, … already polled) — never a fabricated or
  guessed number. Every constant in the calculation must trace back to factory data.
- **Auto-detect the ECU→bin match on connect** so a user who doesn't know codes gets the
  right table without typing anything; a Thai-labeled manual picker is the fallback.
- The value is also **written to the CSV recording** (user chose: INJ column next to
  RPM/MAP/IAT).
- Thai UI labels, English CSV header bytes, no new dependencies, work on `main`,
  GitHub CI is the test gate.

## Why OBD is not the source (closed)

A full OBD probe of this ECU (KWP2000, headers `8x F1 10`, sum checksum) was conclusive:

- `$0100` bitmap `FE 3E B0 01` = all standard J1979 PIDs; PID `$5D` (injection timing) and
  `$5E` are declared but the ECU never answers them.
- `22F190` / `22F12100` (DID mode $22) → NRC `$11`; service `$06` has no injection data;
  every proprietary path answered NRC or nothing.
- Standard OBD-II simply has no injector-duration PID.

**Chosen source: the factory `.bin` + `.xdf` pair** for this ECU — the same tables the ECU
itself runs (TunerPro `p022.bin` / `p022.xdf` in `/home/รวมรุ่น`).

## Factory evidence (p022.bin)

| Item | Location | Value |
|---|---|---|
| ECM code bytes | `@0x788` | `01 02 99` — unique to p022 among all 59 bins |
| IAP/MAP fuel table | `@0x196AC` | 35×25 little-endian u16, unit **µs** (xdf title "Squirt Duration (ms)") |
| RPM axis | `@0x19666` | 900, 1100, 1300, 1400, 1500, 1600, 1650, 1700, 1750, … 9600 |
| MAP axis | `@0x1961B` | 25 columns, byte·100/255 → **9, 17, 23, 28, 34, 39, 42, 45, 47, 50, 53, 56, 58, 61, 64, 67, 72, 78, 80, 83, 86, 89, 91, 94, 98 kPa** |
| Idle rows (raw µs, cols 0–9) | — | 1300→1454, 1400→1382, 1500→1306, 1600→1242, 1650→1209, 1700→1190, 1750→1160 |
| xdf notes | — | "idle 2.1–2.3 ms @1700rpm", "Engine ON ig OFF 2.4 ms @0rpm" |

**Dead-time anchor (not a guess):** the two xdf notes are tied together by one constant:
`2.400 ms − 1.484 ms (row 900) = 0.916 ms`. Adding it back confirms both notes —
`1.190 + 0.916 = 2.106 ms @1700` ✓ (inside "2.1–2.3"), `1.484 + 0.916 = 2.400 ms @0rpm` ✓.

**Idle robustness:** at every idle row the table is *flat across columns 0–9* (9–50 kPa),
so the reading does not depend on getting the column mapping exactly right.

## Approaches considered

- **Base table only (1.19 ms @1700):** byte-exact, but ~0.9 ms below the factory's own
  idle note — misleading next to real-world measurements.
- **Base + dead-time anchor (chosen):** `table(RPM, MAP)/1000 + 0.916 ms`. Matches both
  factory xdf notes with a single factory-derived constant; this is what a standard
  ("มาตรฐานที่สุด") pulse-width readout looks like — injector-on time includes dead time.
- **TPS fuel table:** rejected — no column of row 900 reproduces the "2.4 ms @0rpm" note,
  so the IAP/MAP table is the one the notes describe.

## Chosen design

### 1. Embedded table data

A generated Kotlin file `obd/Pcx150FuelTable.kt` (checked in, no runtime asset, no new
deps) holds:

- `RPM_AXIS: IntArray` (35), `MAP_AXIS: IntArray` (25, kPa),
- `IAP_US: IntArray` (875, raw µs little-endian from `@0x196AC`),
- `DEAD_TIME_MS = 0.916`,
- `CAL_ID_PREFIX = "010299"` (first 6 chars of cal ID ↔ bytes `@0x788`),
- model label for UI/picker: `"PCX150 2020 (K97F-T01)"`.

Values are copied verbatim from the bin by a one-off extraction script recorded in the
plan; a unit test re-reads `p022.bin`… no — the bin is not in the repo, so tests assert
the **known anchor values** instead (see Testing).

### 2. Calculation

```
injMs(rpm, mapKpa) = bilinear(IAP_US, rpm, mapKpa) / 1000.0 + 0.916
```

- Bilinear interpolation between the four surrounding RPM×MAP cells; inputs outside the
  axes **clamp** to the edge cell (never extrapolate).
- Inputs come only from live readings already polled: PID `$0C` (rpm) and PID `$0B` (kPa).
- Missing RPM or MAP → no value (UI shows `…`, CSV cell empty).
- Labeled in UI copy as a value **from the factory table** (ค่าฐานจากตารางโรงงาน + dead time),
  not as a measured sensor reading.

### 3. Idle gating on the display

The INJ row is shown only in the validated idle windows:

- **1300 ≤ rpm ≤ 1400** (manual) or **1600 ≤ rpm ≤ 1700** (auto/CVT) → show `2.13 ms`
- anywhere else → show `—` (row stays put; no jumping in/out of the list)

Rationale: outside idle the corrections this app cannot read (voltage/dead-time map, IAT,
ECT, transient enrichment) have real influence, and the requirement is minimal error at
idle. The gate keeps the number honest.

CSV is *not* gated: whenever RPM and MAP are present the computed value is written, so a
log still contains on-throttle base values for later analysis.

### 4. ECU auto-detection + fallback picker

On connect, once the probe says the car is online, `Session` reads the calibration ID
(`0904`, via a new light `Obd.calibrationId()` that only asks service `$0904` — not the
full VIN/CVN sweep) and matches:

```
calId.take(6) == "010299"  →  INJ active with the PCX150 K97F table
```

- Result cached for the session in a `StateFlow<InjModel?>`; `Prefs.injOverride`
  (`null` = auto, `"pcx150"` = force on, `"off"` = force off) wins over auto.
- **No match / no answer** → INJ stays off and the live screen offers a Thai-labeled
  fallback: "ไม่พบรุ่น ECU อัตโนมัติ — เลือกตารางเชื้อเพลิงเอง" with options
  `PCX150 2020 (K97F-T01)` and `ปิด`. Stored in `Prefs.injOverride`.
- Scope guard: only the PCX150 K97F table ships; other cal IDs simply don't match yet.

### 5. UI

- New row on the live screen (own item under the sensor panel, visible in both tabs):
  label **"เวลาฉีดน้ำมัน (INJ)"**, value `2.11 ms` in the existing sky/mono style,
  `—` outside the idle window, `…` while RPM/MAP are missing.
- Not a `Pid` — no fake PID id, so `PidLabelTest`/`orderLive`/gauge slots are untouched;
  the row is Compose-level, driven by a new `Session.inj: StateFlow<InjReading?>`.
- Vehicle screen may show the detected match ("ตรวจพบตารางเชื้อเพลิง: PCX150 2020
  (K97F-T01)") next to the existing cal-ID line — small, optional polish.

### 6. CSV column

- `Recording` gains `inj: Boolean`; when active the header appends **`"INJ (ms)"`**
  (English bytes, quoted like the others) and each row appends the computed value
  (`%.3f`, locale US) or an empty cell when RPM/MAP are absent.
- `startRecording()` passes the current INJ-active flag; `Session.watch()` guarantees
  `$0C` and `$0B` are in the sweep while INJ is active (they are usually on the
  dashboard anyway; forcing them also puts RPM/MAP columns in the log).

### 7. Files touched

| File | Change |
|---|---|
| `obd/Pcx150FuelTable.kt` | new — generated axes/table/constants |
| `obd/Inj.kt` (new) | lookup, idle gate, cal-ID match, `InjReading` |
| `obd/Obd.kt` | `calibrationId(): String?` (service `$0904` only) |
| `Session.kt` | read cal ID after probe, `inj` flow, force `$0C/$0B` into sweep, compute per sweep, pass flag to `Recording`, `Prefs.injOverride` |
| `ui/LiveScreen.kt` | INJ row + fallback picker dialog |
| `ui/VehicleScreen.kt` | (optional) detected-table line |
| tests | see below |

## Testing (GitHub CI is the gate; local Gradle gets killed)

- **`InjLookupTest`** — anchor values: `injMs(1700, 40) ≈ 2.106`, `injMs(1650, 40) ≈ 2.125`,
  `injMs(1300, 40) ≈ 2.370`, `injMs(1400, 40) ≈ 2.298`; clamping below 900 rpm / 9 kPa;
  bilinear between rows (e.g. 1675 rpm) lands between neighbours; null when RPM/MAP missing.
- **`InjGateTest`** — 1350 and 1650 gated in; 3000 and 1000 gated out; boundaries inclusive.
- **`CalIdMatchTest`** — `0102990D01` → PCX150 K97F; `010199…`/`010218…`/garbage/empty →
  no match; `injOverride` precedence (off > manual > auto).
- **`RecordingTest`** (extended) — header gains `INJ (ms)` only when active; value written
  from RPM/MAP; empty cell when either is missing; existing columns unchanged.
- **`PidLabelTest` / `GaugeSlotsTest`** — unchanged, must still pass (INJ is not a PID).

## Out of scope (v1)

- Other ECU models / bins (p019, p021, …) — the matcher is table-driven, adding one is
  data-only, but only p022 ships now.
- Live corrections (IAT/ECT/voltage/dead-time maps) — not present in factory xdfs;
  the displayed value is factory base + fixed dead time, labeled as such.
- Gauge-slot support for INJ (row only); reading the bin from the phone (table is
  embedded, not parsed at runtime).
