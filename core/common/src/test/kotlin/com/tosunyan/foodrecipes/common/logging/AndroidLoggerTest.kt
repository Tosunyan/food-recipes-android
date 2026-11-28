package com.tosunyan.foodrecipes.common.logging

import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidLoggerTest {

    @Test
    fun `splitForLogcat splits a line into chunks when it exceeds the limit`() {
        val message = "a".repeat(MaxLogcatLineLength * 2 + 1)

        val lines = splitForLogcat(message)

        assertEquals(listOf(MaxLogcatLineLength, MaxLogcatLineLength, 1), lines.map { it.length })
        assertEquals(message, lines.joinToString(""))
    }

    @Test
    fun `splitForLogcat keeps empty lines when the message is multiline`() {
        val lines = splitForLogcat("first\n\nlast")

        assertEquals(listOf("first", "", "last"), lines)
    }
}
