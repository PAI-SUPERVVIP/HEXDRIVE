# Round 10: INJ ทุกรุ่นในแคตตาล็อก — 2026-12-05

## Goal

ขยายระบบคำนวณเวลาฉีดน้ำมัน (INJ) จาก 3 รุ่น PCX เป็น **56 รุ่น** (แคตตาล็อก 58 − p006 − p010)
พร้อมรองรับแกนตารางสองแบบ: MAP kPa (`0x0B`) และ TPS เปอร์เซ็นต์ (`0x11`) — ตารางส่วนใหญ่
ของแคตตาล็อกเป็น alpha-N (TPS) จึงต้องไม่ hardcode `0x0B` อีกต่อไป

## Technical approach

- **Generator script** (Python ที่ `/tmp/opencode/injgen/gen_tables.py` — ไม่ commit, repo ไม่มี .py
  ตามแบบ Rounds 1–9) อ่าน `catalog.json` + `survey4.json` + `.xdf/.bin` → สร้าง `.kt` 54 ไฟล์
  ค่าทุกตัวมาจาก bin/xdf เท่านั้น ห้ามพิมพ์จากความจำ
- `FuelTable` ได้ param ใหม่ `axisPid` (default `0x0B` → ไฟล์เดิมไม่ต้องแก้)
- จุดต่อ 3 แห่งอ่าน axis จากตารางแทน hardcode: `injFrom`, `Session.withInjPids`, `Recording.injCell`
- `auto()` ข้ามโมเดลที่ `calPrefix` ว่าง (รุ่นใหม่ไม่มี cal ID ใน catalog → เลือกได้เฉพาะมือ)
- TDD: push red → implement → push green; **CI (`gh run watch`) = เกต** — local gradle โดน kill

## Scope

**In:**
- ไฟล์ตารางใหม่ 53 + registry 1 ไฟล์ (`InjTabledModels.kt`) + แก้ `Inj.kt`/`FuelTable.kt`/`Session.kt`
- อัปเดตเท스트 4 ไฟล์ + เท스트ใหม่ 2 ไฟล์
- auto-detect guard, ledger Round 10

**Out (ห้ามแตะ):**
- PID definitions / TH_NAMES (ครบ 101 ตัว), META bitmap, DTC, readiness, gauge layout,
  CSV header/รูปแบบ (`INJ (ms)` เดิม), หน้ารถ
- **p006, p010** — z units = `mm3/st` ทุกตาราง (พิสูจน์จาก xdf `<units>` แล้ว) = ปริมาตรต่อจังหวะ
  แปลงเป็น ms ไม่ได้เพราะไม่มีอัตราไหล่หัวฉีด → คงเป็น `Selected` (ชื่ออย่างเดียว)
- **p020** — มีไฟล์แต่ไม่อยู่ใน catalog → นอกขอบเขต
- ตาราง PCX 3 ไฟล์ที่ ship แล้ว (ค่า/เท스트คงเดิม — generator ห้ามเขียนทับ)
- ไม่มี dependency ใหม่, ไม่มี Robolectric (Session/Compose = compile-check + author review)

## Decisions (ข้อเท็จจริงฟันธง — ทุกข้อพิสูจน์ด้วย script แล้ว)

1. **เลือกตารางหลัก** (ลำดับ first-match, ทุก 56 รุ่นเข้า rule 1–5 — ไม่มีรุ่นไหนตก rule 6):
   1. title มี `หลัก` (p003/p044 ใช้ `หลัก 1`)
   2. `1-4` หรือ `1-6`
   3. `เครื่องร้อน`
   4. `80-130`
   5. `MAP` | `แม็บ` | `แรงดันไอดี`
   6. ตารางแรก — assert ว่าไม่มีรุ่นไหนถึง rule นี้
2. **แกน**: ลำดับ candidates = own LABEL (ข้ามถ้าเป็น index `[1..n]`) → **linked object's z**
   (addr/bits/flags จริง) → linked object's y/x LABEL → own embed addr; เลือกตัวแรกที่ผ่าน validation:
   rpm: `len==rows`, ทุกค่า 400..20000, ไม่ลดลง / แกนที่สอง: `len==cols`, ทุกค่า 0..300, ไม่ลดลง
   — **ผลที่ได้: ทั้ง 56 รุ่น resolve ผ่าน linked-z (PROBLEMS=0)**; ปัดเป็น int แล้ว **non-decreasing
   (ค่าซ้ำได้)** — precedent: ตาราง K36S/K97F ที่ ship แล้วมี `9600` ซ้ำ 7 ตัวท้าย, TPS ค่าต่ำปัดเป็น 0,0,1,1
