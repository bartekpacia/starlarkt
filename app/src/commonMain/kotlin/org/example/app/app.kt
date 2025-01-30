package org.example.app

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString

import org.example.interpreter.Scanner

val fs = SystemFileSystem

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

    print("buffer contents:\n$fileContent")
}

private fun runRepl() {
    while (true) {
        println(" >")
        val line = readlnOrNull() ?: return
        run(line)
    }
}

private fun run(src: String) {
    val scanner = Scanner(src)
    val tokens = scanner.scanTokens()

    for (token in tokens) {
        println(token)
    }
}
