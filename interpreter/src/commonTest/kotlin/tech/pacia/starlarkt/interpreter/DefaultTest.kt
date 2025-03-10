package tech.pacia.starlarkt.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultTest {
    @Test
    fun testExample() {
        val a = 2
        val b = 2
        val expected = 4

        val actual = a + b

        assertEquals(expected, actual)
    }
}
