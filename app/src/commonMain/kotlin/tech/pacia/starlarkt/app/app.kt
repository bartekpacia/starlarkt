package tech.pacia.starlarkt.app

import kotlinx.datetime.Clock
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import tech.pacia.starlarkt.interpreter.BuiltinFunction
import tech.pacia.starlarkt.interpreter.EvaluatorVisitor
import tech.pacia.starlarkt.interpreter.Parser
import tech.pacia.starlarkt.interpreter.Scanner

val fs = SystemFileSystem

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
    val fileContent = fs.source(Path(path)).buffered().use { source ->
        source.readString()
    }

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

    val evaluator = EvaluatorVisitor(
        onRuntimeError = { message: String ->
            println(message)
            hadError = true
        },
        onOutput = ::print,
    )
    evaluator.globals.set(
        name = "time", value = BuiltinFunction(
            name = "time",
            implementation = { _, _ ->
                Clock.System.now().epochSeconds
            },
        )
    )

    evaluator.interpret(program)
}