3. **endianness**: z/linked-z มี `mmedtypeflags` → LE; **ไม่มี flags → BE** — ใช้จริงเฉพาะ
   **p049, p059** (bytes `07df` → BE 2015 µs ไม่ใช่ LE 57095 µs ที่บ้า; p059 `119b` → 4507 ไม่ใช่ 39697)
4. **z eq → µs**: normalize (ลบช่องว่าง, ตัวเล็ก) แล้ว:
   identity (`X`, `x`) → ค่าดิบเป็น µs ตรง ๆ; `X/1000`, `X / 1000`, `X*.001`, `X*0.001`, `X*0.001000`
   → ×1000 (eq แปลง µs→ms ให้ xdf ดู แอปต้องการ µs คืน); **eq อื่น → FAIL** (ไม่เดา)
5. **iapUs ช่วงที่สังเกต**: 0..13230 (p004 มีเซลล์ 0 จริง — ไม่ใช่ error) → assert `0..20000`
6. **axisPid**: ชื่อ linked object ของแกน x มี `แรงดัน`|`map` (lowercase) → `0x0B` มิฉะนั้น → `0x11`
   (class = `คันเร่ง`|`TPS`|`เปอเซ็น` หรือ label-x ไม่มี link) — **56 รุ่น = 6×0x0B (p001,p019,p021,p022,
   p023,p024) + 50×0x11**; 53 รุ่นใหม่ = 3×0x0B (p001,p023,p024) + 50×0x11
7. **dead time**: มี anchor note (`notes.engine_on_ig_off_ms`) → `2.4 − iapUs[0]/1000` — ใน 53 รุ่นใหม่
   **มีแค่ p001** (2.4 − 1.476 = **0.924**); อีก 52 รุ่นไม่มี anchor → **0.0 แล้วเปิดเผยรายงานผู้ใช้**
   (ห้ามเดา; p019/p021/p022 คง 0.910/0.910/0.916 ตามเดิม) — generator ปัด deadTime ที่ 3 ตำแหน่ง
8. **ชื่อ**: `val = label.uppercase().replace(Regex("[^A-Z0-9]"), "_") + "_TABLE"`; `file` = val
   ตัด `_TABLE` แล้ว split `_` แต่ละ segment = `ตัวแรกใหญ่ + ที่เหลือเล็ก` ต่อกัน + `FuelTable.kt`
   — **assert ทั้ง val และ file ว่า unique** (ชนกับ 3 ไฟล์เดิมด้วย)
9. **auto guard**: `it.calPrefix.isNotEmpty() && calId?.take(it.calPrefix.length) == it.calPrefix`
   — ไม่งั้น prefix `""` match calId ทุกตัว (มีเท스트บังคับ)
10. **INJ_MODELS = TABLED_MODELS.values.toList()** (ย้ายไว้ใต้ TABLED_MODELS ในไฟล์เดียวกัน,
    56 ตัว, PCX 3 มาก่อนตามลำดับ map) — single source of truth; `TABLED_MODELS = mapOf(3 PCX) + NEW_TABLED_MODELS`
11. **InjModel.label = catalog label ตัวอักษรเดียวกัน** (บังคับโดย `InjChoicesTest` ที่มีอยู่แล้ว);
    `calPrefix = ""` สำหรับรุ่นใหม่; `id` = catalog id (p001 …)
12. **decode ไม่ต้องแก้**: `0x0B` = kPa, `0x11` = `u*100/255` %, `0x0C` = rpm w/4, `LIVE_ORDER`
    มี `0x11` แล้ว, `DemoTransport` มี `0x11` แล้ว — ไม่แตะ Pids.kt

## Generated artifacts (ผลลัพธ์ของ generator)

- **53 ไฟล์** `app/src/main/java/io/github/paisupervip/hexdrive/obd/<File>FuelTable.kt`
  โครง:
  ```kotlin
  /**
   * Factory IAP fuel table extracted verbatim from p001.bin (ADV160_K0WF-T01):
   * table @0x197b4 - 35x25, 16-bit little-endian, microseconds.
   * RPM axis: linked object 0x1EC0 z @<addr> (<bits>-bit <LE|BE>, <eq>) -> 900..9620 rpm.
   * <MAP|Throttle> axis: linked object 0x17EF z @<addr> (...) -> <min>..<max> <kPa|%>, PID 0x0B|0x11.
   * Dead time 0.924 ms = 2.400 ms xdf anchor - 1476 us (first cell).
   *   (หรือรุ่นไม่มี anchor: Dead time 0.000 ms: no engine-on/ig-off anchor note in the xdf.)
   * Generated from p001.{bin,xdf}; do not hand-edit.
   */
  val ADV160_K0WF_T01_TABLE = FuelTable(
      rpmAxis = intArrayOf(...),
      mapAxis = intArrayOf(...),
      iapUs = intArrayOf(
          ... // 900 rpm   ← หนึ่งแถวต่อ rpm เหมือนไฟล์ PCX เดิม
      ),
      deadTimeMs = 0.924,
      axisPid = 0x0B,
  )
  ```
