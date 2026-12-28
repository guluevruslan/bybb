package io.github.guluevruslan.bybb.ui.testing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MemoryGuardTest {
    @Test
    fun parseRssMbReadsVmRssInKilobytes() {
        val status =
            """
            Name:	java
            VmPeak:	  900000 kB
            VmRSS:	  512000 kB
            VmSize:	 1000000 kB
            """.trimIndent()
        assertEquals(500, MemoryGuard.parseRssMb(status))
    }

    @Test
    fun parseRssMbReturnsNullWithoutVmRss() {
        assertNull(MemoryGuard.parseRssMb("Name:\tjava\nVmSize:\t1024 kB\n"))
    }

    @Test
    fun parseRssMbReturnsNullForMalformedValue() {
        assertNull(MemoryGuard.parseRssMb("VmRSS:\tnot-a-number kB\n"))
    }

    @Test
    fun isOverLimitIsStrictlyAboveTheLimit() {
        assertFalse(MemoryGuard.isOverLimit(2048, 2048))
        assertFalse(MemoryGuard.isOverLimit(2047, 2048))
        assertTrue(MemoryGuard.isOverLimit(2049, 2048))
    }
}
