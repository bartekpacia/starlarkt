package tech.pacia.starlarkt.interpreter

import kotlinx.io.files.Path
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.test.assertEquals

class ParserTest {
    private fun doSingleTest(starlarkFile: String, fixtureFile: String) {
        val testFilePath = Path("/parser", starlarkFile)
        val src = this::class.java.getResourceAsStream(testFilePath.toString())
            ?.bufferedReader()
            ?.use { bufferedReader -> bufferedReader.readText() }
        if (src == null) throw IllegalStateException("Starlark source file not found: $testFilePath")

        val fixtureFilePath = Path("/parser", fixtureFile)
        val fixture = this::class.java.getResourceAsStream(fixtureFilePath.toString())
            ?.bufferedReader()
            ?.use { bufferedReader -> bufferedReader.readText() }
        if (fixture == null) throw IllegalStateException("Fixture file not found: $fixtureFilePath")

        val scanner = Scanner(
            src = src,
            onError = { errorMessage -> throw AssertionError(errorMessage) },
        )
        val tokens = scanner.scanTokens()
        val parser = Parser(
            tokens = tokens,
            onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) },
        )

        val actual = parser.parse() ?: throw AssertionError("Parse failed")
        assertEquals(fixture, AstDumpPrinter().dump(actual))
    }

    @TestFactory
    fun runSingle(): Iterable<DynamicTest> {
        val testDirPath = Path("/parser")
        val testDir = java.io.File(this::class.java.getResource(testDirPath.toString())?.toURI())
        return testDir.listFiles().filter { file -> !file.isDirectory }.filter { file -> file.extension == "star" }
            // .filter { file -> file.name.contains("if_logical_and") } // workaround for running a specific test
            .map { file ->
                dynamicTest(file.name) {
                    val starlarkFile = file.name
                    val fixtureFile = file.name.replace(".star", ".txt")
                    println("name: ${file.name}")
                    doSingleTest(
                        starlarkFile = starlarkFile,
                        fixtureFile = fixtureFile,
                    )
                }
            }
    }
}