- **1 ไฟล์** `InjTabledModels.kt`:
  ```kotlin
  /**
   * The 53 catalog models whose factory fuel tables ship with this build, keyed by
   * catalog id. p006/p010 are absent (volume tables, mm3/st); the three PCX tables
   * keep their legacy ids in Inj.kt.
   * Generated from catalog.json + xdf/bin; do not hand-edit.
   */
  val NEW_TABLED_MODELS: Map<String, InjModel> = mapOf(
      "p001" to InjModel("p001", "ADV160_K0WF-T01", "", ADV160_K0WF_T01_TABLE),
      ...  // ตามลำดับ catalog
  )
  ```

**Validations ที่ generator ต้อง assert (FAIL = หยุด ห้ามเดาต่อ):**
58 entries; p006/p010 z units == `mm3/st`; PCX 3 ไฟล์มีอยู่แล้วและไม่เขียนทับ; primary table พบและ
ไม่ถึง rule 6; dims ตรง survey4; axes ผ่าน validation; z eq อยู่ในชุดที่รู้จัก; ทุก iapUs ∈ [0,20000];
ค่าที่มี flags=None ท่ามกลาง 53 รุ่น == {p049, p059}; anchor มีแค่ p001 และ deadTime(p001) == 0.924;
ชื่อ val/file unique; สร้างครบ 53 ไฟล์; axisPid ของ 53 รุ่น = 3×0x0B + 50×0x11; แกน non-decreasing

**Inputs**: `/home/รวมรุ่น/{catalog.json, pNNN.xdf, pNNN.bin}` (ถาวร) +
`/tmp/opencode/injgen/{survey4.json, extract.py}` (ถ้าหาย → รัน `survey_all.py` ใหม่)

**ภาคผนวก ก** — ตารางข้อเท็จจริง 56 รุ่น ( generator พิมพ์ออกมา): ท้ายไฟล์นี้

---

## Tasks

### Task 1: `axisPid` plumbing — ให้ทุกจุดอ่าน axis จากตาราง (red → green)

- [ ] **Red** — เพิ่มเท스트 3 จุด (compile แดงเพราะ `axisPid` ยังไม่มี) แล้ว push:
  - **ไฟล์ใหม่** `app/src/test/java/io/github/paisupervip/hexdrive/FuelTableAxisPidTest.kt`:
    ```kotlin
    package io.github.paisupervip.hexdrive

    import io.github.paisupervip.hexdrive.obd.FuelTable
    import io.github.paisupervip.hexdrive.obd.PCX150_K97F_TABLE
    import org.junit.Assert.assertEquals
    import org.junit.Test

    /** Which live PID each table's second axis is read from. */
    class FuelTableAxisPidTest {
        @Test
        fun shippedTablesDefaultToManifoldPressure() {
            assertEquals(0x0B, PCX150_K97F_TABLE.axisPid)
        }

        @Test
        fun aTableCanNameAnotherAxis() {
            val t = FuelTable(intArrayOf(1000), intArrayOf(0, 50), intArrayOf(1, 2), 0.0, axisPid = 0x11)
            assertEquals(0x11, t.axisPid)
        }
    }
    ```
  - `InjFromTest.kt` — เพิ่ม import `FuelTable`, `InjModel`, `assertNotNull` และ test:
    ```kotlin
    @Test
    fun injFromReadsTheAxisTheTableNames() {
        val alphaN = InjModel("alpha", "Alpha", "", FuelTable(
            intArrayOf(1000, 2000), intArrayOf(0, 50, 100),
            intArrayOf(1000, 1500, 2000, 2500, 3000, 3500), 0.0, axisPid = 0x11,
        ))
        val throttleRow = mapOf(0x0C to Reading(1500.0, "1500"), 0x11 to Reading(25.0, "25"))
        assertNotNull(injFrom(throttleRow, alphaN))       // needs 0x11 — RED: hardcode 0x0B → null
        assertNull(injFrom(throttleRow, PCX150_K97F))     // the PCX table still wants MAP
        val mapRow = mapOf(0x0C to Reading(1500.0, "1500"), 0x0B to Reading(40.0, "40"))
        assertNotNull(injFrom(mapRow, PCX150_K97F))
        assertNull(injFrom(mapRow, alphaN))
    }
    ```
  - `RecordingTest.kt` — เพิ่ม import `FuelTable` และ test:
    ```kotlin
    @Test
    fun injCellReadsTheAxisTheTableNames() {
        val alphaN = FuelTable(
            intArrayOf(1000, 2000), intArrayOf(0, 50, 100),
            intArrayOf(1000, 1500, 2000, 2500, 3000, 3500), 0.0, axisPid = 0x11,
        )
        val withTps = file()
        Recording(withTps, listOf(0x0C, 0x11), injTable = alphaN).append(
            mapOf(0x0C to Reading(1500.0, "1500"), 0x11 to Reading(25.0, "25")),
        )
        // rpm 1500 & tps 25 sit half-way: (2000 us blended + 0 dead) / 1000 = 2.000 ms
        assertTrue(withTps.readLines()[1].endsWith(",2.000"))
        val mapOnly = file()
        Recording(mapOnly, listOf(0x0C, 0x11), injTable = alphaN).append(
            mapOf(0x0C to Reading(1500.0, "1500"), 0x0B to Reading(40.0, "40")),
        )
        assertTrue(mapOnly.readLines()[1].endsWith(","))  // no throttle in the row: no value
    }
    ```
  - commit `Read INJ from the axis each table names (red)` → push → **CI ต้อง FAIL**
