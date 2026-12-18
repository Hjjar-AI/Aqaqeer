package com.aqaqeer.app

import com.aqaqeer.app.admin.*
import com.aqaqeer.app.data.*
import com.aqaqeer.app.fixtures.*
import com.aqaqeer.app.maintenance.*
import com.aqaqeer.app.security.files.PendingConnectionStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import java.time.Instant
import java.time.LocalDate

class AdminHistoryInstrumentedTest {
    private lateinit var p: SuiteProfile
    @Before fun setup(): Unit = runBlocking { Assume.assumeFalse(BuildConfig.IS_DEMO); p = SuiteProfile(); p.create() }
    @After fun cleanup() { if (::p.isInitialized) p.close() }
    @Test fun staleBulkPreviewAndMissingTargetsRollBackEveryRow(): Unit = runBlocking {
        val a = p.medication("A"); val b = p.medication("B"); val section = p.ready().catalog.sections.single().id
        val expected = mapOf(a.id to AvailabilityStatus.AVAILABLE, b.id to AvailabilityStatus.AVAILABLE)
        p.admin.availability(a.id, section, AvailabilityStatus.LOW)
        val before = p.admin.transaction { Triple(it.catalog(), it.pending(), it.historyCount()) }
        assertThrows(AdminProblem::class.java) { runBlocking { p.admin.bulkAvailability(expected.keys, section, AvailabilityStatus.OUT, expected) } }
        assertEquals(before, p.admin.transaction { Triple(it.catalog(), it.pending(), it.historyCount()) })
        assertThrows(AdminProblem::class.java) { runBlocking { p.admin.bulkAvailability(setOf(a.id, "missing"), section, AvailabilityStatus.OUT) } }
        p.admin.bulkAvailability(setOf(a.id, b.id), section, AvailabilityStatus.OUT)
        assertTrue(p.ready().catalog.availability.all { it.status == AvailabilityStatus.OUT })
    }
    @Test fun unchangedMissingOutSaveCreatesNoHistoryOrPendingWork(): Unit = runBlocking {
        val a = p.medication(); val section = p.ready().catalog.sections.single().id
        p.admin.transaction { it.clearAvailability() }
        val before = p.admin.transaction { it.historyCount() to it.pending() }
        p.admin.availability(a.id, section, AvailabilityStatus.OUT)
        assertEquals(before, p.admin.transaction { it.historyCount() to it.pending() })
    }
    @Test fun categoryDeletionReassignsAndSystemEntitiesAndLastSectionAreProtected(): Unit = runBlocking {
        p.admin.saveTaxonomy("category", null, "تصنيف", null)
        val category = p.ready().catalog.categories.single { !it.isSystem }
        val a = p.medication(); p.admin.saveMedication(a.copy(categoryId = category.id))
        p.admin.delete("category", category.id)
        assertEquals(CatalogSeeds.UNCATEGORIZED_ID, p.ready().catalog.medications.single().categoryId)
        assertThrows(AdminProblem::class.java) { runBlocking { p.admin.delete("category", CatalogSeeds.UNCATEGORIZED_ID) } }
        val section = p.ready().catalog.sections.single()
        val before = p.admin.transaction { listOf(it.catalog(), it.pending(), it.historyCount()) }
        val failure = assertThrows(AdminProblem::class.java) { runBlocking { p.admin.delete("section", section.id, section.nameAr) } }
        assertEquals(uiText(R.string.delete_last_section), failure.reason)
        assertEquals(before, p.admin.transaction { listOf(it.catalog(), it.pending(), it.historyCount()) })
    }
    @Test fun missingDeletionTargetsReturnSpecificErrorsWithoutCreatingAnyWork(): Unit = runBlocking {
        p.medication()
        for ((type, expected) in listOf("medication" to "لم يعد الدواء موجوداً", "category" to "لم يعد التصنيف موجوداً",
                "form" to "لم يعد الشكل موجوداً", "section" to "لم يعد القسم موجوداً")) {
            val before = p.admin.transaction { Triple(it.catalog(), it.pending(), it.history()) }
            val failure = assertThrows(AdminProblem::class.java) { runBlocking { p.admin.delete(type, newId()) } }
            assertEquals(expected, failure.reason)
            assertEquals(before, p.admin.transaction { Triple(it.catalog(), it.pending(), it.history()) })
        }
    }
    @Test fun historyCombinesTimezoneAndMedicationFiltersAndRedactsVerifiers(): Unit = runBlocking {
        val med = p.medication(); val id = p.ready().catalog.pharmacy!!.pharmacyId
        val at = Instant.parse("2026-11-10T21:00:00Z") // Damascus next civil day.
        val entries = listOf(
            HistoryEntry(newId(), null, "medication", med.id, MedicationPresentation.identity(med), "note", null, "\"new\"", at, null, null),
            HistoryEntry(newId(), null, "pharmacy", id, "صيدلية", "adminPinVerifier", "SECRET", "SECRET", at, null, null))
        p.admin.transaction { it.clearHistory(); it.insertHistory(entries) }
        val repo = HistoryRepository(p.factory)
        val filter = HistoryFilter(LocalDate.of(2026,11,11), LocalDate.of(2026,11,11), medicationId = med.id)
        val page = withTimeout(10000) { repo.observe(id, filter, 0).first() }
        assertEquals(listOf(entries.first().id), page.entries.map { it.id })
        val hidden = repo.observe(id, HistoryFilter(entityType = "pharmacy"), 0).first().entries.single()
        assertTrue(hidden.valuesHidden); assertNull(hidden.before.text); assertNull(hidden.after.text)
        assertTrue(repo.observe(id, HistoryFilter(through = LocalDate.of(2026,11,10)), 0).first().entries.isEmpty())
    }
    @Test fun historyDateIncludesTheWholePharmacyDayWhenClocksGoBack(): Unit = runBlocking {
        val med = p.medication()
        val pharmacy = requireNotNull(p.ready().catalog.pharmacy)
        val times = listOf("2026-11-01T03:59:59.999Z", "2026-11-01T04:00:00Z", "2026-11-01T05:30:00Z",
            "2026-11-01T06:30:00Z", "2026-11-02T04:59:59.999Z", "2026-11-02T05:00:00Z").map(Instant::parse)
        val entries = times.mapIndexed { index, at ->
            HistoryEntry(newId(), null, "medication", med.id, "Suite medicine", "note", null, "\"update\"",
                at.takeIf { index % 2 == 0 }, at.takeIf { index % 2 == 1 }, null)
        }
        p.admin.transaction { dao ->
            dao.updatePharmacy(pharmacy.copy(timezone = "America/New_York"))
            dao.clearHistory()
            dao.insertHistory(entries)
        }
        val localDay = LocalDate.of(2026, 11, 1)
        val page = withTimeout(10_000) {
            HistoryRepository(p.factory).observe(pharmacy.pharmacyId, HistoryFilter(localDay, localDay), 0).first()
        }
        assertEquals("America/New_York", page.timezone)
        assertEquals(entries.subList(1, 5).asReversed().map { it.id }, page.entries.map { it.id })
    }

