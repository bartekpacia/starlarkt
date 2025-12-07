package tech.pacia.starlarkt.interpreter

import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.extension
import kotlin.io.path.name
import kotlin.streams.asSequence
import kotlin.test.assertEquals

class ParserTest {
    private fun doSingleTest(starlarkFile: String, fixtureFile: String) {
        val testFilePath = Paths.get("/parser", starlarkFile)
        val src = this::class.java.getResourceAsStream(testFilePath.toString())
            ?.bufferedReader()
            ?.use { bufferedReader -> bufferedReader.readText() }
        if (src == null) throw IllegalStateException("Starlark source file not found: $testFilePath")

        val fixtureFilePath = Paths.get("/parser", fixtureFile)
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
        )

        val actual = parser.parse()
        assertEquals(fixture, AstDumpPrinter().dump(actual))
    }

    @TestFactory
    fun runSingle(): Iterable<DynamicTest> {
        val testDirPath = Paths.get("/parser")
        val url = this::class.java.getResource(testDirPath.toString())
        val uri = url?.toURI() ?: throw IllegalStateException("Test directory not found: $testDirPath")
        val testDirNioPath = Path.of(uri)

        return Files.list(testDirNioPath)
            .asSequence()
            .filter { nioPath -> Files.isRegularFile(nioPath) && nioPath.extension == "star" }
            // .filter { file -> file.name.contains("if_logical_and") } // workaround for running a specific test
            .map { nioPath ->
                dynamicTest(nioPath.name) {
                    doSingleTest(
                        starlarkFile = nioPath.name,
                        fixtureFile = nioPath.name.replace(".star", ".txt"),
                    )
                }
            }
            .toList()
    }
}