- [ ] **Green** — แก้ 3 ไฟล์หลัก:
  - `FuelTable.kt`: เพิ่ม param ท้ายสุด + KDoc
    ```kotlin
    class FuelTable(
        val rpmAxis: IntArray,
        val mapAxis: IntArray,
        val iapUs: IntArray,
        val deadTimeMs: Double,
        /**
         * Which live PID [mapAxis] is read from: `0x0B` manifold pressure (kPa) or
         * `0x11` throttle position (%). Defaults to `0x0B` so the shipped PCX files
         * are untouched; every generated table states its own.
         */
        val axisPid: Int = 0x0B,
    )
    ```
    และอัปเดต KDoc คลาส/`pulseMs` ว่าแกนที่สอง (ชื่อ `mapAxis`/`mapKpa` คงเดิม) อาจเป็น kPa หรือ %
    ตาม `axisPid` — **ไม่ rename** (กัน diff บาน; หน้าที่อธิบายอยู่ที่ KDoc)
  - `Inj.kt` `injFrom` (บรรทัด 22–26) + KDoc บรรทัด 17:
    ```kotlin
    fun injFrom(row: Map<Int, Reading>, model: InjModel): InjReading? {
        val rpm = row[0x0C]?.value ?: return null
        val axis = row[model.table.axisPid]?.value ?: return null
        return InjReading(model.table.pulseMs(rpm, axis))
    }
    ```
  - `Session.kt` `withInjPids` (บรรทัด 145–148) + comment:
    ```kotlin
    /** INJ needs RPM and the active table's axis — MAP or throttle — every sweep. */
    private fun withInjPids(pids: List<Int>): List<Int> {
        val active = _inj.value as? InjState.Active ?: return pids
        return pids + listOf(0x0C, active.model.table.axisPid).filterNot { it in pids }
    }
    ```
  - `Session.kt` `injCell` (บรรทัด 559–565) + comment:
    ```kotlin
    /** INJ is computed from the row's RPM and the table's axis; not idle-gated. */
    private fun injCell(row: Map<Int, Reading>): String {
        val table = injTable ?: return ""
        val rpm = row[0x0C]?.value ?: return ""
        val axis = row[table.axisPid]?.value ?: return ""
        return String.format(Locale.US, "%.3f", table.pulseMs(rpm, axis))
    }
    ```
  - commit `Read INJ from the axis each table names` → push → **CI ต้อง PASS**
  - ⚠️ `withInjPids` ไม่มีเท스트 (private + Android) → **author review ต้องยืนยัน**ด้วยตา:
    บรรทัด 395/471 เรียก `withInjPids` ✓, บรรทัด 425 เรียก `injFrom(row, model)` กับ row ที่
    มาจาก sweep ชุดเดียวกัน ✓ (กลไกเดียวกับ `0x0B` ที่ใช้ได้จริงอยู่แล้ว)

### Task 2: ตาราง 53 รุ่น + registry + auto guard (red → green)

