import tech.pacia.starlarkt.interpreter.Interpreter
import tech.pacia.starlarkt.interpreter.StarInterpreterException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    println("Hello, World!")

    val verbose = true

    if (args.size != 1) {
        System.err.println("must pass exactly 1 argument which is a path to a .star file")
        exitProcess(1)
    }

    val filePath: Path = Path.of(args[0])
    val fileContent: String?
    try {
        fileContent = Files.readString(filePath)
    } catch (e: IOException) {
        throw RuntimeException(e)
    }

    val interpreter = Interpreter()
    try {
        interpreter.execute(fileContent)
    } catch (e: StarInterpreterException) {
        if (verbose) {
            e.printStackTrace()
        } else {
            System.err.println(e.message)
        }
    }
}
