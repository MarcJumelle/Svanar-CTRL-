package com.svanar.control

import com.svanar.control.data.SvanarSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SvanarSpecsTest {

    @Test
    fun officialGesturesCoverTouchAndResetControls() {
        assertEquals(6, SvanarSpecs.gestures.size)
        SvanarSpecs.gestures.forEach { gesture ->
            assertTrue(gesture.sideLabel.isNotBlank())
            assertTrue(gesture.gestureLabel.isNotBlank())
            assertTrue(gesture.action.isNotBlank())
            assertTrue(gesture.detail.isNotBlank())
        }
        assertTrue(SvanarSpecs.gestures.any { it.gestureLabel.contains("3 s") && it.detail.contains("ANC") })
    }

    @Test
    fun hardwareSpecsCoverCoreAcousticAndBatteryMetrics() {
        assertEquals(11, SvanarSpecs.specs.size)
        SvanarSpecs.specs.forEach { spec ->
            assertTrue(spec.label.isNotBlank())
            assertTrue(spec.value.isNotBlank())
        }
        val values = SvanarSpecs.specs.map { it.value }
        assertTrue(values.any { it.contains("10 Hz") && it.contains("35 kHz") })
        assertTrue(values.any { it.contains("Himalaya") })
        assertTrue(values.any { it.contains("5.2") })
        assertTrue(values.any { it.contains("LDAC") })
        assertTrue(values.any { it.contains("IPX5") })
    }
}
