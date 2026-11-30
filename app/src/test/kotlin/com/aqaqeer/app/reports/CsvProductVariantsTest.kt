package com.aqaqeer.app.reports

import com.aqaqeer.app.data.*
import com.aqaqeer.app.fixtures.M3Fixtures as F
import org.junit.Assert.*
import org.junit.Test

class CsvProductVariantsTest {
    private val seed: CatalogSnapshot = F.catalog()
    private val med: Medication = seed.medications.single().copy(genericEn = "Paracetamol", nameEn = null, nameAr = null, brand = null)
    private val catalog: CatalogSnapshot = seed.copy(medications = listOf(med))
    private fun preview(csv: String) = CsvRowPlanner.preview(F.publishId, catalog,
        CsvCodec.read(csv.byteInputStream()) {}, emptyMap()) {}

    @Test fun eachOptionalProductIdentifierAllowsCreateWithoutDuplicateChoice() {
        for ((column, value) in listOf("brand" to "Maker", "nameAr" to "تجاري", "nameEn" to "Trade")) {
            val session = preview("genericEn,strength,formAr,$column\nParacetamol,10 mg,أخرى,$value")
            val row = session.rows.single()
            assertNull(column, row.error)
            assertEquals(CsvAction.CREATE, row.decision.action)
            assertTrue(row.duplicates.isEmpty()); assertTrue(row.duplicateRows.isEmpty())
            assertNotNull(row.plan)
            assertEquals(2, row.plan!!.apply(catalog, F.time).medications.size)
            assertEquals(med, catalog.medications.single())
        }
    }

    @Test fun exactProductsStillRequireExplicitChoiceBothAgainstCatalogAndWithinFile() {
        val exact = preview("genericEn,strength,formAr\nPARACETAMOL,١٠mg,أخرى").rows.single()
        assertEquals(listOf(med.id), exact.duplicates)
        assertNotNull(exact.error); assertNull(exact.plan)
        val repeated = preview("genericEn,strength,brand\nNew,10 mg,Maker\nNEW,١٠mg, maker ")
        assertEquals(listOf(3), repeated.rows[0].duplicateRows)
        assertEquals(listOf(2), repeated.rows[1].duplicateRows)
        assertTrue(repeated.rows.all { it.error != null && it.plan == null })
    }

    @Test fun variantsInTheSameFileStayIndependentAcrossIncrementalPreviewRevision() {
        val original = preview("genericEn,strength,brand\nNew,10 mg,Maker A\nNEW,١٠mg,Maker B")
        assertTrue(original.rows.all { it.error == null && it.duplicateRows.isEmpty() && it.decision.action == CsvAction.CREATE })
        val changed = original.rows.first()
        val changedNumber = changed.record.number
        val decisions = original.rows.associate { it.record.number to it.decision } +
            (changedNumber to changed.decision.copy(selected = true))
        val revised = CsvRowPlanner.preview(original.id, catalog, original.table, decisions, original, setOf(changedNumber)) {}
        val full = CsvRowPlanner.preview(original.id, catalog, original.table, decisions) {}
        assertEquals(full.rows, revised.rows)
        assertEquals(listOf(changedNumber), revised.rows.filter { it.decision.selected }.map { it.record.number })
        assertEquals(original.rows.map { it.plan!!.medication.id }, revised.rows.map { it.plan!!.medication.id })
        val saved = revised.rows.fold(catalog) { c, row -> row.plan!!.apply(c, F.time) }
        assertEquals(3, saved.medications.size)
        assertEquals(setOf("Maker A", "Maker B"), saved.medications.filter { it.id != med.id }.map { it.brand }.toSet())
    }
}
