package tech.pacia.starlarkt.interpreter

import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import tech.pacia.starlarkt.interpreter.runtime.EvaluatorVisitor
import tech.pacia.starlarkt.interpreter.runtime.LoadException
import tech.pacia.starlarkt.interpreter.runtime.ModuleResolver
import java.io.FileNotFoundException
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.io.bufferedReader
import kotlin.io.path.name
import kotlin.io.readText
import kotlin.streams.asSequence
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.use

abstract class BaseIntegrationTest {
    abstract val testDataPath: String

    fun doSingleTest(
        filename: String,
        testDataPath: String,
        moduleResolver: ModuleResolver,
    ) {
        val testFilePath = Paths.get("/samples", testDataPath, filename)
        val inputStream = this::class.java.getResourceAsStream(testFilePath.toString())
            ?: throw IllegalStateException("File not found: $testFilePath")
        val content = inputStream.bufferedReader().use { it.readText() }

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
        val file = parse()
        val evaluator = EvaluatorVisitor(
            onRuntimeError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) },
            onOutput = { text -> actualOutput.append(text) },
            moduleResolver = moduleResolver,
        )
        val evaluate: () -> Unit? = c@{
            evaluator.interpret(file!!)
            return@c null
        }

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
        val testDirPath = Paths.get("/samples", testDataPath)
        val url = this::class.java.getResource(testDirPath.toString())
        val uri = url?.toURI() ?: throw IllegalStateException("Test directory not found: $testDirPath")

        val testDirNioPath = java.nio.file.Path.of(uri)
        return Files.list(testDirNioPath)
            .asSequence()
            .filter { nioPath -> Files.isRegularFile(nioPath) }
            // .filter { file -> file.name.contains("if_logical_and") } // workaround for running a specific test
            .map { nioPath ->
                dynamicTest(nioPath.name) {
                    doSingleTest(
                        filename = nioPath.name,
                        testDataPath = testDataPath,
                        moduleResolver = { _: String -> throw AssertionError("not supported") },
                    )
                }
            }
            .toList()
    }
}

abstract class ParametrizedDirectoryBaseIntegrationTest : BaseIntegrationTest() {

    override val testDataPath: String
        get() = "load"

    @TestFactory
    fun runSingle(): Iterable<DynamicTest> {
        val testDirPath = Paths.get("/samples", testDataPath)
        val url = this::class.java.getResource(testDirPath.toString())
        val uri = url?.toURI() ?: throw IllegalStateException("Test directory not found: $testDirPath")

        val testDirNioPath = java.nio.file.Path.of(uri)
        return Files.list(testDirNioPath)
            .asSequence()
            .filter { nioPath -> Files.isDirectory(nioPath) }
            // .filter { file -> file.name.contains("simple") } // workaround for running a specific test
            .map { nioPath ->
                dynamicTest(nioPath.name) {
                    doSingleTest(
                        filename = nioPath.name + "/main.star",
                        testDataPath = testDataPath,
                        moduleResolver = resolver@{ moduleName: String ->
                            try {
                                val fileNioPath = nioPath.resolve(moduleName)
                                val pathInJar = Paths.get("/samples", testDataPath, nioPath.name, moduleName);
                                val inputStream = this::class.java.getResourceAsStream(pathInJar.toString())
                                return@resolver inputStream?.bufferedReader()
                                    ?.use { reader -> reader.readText() }
                                    ?: throw FileNotFoundException(fileNioPath.toString())
                            } catch (nfe: FileNotFoundException) {
                                throw LoadException(moduleName, nfe)
                            }
                        },
                    )
                }
            }
            .toList()
    }

}

class LoadTest : ParametrizedDirectoryBaseIntegrationTest() {
    override val testDataPath = "load"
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