- [ ] **Red** — อัปเดต/เพิ่มเท스트 4 ไฟล์ (ยังไม่ generate → compile แดงที่ `NEW_TABLED_MODELS`)
  แล้ว push:
  - `Pcx150K36FuelTableTest.kt` — **แทนที่** test `theRegistryOffersEveryCatalogModelInThePicker`
    (เพิ่ม import `CATALOG_MODELS`, `InjState`, `resolveInj`, `assertTrue`):
    ```kotlin
    @Test
    fun theRegistryOffersEveryCatalogModelInThePicker() {
        // Every picker entry computes INJ — except the two factory tables that are
        // volumes (mm3/st) and cannot become a pulse width.
        val withoutTable = setOf("p006", "p010")
        val expected = CATALOG_MODELS.map { it.id }.filterNot { it in withoutTable }.toSet()
        assertEquals(expected, TABLED_MODELS.keys)
        CATALOG_MODELS.forEach { model ->
            val state = resolveInj(model.id, null, read = false)
            if (model.id in withoutTable) {
                assertTrue("$model must stay name-only", state !is InjState.Active)
            } else {
                assertTrue("$model must compute", state is InjState.Active)
            }
        }
        assertEquals(TABLED_MODELS.size, INJ_MODELS.size)
    }
    ```
  - `InjCatalogTest.kt` — test `aModelWithoutATableIsNamedButNeverComputed`: เปลี่ยน `p051`
    → **`p006`** (p051 จะมีตารางในรอบนี้; เหลือ p006/p010 เป็น name-only):
    ```kotlin
    val state = resolveInj("p006", null, read = false)
    assertTrue("$state must not claim a table", state !is InjState.Active)
    assertEquals("Click160_K2SF-T01", injSelectionLabel(state))
    // A manual pick wins over the detected calibration id — it still has no table.
    assertEquals("Click160_K2SF-T01", injSelectionLabel(resolveInj("p006", "0102990D01", read = true)))
    ```
    (test อื่นในไฟล์นี้ — picker 59, label ทุก id, legacy ids — คงเดิม ต้องผ่านต่อ)
  - `InjSelectionLabelTest.kt` — **ลบ** `everyModelCarriesTheCalibrationPrefixAutoDetectsOn`
    แทนด้วย 2 test นี้ (บังคับ guard ในเขียว):
    ```kotlin
    @Test
    fun onlyModelsWithACalibrationPrefixAreAutoDetected() {
        // The catalog carries no calibration ids: those 53 models are reachable only by hand.
        val prefixes = INJ_MODELS.map { it.calPrefix }.filter { it.isNotEmpty() }
        assertEquals(setOf("010199", "010218", "010299"), prefixes.toSet())
        assertEquals(prefixes.size, prefixes.distinct().size)
    }

    @Test
    fun autoNeverMatchesAModelWithoutACalibrationPrefix() {
        // An empty prefix must not swallow every calibration id that comes along.
        assertEquals(InjState.Unmatched, resolveInj(null, "9999990D01", read = true))
    }
    ```
  - **ไฟล์ใหม่** `app/src/test/java/io/github/paisupervip/hexdrive/AllTabledModelsTableTest.kt`:
    ```kotlin
    package io.github.paisupervip.hexdrive

    import io.github.paisupervip.hexdrive.obd.INJ_MODELS
    import io.github.paisupervip.hexdrive.obd.NEW_TABLED_MODELS
    import io.github.paisupervip.hexdrive.obd.TABLED_MODELS
    import org.junit.Assert.assertEquals
    import org.junit.Assert.assertTrue
    import org.junit.Test

    /**
     * Facts every shipped table must hold: factory shapes, the live PID each model
     * reads its second axis from, and spot cells verified against the bins.
     */
    class AllTabledModelsTableTest {
        @Test
        fun everyTableIsWellFormed() {
            assertEquals(56, INJ_MODELS.size)
            INJ_MODELS.forEach { model ->
                val t = model.table
                assertTrue("${model.id} axisPid", t.axisPid == 0x0B || t.axisPid == 0x11)
                assertTrue("${model.id} rpm axis", t.rpmAxis.size >= 2)
                assertTrue("${model.id} second axis", t.mapAxis.size >= 2)
                (1 until t.rpmAxis.size).forEach { assertTrue("${model.id} rpm sorted", t.rpmAxis[it - 1] <= t.rpmAxis[it]) }
                (1 until t.mapAxis.size).forEach { assertTrue("${model.id} axis sorted", t.mapAxis[it - 1] <= t.mapAxis[it]) }
                assertEquals("${model.id} cells", t.rpmAxis.size * t.mapAxis.size, t.iapUs.size)
                t.iapUs.forEach { assertTrue("${model.id} cell $it", it in 0..20000) }
                assertTrue("${model.id} dead time", t.deadTimeMs in 0.0..2.4)
            }
        }

        @Test
        fun sixModelsReadMAPAndFiftyReadThrottle() {
            // Factory axes: the PCX family plus ADV160/PCX160 are manifold-pressure tables.
            assertEquals(6, INJ_MODELS.count { it.table.axisPid == 0x0B })
            assertEquals(50, INJ_MODELS.count { it.table.axisPid == 0x11 })
        }

        @Test
        fun onlyAdv160CarriesAnAnchorAmongTheNewModels() {
            // p001.xdf note "Engine ON ig OFF 2.4 ms": 2.400 - 1.476 = 0.924 ms.
            // The other 52 new models carry no anchor note, so their tables report the
            // factory cell without an added dead time (disclosed in the report, not guessed).
            assertEquals(53, NEW_TABLED_MODELS.size)
            NEW_TABLED_MODELS.forEach { (id, model) ->
                if (id == "p001") assertEquals(0.924, model.table.deadTimeMs, 1e-9)
                else assertEquals("$id must not invent a dead time", 0.0, model.table.deadTimeMs, 0.0)
            }
            val adv = TABLED_MODELS["p001"]!!.table
            assertEquals(1476, adv.iapUs[0])
            assertEquals(35, adv.rpmAxis.size)
            assertEquals(25, adv.mapAxis.size)
            assertEquals(0x0B, adv.axisPid)
        }

        @Test
        fun bigEndianModelsReadTheirCellsBigEndian() {
            // p049/p059 z axes carry no mmedtypeflags: bytes 07 df mean 2015 us, not 57095.
            assertEquals(2015, TABLED_MODELS["p049"]!!.table.iapUs[0])
            assertEquals(4507, TABLED_MODELS["p059"]!!.table.iapUs[0])
        }

        @Test
        fun click110IsAThrottleTable() {
            // Alpha-N: the second axis is throttle percent, so the row needs 0x11, not 0x0B.
            val t = TABLED_MODELS["p002"]!!.table
            assertEquals(0x11, t.axisPid)
            assertEquals(1904, t.iapUs[0])
            assertEquals(0, t.mapAxis[0])
        }
    }
    ```
  - commit `Compute INJ for every catalog model (red)` → push → **CI ต้อง FAIL**
    (แดงจาก compile: `NEW_TABLED_MODELS` ยังไม่มี — `Pcx150K36FuelTableTest` ก็ fail runtime ด้วย)
