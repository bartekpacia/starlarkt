package org.example.app

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import org.example.interpreter.EvaluatorVisitor
import org.example.interpreter.Parser
import org.example.interpreter.Scanner

val fs = SystemFileSystem

var hadError = false

var printTokens = true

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
        run(line)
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
    if (printTokens) {
        tokens.forEach {
            if (it.lexeme == "\n") println()
            print("$it ")
        }
    }
    println("---END SCANNER OUTPUT")
    if (hadError) return

    val parser = Parser(
        tokens = tokens,
        onError = { message: String ->
            println(message)
            hadError = true
        }
    )
    val expr = parser.parse()
    if (hadError) return

    val evaluator = EvaluatorVisitor(
        onRuntimeError = { message: String ->
            println(message)
            hadError = true
        }
    )

    evaluator.interpret(expr)
}