    @Test fun leavingSharedPharmacyClearsItsWorkAndSectionButPreservesInstallation(): Unit = runBlocking {
        p.medication()
        p.publish(SuiteRemote())
        val draft = p.medication("Unpublished before leaving")
        val catalog = p.ready().catalog
        val pharmacy = requireNotNull(catalog.pharmacy)
        val section = catalog.sections.single().id
        val preferences = DisplayPreferences(p.context)
        val unrelatedPharmacy = newId()
        val unrelatedSection = newId()
        val active = PendingConnectionStore(p.secure, "active-connection")
        assertEquals(pharmacy.pharmacyId, active.info()?.pharmacyId)
        val installation = p.admin.transaction { requireNotNull(it.deviceIdentity()).id }
        val pending = p.admin.pending()
        assertTrue(pending.any { it.targetId == draft.id })
        try {
            preferences.setSection(pharmacy.pharmacyId, section)
            preferences.setSection(unrelatedPharmacy, unrelatedSection)
            assertThrows(AdminProblem::class.java) { runBlocking { p.admin.leave("Other pharmacy", true) } }
            assertEquals(catalog, p.ready().catalog)
            assertEquals(pending, p.admin.pending())
            assertEquals(section, preferences.sections.first()[pharmacy.pharmacyId])
            assertNotNull(active.info())

            p.admin.leave(pharmacy.name, true)
            val seed = p.ready()
            assertEquals("UNCONFIGURED", seed.lifecycle)
            assertFalse(seed.admin)
            assertNull(seed.catalog.pharmacy)
            assertTrue(seed.catalog.medications.isEmpty())
            assertNull(active.info())
            val sections = preferences.sections.first()
            assertNull(sections[pharmacy.pharmacyId])
            assertEquals(unrelatedSection, sections[unrelatedPharmacy])
            p.admin.transaction { dao ->
                assertEquals(installation, dao.deviceIdentity()?.id)
                assertEquals(SnapshotState(), dao.snapshotState())
                assertEquals(0, dao.pendingCount())
                assertEquals(0, dao.historyCount())
            }
        } finally {
            preferences.clearSection(pharmacy.pharmacyId)
            preferences.clearSection(unrelatedPharmacy)
        }
    }
    @Test fun historyPagesAreStableRetainDeletedNamesAndRejectReaderAccess(): Unit = runBlocking {
        val med = p.medication(); val pharmacy = p.ready().catalog.pharmacy!!.pharmacyId
        p.admin.transaction { dao ->
            dao.clearHistory()
            dao.insertHistory((0..50).map { i -> HistoryEntry(newId(), null, "medication", med.id, "Deleted name", "note", null,
                "😀".repeat(600), Instant.ofEpochMilli(i.toLong()), null, null) })
        }
        val repo = HistoryRepository(p.factory)
        val a = repo.observe(pharmacy, HistoryFilter(), 0).first(); val b = repo.observe(pharmacy, HistoryFilter(), 1).first()
        assertEquals(50, a.entries.size); assertTrue(a.hasMore); assertEquals(1, b.entries.size); assertFalse(b.hasMore)
        assertTrue(a.entries.map { it.id }.intersect(b.entries.map { it.id }.toSet()).isEmpty())
        assertTrue(a.entries.all { entry ->
            entry.after.shortened && requireNotNull(entry.after.text).let { text ->
                text.codePointCount(0, text.length) == 512
            }
        })
        p.admin.delete("medication", med.id)
        assertTrue(repo.observe(pharmacy, HistoryFilter(), 0).first().medications.any { it.id == med.id })
        p.admin.transaction { it.updateDeviceIdentity(it.deviceIdentity()!!.copy(adminMode = false)) }
        assertThrows(IllegalStateException::class.java) { runBlocking { repo.observe(pharmacy, HistoryFilter(), 0).first() } }
    }
    @Test fun pinChangeBindsOwnOperationAndErasesAllCallerSecrets(): Unit = runBlocking {
        val current = "123456".toCharArray(); val next = "654321".toCharArray(); val confirmation = next.copyOf()
        val store = MaintenanceStore(p.secure)
        PinChanges(p.admin, store).change(current, next, confirmation)
        assertTrue(listOf(current,next,confirmation).all { chars -> chars.all { it == '\u0000' } })
        val record = store.decode<PinChangeJournal>("pin-change")!!
        val operation = p.admin.pending().single { it.field == "adminPinVerifier" }
        assertEquals(operation.id, record.operationId)
        val device = p.admin.transaction { it.deviceIdentity()!! }
        guardPinOperations(store, device, listOf(operation), record.previous)
        assertThrows(AdminProblem::class.java) { guardPinOperations(store, device.copy(id = newId()), listOf(operation), record.previous) }
    }
    @Test fun wrongPinAndMismatchedConfirmationLeaveCatalogAndHistoryUnchanged(): Unit = runBlocking {
        val before = p.admin.transaction { Triple(it.catalog(), it.pending(), it.historyCount()) }
        val secrets = listOf("000000".toCharArray(), "654321".toCharArray(), "654321".toCharArray())
        assertThrows(AdminProblem::class.java) { runBlocking { PinChanges(p.admin, MaintenanceStore(p.secure)).change(secrets[0], secrets[1], secrets[2]) } }
        assertTrue(secrets.all { it.all { c -> c == '\u0000' } })
        assertEquals(before, p.admin.transaction { Triple(it.catalog(), it.pending(), it.historyCount()) })
    }
}
