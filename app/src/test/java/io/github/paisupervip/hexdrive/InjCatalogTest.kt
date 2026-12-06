package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.PCX150_K36F
import io.github.paisupervip.hexdrive.obd.PCX150_K36S
import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.injChoices
import io.github.paisupervip.hexdrive.obd.injSelectionLabel
import io.github.paisupervip.hexdrive.obd.resolveInj
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The picker offers every model in the vehicle catalog — even the ones whose fuel table has
 * not shipped yet — so a choice always names the car, and only the tabled subset computes INJ.
 */
class InjCatalogTest {
    @Test
    fun thePickerIsAutoPlusEveryCatalogModelInOrder() {
        val choices = injChoices()
        assertEquals(60, choices.size)
        assertNull(choices.first().first)
        assertEquals("ตรวจจับอัตโนมัติ", choices.first().second)
        assertEquals(CATALOG, choices.drop(1))
    }

    @Test
    fun everyCatalogIdResolvesToItsOwnName() {
        CATALOG.forEach { (id, label) ->
            assertEquals("$id must say its own name", label, injSelectionLabel(resolveInj(id, null, read = false)))
        }
    }

    @Test
    fun theTabledModelsResolveToTheirTablesThroughCatalogIds() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("p022", null, read = false))
        assertEquals(InjState.Active(PCX150_K36F), resolveInj("p019", null, read = false))
        assertEquals(InjState.Active(PCX150_K36S), resolveInj("p021", null, read = false))
    }

    @Test
    fun aModelWithoutATableIsNamedButNeverComputed() {
        // p006/p010 carry volume tables (mm3/st): every other catalog id got a table in Round 10.
        val state = resolveInj("p006", null, read = false)
        assertTrue("$state must not claim a table", state !is InjState.Active)
        assertEquals("Click160_K2SF-T01", injSelectionLabel(state))
        // A manual pick wins over the detected calibration id — it still has no table.
        assertEquals("Click160_K2SF-T01", injSelectionLabel(resolveInj("p006", "0102990D01", read = true)))
    }

    @Test
    fun legacyStoredChoicesStillResolveToTheSameTables() {
        // Installs from before the catalog stored these ids; they must keep working untouched.
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("pcx150", null, read = false))
        assertEquals(InjState.Active(PCX150_K36F), resolveInj("pcx150-k36f", null, read = false))
        assertEquals(InjState.Active(PCX150_K36S), resolveInj("pcx150-k36s", null, read = false))
    }

    companion object {
        /** Every catalog row the picker must show: id to label, id order (p020 sits between its siblings). */
        val CATALOG: List<Pair<String, String>> = listOf(
            "p001" to "ADV160_K0WF-T01",
            "p002" to "CLICK110_KVB-S53",
            "p003" to "Click125_K60F-T01",
            "p004" to "Click125_K60S-T71",
            "p005" to "Click150_K59K-T11",
            "p006" to "Click160_K2SF-T01",
            "p007" to "Dream110_K1M-T01",
            "p008" to "Giorno_K3MF-T01",
            "p009" to "Giorno_K3MH-T71",
            "p010" to "Lead125_K12M-J61",
            "p011" to "Lead125_K2TA-T02",
            "p012" to "Lead125_K2TG-T21",
            "p013" to "MSX125_K26-901",
            "p014" to "MSX125_K26-911",
            "p015" to "MSX125_K26-931",
            "p016" to "MSX125_K26-B02",
            "p017" to "MSX125_K26-B13",
            "p018" to "MSX125_K26-C31",
            "p019" to "PCX150 K36F-T01",
            "p020" to "PCX150 K36F (p020)",
            "p021" to "PCX150_K36S-T31",
            "p022" to "PCX150_K97F-T01",
            "p023" to "PCX160_K1ZF-T01",
            "p024" to "PCX160_K1ZF-T11",
            "p025" to "PCX160_K1ZP-T51",
            "p026" to "PCX160_K1ZP-T71",
            "p027" to "SCOOPY110_K16-B01_H01",
            "p028" to "Dream110_KZV-A61",
            "p029" to "Wave110_K03-H01",
            "p030" to "WAVE110_K03-T61",
            "p031" to "Wave110_K2J-T01",
            "p032" to "Wave110_K58-T81",
            "p033" to "Wave110_K58-TC1",
            "p034" to "Wave110_K58-TC2",
            "p035" to "WAVE110_KWW-643",
            "p036" to "Dream110_KZV-T03",
            "p037" to "Wave125_K3F-T01",
            "p038" to "Wave125_K3F-T41_2026",
            "p039" to "Wave125_K73-T32",
            "p040" to "Wave125_K73-TC2",
            "p041" to "Wave125_K76-T62",
            "p042" to "WAVE125_KYZ-T03",
            "p043" to "Wave125_KYZ-T41",
            "p044" to "ZoomerX_K20J-T21",
            "p045" to "Wave125_K3F-T61_96KB",
            "p046" to "Wave110_K2J-TQ1_2026",
            "p047" to "PCX_K1ZT-TC2_2026",
            "p048" to "Wave110_K2J-TH1",
            "p049" to "CB150R_K94-T02",
            "p050" to "Monkey125_K0F-T01",
            "p051" to "CT125_K2E-T02",
            "p052" to "SCOOPY110_K16-901",
            "p053" to "SCOOPY110_K16-B61",
            "p054" to "SCOOPY110_K2F-T01",
            "p055" to "SCOOPY110_K2F-T21",
            "p056" to "SCOOPY110_K2F-T81",
            "p057" to "SCOOPY110_K2F-T91",
            "p058" to "SCOOPY110_K2F-TB1",
            "p059" to "SCOOPY110_K93-T01_T21",
        )
    }
}
