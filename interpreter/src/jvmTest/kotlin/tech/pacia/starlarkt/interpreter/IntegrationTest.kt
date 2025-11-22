package tech.pacia.starlarkt.interpreter

import kotlinx.io.files.Path
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import java.nio.file.Files
import kotlin.io.path.name
import kotlin.streams.asSequence
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

abstract class BaseIntegrationTest {
    abstract val testDataPath: String

    fun doSingleTest(filename: String, testDataPath: String) {
        val testFilePath = Path("/samples", testDataPath, filename)
        val content =
            this::class.java.getResourceAsStream(testFilePath.toString())?.bufferedReader()?.use { it.readText() }
        if (content == null) throw IllegalStateException("File not found: $testFilePath")

        var expectedLexicalError = ""
        var expectedSyntaxError = ""
        var expectedRuntimeError = ""
        val expectedOutput =
            content.split('\n').filter { line -> line.startsWith("# ") }.map { line -> line.removePrefix("# ") }
                .onEach { line ->
                    if (line.startsWith("lexical-error")) {
                        expectedLexicalError += line.substringAfter(": ")
                    } else if (line.startsWith("syntax-error")) {
                        expectedSyntaxError += line.substringAfter(": ")
                    } else if (line.startsWith("runtime-error")) {
                        expectedRuntimeError += line.substringAfter(": ")
                    }
                }.joinToString("\n") { line ->
                    if (expectedLexicalError.isNotEmpty() || expectedSyntaxError.isNotEmpty() || expectedRuntimeError.isNotEmpty()) {
                        line.substringAfter(": ")
                    } else {
                        line
                    }
                }

        val scanner = Scanner(
            src = content,
            onError = { errorMessage -> throw AssertionError(errorMessage) },
        )
        val scan: () -> List<Token> = { scanner.scanTokens() }

        if (expectedLexicalError.isNotEmpty()) {
            val exception = assertFailsWith<AssertionError> { scan() }
            assertEquals(expectedLexicalError, exception.message)
            return
        }

        val tokens = scan()
        val parser = Parser(
            tokens = tokens,
            onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) },
        )
        val parse: () -> File? = { parser.parse() }

        if (expectedSyntaxError.isNotEmpty()) {
            val exception = assertFailsWith<AssertionError> { parse() }
            assertEquals(expectedSyntaxError, exception.message)
            return
        }

        val actualOutput = StringBuilder()
        val program = parse()
        val evaluator = _root_ide_package_.tech.pacia.starlarkt.interpreter.runtime.EvaluatorVisitor(
            onRuntimeError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) },
            onOutput = { text -> actualOutput.append(text) },
        )
        val evaluate: () -> Unit? = { evaluator.interpret(program!!) }

        if (expectedRuntimeError.isNotEmpty()) {
            val exception = assertFailsWith<AssertionError> { evaluate() }
            assertEquals(expectedRuntimeError, exception.message)
            return
        }

        evaluate()
        assertEquals(expectedOutput, actualOutput.toString())
    }
}

/**
 * A variant of [BaseIntegrationTest] that automatically finds test files.
 */
abstract class ParametrizedBaseIntegrationTest : BaseIntegrationTest() {
    @TestFactory
    fun runSingle(): Iterable<DynamicTest> {
        val testDirPath = Path("/samples", testDataPath)
        val testDirUri = this::class.java.getResource(testDirPath.toString())?.toURI()
            ?: throw IllegalStateException("Test directory not found: $testDirPath")

        val testDirNioPath = java.nio.file.Path.of(testDirUri)
        return Files.list(testDirNioPath)
            .asSequence()
            .filter { nioPath -> Files.isRegularFile(nioPath) }
            // .filter { file -> file.name.contains("if_logical_and") } // workaround for running a specific test
            .map { nioPath ->
                dynamicTest(nioPath.name) {
                    doSingleTest(
                        filename = nioPath.name,
                        testDataPath = testDataPath,
                    )
                }
            }
            .toList()
    }
}

class GenericIntegrationTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath: String = "/"
}

/**
 * Learn more about indentation [here](https://github.com/bartekpacia/starlarkt/issues/6#issuecomment-2708543647).
 */
class IndentsTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "indentation"
}

class IfTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "if"
}

class CallTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "call"
}

class DictTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "dict"
}

class ListTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "list"
}

class LoopsTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "loops"
}

class MathTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "math"
}

class SetTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "set"
}

class StrTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "str"
}

class TupleTest : ParametrizedBaseIntegrationTest() {
    override val testDataPath = "tuple"
}
