package com.svanar.control

import com.svanar.control.bluetooth.BatteryAlertEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryAlertEvaluatorTest {
    @Test
    fun notifiesOnceWhenDroppingToOrBelowThreshold() {
        val first = BatteryAlertEvaluator.evaluate(
            enabled = true,
            isSvanarConnected = true,
            batteryPercent = 20,
            thresholdPercent = 20,
            alreadyAlerted = false
        )
        assertTrue(first.shouldNotify)
        assertFalse(first.shouldCancel)
        assertTrue(first.nextAlreadyAlerted)

        val repeat = BatteryAlertEvaluator.evaluate(
            enabled = true,
            isSvanarConnected = true,
            batteryPercent = 18,
            thresholdPercent = 20,
            alreadyAlerted = first.nextAlreadyAlerted
        )
        assertFalse(repeat.shouldNotify)
        assertTrue(repeat.nextAlreadyAlerted)
    }

    @Test
    fun hysteresisPreventsSpamNearThresholdAndResetsWhenCharged() {
        val smallBounce = BatteryAlertEvaluator.evaluate(
            enabled = true,
            isSvanarConnected = true,
            batteryPercent = 22,
            thresholdPercent = 20,
            alreadyAlerted = true
        )
        assertFalse(smallBounce.shouldNotify)
        assertFalse(smallBounce.shouldCancel)
        assertTrue(smallBounce.nextAlreadyAlerted)

        val recharged = BatteryAlertEvaluator.evaluate(
            enabled = true,
            isSvanarConnected = true,
            batteryPercent = 25,
            thresholdPercent = 20,
            alreadyAlerted = true
        )
        assertFalse(recharged.shouldNotify)
        assertTrue(recharged.shouldCancel)
        assertFalse(recharged.nextAlreadyAlerted)
    }

    @Test
    fun suppressesAlertsForOtherDevicesOrWhenDisabled() {
        val otherDevice = BatteryAlertEvaluator.evaluate(
            enabled = true,
            isSvanarConnected = false,
            batteryPercent = 10,
            thresholdPercent = 20,
            alreadyAlerted = false
        )
        assertFalse(otherDevice.shouldNotify)
        assertFalse(otherDevice.nextAlreadyAlerted)

        val disabled = BatteryAlertEvaluator.evaluate(
            enabled = false,
            isSvanarConnected = true,
            batteryPercent = 10,
            thresholdPercent = 20,
            alreadyAlerted = true
        )
        assertFalse(disabled.shouldNotify)
        assertTrue(disabled.shouldCancel)
        assertFalse(disabled.nextAlreadyAlerted)
    }

    @Test
    fun sanitizesThresholdToNearestSupportedValue() {
        assertEquals(15, BatteryAlertEvaluator.sanitizeThreshold(12))
        assertEquals(20, BatteryAlertEvaluator.sanitizeThreshold(22))
        assertEquals(30, BatteryAlertEvaluator.sanitizeThreshold(45))
    }
}
