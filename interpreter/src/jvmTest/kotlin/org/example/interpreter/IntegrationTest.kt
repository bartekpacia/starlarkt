package org.example.interpreter

import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import kotlin.test.assertEquals

abstract class BaseIntegrationTest {
    @get:Rule
    val testName = TestName()

    fun doTest() {
        val fileName = "/samples/${testName.methodName}.star"
        println("file name: $fileName")
        val content = this::class.java.getResourceAsStream(fileName)
            ?.bufferedReader()
            ?.use { it.readText() }

        if (content == null) throw IllegalStateException("File not found: $fileName")

        val expectedOutput = content.split('\n')
            .filter { line -> line.startsWith('#') }
            .joinToString("\n") { line -> line.removePrefix("# ") }

        val scanner = Scanner(
            src = content,
            onError = { message, line ->
                throw AssertionError(message)
            },
        )
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens = tokens)
        val expr = parser.parse()
        val evaluator = EvaluatorVisitor()
        val output = stringify(evaluator.interpret(expr))

        assertEquals(expectedOutput, output)
    }
}

class IntegrationTest : BaseIntegrationTest() {

    @Test
    fun bool_compare_1() {
        doTest()
    }

    @Test
    fun bool_compare_2() {
        doTest()
    }

    @Test
    fun expr_1() {
        doTest()
    }

    @Test
    fun expr_2() {
        doTest()
    }

    @Test
    fun expr_3() {
        doTest()
    }

    @Test
    fun expr_4() {
        doTest()
    }

    @Test
    fun expr_5() {
        doTest()
    }

    @Test
    fun expr_6() {
        doTest()
    }

    @Test
    fun expr_7() {
        doTest()
    }

    @Test
    fun expr_8() {
        doTest()
    }

    @Test
    fun expr_9() {
        doTest()
    }

    @Test
    fun int_compare_1() {
        doTest()
    }

    @Test
    fun int_compare_1_negate() {
        doTest()
    }

    @Test
    fun int_compare_2() {
        doTest()
    }

    @Test
    fun int_compare_2_negate() {
        doTest()
    }

    @Test
    fun none() {
        doTest()
    }

    @Test
    fun str_concat() {
        doTest()
    }

    @Test
    fun str_multiply() {
        doTest()
    }
}
