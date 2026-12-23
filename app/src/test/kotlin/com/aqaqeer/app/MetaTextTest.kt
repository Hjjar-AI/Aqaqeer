package com.aqaqeer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class MetaTextTest {

    @Test fun varargJoinDropsNullAndBlankParts() {
        assertEquals("a · b", joinMeta(META_SEPARATOR, "a", null, "", "  ", "b"))
        assertEquals("only", joinMeta(META_SEPARATOR, null, "only", ""))
        assertEquals("", joinMeta(META_SEPARATOR, null, "", "  "))
        assertEquals("", joinMeta(META_SEPARATOR))
    }

    @Test fun iterableJoinDropsNullAndBlankItems() {
        assertEquals("x، y", joinMeta(ARABIC_LIST_SEPARATOR, listOf("x", null, "y", "")))
        assertEquals("", joinMeta(ARABIC_LIST_SEPARATOR, emptyList<String>()))
        assertEquals("solo", joinMeta(ARABIC_LIST_SEPARATOR, listOf("solo")))
    }

    @Test fun separatorsMatchTheLocalizedResourceValues() {
        // Non-composable fallbacks must stay identical to shared_meta_separator /
        // shared_arabic_list_separator so reports and UI join metadata the same way.
        assertEquals(" · ", META_SEPARATOR)
        assertEquals("، ", ARABIC_LIST_SEPARATOR)
    }
}
