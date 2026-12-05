package io.github.paisupervip.hexdrive.obd

/** Sentinel cell id for the INJ gauge tile. Not a J1979 PID: never watched, never recorded. */
const val INJ_SLOT = -1

/**
 * A synthetic [Pid] so the INJ readout renders as an ordinary gauge tile. The arc tops out at
 * 3 ms — the factory idle band is 2.1–2.3 ms — and larger values simply fill the arc; [decode]
 * is never called, since this id is never polled.
 */
val INJ_PID = Pid(INJ_SLOT, "เวลาฉีดน้ำมัน", "ms", 0.0, 3.0) { Reading(null, "—") }

/** One computed INJ value. Shown at every rpm: the screen no longer filters it to idle. */
data class InjReading(val ms: Double)

/**
 * Computes INJ from a sweep row's RPM (`0x0C`) and the model table's axis — manifold
 * pressure (`0x0B`) or throttle position (`0x11`), whichever [FuelTable.axisPid] names —
 * using [model]'s factory table; null when either reading is missing. The model matters:
 * the same row yields a different pulse width on each table, so the screen and the CSV
 * must agree on which calibration is in force.
 */
fun injFrom(row: Map<Int, Reading>, model: InjModel): InjReading? {
    val rpm = row[0x0C]?.value ?: return null
    val axis = row[model.table.axisPid]?.value ?: return null
    return InjReading(model.table.pulseMs(rpm, axis))
}

/**
 * A fuel table the app can compute INJ from. [calPrefix] is the head of the calibration id
 * (`$0904`) that identifies the car the table belongs to, so auto-detection walks the whole
 * registry instead of hardcoding one prefix: adding a model means its table file plus a line
 * in [TABLED_MODELS] (which [INJ_MODELS] follows). An empty prefix means the catalog carries
 * no calibration id for the model — auto can never find it, the picker is the only way in.
 */
data class InjModel(val id: String, val label: String, val calPrefix: String, val table: FuelTable)

val PCX150_K97F = InjModel("pcx150", "PCX150_K97F-T01", "010299", PCX150_K97F_TABLE)

val PCX150_K36F = InjModel("pcx150-k36f", "PCX150 K36F-T01", "010199", PCX150_K36F_TABLE)

val PCX150_K36S = InjModel("pcx150-k36s", "PCX150_K36S-T31", "010218", PCX150_K36S_TABLE)

/** Menu wording, shared by the picker and the top bar so the two can never drift apart. */
const val INJ_AUTO_LABEL = "ตรวจจับอัตโนมัติ"

const val INJ_NO_MATCH_LABEL = "ยังไม่ตรวจพบ"

/** The picker's entries: auto, then every model in the catalog — table or no table. */
fun injChoices(): List<Pair<String?, String>> =
    listOf<Pair<String?, String>>(null to INJ_AUTO_LABEL) +
        CATALOG_MODELS.map { it.id to it.label }

/**
 * Whether INJ can be shown, and why: [Active] with the table computes values, [Selected]
 * names a catalog model whose table has not shipped yet — a name, nothing computed,
 * [Unmatched] opens the picker, [Off] shows nothing yet.
 */
sealed interface InjState {
    data class Active(val model: InjModel) : InjState
    data class Selected(val model: CatalogModel) : InjState
    data object Unmatched : InjState
    data object Off : InjState
}

/**
 * Catalog ids whose factory table ships with this build; every other catalog id is a name
 * only (p006/p010 — volume tables in mm3/st). The three legacy PCX rows keep their old
 * ids here; the 53 generated models arrive from [NEW_TABLED_MODELS].
 */
val TABLED_MODELS: Map<String, InjModel> = mapOf(
    "p019" to PCX150_K36F,
    "p021" to PCX150_K36S,
    "p022" to PCX150_K97F,
) + NEW_TABLED_MODELS

/**
 * Every table the app ships, in registry order. Auto-detection walks these by
 * calibration id; models whose catalog row carries none are hand-pick only.
 */
val INJ_MODELS: List<InjModel> = TABLED_MODELS.values.toList()

/** Old stored choices (the picker's ids before the catalog) → the catalog row they mean. */
val LEGACY_CATALOG_IDS: Map<String, String> = mapOf(
    "pcx150" to "p022",
    "pcx150-k36f" to "p019",
    "pcx150-k36s" to "p021",
)

/**
 * Resolves the INJ state from the stored user [override] (`null` = auto, otherwise a model id —
 * a legacy id aliases to its catalog row, and a stale `"off"` left by an older version falls
 * through to auto like any unknown id), the calibration ID read after probing, and whether
 * that read has happened ([read] — until it has, nothing is shown, so no picker hint flashes early).
 */
fun resolveInj(override: String?, calId: String?, read: Boolean): InjState = when {
    override != null -> pick(override) ?: auto(calId, read)
    else -> auto(calId, read)
}

/**
 * A stored choice: a tabled catalog id resolves to its table, any other catalog id names the
 * model without one ([InjState.Selected] — no value until its table ships), and null means
 * the id is stale, so auto-detection takes over.
 */
private fun pick(id: String): InjState? {
    val key = LEGACY_CATALOG_IDS[id] ?: id
    return TABLED_MODELS[key]?.let { InjState.Active(it) }
        ?: CATALOG_BY_ID[key]?.let { InjState.Selected(it) }
}

private fun auto(calId: String?, read: Boolean): InjState = when {
    !read -> InjState.Off
    else -> INJ_MODELS.firstOrNull {
        it.calPrefix.isNotEmpty() && calId?.take(it.calPrefix.length) == it.calPrefix
    }?.let { InjState.Active(it) } ?: InjState.Unmatched
}

/**
 * What the top bar shows for the current choice: the model name whether auto detected it or the
 * user picked it, and [INJ_NO_MATCH_LABEL] when there is nothing to report yet. The label only
 * ever sees the resolved state — a manual pick and a detection read the same way on purpose.
 */
fun injSelectionLabel(state: InjState): String = when (state) {
    is InjState.Active -> state.model.label
    is InjState.Selected -> state.model.label
    InjState.Unmatched, InjState.Off -> INJ_NO_MATCH_LABEL
}