- [ ] **Green** — generate + wiring:
  1. เขียน `/tmp/opencode/injgen/gen_tables.py` ตามสเปกด้านบน (iterates catalog, skip p006/p010
     + PCX 3, primary table rules, axis chain, eq/endianness, names, validations) → รัน →
     ได้ 53 ไฟล์ + `InjTabledModels.kt`
  2. แก้ `Inj.kt`:
     - `TABLED_MODELS` → `mapOf("p019" to PCX150_K36F, "p021" to PCX150_K36S, "p022" to PCX150_K97F) + NEW_TABLED_MODELS`
     - **ย้าย/แทน** `INJ_MODELS` (ลบของเดิมบรรทัด 42–43) ไปไว้ใต้ `TABLED_MODELS`:
       ```kotlin
       /**
        * Every table the app ships, in registry order. Auto-detection walks these by
        * calibration id; models whose catalog row carries none are hand-pick only.
        */
       val INJ_MODELS: List<InjModel> = TABLED_MODELS.values.toList()
       ```
     - `auto()` (บรรทัด 103–107) → guard:
       ```kotlin
       private fun auto(calId: String?, read: Boolean): InjState = when {
           !read -> InjState.Off
           else -> INJ_MODELS.firstOrNull {
               it.calPrefix.isNotEmpty() && calId?.take(it.calPrefix.length) == it.calPrefix
           }?.let { InjState.Active(it) } ?: InjState.Unmatched
       }
       ```
     - KDoc `InjModel` (บรรทัด 28–33): เพิ่มว่า `calPrefix` ว่าง = หาด้วย auto ไม่ได้ เลือกได้เฉพาะมือ;
       KDoc `TABLED_MODELS`/บรรทัด 32 ("a line in INJ_MODELS and TABLED_MODELS") → ปรับเป็น
       "a table file plus a registry line (INJ_MODELS follows TABLED_MODELS)"
  3. commit `Compute INJ for every catalog model` → push → **CI ต้อง PASS**
  4. ตรวจด้วยตา: `git status` สะอาด, ไฟล์ PCX 3 ตัวไม่เปลี่ยน (`git diff --stat` ไม่มี 3 ไฟล์นี้),
     ไม่มีไฟล์ `.py` ถูก commit

### Task 3: ledger + รายงาน

- [ ] เพิ่ม Round 10 ใน `.superpowers/sdd/2026-12-02-inj-pulse-width/progress.md` (ขอบเขต, การตัดสินใจ,
  ผล CI) → push
