package tech.pacia.starlarkt.app

import kotlinx.datetime.Clock
import tech.pacia.starlarkt.interpreter.Interpreter
import tech.pacia.starlarkt.interpreter.StarInterpreterException
import tech.pacia.starlarkt.interpreter.runtime.StarBuiltinFunction
import tech.pacia.starlarkt.interpreter.runtime.StarInt

val time = StarBuiltinFunction(
    name = "time",
    receiver = null,
    implementation = { _, _, _, _ ->
        return@StarBuiltinFunction StarInt(Clock.System.now().epochSeconds.toInt())
    },
)

fun execute(args: Array<String>) {
    if (args.size > 1) {
        println("Usage: starlarkt [script]")
    } else if (args.size == 1) {
        val interpreter = Interpreter()
        runFile(interpreter, args[0])
    } else {
        val interpreter = Interpreter(throwOnExceptions = false)
        runRepl(interpreter)
    }
}

private fun runFile(interpreter: Interpreter, path: String) {
    try {
        interpreter.executeFile(path)
    } catch (e: StarInterpreterException) {
        println(e.message)
        e.printStackTrace()
    }
}

private fun runRepl(interpreter: Interpreter) {
    println("starlarkt (https://github.com/bartekpacia/starlarkt)")
    while (true) {
        print(">>> ")
        val line = readlnOrNull() ?: return
        interpreter.execute(line + "\n")
    }
}

