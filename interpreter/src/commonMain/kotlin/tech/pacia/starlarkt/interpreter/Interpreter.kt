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
 * Executes a Starlark file.
 *
 * This class encapsulates the whole pipeline of executing a Starlark file:
 * resolving the file's contents, scanning, parsing, semantic analysis, and evaluation.
 *
 * Set [throwOnExceptions] to `false` to get a REPL-like behavior.
 *
 * There always exists at least a single [Interpreter] - the _root interpreter_, used to execute the _root file_.
 * The _root file_ can use the `load` statement to execute other files.
 * When a `load` statement is encountered, a new _child_ interpreter instance is created and executes the file,
 * and the _parent_ interpreter waits until it finishes.
 *
 * ## Discussion
 *
 * The process of executing a Starlark file consists of several stages, described below.
 * If any of the stages fails, the whole process fails too.
 *
 * ### Resolving
 *
 * Implemented by [ModuleResolver].
 *
 * Transforming the first argument to the `load` statement (e.g. `lib/routines.star`) into a String (see [ModuleResolver]).
 * In this case, [ModuleResolver] must throw a [LoadException], with the original exception as the cause.
 *
 * Usually involves disk I/O or network calls.
 *
 * ### Scanning
 *
 * Implemented by [Scanner].
 *
 * Accepts a String returned by the module resolver and Results in a list of [Token] (the top-level AST container).
 *
 * Successful scanning results in a list of [tokens][Token]s.
 *
 * Unsuccessful scanning throws a [LexicalError].
 *
 * ### Parsing
 *
 * Implemented by [Parser].
 *
 * Accepts a list of [tokens][Token] returned by the scanner and parses it.
 *
 * Successful parsing results in a [File] (the top-level AST container).
 *
 * Unsuccessful parsing throws a [ParserException].
 *
 * ### Semantic analysis
 *
 * TODO
 *
 * ### Evaluation
 *
 * Implemented by [EvaluatorVisitor].
 *
 * Accepts a [File] (AST returned by the parser) and evaluates it.
 *
 * Successful evaluation results in a [Module] and possibly some side effects,
 * such as `print`s (the only side effect achievable with the built-in functions only).
 *
 * Unsuccessful evaluation throws a [StarEvaluationException].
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
 * @see Interpreter.defaultModuleResolver
 * @see EvaluatorVisitor
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#load-statements">Load statements (Starlark spec)</a>
 */
public fun interface ModuleResolver {
    public fun resolve(moduleName: String): String
}
