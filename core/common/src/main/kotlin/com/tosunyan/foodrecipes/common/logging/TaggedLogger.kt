package com.tosunyan.foodrecipes.common.logging

/**
 * Returns a [TaggedLogger] that tags logs with the simple class name of [owner]. In a class, shadow
 * the injected logger with it: `private val logger = logger.tagged(this)`. In `init` blocks the
 * constructor parameter wins, so log through `this.logger` there.
 */
fun Logger.tagged(owner: Any): TaggedLogger {
    return TaggedLogger(this, owner::class.simpleName ?: owner::class.java.name)
}

/** Writes logs through [logger] with a fixed [tag], so callers don't pass it every time. */
class TaggedLogger(private val logger: Logger, private val tag: String) {

    fun info(message: String) {
        logger.info(tag, message)
    }

    fun error(message: String, throwable: Throwable? = null) {
        logger.error(tag, message, throwable)
    }
}
