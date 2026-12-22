package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoAdjustTest {
    @Test
    fun defaultAdjustIsIdentity() {
        assertTrue(PhotoAdjust.NONE.isIdentity)
        assertEquals(0f, PhotoAdjust.NONE.brightnessGpu, 0.0001f)
        assertEquals(1f, PhotoAdjust.NONE.contrastGpu, 0.0001f)
        assertEquals(1f, PhotoAdjust.NONE.saturationGpu, 0.0001f)
    }

    @Test
    fun sliderEndsMapToGpuRanges() {
        assertEquals(-1f, PhotoAdjust(brightness = -150).brightnessGpu, 0.0001f)
        assertEquals(1f, PhotoAdjust(brightness = 150).brightnessGpu, 0.0001f)
        assertEquals(0f, PhotoAdjust(contrast = -100).contrastGpu, 0.0001f)
        assertEquals(4f, PhotoAdjust(contrast = 100).contrastGpu, 0.0001f)
        assertEquals(0f, PhotoAdjust(saturation = -100).saturationGpu, 0.0001f)
        assertEquals(2f, PhotoAdjust(saturation = 100).saturationGpu, 0.0001f)
        assertEquals(-180f, PhotoAdjust(hue = -180).hueDegrees, 0.0001f)
        assertEquals(180f, PhotoAdjust(hue = 180).hueDegrees, 0.0001f)
    }

    @Test
    fun withValueClampsToKindRange() {
        val next = PhotoAdjust.NONE.withValue(AdjustKind.BRIGHTNESS, 400)
        assertEquals(150, next.brightness)
        assertFalse(next.isIdentity)
    }
}
