package com.tosunyan.foodrecipes.main.deeplink

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Buffers one-shot events until a collector receives them. Each event is delivered to exactly one
 * collector, so events sent while nobody collects (e.g. during a configuration change) aren't
 * lost or delivered twice.
 */
internal class EventBuffer<T> {

    private val channel = Channel<T>(Channel.UNLIMITED)

    val events: Flow<T> = channel.receiveAsFlow()

    /** Returns `false` if the event was dropped because the buffer is closed. */
    fun send(event: T): Boolean {
        return channel.trySend(event).isSuccess
    }

    fun close() {
        channel.close()
    }
}
