package com.tosunyan.foodrecipes.main.deeplink

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventBufferTest {

    private val firstEvent = "first"
    private val secondEvent = "second"

    private val buffer = EventBuffer<String>()

    @Test
    fun `events delivers events when sent before collection`() {
        runTest {
            buffer.send(firstEvent)
            buffer.send(secondEvent)
            buffer.close()

            val events = buffer.events.toList()

            assertEquals(listOf(firstEvent, secondEvent), events)
        }
    }

    @Test
    fun `events delivers each event once when collected sequentially`() {
        runTest {
            buffer.send(firstEvent)
            buffer.send(secondEvent)

            val firstCollected = buffer.events.first()
            val secondCollected = buffer.events.first()

            assertEquals(firstEvent, firstCollected)
            assertEquals(secondEvent, secondCollected)
        }
    }

    @Test
    fun `send returns true when the buffer is open`() {
        val isSent = buffer.send(firstEvent)

        assertTrue(isSent)
    }

    @Test
    fun `send returns false when the buffer is closed`() {
        buffer.close()

        val isSent = buffer.send(firstEvent)

        assertFalse(isSent)
    }
}
