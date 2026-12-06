package io.github.paisupervip.hexdrive.obd

/** One vehicle from the shared catalog: [id] (p001…) and the [label] shown for it everywhere. */
data class CatalogModel(val id: String, val label: String)

/**
 * Every model the picker offers — the 58 catalog.json rows plus p020 (in the shared
 * files but absent from catalog.json), 59 entries in id order. Only the subset in
 * [TABLED_MODELS] can compute INJ, while the rest resolve to [InjState.Selected]:
 * a name until a table ships.
 * Generated from catalog.json; regenerate rather than hand-edit the rows.
 */
val CATALOG_MODELS: List<CatalogModel> = listOf(
    CatalogModel("p001", "ADV160_K0WF-T01"),
    CatalogModel("p002", "CLICK110_KVB-S53"),
    CatalogModel("p003", "Click125_K60F-T01"),
    CatalogModel("p004", "Click125_K60S-T71"),
    CatalogModel("p005", "Click150_K59K-T11"),
    CatalogModel("p006", "Click160_K2SF-T01"),
    CatalogModel("p007", "Dream110_K1M-T01"),
    CatalogModel("p008", "Giorno_K3MF-T01"),
    CatalogModel("p009", "Giorno_K3MH-T71"),
    CatalogModel("p010", "Lead125_K12M-J61"),
    CatalogModel("p011", "Lead125_K2TA-T02"),
    CatalogModel("p012", "Lead125_K2TG-T21"),
    CatalogModel("p013", "MSX125_K26-901"),
    CatalogModel("p014", "MSX125_K26-911"),
    CatalogModel("p015", "MSX125_K26-931"),
    CatalogModel("p016", "MSX125_K26-B02"),
    CatalogModel("p017", "MSX125_K26-B13"),
    CatalogModel("p018", "MSX125_K26-C31"),
    CatalogModel("p019", "PCX150 K36F-T01"),
    // p020 has no catalog.json row: added from its xdf/bin under the label chosen in Round 10b.
    CatalogModel("p020", "PCX150 K36F (p020)"),
    CatalogModel("p021", "PCX150_K36S-T31"),
    CatalogModel("p022", "PCX150_K97F-T01"),
    CatalogModel("p023", "PCX160_K1ZF-T01"),
    CatalogModel("p024", "PCX160_K1ZF-T11"),
    CatalogModel("p025", "PCX160_K1ZP-T51"),
    CatalogModel("p026", "PCX160_K1ZP-T71"),
    CatalogModel("p027", "SCOOPY110_K16-B01_H01"),
    CatalogModel("p028", "Dream110_KZV-A61"),
    CatalogModel("p029", "Wave110_K03-H01"),
    CatalogModel("p030", "WAVE110_K03-T61"),
    CatalogModel("p031", "Wave110_K2J-T01"),
    CatalogModel("p032", "Wave110_K58-T81"),
    CatalogModel("p033", "Wave110_K58-TC1"),
    CatalogModel("p034", "Wave110_K58-TC2"),
    CatalogModel("p035", "WAVE110_KWW-643"),
    CatalogModel("p036", "Dream110_KZV-T03"),
    CatalogModel("p037", "Wave125_K3F-T01"),
    CatalogModel("p038", "Wave125_K3F-T41_2026"),
    CatalogModel("p039", "Wave125_K73-T32"),
    CatalogModel("p040", "Wave125_K73-TC2"),
    CatalogModel("p041", "Wave125_K76-T62"),
    CatalogModel("p042", "WAVE125_KYZ-T03"),
    CatalogModel("p043", "Wave125_KYZ-T41"),
    CatalogModel("p044", "ZoomerX_K20J-T21"),
    CatalogModel("p045", "Wave125_K3F-T61_96KB"),
    CatalogModel("p046", "Wave110_K2J-TQ1_2026"),
    CatalogModel("p047", "PCX_K1ZT-TC2_2026"),
    CatalogModel("p048", "Wave110_K2J-TH1"),
    CatalogModel("p049", "CB150R_K94-T02"),
    CatalogModel("p050", "Monkey125_K0F-T01"),
    CatalogModel("p051", "CT125_K2E-T02"),
    CatalogModel("p052", "SCOOPY110_K16-901"),
    CatalogModel("p053", "SCOOPY110_K16-B61"),
    CatalogModel("p054", "SCOOPY110_K2F-T01"),
    CatalogModel("p055", "SCOOPY110_K2F-T21"),
    CatalogModel("p056", "SCOOPY110_K2F-T81"),
    CatalogModel("p057", "SCOOPY110_K2F-T91"),
    CatalogModel("p058", "SCOOPY110_K2F-TB1"),
    CatalogModel("p059", "SCOOPY110_K93-T01_T21"),
)

/** Catalog id lookup for [resolveInj] and the picker. */
val CATALOG_BY_ID: Map<String, CatalogModel> = CATALOG_MODELS.associateBy { it.id }
