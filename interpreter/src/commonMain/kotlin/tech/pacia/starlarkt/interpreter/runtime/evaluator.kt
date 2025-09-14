package tech.pacia.starlarkt.interpreter.runtime

import tech.pacia.starlarkt.interpreter.*
import tech.pacia.starlarkt.interpreter.TokenType.*
import kotlin.math.abs
import kotlin.math.floor

public class Environment(public val parent: Environment? = null, public val name: String) {
    private val values: MutableMap<String, StarValue> = mutableMapOf()

    override fun toString(): String {
        return buildString {
            append("Environment($name):\n")
            for ((key, value) in values) {
                append("  $key = ${value.str}\n")
            }
            parent?.toString()?.lines()?.forEach { line ->
                append("  $line\n")
            }
        }
    }

    public fun set(name: String, value: StarValue) {
        values[name] = value
    }

    public fun get(name: Token): StarValue {
        if (values.contains(name.lexeme)) {
            return values[name.lexeme] ?: StarNoneValue
        }

        if (parent != null) return parent.get(name)
        throw RuntimeError(name, "Identifier '${name.lexeme}' on line ${name.line} is undefined")
    }

    public fun has(name: String): Boolean = values.contains(name)
}

/**
 * Implements the interpreter. It walks the AST in the post-order traversal fashion (each node evaluates its children
 * before doing its own work)
 */
