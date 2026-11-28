package com.tosunyan.foodrecipes.common.logging

import android.util.Log

/**
 * Max chars of a Logcat entry. Logcat drops everything past ~4 KB of a single entry, and this
 * stays below that even if every char takes 3 bytes in UTF-8.
 */
internal const val MaxLogcatLineLength = 1_000

/** Splits [message] into its lines, and lines longer than [MaxLogcatLineLength] into chunks. */
internal fun splitForLogcat(message: String): List<String> {
    return message.lines().flatMap { line ->
        line.chunked(MaxLogcatLineLength).ifEmpty { listOf(line) }
    }
}

/** Writes to Logcat, splitting long messages into several entries so Logcat doesn't cut them. */
object AndroidLogger : Logger {

    override fun info(tag: String, message: String) {
        splitForLogcat(message).forEach { Log.i(tag, it) }
    }

    /**
     * Logs the chunks of [message], attaching [throwable] to the last one: `Log.e` appends its
     * stack trace (with causes) and splits it into several entries itself.
     */
    override fun error(tag: String, message: String, throwable: Throwable?) {
        val lines = splitForLogcat(message)

        lines.dropLast(1).forEach { Log.e(tag, it) }
        Log.e(tag, lines.last(), throwable)
    }
}
