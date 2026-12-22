package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoFilterTest {
    @Test
    fun stripContainsNoneAndA1ThroughA32() {
        assertEquals(33, PhotoFilter.strip.size)
        assertEquals("None", PhotoFilter.strip.first().label)
        assertEquals("A1", PhotoFilter.A1.label)
        assertEquals("A32", PhotoFilter.strip.last().label)
        assertEquals(
            (1..32).map { "A$it" },
            PhotoFilter.strip.drop(1).map { it.label },
        )
    }
}
