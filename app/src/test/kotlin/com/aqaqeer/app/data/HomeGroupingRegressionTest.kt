package com.aqaqeer.app.data

import com.aqaqeer.app.fixtures.M3Fixtures as F
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HomeGroupingRegressionTest {
    private val seed: CatalogSnapshot = F.catalog()
    private val tablet = MedicationForm(CatalogSeeds.TABLET_FORM_ID, "أقراص")
    private val custom = MedicationForm(F.otherPharmacyId, "جل مخصص")
    private val syrup = MedicationForm(F.installationId, "شراب")
    private val a: Medication = seed.medications.single().copy(genericEn = "Alpha", nameEn = "Alpha", formId = tablet.id)
    private val z = a.copy(id = F.publishId, genericEn = "Zulu", nameEn = "Zulu")
    private val b = a.copy(id = F.otherPharmacyId, genericEn = "Beta", nameEn = "Beta", formId = custom.id)
    private val c = a.copy(id = F.installationId, genericEn = "Gamma", nameEn = "Gamma", formId = syrup.id)
    private val catalog: CatalogSnapshot = seed.copy(forms = listOf(syrup, custom, tablet), medications = listOf(z, c, b, a),
        availability = listOf(a, z, b, c).map { Availability(it.id, seed.sections.single().id, AvailabilityStatus.AVAILABLE, F.time) })

    @Test fun defaultsEnableCategoryGroupingAndScientificAlphabeticalOrder(): Unit = runBlocking {
        val defaults = HomePreferences()
        assertTrue(defaults.groupingEnabled)
        assertEquals(HomeGrouping.CATEGORY, defaults.grouping)
        assertEquals(HomeSort.SCIENTIFIC_NAME, defaults.sort)
        assertEquals(setOf(HomeGrouping.CATEGORY, HomeGrouping.DOSAGE_FORM), HomeGrouping.entries.toSet())
        val result = CatalogSearchIndex(catalog).project(seed.sections.single().id, "", HomeFilters(), defaults, emptySet())
        assertEquals(listOf(a.id, b.id, c.id, z.id), result.visible.map { it.id })
        assertEquals(result.visible, result.groups.single().medications)
    }

    @Test fun dosageFormsIncludeCustomFormsAndKeepChosenOrderWithinAlphabeticalHeadings(): Unit = runBlocking {
        val result = CatalogSearchIndex(catalog).project(seed.sections.single().id, "", HomeFilters(),
            HomePreferences(grouping = HomeGrouping.DOSAGE_FORM), emptySet())
        assertEquals(listOf("أقراص", "جل مخصص", "شراب"), result.groups.map { it.label })
        assertEquals(listOf(a.id, z.id), result.groups.first().medications.map { it.id })
        assertEquals(setOf(a.id, z.id, b.id, c.id), result.groups.flatMap { it.medications }.map { it.id }.toSet())
        assertEquals(3, result.groups.map { it.key }.distinct().size)
    }

    @Test fun searchRelevanceOverridesHeadingOrderWithoutDroppingFilteredResults(): Unit = runBlocking {
        val changed = catalog.copy(medications = listOf(a.copy(genericEn = "Needle extra"), c.copy(genericEn = "Needle")))
        val result = CatalogSearchIndex(changed).project(seed.sections.single().id, "Needle", HomeFilters(fetchedOnly = true),
            HomePreferences(grouping = HomeGrouping.DOSAGE_FORM), emptySet(), fetched = setOf(a.id, c.id))
        assertEquals(listOf("شراب", "أقراص"), result.groups.map { it.label })
        assertEquals(listOf(c.id, a.id), result.groups.flatMap { it.medications }.map { it.id })
        assertEquals("Needle", result.query)
        assertTrue(result.filters.fetchedOnly)
    }

    @Test fun disablingGroupingRetainsSortFiltersAndMembership(): Unit = runBlocking {
        val index = CatalogSearchIndex(catalog)
        val preferences = HomePreferences(sort = HomeSort.ENGLISH_NAME, grouping = HomeGrouping.DOSAGE_FORM)
        val filters = HomeFilters(categoryIds = setOf(a.categoryId), fetchedOnly = true)
        val grouped = index.project(seed.sections.single().id, "", filters, preferences, emptySet(), fetched = setOf(a.id, b.id))
        val plain = index.project(seed.sections.single().id, "", filters, preferences.copy(groupingEnabled = false), emptySet(), fetched = setOf(a.id, b.id))
        assertTrue(plain.groups.isEmpty())
        assertEquals(listOf(a.id, b.id), plain.visible.map { it.id })
        assertEquals(grouped.visible, plain.visible)
        assertEquals(grouped.rows, plain.rows)
        assertEquals(grouped.filters, plain.filters)
    }

    @Test fun refreshedTaxonomyUpdatesHeadingWithoutChangingStableFormKey(): Unit = runBlocking {
        val index = CatalogSearchIndex(catalog)
        val preferences = HomePreferences(grouping = HomeGrouping.DOSAGE_FORM)
        val before = index.project(seed.sections.single().id, "", HomeFilters(), preferences, emptySet())
        val next = index.withCatalog(catalog.copy(forms = catalog.forms.map { if (it.id == custom.id) it.copy(nameAr = "مرهم مخصص") else it }))
            .project(seed.sections.single().id, "", HomeFilters(), preferences, emptySet())
        val old = before.groups.single { it.label == custom.nameAr }
        val renamed = next.groups.single { it.label == "مرهم مخصص" }
        assertEquals(old.key, renamed.key)
        assertEquals(old.medications, renamed.medications)
    }
}
