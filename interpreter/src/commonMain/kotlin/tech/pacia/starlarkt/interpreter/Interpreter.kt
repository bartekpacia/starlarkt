package tech.pacia.starlarkt.interpreter

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import tech.pacia.starlarkt.interpreter.runtime.EvaluatorVisitor
import tech.pacia.starlarkt.interpreter.runtime.Module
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
            throw LoadException("failed to resolve module '$moduleName'", e)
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

public class LoadException(moduleName: String, cause: Throwable?) : RuntimeException("cannot load $moduleName", cause)

/**
 * Resolves a Starlark module (in other words: a Starlark file) specified by the passed string argument into its text.
 *
 * The implementation determines how this string argument is interpreted.
 * It can be, for example, a path in the local file system or a URL.
 *
 * Must throw [LoadException] if resolving fails.
 *
 * @see EvaluatorVisitor
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#load-statements">Load statements (Starlark spec)</a>
 */
public fun interface ModuleResolver {
    public fun resolve(moduleName: String): String
}
