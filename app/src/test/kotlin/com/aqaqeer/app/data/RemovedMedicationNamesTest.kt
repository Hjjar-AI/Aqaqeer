package com.aqaqeer.app.data

import com.aqaqeer.app.fixtures.M3Fixtures as F
import org.junit.Assert.*
import org.junit.Test

class RemovedMedicationNamesTest {
    @Test fun deletedMedicationIsReportedWithTheIdentityReadersSee() {
        val base = F.catalog()
        val medication = base.medications.single()
        val next = base.copy(medications = emptyList(), availability = emptyList())
        val removed = removedMedicationNames(base, next)
        assertEquals(setOf(medication.id), removed.keys)
        val name = removed.getValue(medication.id)
        assertTrue(name.contains("Fixture medication")); assertTrue(name.contains("10 mg"))
    }
    @Test fun keptAndEditedMedicationsAreNotRemoved() {
        val base = F.catalog()
        val edited = base.copy(medications = base.medications.map { it.copy(note = "changed", updatedAt = F.time.plusSeconds(5)) })
        assertTrue(removedMedicationNames(base, base).isEmpty())
        assertTrue(removedMedicationNames(base, edited).isEmpty())
    }
    @Test fun addedMedicationsAreNotRemoved() {
        val base = F.catalog()
        val added = base.medications.single().copy(id = "00000000-0000-4000-8000-000000000999")
        assertTrue(removedMedicationNames(base, base.copy(medications = base.medications + added)).isEmpty())
    }
    @Test fun onlyTheDeletedOneIsReportedWhenOthersRemain() {
        val base = F.catalog()
        val other = base.medications.single().copy(id = "00000000-0000-4000-8000-000000000999", genericEn = "Second medication")
        val both = base.copy(medications = base.medications + other)
        val removed = removedMedicationNames(both, base)
        assertEquals(setOf(other.id), removed.keys)
        assertTrue(removed.getValue(other.id).contains("Second medication"))
    }
}