- [ ] **author self-review** (เปิดเผยในคำตอบสุดท้าย): ทวน diff ทั้งหมด, ยืนยันว่าไม่มีค่าใดที่ไม่ได้
  มาจาก bin/xdf, ตรวจจุดต่อ 3 แห่ง + auto guard ด้วยตา
- [ ] **รายงานผู้ใช้ (ไทย)** ประเด็น:
  - 53 รุ่นใหม่ใช้งานได้ (รวมเป็น 56; เลือกจากรายการรถในแอปได้ทันที)
  - **p006/p010 ตัดออก**: ตารางเป็นหน่วย `mm3/st` (ปริมาตร) แปลงเป็น ms ไม่ได้โดยไม่มีอัตราไหล่หัวฉีด
  - **p020 ไม่อยู่ใน catalog** (มีไฟล์ แต่นอกขอบเขตรอบนี้)
  - **auto-detect เฉพาะ PCX 3 รุ่น** (มี cal prefix); รุ่นอื่นไม่มี cal ID ใน catalog → เลือกจากเมนูมือ
  - **dead time**: มี anchor แค่ p001 (0.924 ms); อีก 52 รุ่นไม่มีหลักฐาน → ใช้ 0.0 ค่าที่แสดงอาจต่ำกว่า
    จริง ~0.9 ms — ไม่เดาค่า (ตารางเดิม PCX ไม่เปลี่ยน)
  - 50 รุ่นใช้แกน TPS (`0x11`), 6 รุ่นใช้ MAP (`0x0B`)

## Definition of done

- CI ผ่านทั้ง red และ green ตาม sequence (เกต = `gh run watch --exit-status`)
- เท스트ใหม่/แก้ไข 6 ไฟล์เขียว; เท스트เดิมไม่มีตัวไหนถูกลด assertions (มีแต่ขยาย/เปลี่ยนข้อเท็จจริง
  ที่Round 10 เปลี่ยนจริง: p051→p006, prefix rule, registry 3→56)
- ไม่มีไฟล์ `.py` ใน repo; ไฟล์ PCX 3 ตัวไม่เปลี่ยน; ไม่แตะ Pids/DTC/readiness/gauge/CSV format
- ledger Round 10 + รายงานไทยตามหัวข้อข้างบน

## Execution handoff

- ทำบน `main` (ไม่มี worktree/branch อื่น); commit ปิดท้าย `(red)` ทุก push แรกของแต่ละ task
- CI: `gh run list -R PAI-SUPERVVIP/HEXDRIVE --limit 1` → `gh run watch <id> -R PAI-SUPERVVIP/HEXDRIVE --exit-status`
  (local `./gradlew` โดน kill — อย่าพึ่ง local test)
- generator อยู่นอก repo: `/tmp/opencode/injgen/gen_tables.py` — รันแล้วได้ไฟล์ลง `app/src/main/java/.../obd/`
- ถ้าเท스트ไหน fail ระหว่างทาง: แก้ที่โค้ด/กฎ ไม่ใช่แก้ assertions ให้ผ่าน ( assertions อ้างข้อเท็จจริง
  ในภาคผนวก/สเปก — ถ้าข้อเท็จจริงไม่ตรง ให้ stop แล้วตรวจ bin/xdf ก่อน)

## ภาคผนวก ก — ตารางข้อเท็จจริง 56 รุ่น (generator พิมพ์จาก bin/xdf)

