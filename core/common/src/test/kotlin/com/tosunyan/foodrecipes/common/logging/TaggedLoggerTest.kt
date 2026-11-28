package com.tosunyan.foodrecipes.common.logging

import kotlin.test.Test
import kotlin.test.assertEquals

class TaggedLoggerTest {

    private val tags = mutableListOf<String>()

    private val logger = object : Logger {

        override fun info(tag: String, message: String) {
            tags += tag
        }

        override fun error(tag: String, message: String, throwable: Throwable?) {
            tags += tag
        }
    }

    @Test
    fun `tagged logs with the owner class name when called from a class`() {
        val taggedLogger = logger.tagged(Owner())

        taggedLogger.info("info")
        taggedLogger.error("error")

        assertEquals(listOf("Owner", "Owner"), tags)
    }

    private class Owner
}
