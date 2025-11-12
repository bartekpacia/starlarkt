package tech.pacia.starlarkt.app

import kotlinx.datetime.Clock
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import tech.pacia.starlarkt.interpreter.Parser
import tech.pacia.starlarkt.interpreter.Scanner
import tech.pacia.starlarkt.interpreter.runtime.EvaluatorVisitor
import tech.pacia.starlarkt.interpreter.runtime.StarBuiltinFunction
import tech.pacia.starlarkt.interpreter.runtime.StarInt

val fs = SystemFileSystem

fun resolveFileFromLocalFileSystem(moduleName: String): String {
    println("Loading module $moduleName")
    return fs.source(Path(moduleName)).buffered().use { source ->
        source.readString()
    }
}

val evaluator = EvaluatorVisitor(
    onRuntimeError = { errorMessage, _ -> println(errorMessage) },
    onOutput = ::print,
    moduleResolver = ::resolveFileFromLocalFileSystem,
).apply {
    globals.set(
        name = "time",
        value = StarBuiltinFunction(
            name = "time",
            receiver = null,
            implementation = { _, _, _, _ ->
                return@StarBuiltinFunction StarInt(Clock.System.now().epochSeconds.toInt())
            },
        ),
    )
}

var hadError = false

fun execute(args: Array<String>) {
    if (args.size > 1) {
        println("Usage: starlarkt [script]")
    } else if (args.size == 1) {
        runFile(args[0])
    } else {
        runRepl()
    }
}

private fun runFile(path: String) {
    println("Running $path...")
    val fileContent = resolveFileFromLocalFileSystem(path)

    run(fileContent)
}

private fun runRepl() {
    println("starlarkt (https://github.com/bartekpacia/starlarkt)")
    while (true) {
        print(">>> ")
        val line = readlnOrNull() ?: return
        run(line + "\n")
        hadError = false
    }
}

private fun run(src: String) {
    val scanner = Scanner(
        src = src,
        onError = { message: String ->
            println(message)
            hadError = true
        },
    )
    val tokens = scanner.scanTokens()
    if (hadError) return

    val parser = Parser(
        tokens = tokens,
        onError = { message: String, _ ->
            println(message)
            hadError = true
        },
    )
    val program = parser.parse()
    if (hadError) {
        return
    }
    if (program == null) throw IllegalStateException("hadError = false but parser returned null. Something is not right.")

    evaluator.interpret(program)
}