| pid | label | axisPid | rows×cols | first cell (µs) | note |
|-----|-------|---------|-----------|-----------------|------|
| p001 | ADV160_K0WF-T01 | 0x0B | 35×25 | 1476 | dead time 0.924 |
| p002 | CLICK110_KVB-S53 | 0x11 | 29×25 | 1904 |  |
| p003 | Click125_K60F-T01 | 0x11 | 29×25 | 1177 |  |
| p004 | Click125_K60S-T71 | 0x11 | 29×25 | 557 |  |
| p005 | Click150_K59K-T11 | 0x11 | 29×25 | 852 |  |
| p007 | Dream110_K1M-T01 | 0x11 | 29×29 | 3173 |  |
| p008 | Giorno_K3MF-T01 | 0x11 | 35×29 | 4769 |  |
| p009 | Giorno_K3MH-T71 | 0x11 | 35×29 | 4769 |  |
| p011 | Lead125_K2TA-T02 | 0x11 | 35×29 | 4732 |  |
| p012 | Lead125_K2TG-T21 | 0x11 | 35×29 | 5294 |  |
| p013 | MSX125_K26-901 | 0x11 | 29×25 | 2289 |  |
| p014 | MSX125_K26-911 | 0x11 | 29×25 | 2088 |  |
| p015 | MSX125_K26-931 | 0x11 | 29×25 | 2088 |  |
| p016 | MSX125_K26-B02 | 0x11 | 29×25 | 3207 |  |
| p017 | MSX125_K26-B13 | 0x11 | 29×25 | 3207 |  |
| p018 | MSX125_K26-C31 | 0x11 | 29×25 | 3207 |  |
| p019 | PCX150 K36F-T01 | 0x0B | 29×25 | 1490 | shipped |
| p021 | PCX150_K36S-T31 | 0x0B | 35×25 | 1490 | shipped |
| p022 | PCX150_K97F-T01 | 0x0B | 35×25 | 1484 | shipped |
| p023 | PCX160_K1ZF-T01 | 0x0B | 35×25 | 1836 |  |
| p024 | PCX160_K1ZF-T11 | 0x0B | 35×25 | 1836 |  |
| p025 | PCX160_K1ZP-T51 | 0x11 | 35×25 | 2025 |  |
| p026 | PCX160_K1ZP-T71 | 0x11 | 35×25 | 1157 |  |
| p027 | SCOOPY110_K16-B01_H01 | 0x11 | 29×25 | 2122 |  |
| p028 | Dream110_KZV-A61 | 0x11 | 29×25 | 2862 |  |
| p029 | Wave110_K03-H01 | 0x11 | 29×25 | 3220 |  |
| p030 | WAVE110_K03-T61 | 0x11 | 29×25 | 1694 |  |
| p031 | Wave110_K2J-T01 | 0x11 | 29×29 | 3173 |  |
| p032 | Wave110_K58-T81 | 0x11 | 29×25 | 3220 |  |
| p033 | Wave110_K58-TC1 | 0x11 | 29×29 | 3220 |  |
| p034 | Wave110_K58-TC2 | 0x11 | 29×29 | 3220 |  |
| p035 | WAVE110_KWW-643 | 0x11 | 29×25 | 1694 |  |
| p036 | Dream110_KZV-T03 | 0x11 | 29×25 | 1694 |  |
| p037 | Wave125_K3F-T01 | 0x11 | 29×29 | 3252 |  |
| p038 | Wave125_K3F-T41_2026 | 0x11 | 29×29 | 3252 |  |
| p039 | Wave125_K73-T32 | 0x11 | 29×25 | 3192 |  |
| p040 | Wave125_K73-TC2 | 0x11 | 29×29 | 3128 |  |
| p041 | Wave125_K76-T62 | 0x11 | 29×25 | 3268 |  |
| p042 | WAVE125_KYZ-T03 | 0x11 | 29×25 | 2257 |  |
| p043 | Wave125_KYZ-T41 | 0x11 | 29×25 | 3192 |  |
| p044 | ZoomerX_K20J-T21 | 0x11 | 29×25 | 1248 |  |
| p045 | Wave125_K3F-T61_96KB | 0x11 | 29×25 | 3252 |  |
| p046 | Wave110_K2J-TQ1_2026 | 0x11 | 29×29 | 3078 |  |
| p047 | PCX_K1ZT-TC2_2026 | 0x11 | 35×25 | 2025 |  |
| p048 | Wave110_K2J-TH1 | 0x11 | 29×29 | 3078 |  |
| p049 | CB150R_K94-T02 | 0x11 | 29×29 | 2015 | z big-endian |
| p050 | Monkey125_K0F-T01 | 0x11 | 29×29 | 3105 |  |
| p051 | CT125_K2E-T02 | 0x11 | 29×29 | 3094 |  |
| p052 | SCOOPY110_K16-901 | 0x11 | 29×25 | 2373 |  |
| p053 | SCOOPY110_K16-B61 | 0x11 | 29×25 | 3797 |  |
| p054 | SCOOPY110_K2F-T01 | 0x11 | 29×25 | 6338 |  |
| p055 | SCOOPY110_K2F-T21 | 0x11 | 29×25 | 6338 |  |
| p056 | SCOOPY110_K2F-T81 | 0x11 | 29×25 | 6338 |  |
| p057 | SCOOPY110_K2F-T91 | 0x11 | 29×25 | 6338 |  |
| p058 | SCOOPY110_K2F-TB1 | 0x11 | 29×25 | 6338 |  |
| p059 | SCOOPY110_K93-T01_T21 | 0x11 | 29×25 | 4507 | z big-endian |

Total 56 models: 6 MAP (0x0B), 50 throttle (0x11). Shipped rows are the three existing PCX tables; the other 53 are generated by Round 10.

