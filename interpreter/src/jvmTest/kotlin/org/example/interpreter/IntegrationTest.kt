package org.example.interpreter

import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

abstract class BaseIntegrationTest {
    @get:Rule
    val testName = TestName()

    fun doTest() {
        val fileName = "/samples/${testName.methodName}.star"
        val content = this::class.java.getResourceAsStream(fileName)
            ?.bufferedReader()
            ?.use { it.readText() }

        if (content == null) throw IllegalStateException("File not found: $fileName")

        var expectedLexicalError: String? = null
        var expectedSyntaxError: String? = null
        var expectedRuntimeError: String? = null
        val expectedOutput = content.split('\n')
            .filter { line -> line.startsWith('#') }
            .map { line -> line.removePrefix("# ") }
            .onEach { line ->
                if (line.startsWith("lexical-error")) {
                    expectedLexicalError = line.substringAfter(": ")
                } else if (line.startsWith("syntax-error")) {
                    expectedSyntaxError = line.substringAfter(": ")
                } else if (line.startsWith("runtime-error")) {
                    expectedRuntimeError = line.substringAfter(": ")
                }
            }.joinToString("\n") { line -> line.substringAfter(": ") }

        val scanner = Scanner(
            src = content,
            onError = { errorMessage -> throw AssertionError(errorMessage) },
        )
        val scan: () -> List<Token> = { scanner.scanTokens() }

        if (expectedLexicalError != null) {
            val exception = assertFailsWith<AssertionError> { scan() }
            assertEquals(expectedLexicalError, exception.message)
            return
        }

        val tokens = scan()
        val parser = Parser(
            tokens = tokens,
            onError = { errorMessage -> throw AssertionError(errorMessage) },
        )
        val parse: () -> File? = { parser.parse() }

        if (expectedSyntaxError != null) {
            val exception = assertFailsWith<AssertionError> { parse() }
            assertEquals(expectedSyntaxError, exception.message)
            return
        }

        val actualOutput = StringBuilder()
        val program = parse()
        val evaluator = EvaluatorVisitor(
            onRuntimeError = { errorMessage -> throw AssertionError(errorMessage) },
            onOutput = { text -> actualOutput.append(text) },
        )
        val evaluate: () -> Unit? = { evaluator.interpret(program!!) }

        if (expectedRuntimeError != null) {
            val exception = assertFailsWith<AssertionError> { str(evaluate()) }
            assertEquals(expectedRuntimeError, exception.message)
            return
        }

        evaluate()
        assertEquals(expectedOutput, actualOutput.toString())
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
    fun expr_10_scanner_err() {
        doTest()
    }

    @Test
    fun expr_11_parser_err() {
        doTest()
    }

    @Test
    fun expr_12_parser_err() {
        doTest()
    }

    @Test
    fun expr_13_runtime_err() {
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
    fun print_multiple() {
        doTest()
    }

    @Test
    fun print_quote_double() {
        doTest()
    }

    @Test
    fun print_quote_single() {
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
