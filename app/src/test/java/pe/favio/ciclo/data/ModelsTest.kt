package pe.favio.ciclo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ModelsTest {
    private val day = "2026-03-02"

    private fun sanitize(log: DayLog, settings: Settings = Settings()): AppData =
        AppData(logs = mapOf(day to log), settings = settings).sanitizedOrNull()!!

    @Test
    fun legacyPainSymptoms_moveToPainAreasWithoutDuplicates() {
        val old = DayLog(symptoms = listOf("Cólicos", "Hinchazón", "Dolor de cabeza"), painAreas = listOf("Cólicos"))
        val log = sanitize(old).logs.getValue(day)
        assertEquals(listOf("Hinchazón"), log.symptoms)
        assertEquals(listOf("Cólicos", "Dolor de cabeza"), log.painAreas)
    }

    @Test
    fun unknownSexAndContraception_becomeNull() {
        val data = sanitize(DayLog(flow = 1, sex = "algo raro"), Settings(contraception = "Inventado"))
        assertNull(data.logs.getValue(day).sex)
        assertNull(data.settings.contraception)
    }

    @Test
    fun knownSexAndContraception_areKept() {
        val data = sanitize(DayLog(sex = "Con condón"), Settings(contraception = "DIU de cobre"))
        assertEquals("Con condón", data.logs.getValue(day).sex)
        assertEquals("DIU de cobre", data.settings.contraception)
    }

    @Test
    fun logWithOnlyNewFields_isNotEmpty() {
        assertFalse(DayLog(feelings = listOf("Tranquila")).isEmpty)
        assertFalse(DayLog(painAreas = listOf("Cólicos")).isEmpty)
        assertFalse(DayLog(sex = "Sin protección").isEmpty)
        assertFalse(DayLog(products = listOf("Copa")).isEmpty)
        assertTrue(DayLog().isEmpty)
    }

    @Test
    fun entries_carryPainAreasAndFeelingsButNotSex() {
        val log = DayLog(symptoms = listOf("Hinchazón"), painAreas = listOf("Migraña"), feelings = listOf("Ansiosa"), sex = "Con condón")
        val entry = AppData(logs = mapOf(day to log)).entries.getValue(LocalDate.parse(day))
        assertEquals(setOf("Hinchazón", "Migraña", "Ansiosa"), entry.symptoms.toSet())
        assertFalse(entry.symptoms.any { it in Catalog.SEX })
    }

    @Test
    fun hormonalMethods() {
        assertTrue(Catalog.isHormonal("Pastilla"))
        assertFalse(Catalog.isHormonal("DIU de cobre"))
        assertFalse(Catalog.isHormonal(null))
        assertTrue(Catalog.METHODS.containsAll(Catalog.HORMONAL))
    }
}
