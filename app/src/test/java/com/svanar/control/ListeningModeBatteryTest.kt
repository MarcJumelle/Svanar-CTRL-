package com.svanar.control

import com.svanar.control.data.ListeningMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningModeBatteryTest {

    @Test
    fun fullChargeMatchesOfficialSvanarSpec() {
        assertEquals(240, ListeningMode.HIFI.estimateRemainingMinutes(100))
        assertEquals(360, ListeningMode.ANC.estimateRemainingMinutes(100))
        assertEquals(420, ListeningMode.TRANSPARENCY.estimateRemainingMinutes(100))
    }

    @Test
    fun halfChargeScalesLinearly() {
        assertEquals(120, ListeningMode.HIFI.estimateRemainingMinutes(50))
        assertEquals(180, ListeningMode.ANC.estimateRemainingMinutes(50))
        assertEquals(210, ListeningMode.TRANSPARENCY.estimateRemainingMinutes(50))
    }

    @Test
    fun outOfRangeBatteryIsClamped() {
        assertEquals(0, ListeningMode.HIFI.estimateRemainingMinutes(-10))
        assertEquals(240, ListeningMode.HIFI.estimateRemainingMinutes(150))
    }

    @Test
    fun unknownModeIdDefaultsToHiFi() {
        assertEquals(ListeningMode.HIFI, ListeningMode.fromId("unknown"))
        assertEquals(ListeningMode.ANC, ListeningMode.fromId("anc"))
        assertEquals(ListeningMode.TRANSPARENCY, ListeningMode.fromId("transparency"))
    }
}
