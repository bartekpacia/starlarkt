package org.example.app

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString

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
    while (true) {
        print("> ")
        val line = readlnOrNull() ?: return
        run(line)
    }
}

private fun run(src: String) {
    val scanner = Scanner(src, onError = { message, line ->
        report(line, "", message)
    })
    val tokens = scanner.scanTokens()

    for (token in tokens) {
        println(token)
    }
}

private fun report(line: Int, where: String, message: String) {
    println("[line $line] Error$where: $message")
    hadError = true
}
