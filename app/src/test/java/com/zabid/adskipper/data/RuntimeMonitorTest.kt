package com.zabid.adskipper.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeMonitorTest {

    @Test
    fun capsDiagnosticEventsAtTwentyInNewestFirstOrder() {
        RuntimeMonitor.clearEvents()
        for (i in 1..25) {
            RuntimeMonitor.logEvent("TEST", "Event #$i", timestampMs = i.toLong())
        }

        val events = RuntimeMonitor.state.value.recentEvents
        assertEquals(20, events.size)
        assertEquals("Event #25", events.first().message)
        assertEquals("Event #6", events.last().message)

        RuntimeMonitor.clearEvents()
        assertTrue(RuntimeMonitor.state.value.recentEvents.isEmpty())
    }
}
