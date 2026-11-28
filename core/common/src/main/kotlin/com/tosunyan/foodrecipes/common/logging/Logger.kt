package com.tosunyan.foodrecipes.common.logging

/**
 * Writes app logs. Inject it instead of calling `android.util.Log` directly, so logs can also be
 * sent elsewhere (e.g. Crashlytics or Bugfender) and checked in JVM tests. Use [tagged] to get a
 * logger that tags logs with the owning class name.
 *
 * Implementations must never throw, so logging can't crash the app.
 */
interface Logger {

    fun info(tag: String, message: String)

    /** Logs [message] as an error, followed by the full stack trace of [throwable] if given. */
    fun error(tag: String, message: String, throwable: Throwable? = null)
}
