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
        onError = { message, line ->
            println("Scanner error at line $line: $message")
            hadError = true
        },
    )
    val tokens = scanner.scanTokens()
    val parser = Parser(tokens = tokens)
    val expr = parser.parse()
    if (hadError) return

    val evaluator = EvaluatorVisitor()
    evaluator.interpret(expr)
}
