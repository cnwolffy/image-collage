package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Test

class CollageTextTest {
    @Test
    fun rotationSnapsNearRightAngles() {
        assertEquals(0f, CollageTextRenderer.snapRotation(4f), 0.01f)
        assertEquals(90f, CollageTextRenderer.snapRotation(87f), 0.01f)
        assertEquals(180f, CollageTextRenderer.snapRotation(183f), 0.01f)
        assertEquals(42f, CollageTextRenderer.snapRotation(42f), 0.01f)
    }
}