public class EvaluatorVisitor(
    private val onRuntimeError: (errorMessage: String, cause: Throwable) -> Unit,
    private val onOutput: (text: String) -> Unit,
) : ExprVisitor<StarValue>, StmtVisitor<Unit> {

    public val globals: Environment = Environment(name = "root")
    private var environment = globals

    private var insidePrintStmt = false

    init {
        globals.set(
            name = "print",
            value = StarBuiltinFunction("print", null) { _, _, args, _ ->
                insidePrintStmt = true
                // TODO: handle "sep"
                val sb = StringBuilder()
                for ((i, valueToPrint) in args.contents.withIndex()) {
                    if (i > 0) sb.append(" ")
                    if (valueToPrint is StarStr) {
                        sb.append(valueToPrint.value)
                    } else {
                        sb.append(valueToPrint.str.value)
                    }
                }
                onOutput(sb.toString() + "\n") // Note: a newline should probably not be added here
                insidePrintStmt = false
                return@StarBuiltinFunction StarNoneValue
            },
        )
        globals.set(name = "str", value = Builtins.str)
        globals.set(name = "repr", value = Builtins.repr)
        globals.set(name = "type", value = Builtins.type)
        globals.set(name = "dir", value = Builtins.dir)
        globals.set(name = "set", value = Builtins.set)
        globals.set(name = "range", value = Builtins.range)
    }

    public fun interpret(file: File) {
        try {
            for (stmt in file.statements) {
                execute(stmt)
            }
        } catch (err: RuntimeError) {
            val token = err.token
            val message = when {
                token != null -> "Runtime error at line ${token.line}: ${err.message}"
                else -> "Runtime error: ${err.message}"
            }
            onRuntimeError(message, err)
        }
    }

    /**
     * Evaluates a single binary expression.
     *
     * Result of arithmetic operations has type `float` unless both operands have type `int`
     * ([source](https://github.com/bazelbuild/starlark/blob/master/spec.md#arithmetic-operations)).
     */
    override fun visitBinaryExpr(expr: BinaryExpr): StarValue {
        val left: StarValue = evaluate(expr.left)
        val right: StarValue = evaluate(expr.right)
        return when (expr.operator.type) {
            OR -> {
                if (left.bool.value) StarBool.True
                else if (right.bool.value) StarBool.True
                else StarBool.False
            }

            AND -> {
                if (!left.bool.value) StarBool.False
                else if (!right.bool.value) StarBool.False
                else StarBool.True
            }

            MINUS -> {
                when (left) {
                    is StarInt if right is StarInt -> StarInt(left.value - right.value)
                    is StarFloat if right is StarFloat -> StarFloat(left.value - right.value)
                    is StarInt if right is StarFloat -> StarFloat(left.value - right.value)
                    is StarFloat if right is StarInt -> StarFloat(left.value - right.value)
                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' and '$right' aren't supported by operator '-' (minus)",
                    )
                }
            }

            SLASH -> {
                // Slash always results in a float

                fun fpDivision(left: Float, right: Float): StarFloat {
                    if (right == 0f) throw RuntimeError(
                        token = expr.operator,
                        message = "Floating-point division by zero",
                    )
                    return StarFloat(left / right)
                }

                when (left) {
                    is StarInt if right is StarInt -> fpDivision(left.value.toFloat(), right.value.toFloat())
                    is StarInt if right is StarFloat -> fpDivision(left.value.toFloat(), right.value)
                    is StarFloat if right is StarInt -> fpDivision(left.value, right.value.toFloat())
                    is StarFloat if right is StarFloat -> fpDivision(left.value, right.value)
                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' and '$right' aren't supported by operator '/' (slash/divide)",
                    )
                }
            }

            STAR -> {
                when (left) {
                    is StarStr if right is StarInt -> StarStr(left.value.repeat(right.value))
                    is StarInt if right is StarInt -> left * right
                    is StarFloat if right is StarFloat -> left * right
                    is StarInt if right is StarFloat -> left * right
                    is StarFloat if right is StarInt -> left * right
                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' and '$right' aren't supported by operator '*' (star/multiply)",
                    )
                }
            }

            PLUS -> {
                when (left) {
                    is StarStr if right is StarStr -> left + right
                    is StarInt if right is StarInt -> left + right
                    is StarFloat if right is StarFloat -> left + right
                    is StarInt if right is StarFloat -> left + right
                    is StarFloat if right is StarInt -> left + right
                    is StarList if right is StarList -> {
                        val newContents = mutableListOf<StarValue>()
                        newContents.addAll(left.contents)
                        newContents.addAll(right.contents)
                        StarList(newContents)
                    }

                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' (${(left.type.value)}) and '$right' (${(right.type.value)}) aren't supported by operator '+' (plus)",
                    )
                }
            }

            GREATER -> {
                when (left) {
                    is StarInt if right is StarInt -> (left.value > right.value).toStarBool()
                    is StarFloat if right is StarFloat -> (left.value > right.value).toStarBool()
                    is StarInt if right is StarFloat -> (left.value > right.value).toStarBool()
                    is StarFloat if right is StarInt -> (left.value > right.value).toStarBool()
                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' and '$right' aren't supported by operator '>' (greater)",
                    )
                }
            }

            GREATER_EQUAL -> {
                when (left) {
                    is StarInt if right is StarInt -> (left.value >= right.value).toStarBool()
                    is StarFloat if right is StarFloat -> (left.value >= right.value).toStarBool()
                    is StarInt if right is StarFloat -> (left.value >= right.value).toStarBool()
                    is StarFloat if right is StarInt -> (left.value >= right.value).toStarBool()
                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' and '$right' aren't supported by operator '>=' (greater-equal)",
                    )
                }
            }

            LESS -> {
                when (left) {
                    is StarInt if right is StarInt -> (left.value < right.value).toStarBool()
                    is StarFloat if right is StarFloat -> (left.value < right.value).toStarBool()
                    is StarInt if right is StarFloat -> (left.value < right.value).toStarBool()
                    is StarFloat if right is StarInt -> (left.value < right.value).toStarBool()
                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '${left.str.value}' and '${right.str.value}' aren't supported by operator '<' (less)",
                    )
                }
            }

            LESS_EQUAL -> {
                when (left) {
                    is StarInt if right is StarInt -> (left.value <= right.value).toStarBool()
                    is StarFloat if right is StarFloat -> (left.value <= right.value).toStarBool()
                    is StarInt if right is StarFloat -> (left.value <= right.value).toStarBool()
                    is StarFloat if right is StarInt -> (left.value <= right.value).toStarBool()
                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' and '$right' aren't supported by operator '<=' (less-equal)",
                    )
                }
            }

            PERCENT -> {
                fun floatingPointModulo(left: Float, right: Float): StarFloat {
                    if (right == 0f) throw RuntimeError(
                        token = expr.operator,
                        message = "Floating-point modulo by zero",
                    )
                    return StarFloat(left % right)
                }

                when (left) {
                    is StarInt if right is StarInt -> {
                        if (right.value == 0) throw RuntimeError(
                            token = expr.operator,
                            message = "Integer modulo by zero",
                        )
                        left % right
                    }

                    is StarInt if right is StarFloat -> floatingPointModulo(left.value.toFloat(), right.value)
                    is StarFloat if right is StarInt -> floatingPointModulo(left.value, right.value.toFloat())
                    is StarFloat if right is StarFloat -> floatingPointModulo(left.value, right.value)
                    is StarStr if right is StarStr -> StarStr(
                        // TODO: implement proper String.format()
                        left.value.replaceFirst(oldValue = "%s", newValue = right.value),
                    )

                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' and '$right' aren't supported by operator '%' (modulo)",
                    )
                }
            }

            LESS_LESS -> {
                if (left is StarInt && right is StarInt) StarInt(left.value shl right.value)
                else throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '<<' (left-shift)",
                )
            }

            GREATER_GREATER -> {
                if (left is StarInt && right is StarInt) StarInt(left.value shr right.value)
                else throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '>>' (left-right)",
                )
            }

            SLASH_SLASH -> {
                fun floorDivision(left: Float, right: Float): StarFloat {
                    if (right == 0f) throw RuntimeError(
                        token = expr.operator,
                        message = "Floored division by zero",
                    )
                    return StarFloat(floor(left / right))
                }

                when (left) {
                    is StarInt if right is StarInt -> {
                        if (right.value == 0) throw RuntimeError(
                            token = expr.operator,
                            message = "Floored division by zero",
                        )
                        StarInt(left.value.floorDiv(right.value))
                    }

                    is StarFloat if right is StarInt -> floorDivision(left.value, right.value.toFloat())
                    is StarInt if right is StarFloat -> floorDivision(left.value.toFloat(), right.value)
                    is StarFloat if right is StarFloat -> floorDivision(left.value, right.value)
                    else -> throw RuntimeError(
                        token = expr.operator,
                        message = "operands '$left' and '$right' aren't supported by operator '//' (floor-div)",
                    )
                }
            }

            NOT_EQUAL -> {
                return isNotEqual(left, right)
            }

            EQUAL_EQUAL -> {
                return isEqual(left, right)
            }

            PIPE -> {
                if (left !is StarInt || right !is StarInt) throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '|' (pipe)",
                )
                return StarInt(left.value or right.value)
            }

            CARET -> {
                if (left !is StarInt || right !is StarInt) throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '^' (caret)",
                )
                return StarInt(left.value xor right.value)
            }

            AMP -> {
                if (left !is StarInt || right !is StarInt) throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '&' (and)",
                )
                return StarInt(left.value and right.value)
            }

            IN -> {
                if (right is StarStr) return (right.contains(left))
                if (right is StarCollection) return right.contains(left)
                throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator 'in'",
                )
            }

            NOT_IN -> {
                if (right is StarStr) return (!right.contains(left))
                if (right is StarCollection) return !right.contains(left)
                throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator 'not in'",
                )
            }

            else -> {
                throw RuntimeError(
                    token = expr.operator,
                    message = "'${expr.operator}' is not a valid operator",
                )
            }
        }
    }

    override fun visitCallExpr(expr: CallExpr): StarValue {
        val callee = evaluate(expr.callee)
        if (callee !is StarCallable) {
            throw RuntimeError(token = expr.closingParen, message = "Can only call functions")
        }

        val args = StarTuple(expr.arguments.map { evaluate(it) })
        val kwargs = StarDict()  // TODO: support named arguments (kwargs)
        return callee.call(this, args, kwargs)
    }

    override fun visitLambdaExpr(expr: LambdaExpr): StarValue {
        return StarFunction(
            name = "lambda",
            implementation = { _, args, kwargs ->
                if (args.size != expr.params.size) {
                    throw RuntimeError(
                        token = expr.lambdaToken,
                        message = "Expected ${expr.params.size} arguments, got ${args.size}",
                    )
                }
                val newEnvironment = Environment(parent = environment, name = "lambda")
                expr.params.forEachIndexed { index, param ->
                    newEnvironment.set(param.lexeme, args[index])
                }
                return@StarFunction this.evaluateExpressionInEnvironment(expr.body, newEnvironment)
            },
        )
    }

    override fun visitIfExpr(expr: IfExpr): StarValue {
        val conditionResult = evaluate(expr.condition)
        return if (conditionResult.bool.value) {
            evaluate(expr.thenBranch)
        } else {
            evaluate(expr.elseBranch)
        }
    }

    override fun visitLiteralExpr(expr: LiteralExpr): StarValue {
        return when (val literalValue = expr.value) {
            is String -> StarStr(literalValue)
            is Int -> StarInt(literalValue)
            is Float -> StarFloat(literalValue)
            else -> throw RuntimeError(message = "unsupported literal value '$literalValue'")
        }
    }

    override fun visitUnaryExpr(expr: UnaryExpr): StarValue {
        val right = evaluate(expr.right)
        return if (expr.operator.type == MINUS) {
            when (right) {
                is StarInt -> StarInt(-right.value)
                is StarFloat -> StarFloat(-right.value)
                else -> throw RuntimeError(
                    token = expr.operator,
                    message = "operand '$right' is not a valid operand for unary operator '-' (minus)",
                )
            }
        } else if (expr.operator.type == PLUS) {
            when (right) {
                is StarInt -> StarInt(+right.value)
                is StarFloat -> StarFloat(+right.value)
                else -> throw RuntimeError(
                    token = expr.operator,
                    message = "operand '$right' is not a valid operand for unary operator '+' (plus)",
                )
            }
        } else if (expr.operator.type == TILDE) {
            if (right is StarInt) StarInt(right.value.inv())
            else throw RuntimeError(
                token = expr.operator,
                message = "operand '$right' is not a valid operand for unary operator '~' (tilde)",
            )
        } else if (expr.operator.type == NOT) {
            // Per the spec, 'not' is not a unary expression, but it seems to work...
            (!right.bool.value).toStarBool()
        } else throw RuntimeError(
            token = expr.operator,
            message = "Unsupported operator type '${expr.operator.type}'",
        )
    }

    override fun visitVariableExpr(expr: VariableExpr): StarValue {
        if (expr.name.type != IDENTIFIER) throw RuntimeError(
            token = expr.name,
            message = "VariableExpr '${expr.name}' must be of type '${IDENTIFIER}'",
        )

        return when (expr.name.lexeme) {
            "True" -> StarBool.True
            "False" -> StarBool.False
            "None" -> StarNoneValue
            else -> environment.get(expr.name)
        }
    }

    override fun visitAttributeExpr(expr: AttributeExpr): StarValue {
        val value = evaluate(expr.callee)
        if (value !is StarHasAttributes) throw RuntimeError(
            token = expr.name,
            message = "value ${value.str.value} of type ${value.type.value} doesn't support having attributes",
        )
        val attr = value.attr(expr.name.lexeme) ?: throw RuntimeError(
            token = expr.name,
            message = "Attribute '${expr.name.lexeme}' doesn't exist on type '${value.type.value}'",
        )

        return attr
    }

    override fun visitListExpr(expr: ListExpr): StarValue {
        return StarList(
            contents = mutableListOf(*expr.elements.map { evaluate(it) }.toTypedArray())
        )
    }

    override fun visitDictExpr(expr: DictExpr): StarValue {
        return StarDict(
            contents = mutableMapOf(*expr.entries.map { Pair(evaluate(it.first), evaluate(it.second)) }.toTypedArray())
        )
    }

    override fun visitTupleExpr(expr: TupleExpr): StarValue {
        return StarTuple(
            contents = listOf(*expr.elements.map { evaluate(it) }.toTypedArray()),
        )
    }

    override fun visitSubscriptExpr(expr: SubscriptExpr): StarValue {
        val arg = evaluate(expr.argument)

        fun unhandledIndexOp(value: StarValue): Nothing = throw RuntimeError(
            message = "unhandled index operation ${value.type.value}[${arg.type.value}]",
        )

        fun incorrectType(value: StarValue, expected: String): Nothing = throw RuntimeError(
            message = "got ${value.type.value}, want $expected"
        )

        return when (expr.callee) {
            is VariableExpr -> {
                return when (val value = environment.get(expr.callee.name)) {
                    // sequence + dict + str + bytes
                    is StarSequence -> {
                        if (arg !is StarInt) incorrectType(arg, "int")
                        val idx1 = subscriptIndex(arg.value, value.len().value)
                        value[idx1]
                    }

                    is StarStr -> {
                        if (arg !is StarInt) throw RuntimeError(message = "got ${value.type.value}, want int")
                        val idx = subscriptIndex(arg.value, value.value.length)
                        value[idx]
                    }

                    // TODO: Support StarBytes

                    is StarDict -> {
                        if (arg is StarList || arg is StarDict) throw RuntimeError(
                            message = "unhashable type: ${arg.type.value}",
                        )
                        value.contents[arg] ?: throw RuntimeError(message = "key ${arg.str.value} not in dict")
                    }

                    else -> unhandledIndexOp(value)
                }
            }

            is ListExpr -> {
                if (arg !is StarInt) throw RuntimeError(message = "list index: got ${arg.type.value}, want int")
                val idx = subscriptIndex(arg.value, expr.callee.elements.size)
                val list = evaluate(expr.callee) as StarList
                list[idx]
            }

            is TupleExpr -> {
                if (arg !is StarInt) throw RuntimeError(message = "tuple index: got ${arg.type.value}, want int")
                val idx = subscriptIndex(arg.value, expr.callee.elements.size)
                val tuple = evaluate(expr.callee) as StarTuple
                tuple[idx]
            }

            is DictExpr -> {
                if (arg is StarList || arg is StarDict) throw RuntimeError(
                    message = "unhashable type: ${arg.type.value}",
                )
                val dict = evaluate(expr.callee) as StarDict
                dict.contents[arg] ?: StarNoneValue
            }

            // Shouldn't ListExpr be a LiteralExpr?
            is LiteralExpr -> {
                if (arg !is StarInt) throw RuntimeError(message = "subscript expression must be an integer")
                val value = evaluate(expr.callee)
                if (value !is StarStr) throw RuntimeError(
                    message = "subscript expression must be a str (found ${value.type.value})",
                )
                val idx = subscriptIndex(arg.value, value.len().value)
                return value[idx]
            }

            else -> throw RuntimeError(
                message = "subscript expression must be a variable or list",
            )
        }
    }

    private fun execute(stmt: Stmt) {
        stmt.accept(this)
    }

    private fun executeStatementInEnvironment(statements: List<Stmt>, environment: Environment) {
        val previousEnvironment = this.environment
        try {
            this.environment = environment
            for (stmt in statements) {
                execute(stmt)
            }
        } finally {
            this.environment = previousEnvironment
        }
    }

    private fun evaluateExpressionInEnvironment(expr: Expr, environment: Environment): StarValue {
        val previousEnvironment = this.environment
        var retval: StarValue = StarNoneValue
        try {
            this.environment = environment
            retval = evaluate(expr)
        } finally {
            this.environment = previousEnvironment
        }
        return retval
    }

    private fun evaluate(expr: Expr): StarValue = expr.accept(this)

    override fun visitExprStmt(stmt: ExprStmt) {
        val evaluatedValue = evaluate(stmt.expr)
        if (!insidePrintStmt) {
            if (evaluatedValue !is StarNoneValue) {
                // FIXME: should probably use str() or repr() here
                onOutput(evaluatedValue.str.value + "\n")
            }
        }
    }

    override fun visitAssignStmt(stmt: AssignStmt) {
        when (stmt.lhs) {
            is VariableExpr -> {
                // First, see if the target variable is already present in one of the parent scopes
                var currentEnvironment: Environment? = environment
                while (currentEnvironment?.has(stmt.lhs.name.lexeme) == false) {
                    if (currentEnvironment.parent == null) break
                    currentEnvironment = currentEnvironment.parent
                }

                if (currentEnvironment == null) throw RuntimeError(
                    token = stmt.lhs.name,
                    message = "Variable '${stmt.lhs.name}' is not defined",
                )

                // TODO: Handle PLUS_EQUAL, MINUS_EQUAL, STAR_EQUAL, SLASH_EQUAL, PERCENT_EQUAL
                val newValue = evaluate(stmt.rhs)

                currentEnvironment.set(stmt.lhs.name.lexeme, newValue)
            }

            is SubscriptExpr -> {
                val value = evaluate(stmt.rhs)
                val target = evaluate(stmt.lhs.callee)
                if (target is StarTuple) throw RuntimeError(
                    token = stmt.lhs.closingBracket, // TODO: report something as span, not a single token (like starlark-go)
                    message = "Tuple value does not support item assignment",
                )
                if (target !is StarList) throw RuntimeError(
                    token = stmt.lhs.closingBracket,
                    message = "Subscript target must be a mutable list (found ${target::class.simpleName})",
                )
                val starIdx = evaluate(stmt.lhs.argument)
                if (starIdx !is StarInt) throw RuntimeError(
                    token = stmt.lhs.closingBracket, // TODO: report something as span, not a single token (like starlark-go)
                    message = "Subscript argument must be an integer",
                )
                val idx = starIdx.value
                if (idx < 0 && idx >= -target.size) target.contents[target.size - abs(idx)] = value
                else if (idx < target.size) target.contents[idx] = value
                else throw RuntimeError(
                    token = stmt.lhs.closingBracket, // TODO: report something as span, not a single token (like starlark-go)
                    message = "List index $idx out of range [${-target.size}:${target.size - 1}]",
                )
            }
        }
    }

    override fun visitDefStmt(stmt: DefStmt) {
        val function = StarFunction(
            name = stmt.name.lexeme,
            implementation = { interpreter: EvaluatorVisitor, args: StarTuple, _: StarDict ->
                val formalParameters = stmt.params
                if (formalParameters.size != args.size) {
                    throw RuntimeError(
                        token = stmt.name,
                        message = "Function ${stmt.name.lexeme} expects ${formalParameters.size} parameters, got ${args.size}",
                    )
                }

                val newEnvironment = Environment(parent = environment, name = "function ${stmt.name.lexeme}")
                for ((index, formalParameter) in formalParameters.withIndex()) {
                    newEnvironment.set(formalParameter.lexeme, args[index])
                    // TODO: pass kwargs
                }
                try {
                    interpreter.executeStatementInEnvironment(statements = stmt.body, environment = newEnvironment)
                } catch (`return`: Return) {
                    return@StarFunction `return`.value
                }
                return@StarFunction StarNoneValue
            },
        )

        environment.set(
            name = stmt.name.lexeme,
            value = function,
        )
    }

    override fun visitIfStmt(stmt: IfStmt) {
        val evalResult = evaluate(stmt.condition)
        if (evalResult.bool.value) {
            for (stmt in stmt.thenBranch) {
                execute(stmt)
            }
            return
        }

        for ((condition, branch) in stmt.elifBranches) {
            val evalResult = evaluate(condition)
            if (evalResult.bool.value) {
                for (stmt in branch) {
                    execute(stmt)
                }
                return
            }
        }

        for (stmt in stmt.elseBranch ?: emptyList()) {
            execute(stmt)
        }
    }

    override fun visitForStmt(stmt: ForStmt) {
        val iterable = evaluate(stmt.iterable) // evaluates to e.g. StarRange
        if (iterable !is StarCollection) {
            throw RuntimeError(message = "${iterable.type.value} value is not iterable")
        }
        val iterator = iterable.iterator()
        while (iterator.hasNext()) {
            val value = iterator.next()
            environment.set(stmt.iterator.lexeme, value)

            try {
                for (stmt in stmt.body) {
                    execute(stmt)
                }
            } catch (_: Break) {
                break
            } catch (_: Continue) {
                continue
            }
        }
    }

    override fun visitWhileStmt(stmt: WhileStmt) {
        while (evaluate(stmt.condition).bool.value) {
            try {
                for (stmt in stmt.body) {
                    execute(stmt)
                }
            } catch (_: Break) {
                break
            } catch (_: Continue) {
                continue
            }
        }
    }

    override fun visitReturnStmt(stmt: ReturnStmt) {
        val value = if (stmt.expr != null) evaluate(stmt.expr) else StarNoneValue
        throw Return(value)
    }

    override fun visitBreakStmt(stmt: BreakStmt) {
        throw Break()
    }

    override fun visitContinueStmt(stmt: ContinueStmt) {
        throw Continue()
    }

    override fun visitPassStmt(stmt: PassStmt) {
        // no-op
    }
}

internal fun isEqual(left: Any?, right: Any?): StarBool {
    if (left == null && right == null) return StarBool.True
    if (left == null) return StarBool.False
    return (left == right).toStarBool()
}

internal fun isNotEqual(left: Any?, right: Any?): StarBool {
    return (!isEqual(left, right).value).toStarBool()
}

public class RuntimeError(
    public val token: Token? = null,
    public override val message: String,
) : RuntimeException(message)

/**
 * Sentinel exception which represents returning from a function call.
 */
private class Return(
    val value: StarValue,
) : RuntimeException()

/**
 * Sentinel exception which represents immediately exiting the current loop.
 */
private class Break : RuntimeException()

/**
 * Sentinel exception which represents immediately skipping the current loop iteration.
 */
private class Continue : RuntimeException()

