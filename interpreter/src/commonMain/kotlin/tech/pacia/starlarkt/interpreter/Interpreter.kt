package tech.pacia.starlarkt.interpreter

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import tech.pacia.starlarkt.interpreter.runtime.EvaluatorVisitor
import tech.pacia.starlarkt.interpreter.runtime.LoadException
import tech.pacia.starlarkt.interpreter.runtime.Module
import tech.pacia.starlarkt.interpreter.runtime.ModuleResolver
import tech.pacia.starlarkt.interpreter.runtime.StarEvaluationException
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Encapsulates the whole pipeline of scanning -> parsing -> evaluating.
 *
 * Set [throwOnExceptions] to `false` to get a REPL-like behavior.
 */
public class Interpreter @JvmOverloads constructor(
    private val moduleResolver: ModuleResolver = defaultModuleResolver,
    private val throwOnExceptions: Boolean = true,
    private val onOutput: (String) -> Unit = ::println,
) {

    public fun executeFile(filepath: String) {
        execute(resolveModule(filepath))
    }

    public fun execute(content: String): Module {
        // Scanning

        val tokens: List<Token>
        try {
            val scanner = Scanner(src = content, onError = onOutput)
            tokens = scanner.scanTokens()
        } catch (e: LexicalError) {
            if (throwOnExceptions) {
                throw StarInterpreterException("failed to tokenize", e)
            } else {
                onOutput(e.message)
                return Module.EMPTY
            }
        }

        // Parsing

        val file: File
        try {
            val parser = Parser(tokens = tokens)
            file = parser.parse()
        } catch (e: ParserException) {
            if (throwOnExceptions) {
                throw StarInterpreterException("failed to parse", e)
            } else {
                onOutput(e.message)
                return Module.EMPTY
            }
        }

        // Evaluating

        val module: Module
        try {
            val evaluator = EvaluatorVisitor(
                moduleResolver = ::resolveModule,
                onOutput = onOutput,
            )
            module = evaluator.evaluate(file)
        } catch (e: StarEvaluationException) {
            if (throwOnExceptions) {
                throw StarInterpreterException("failed to evaluate", e)
            } else {
                onOutput(e.message)
                return Module.EMPTY
            }
        }

        return module
    }

    private fun resolveModule(moduleName: String): String {
        return try {
            moduleResolver.resolve(moduleName)
        } catch (e: Exception) {
            throw LoadException ("failed to resolve module '$moduleName'", e)
        }
    }

    public companion object {

        /**
         * The default module resolver that treats a module name as a path on the local file system and reads it.
         */
        @JvmStatic
        public val defaultModuleResolver: ModuleResolver = ModuleResolver { moduleName ->
            SystemFileSystem.source(Path(moduleName)).buffered().use { source ->
                source.readString()
            }
        }
    }
}

public class StarInterpreterException(
    override val message: String,
    override val cause: Throwable,
) : RuntimeException(message, cause)
