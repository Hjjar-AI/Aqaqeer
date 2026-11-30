package com.aqaqeer.app.data

import com.aqaqeer.app.fixtures.M3Fixtures as F
import org.junit.Assert.*
import org.junit.Test

class MedicationProductIdentityTest {
    private val base = F.catalog().medications.single().copy(
        genericAr = "باراسيتامول", genericEn = "Paracetamol", strength = "500 mg",
        nameAr = "تجاري", nameEn = "Trade", brand = "Maker")

    @Test fun eachBrandOrCommercialNameDifferenceDistinguishesOtherwiseIdenticalProducts() {
        val variants = listOf(base.copy(brand = "Other maker"), base.copy(nameAr = "تجاري آخر"),
            base.copy(nameEn = "Other trade"), base.copy(brand = null), base.copy(nameAr = null), base.copy(nameEn = null))
        for (variant in variants) {
            val other = variant.copy(id = F.otherPharmacyId)
            assertFalse(MedicationDuplicates.matches(base, other))
            assertFalse(MedicationDuplicates.matches(other, base))
            assertTrue(MedicationDuplicates.find(other, MedicationDuplicates.index(listOf(base))).isEmpty())
        }
    }

    @Test fun normalizedExactProductsStillRequireDuplicateReviewAndExcludeTheirOwnId() {
        val same = base.copy(id = F.otherPharmacyId, genericEn = " PARACETAMOL ",
            nameAr = "تِجاري", nameEn = " TRADE ", brand = " maker ", strength = "٥٠٠MG")
        assertTrue(MedicationDuplicates.matches(base, same))
        assertTrue(MedicationDuplicates.matches(same, base))
        assertEquals(listOf(base.id), MedicationDuplicates.find(same, MedicationDuplicates.index(listOf(base, same))))
    }

    @Test fun blankQualifiersMatchNullButDifferentStrengthsAndFormsDoNot() {
        val unnamed = base.copy(brand = null, nameAr = null, nameEn = null)
        val blank = unnamed.copy(id = F.otherPharmacyId, brand = " ", nameAr = "", nameEn = "  ")
        assertTrue(MedicationDuplicates.matches(unnamed, blank))
        assertFalse(MedicationDuplicates.matches(base, base.copy(strength = "0.5 g")))
        assertFalse(MedicationDuplicates.matches(base, base.copy(formId = CatalogSeeds.TABLET_FORM_ID)))
    }

    @Test fun indexSeparatesMultipleVariantsSharingScientificNameAndDose() {
        val b = base.copy(id = F.otherPharmacyId, brand = "Maker B")
        val c = base.copy(id = F.installationId, nameEn = "Trade C")
        val index = MedicationDuplicates.index(listOf(base, b, c))
        assertEquals(listOf(b.id), MedicationDuplicates.find(b.copy(id = F.publishId), index))
        assertEquals(listOf(c.id), MedicationDuplicates.find(c.copy(id = F.publishId), index))
        assertEquals(listOf(base.id), MedicationDuplicates.find(base.copy(id = F.publishId), index))
    }
}
