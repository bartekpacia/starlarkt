package tech.pacia.starlarkt.interpreter

import kotlin.jvm.JvmInline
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

        throw RuntimeError(name, "Identifier '${name.lexeme}' is undefined")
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
        globals.set(
            name = "str",
            value = StarBuiltinFunction("str", null) { _, _, args, _ ->
                val argCount = 1
                if (args.size != argCount) throw RuntimeError(
                    message = "str: got ${args.size} arguments, want $argCount",
                )
                return@StarBuiltinFunction args.contents.first().str
            },
        )
        globals.set(
            /**
             * Returns a printable representation of this object.
             *
             * See [`object.__repr__`](https://docs.python.org/3/reference/datamodel.html#object.__repr__) in Python Documentation.
             *
             * @see <a href="https://docs.python.org/3/library/functions.html#repr">Built-in Functions | repr (Python Documentation)</a>
             */
            name = "repr",
            value = StarBuiltinFunction("repr", null) { _, _, args, _ ->
                val argCount = 1
                if (args.size != argCount) throw RuntimeError(
                    message = "repr: got ${args.size} arguments, want $argCount",
                )
                val arg = args.contents.first()
                return@StarBuiltinFunction arg.str
            },
        )
        globals.set(
            name = "type",
            value = StarBuiltinFunction("type", null) { _, _, args, _ ->
                val argCount = 1
                if (args.size != argCount) throw RuntimeError(
                    message = "type: got ${args.size} arguments, want $argCount",
                )
                return@StarBuiltinFunction args.contents.first().type
            },
        )
        globals.set(
            name = "dir",
            value = StarBuiltinFunction("dir", null) { _, _, args, _ ->
                val argCount = 1
                if (args.size != argCount) throw RuntimeError(
                    message = "dir: got ${args.size} arguments, want $argCount",
                )
                val value = args.contents.first()
                val attrs = mutableListOf<StarValue>()
                if (value is StarHasAttributes) attrs.addAll(value.attrNames())
                return@StarBuiltinFunction StarList(contents = attrs)
            },
        )
        globals.set(
            name = "set",
            value = StarBuiltinFunction("set", null) { _, _, args, kwargs ->
                val maxArgCount = 1
                if (kwargs.contents.isNotEmpty()) throw RuntimeError(message = "set: unexpected keyword arguments")
                if (args.size > maxArgCount) throw RuntimeError(
                    message = "set: got ${args.size} arguments, want at most $maxArgCount",
                )
                val contents = mutableSetOf<StarValue>()
                if (args.size == 1) {
                    val arg = args[0] as? StarCollection ?: throw RuntimeError(
                        message = "set: for parameter 1: got ${args[0].type.str.value}, want iterable"
                    )
                    for (item in arg.iterator()) {
                        contents.add(item)
                    }
                }
                return@StarBuiltinFunction StarSet(contents = contents)
            },
        )
        globals.set(
            name = "range",
            value = StarBuiltinFunction("range", null) { _, _, args, _ ->
                val minArgCount = 1
                val maxArgCount = 3

                when (args.size) {
                    minArgCount -> {
                        return@StarBuiltinFunction StarRange(end = extractArg<StarInt>(args, 0).value)
                    }

                    2 -> {
                        return@StarBuiltinFunction StarRange(
                            start = extractArg<StarInt>(args, 0).value,
                            end = extractArg<StarInt>(args, 1).value,
                        )
                    }

                    maxArgCount -> {
                        return@StarBuiltinFunction StarRange(
                            start = extractArg<StarInt>(args, 0).value,
                            end = extractArg<StarInt>(args, 1).value,
                            step = extractArg<StarInt>(args, 2).value,
                        )
                    }

                    else -> {
                        val quantifier = if (args.size < minArgCount) "least" else "most"
                        val argCount = if (args.size < minArgCount) minArgCount else maxArgCount
                        throw RuntimeError(
                            message = "range: got ${args.size} arguments, want at $quantifier: $argCount",
                        )
                    }
                }
            },
        )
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
            TokenType.OR -> {
                if (left.bool.value) StarBool.True
                else if (right.bool.value) StarBool.True
                else StarBool.False
            }

            TokenType.AND -> {
                if (!left.bool.value) StarBool.False
                else if (!right.bool.value) StarBool.False
                else StarBool.True
            }

            TokenType.MINUS -> {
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

            TokenType.SLASH -> {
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

            TokenType.STAR -> {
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

            TokenType.PLUS -> {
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
                        message = "operands '$left' (${(left::class.simpleName)}) and '$right' (${(right::class.simpleName)}) aren't supported by operator '+' (plus)",
                    )
                }
            }

            TokenType.GREATER -> {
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

            TokenType.GREATER_EQUAL -> {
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

            TokenType.LESS -> {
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

            TokenType.LESS_EQUAL -> {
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

            TokenType.PERCENT -> {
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

            TokenType.LESS_LESS -> {
                if (left is StarInt && right is StarInt) StarInt(left.value shl right.value)
                else throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '<<' (left-shift)",
                )
            }

            TokenType.GREATER_GREATER -> {
                if (left is StarInt && right is StarInt) StarInt(left.value shr right.value)
                else throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '>>' (left-right)",
                )
            }

            TokenType.SLASH_SLASH -> {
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

            TokenType.NOT_EQUAL -> {
                return isNotEqual(left, right)
            }

            TokenType.EQUAL_EQUAL -> {
                return isEqual(left, right)
            }

            TokenType.PIPE -> {
                if (left !is StarInt || right !is StarInt) throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '|' (pipe)",
                )
                return StarInt(left.value or right.value)
            }

            TokenType.CARET -> {
                if (left !is StarInt || right !is StarInt) throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '^' (caret)",
                )
                return StarInt(left.value xor right.value)
            }

            TokenType.AMP -> {
                if (left !is StarInt || right !is StarInt) throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator '&' (and)",
                )
                return StarInt(left.value and right.value)
            }

            TokenType.IN -> {
                if (right is StarStr) return (right.contains(left))
                if (right is StarCollection) return right.contains(left)
                throw RuntimeError(
                    token = expr.operator,
                    message = "operands '$left' and '$right' aren't supported by operator 'in'",
                )
            }

            TokenType.NOT_IN -> {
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

    override fun visitGroupingExpr(expr: GroupingExpr): StarValue {
        return evaluate(expr.expr)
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
        return if (expr.operator.type == TokenType.MINUS) {
            when (right) {
                is StarInt -> StarInt(-right.value)
                is StarFloat -> StarFloat(-right.value)
                else -> throw RuntimeError(
                    token = expr.operator,
                    message = "operand '$right' is not a valid operand for unary operator '-' (minus)",
                )
            }
        } else if (expr.operator.type == TokenType.PLUS) {
            when (right) {
                is StarInt -> StarInt(+right.value)
                is StarFloat -> StarFloat(+right.value)
                else -> throw RuntimeError(
                    token = expr.operator,
                    message = "operand '$right' is not a valid operand for unary operator '+' (plus)",
                )
            }
        } else if (expr.operator.type == TokenType.TILDE) {
            if (right is StarInt) StarInt(right.value.inv())
            else throw RuntimeError(
                token = expr.operator,
                message = "operand '$right' is not a valid operand for unary operator '~' (tilde)",
            )
        } else if (expr.operator.type == TokenType.NOT) {
            // Per the spec, 'not' is not a unary expression, but it seems to work...
            (!right.bool.value).toStarBool()
        } else throw RuntimeError(
            token = expr.operator,
            message = "Unsupported operator type '${expr.operator.type}'",
        )
    }

    override fun visitVariableExpr(expr: VariableExpr): StarValue {
        if (expr.name.type != TokenType.IDENTIFIER) throw RuntimeError(
            token = expr.name,
            message = "VariableExpr '${expr.name}' must be of type '${TokenType.IDENTIFIER}'",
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

        return when (expr.callee) {
            is VariableExpr -> {
                return when (val value = environment.get(expr.callee.name)) {
                    is StarStr -> {
                        if (arg !is StarInt) throw RuntimeError(message = "got str, want int")
                        val idx = subscriptIndex(arg.value, value.value.length)
                        value[idx]
                    }

                    is StarList -> {
                        if (arg !is StarInt) throw RuntimeError(message = "got str, want int")
                        val idx = subscriptIndex(arg.value, value.size)
                        value.contents[idx]
                    }

                    is StarTuple -> {
                        if (arg !is StarInt) throw RuntimeError(message = "got str, want int")
                        val idx = subscriptIndex(arg.value, value.size)
                        value[idx]
                    }

                    is StarDict -> {
                        if (arg is StarList || arg is StarDict) throw RuntimeError(
                            message = "unhashable type: ${arg.type.value}",
                        )
                        value.contents[arg] ?: throw RuntimeError(message = "key ${arg.str.value} not in dict")
                    }

                    else -> throw RuntimeError(
                        message = "unhandled index operation ${value.type.value}[${arg.type.value}]",
                    )
                }
            }

            is ListExpr -> {
                if (arg !is StarInt) throw RuntimeError(message = "subscript expression must be an integer")
                val idx = arg.value
                evaluate(expr.callee.elements[idx])
            }

            // Shouldn't ListExpr be a LiteralExpr?
            is LiteralExpr -> {
                if (arg !is StarInt) throw RuntimeError(message = "subscript expression must be an integer")
                val idx = arg.value
                val value = evaluate(expr.callee)
                if (value !is StarStr) throw RuntimeError(
                    message = "subscript expression must be a StarStr (found ${value::class.simpleName})",
                )
                // val value = expr.callee.value as StarStr
                val actualIndex = if (idx < 0 && idx >= -value.length) value.length - abs(idx)
                else if (idx < value.length) idx
                else throw RuntimeError(
                    message = "string index $idx out of range [${-value.length}:${value.length - 1}]",
                )
                return value[actualIndex]
            }

            else -> throw RuntimeError(
                message = "subscript expression must be a variable or list",
            )
        }
    }

    private fun execute(stmt: Stmt) {
        stmt.accept(this)
    }

    private fun executeBlock(statements: List<Stmt>, environment: Environment) {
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

    private fun evaluate(expr: Expr?): StarValue {
        if (expr == null) throw RuntimeError(message = "expression to evaluate must not be null")
        return expr.accept(this)
    }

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
            implementation = { interpreter: EvaluatorVisitor, args: StarTuple, kwargs: StarDict ->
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
                    interpreter.executeBlock(statements = stmt.body, environment = newEnvironment)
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

    override fun visitPassStmt(stmt: PassStmt) {}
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

/**
 * The interface that all types in Starlark must implement.
 *
 * Starlark has 11 [core data types](https://github.com/bazelbuild/starlark/blob/master/spec.md#data-types).
 * An application that embeds the Starlark interpreter may define additional types that behave like Starlark values.
 */
public interface StarValue {
    abstract override fun toString(): String

    /**
     * Returns a string version of this object.
     *
     * See [`object.__str__`](https://docs.python.org/3/reference/datamodel.html#object.__str__) in Python Documentation.
     *
     * @see <a href="https://docs.python.org/3/library/functions.html#func-str">Built-in Functions | str (Python Documentation)</a>
     */
    public val str: StarStr

    /**
     * Return a type of this object.
     *
     * @see <a href="https://docs.python.org/3/library/functions.html#type">Built-in Functions | type (Python Documentation)</a>
     */
    public val type: StarStr


    /**
     * Return a Boolean value, i.e., one of `True` or `False`.
     *
     * @see <a href="https://docs.python.org/3/library/functions.html#bool">Built-in Functions | bool (Python Documentation)</a>
     */
    public val bool: StarBool
}

public interface StarCallable {
    public val name: String
    public fun call(
        interpreter: EvaluatorVisitor,
        args: StarTuple,
        kwargs: StarDict,
    ): StarValue
}

/**
 * A data structure of a defined length that contains multiple elements.
 *
 * - Element membership can be tested using the `in` operator.
 * - Elements can be processed in a `for` loop or comprehension
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#collection-types">Collection types (Starlark Spec)</a>
 */
public interface StarCollection {
    public fun len(): StarInt
    public fun contains(other: StarValue): StarBool
    public fun iterator(): Iterator<StarValue>
}

/**
 * The interface of types that may have attributes, i.e., fields and methods.
 *
 * Attributes may be read by a dot expression (`y = x.f`).
 * Attribute names may be listed using the built-in `dir` function.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#dot-expressions">Dot expressions (Starlark Spec)</a>
 */
public interface StarHasAttributes {
    public fun attr(name: String): StarValue?
    public fun attrNames(): List<StarValue>
}

/**
 * A distinguished value used to indicate the absence of any other value.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#none">Data types | None (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#the-null-object">Other Built-in Types | The Null Object (Python Documentation)</a>
 */
public object StarNoneValue : StarValue {
    override fun toString(): String = "StarNoneValue"
    override val str: StarStr = "None".toStarStr()
    override val type: StarStr = "NoneType".toStarStr()
    override val bool: StarBool = StarBool.False
}

/**
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#booleans">Data types | bool (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#boolean-type-bool">Boolean Type | bool (Python Documentation)</a>
 */
public sealed class StarBool(public val value: Boolean) : StarValue {
    override fun toString(): String = "StarBoolean:$value"
    override val str: StarStr = (if (value) "True" else "False").toStarStr()
    override val type: StarStr = "bool".toStarStr()
    override val bool: StarBool = this

    public data object True : StarBool(true)
    public data object False : StarBool(false)

    public operator fun not(): StarBool = if (value) False else True
}

private fun Boolean.toStarBool(): StarBool = if (this) StarBool.True else StarBool.False

/**
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#integers">Data types | Integers (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#numeric-types-int-float-complex">Numeric Types – int, float, complex (Python Documentation)</a>
 */
@JvmInline
public value class StarInt(
    public val value: Int,
) : StarValue {
    override fun toString(): String = "StarInt:$value"
    override val str: StarStr
        get() = value.toString().toStarStr()
    override val type: StarStr
        get() = "int".toStarStr()
    override val bool: StarBool
        get() = (value != 0).toStarBool()

    public operator fun plus(other: StarInt): StarInt = StarInt(this.value + other.value)
    public operator fun plus(other: StarFloat): StarFloat = StarFloat(this.value + other.value)
    public operator fun minus(other: StarInt): StarInt = StarInt(this.value - other.value)
    public operator fun times(other: StarInt): StarInt = StarInt(this.value * other.value)
    public operator fun times(other: StarFloat): StarFloat = StarFloat(this.value * other.value)
    public operator fun div(other: StarInt): StarInt = StarInt(this.value / other.value)
    public operator fun rem(other: StarInt): StarInt = StarInt(this.value % other.value)
}

/**
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#floating-point-numbers">Data types | Floating-point numbers (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#numeric-types-int-float-complex">Numeric Types – int, float, complex (Python Documentation)</a>
 */
@JvmInline
public value class StarFloat(
    public val value: Float,
) : StarValue {
    override fun toString(): String = "StarFloat:$value"
    override val str: StarStr
        get() = value.toString().toStarStr()
    override val type: StarStr
        get() = "float".toStarStr()
    override val bool: StarBool
        get() = (value != 0.0f).toStarBool()

    public operator fun plus(other: StarFloat): StarFloat = StarFloat(this.value + other.value)
    public operator fun plus(other: StarInt): StarFloat = StarFloat(this.value + other.value)
    public operator fun minus(other: StarInt): StarFloat = StarFloat(this.value - other.value)
    public operator fun minus(other: StarFloat): StarFloat = StarFloat(this.value - other.value)
    public operator fun times(other: StarFloat): StarFloat = StarFloat(this.value * other.value)
    public operator fun times(other: StarInt): StarFloat = StarFloat(this.value * other.value)
    public operator fun div(other: StarFloat): StarFloat = StarFloat(this.value / other.value)
    public operator fun rem(other: StarFloat): StarFloat = StarFloat(this.value % other.value)
}

/**
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#strings">Data types | Strings (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#text-sequence-type-str">Text Sequence Type | str (Python Documentation)</a>
 */
@JvmInline
public value class StarStr(
    public val value: String,
) : StarValue, StarHasAttributes {
    override fun toString(): String = "StarStr:$value"
    override val str: StarStr
        get() = value.quote().toStarStr()
    override val type: StarStr
        get() = "str".toStarStr()
    override val bool: StarBool
        get() = (value.isNotEmpty()).toStarBool()

    public val length: Int
        get() = value.length

    public operator fun plus(other: StarStr): StarStr = StarStr(this.value + other.value)
    public operator fun get(index: Int): StarStr = StarStr(value[index].toString())

    override fun attr(name: String): StarValue {
        val function = methods[name] ?: throw RuntimeError(message = "attribute '$name' not found in '${this}'")
        return function.bindReceiver(this)
    }

    override fun attrNames(): List<StarValue> = attrNames(methods)

    public fun len(): StarInt = value.length.toStarInt()

    public fun contains(other: StarValue): StarBool {
        if (other !is StarStr) {
            throw RuntimeError(message = "'in <str>' requires str as left operand, not ${other.type.value}")
        }
        return (other.value in value).toStarBool()
    }

    public companion object {
        public val methods: Map<String, StarBuiltinFunction<StarStr>> = mapOf(
            "upper" to StarBuiltinFunction("upper") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                return@StarBuiltinFunction fn.receiver.value.uppercase().toStarStr()
            },
            "lower" to StarBuiltinFunction("lower") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                return@StarBuiltinFunction fn.receiver.value.lowercase().toStarStr()
            },
            "capitalize" to StarBuiltinFunction("capitalize") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                return@StarBuiltinFunction if (s.isEmpty()) {
                    "".toStarStr()
                } else {
                    (s.take(1).uppercase() + s.substring(1).lowercase()).toStarStr()
                }
            },
            "title" to StarBuiltinFunction("title") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                var newWord = true
                val sb = StringBuilder(s.length)
                for (ch in s) {
                    if (ch.isLetter()) {
                        if (newWord) {
                            sb.append(ch.uppercaseChar())
                            newWord = false
                        } else {
                            sb.append(ch.lowercaseChar())
                        }
                    } else {
                        sb.append(ch)
                        newWord = true
                    }
                }
                return@StarBuiltinFunction sb.toString().toStarStr()
            },
            "islower" to StarBuiltinFunction("islower") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                var hasCased = false
                for (ch in s) {
                    if (ch.isLetter()) {
                        hasCased = true
                        if (ch != ch.lowercaseChar()) return@StarBuiltinFunction false.toStarBool()
                    }
                }
                return@StarBuiltinFunction (hasCased && s.any { it.isLetter() }).toStarBool()
            },
            "isupper" to StarBuiltinFunction("isupper") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                var hasCased = false
                for (ch in s) {
                    if (ch.isLetter()) {
                        hasCased = true
                        if (ch != ch.uppercaseChar()) return@StarBuiltinFunction false.toStarBool()
                    }
                }
                return@StarBuiltinFunction (hasCased && s.any { it.isLetter() }).toStarBool()
            },
            "istitle" to StarBuiltinFunction("istitle") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                var hasCased = false
                var newWord = true
                for (ch in s) {
                    if (ch.isLetter()) {
                        hasCased = true
                        if (newWord) {
                            if (ch != ch.uppercaseChar()) return@StarBuiltinFunction false.toStarBool()
                            newWord = false
                        } else {
                            if (ch != ch.lowercaseChar()) return@StarBuiltinFunction false.toStarBool()
                        }
                    } else {
                        newWord = true
                    }
                }
                return@StarBuiltinFunction hasCased.toStarBool()
            },
            // Character classes
            "isalpha" to StarBuiltinFunction("isalpha") { _, fn, _, _ ->
                val s = fn.receiver?.value ?: throw RuntimeError(message = "receiver must not be null")
                if (s.isEmpty()) return@StarBuiltinFunction StarBool.False
                return@StarBuiltinFunction s.all { it.isLetter() }.toStarBool()
            },
            "isdigit" to StarBuiltinFunction("isdigit") { _, fn, _, _ ->
                val s = fn.receiver?.value ?: throw RuntimeError(message = "receiver must not be null")
                if (s.isEmpty()) return@StarBuiltinFunction StarBool.False
                return@StarBuiltinFunction s.all { it.isDigit() }.toStarBool()
            },
            "isalnum" to StarBuiltinFunction("isalnum") { _, fn, _, _ ->
                val s = fn.receiver?.value ?: throw RuntimeError(message = "receiver must not be null")
                if (s.isEmpty()) return@StarBuiltinFunction StarBool.False
                return@StarBuiltinFunction s.all { it.isLetterOrDigit() }.toStarBool()
            },
            "isspace" to StarBuiltinFunction("isspace") { _, fn, _, _ ->
                val s = fn.receiver?.value ?: throw RuntimeError(message = "receiver must not be null")
                if (s.isEmpty()) return@StarBuiltinFunction StarBool.False
                return@StarBuiltinFunction s.all { it.isWhitespace() }.toStarBool()
            },
        )
    }
}

private fun String.toStarStr(): StarStr = StarStr(this)

private fun Int.toStarInt(): StarInt = StarInt(this)

internal inline fun <reified T : StarValue> starTypeName(): String = when (T::class) {
    StarInt::class -> "int"
    StarFloat::class -> "float"
    StarStr::class -> "str"
    StarBool::class -> "bool"
    StarTuple::class -> "tuple"
    StarList::class -> "list"
    StarFunction::class -> "function"
    StarBuiltinFunction::class -> "builtin_function_or_method"
    StarRange::class -> "range"
    else -> "unknown" // See KT-80751
}

internal inline fun <reified T : StarValue> extractArg(args: StarTuple, index: Int): T {
    return args.contents[index] as? T ?: throw RuntimeError(
        message = "range: for parameter ${index + 1}: got ${args.contents[index].type.value}, want ${starTypeName<T>()}",
    )
}

internal fun subscriptIndex(idx: Int, size: Int): Int {
    if (idx < 0) {
        return size + idx
    } else if (idx >= size) {
        throw RuntimeError(message = "index $idx out of range [${-size}:${size - 1}]")
    }
    return idx
}

/**
 * A list is a mutable sequence of values.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#lists">Data types | Lists (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#lists">Sequence Types | list (Python Documentation)</a>
 */
@JvmInline
public value class StarList(
    public val contents: MutableList<StarValue> = mutableListOf(),
) : StarValue, StarHasAttributes, StarCollection {
    override fun toString(): String = "StarList:$contents"
    override val str: StarStr
        get() = toStr(contents).toStarStr()
    override val type: StarStr
        get() = "list".toStarStr()
    override val bool: StarBool
        get() = (contents.isNotEmpty()).toStarBool()

    public val size: Int
        get() = contents.size

    private fun toStr(list: List<StarValue>): String {
        return buildString {
            append("[")
            for (i in list.indices) {
                val element = list[i]
                val isLast = i == list.size - 1
                append(element.str.value)
                if (!isLast) append(", ")
            }
            append("]")
        }
    }

    override fun attr(name: String): StarValue {
        val function = methods[name] ?: throw RuntimeError(message = "attribute '$name' not found in '${this}'")
        return function.bindReceiver(this)
    }

    override fun attrNames(): List<StarValue> = attrNames(methods)

    override fun len(): StarInt = contents.size.toStarInt()

    override fun contains(other: StarValue): StarBool = (other in contents).toStarBool()

    override fun iterator(): Iterator<StarValue> = contents.iterator()

    public companion object {
        public val methods: Map<String, StarBuiltinFunction<StarList>> = mapOf(
            "clear" to StarBuiltinFunction("clear") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                fn.receiver.contents.clear()
                return@StarBuiltinFunction StarNoneValue
            },
            "append" to StarBuiltinFunction("append") { _, fn, args, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                fn.receiver.contents.add(args[0])
                return@StarBuiltinFunction StarNoneValue
            },
            "extend" to StarBuiltinFunction("extend") { _, fn, args, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                if (args.size != 1) throw RuntimeError(message = "extend: got ${args.size} arguments, want 1")

                val iterable = args[0] as? StarCollection ?: throw RuntimeError(
                    message = "extend: got ${args[0].type.value}, want iterable",
                )
                for (item in iterable.iterator()) {
                    fn.receiver.contents.add(item)
                }
                return@StarBuiltinFunction StarNoneValue
            },
            "index" to StarBuiltinFunction("index") { _, fn, args, _ ->
                val receiver = fn.receiver ?: throw RuntimeError(message = "receiver must not be null")
                val minArgCount = 1
                val maxArgsCount = 3
                if (args.size !in minArgCount..maxArgsCount) {
                    val quantifier = if (args.size < minArgCount) "least" else "most"
                    val count = if (args.size < minArgCount) minArgCount else maxArgsCount
                    throw RuntimeError(message = "index: got ${args.size} arguments, want at $quantifier: $count")
                }
                val target = args[0]
                val n = receiver.size
                var start = 0
                var end = n
                if (args.size >= 2) {
                    val a1 = args[1]
                    if (a1 !is StarInt) throw RuntimeError(message = "index: for parameter 1: got ${a1.type.value}, want int")
                    start = a1.value
                }
                if (args.size == 3) {
                    val a2 = args[2]
                    if (a2 !is StarInt) throw RuntimeError(message = "index: for parameter 2: got ${a2.type.value}, want int")
                    end = a2.value
                }
                // normalize slice bounds like Python
                var i = if (start < 0) n + start else start
                var j = if (end < 0) n + end else end
                if (i < 0) i = 0
                if (i > n) i = n
                if (j < 0) j = 0
                if (j > n) j = n
                var k = i
                while (k < j) {
                    if (receiver.contents[k] == target) {
                        return@StarBuiltinFunction StarInt(k)
                    }
                    k++
                }
                throw RuntimeError(message = "index: value ${target.str.value} not in list")
            },
            "insert" to StarBuiltinFunction("insert") { _, fn, args, _ ->
                val receiver = fn.receiver ?: throw RuntimeError(message = "receiver must not be null")
                if (args.size != 2) throw RuntimeError(message = "insert: got ${args.size} arguments, want 2")
                val idxVal = args[0]
                if (idxVal !is StarInt) throw RuntimeError(message = "insert: for parameter 1: got ${idxVal.type.value}, want int")
                var i = idxVal.value
                val v = args[1]
                val n = receiver.size
                if (i < 0) i += n
                if (i < 0) i = 0
                if (i > n) i = n
                receiver.contents.add(i, v)
                return@StarBuiltinFunction StarNoneValue
            },
            "pop" to StarBuiltinFunction("pop") { _, fn, args, _ ->
                val receiver = fn.receiver ?: throw RuntimeError(message = "receiver must not be null")
                val n = receiver.size
                val minArgs = 0
                val maxArgs = 1
                if (args.size !in minArgs..maxArgs) {
                    val quantifier = if (args.size < minArgs) "least" else "most"
                    val count = if (args.size < minArgs) minArgs else maxArgs
                    throw RuntimeError(message = "pop: got ${args.size} arguments, want at $quantifier: $count")
                }
                if (n == 0) throw RuntimeError(message = "pop from empty list")
                var i = if (args.size == 1) {
                    val a0 = args[0]
                    if (a0 !is StarInt) throw RuntimeError(message = "pop: for parameter 1: got ${a0.type.value}, want int")
                    a0.value
                } else n - 1
                if (i < 0) i += n
                if (i !in 0..<n) throw RuntimeError(message = "pop index out of range")
                return@StarBuiltinFunction receiver.contents.removeAt(i)
            },
            "remove" to StarBuiltinFunction("remove") { _, fn, args, _ ->
                val receiver = fn.receiver ?: throw RuntimeError(message = "receiver must not be null")
                if (args.size != 1) throw RuntimeError(message = "remove: got ${args.size} arguments, want 1")
                val target = args[0]
                val it = receiver.contents.listIterator()
                while (it.hasNext()) {
                    val idx = it.nextIndex()
                    if (it.next() == target) {
                        receiver.contents.removeAt(idx)
                        return@StarBuiltinFunction StarNoneValue
                    }
                }
                throw RuntimeError(message = "remove: value ${target.str.value} not in list")
            },
        )
    }
}

/**
 * A dictionary is a mutable mapping from keys to values.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#dictionaries">Data types | Dictionaries (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#mapping-types-dict">Mapping Types | dict (Python Documentation)</a>
 */
@JvmInline
public value class StarDict(
    // Map keys must be hashable.
    // In Starlark, hashable values include None, Booleans, numbers, strings, and bytes, and tuples composed from hashable values.
    // Most mutable values, such as lists, dictionaries, and sets, are not hashable, unless they are frozen.
    // Attempting to use a non-hashable value as a key in a dictionary results in a dynamic error.
    // Idea: check hashability at insertion time.
    public val contents: MutableMap<StarValue, StarValue> = mutableMapOf(), // TODO: Make sure it preserves insertion order
) : StarValue, StarHasAttributes, StarCollection {
    override fun toString(): String = "StarDict:$contents"
    override val str: StarStr
        get() = toStr(contents).toStarStr()
    override val type: StarStr
        get() = StarStr("dict")
    override val bool: StarBool
        get() = contents.isNotEmpty().toStarBool()

    private fun toStr(map: Map<StarValue, StarValue>): String {
        return buildString {
            append("{")
            map.entries.forEachIndexed { i, (k, v) ->
                append(k.str.value)
                append(": ")
                append(v.str.value)
                if (i < map.size - 1) {
                    append(", ")
                }
            }
            append("}")
        }
    }

    override fun attr(name: String): StarValue {
        val function = methods[name] ?: throw RuntimeError(message = "attribute '$name' not found in '${this}'")
        return function.bindReceiver(this)
    }

    override fun attrNames(): List<StarValue> = attrNames(methods)

    override fun len(): StarInt = contents.size.toStarInt()

    override fun contains(other: StarValue): StarBool = (other in contents).toStarBool()

    override fun iterator(): Iterator<StarValue> = contents.keys.iterator()

    public companion object {
        public val methods: Map<String, StarBuiltinFunction<StarDict>> = mapOf(
            "clear" to StarBuiltinFunction("clear") { _, fn, args, kwargs ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                if (args.contents.isNotEmpty()) throw RuntimeError(message = "clear: got ${args.size} arguments, want 0")
                if (kwargs.contents.isNotEmpty()) throw RuntimeError(message = "clear: unexpected keyword arguments")
                fn.receiver.contents.clear()
                return@StarBuiltinFunction StarNoneValue
            },
        )
    }
}

internal fun attrNames(values: Map<String, StarValue>): List<StarStr> {
    return values.map { value -> value.key.toStarStr() }.sortedBy { name -> name.value }
}

/**
 * A tuple is an immutable sequence of values.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#tuples">Data types | Tuples (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#tuples">Sequence Types | tuple (Python Documentation)</a>
 */
@JvmInline
public value class StarTuple(
    public val contents: List<StarValue> = listOf(),
) : StarValue, StarHasAttributes, StarCollection {
    override fun toString(): String = "StarTuple:$contents"
    override val str: StarStr
        get() = toStr(contents).toStarStr()
    override val type: StarStr
        get() = "tuple".toStarStr()
    override val bool: StarBool
        get() = (contents.isNotEmpty()).toStarBool()

    public val size: Int
        get() = contents.size

    public operator fun get(index: Int): StarValue = contents[index]

    private fun toStr(list: List<StarValue>): String {
        return buildString {
            append("(")
            list.forEachIndexed { i, element ->
                append(element.str.value)
                val isLast = i == list.size - 1
                if (!isLast) append(", ")
            }
            append(")")
        }
    }

    override fun attr(name: String): StarValue? = null // Tuples have no methods.

    override fun attrNames(): List<StarValue> = emptyList()

    override fun len(): StarInt = contents.size.toStarInt()

    override fun contains(other: StarValue): StarBool = (other in contents).toStarBool()

    override fun iterator(): Iterator<StarValue> = contents.iterator()
}

@JvmInline
public value class StarSet(
    public val contents: MutableSet<StarValue> = mutableSetOf(),
) : StarValue, StarHasAttributes, StarCollection {
    override fun toString(): String = "StarSet:$contents"
    override val str: StarStr
        get() = toStr(contents).toStarStr()
    override val type: StarStr
        get() = "set".toStarStr()
    override val bool: StarBool
        get() = (contents.isNotEmpty()).toStarBool()

    private fun toStr(set: Set<StarValue>): String {
        return buildString {
            append("(")
            set.forEachIndexed { i, element ->
                append(element.str.value)
                val isLast = i == set.size - 1
                if (!isLast) append(", ")
            }
            append(")")
        }
    }

    override fun attr(name: String): StarValue {
        val function = methods[name] ?: throw RuntimeError(message = "attribute '$name' not found in '${this}'")
        return function.bindReceiver(this)
    }

    override fun attrNames(): List<StarValue> = attrNames(methods)

    override fun len(): StarInt = contents.size.toStarInt()

    override fun contains(other: StarValue): StarBool = (other in contents).toStarBool()

    override fun iterator(): Iterator<StarValue> = contents.iterator()

    public companion object {
        public val methods: Map<String, StarBuiltinFunction<StarSet>> = mapOf(
            "clear" to StarBuiltinFunction("clear") { _, fn, args, kwargs ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                if (args.contents.isNotEmpty()) throw RuntimeError(message = "clear: got ${args.size} arguments, want 0")
                if (kwargs.contents.isNotEmpty()) throw RuntimeError(message = "clear: unexpected keyword arguments")
                fn.receiver.contents.clear()
                return@StarBuiltinFunction StarNoneValue
            },
        )
    }
}

/**
 * Function implemented in Starlark.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#functions">Data types | Functions (Starlark Spec)</a>
 */
public class StarFunction(
    public override val name: String,
    private val implementation: (interpreter: EvaluatorVisitor, args: StarTuple, kwargs: StarDict) -> StarValue,
) : StarValue, StarCallable {
    override fun toString(): String = "Function:$name"
    override val str: StarStr = "<function $name>".toStarStr()
    override val type: StarStr = "function".toStarStr()
    override val bool: StarBool = StarBool.True

    override fun call(
        interpreter: EvaluatorVisitor,
        args: StarTuple,
        kwargs: StarDict,
    ): StarValue = implementation(interpreter, args, kwargs)
}

/**
 * Function or method implemented by the interpreter or host application (i.e., not implemented in Starlark).
 *
 * Also known as `builtin_function_or_method`.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#built-in-functions">Data types | Built-in functions (Starlark Spec)</a>
 */
public class StarBuiltinFunction<T : StarValue>(
    public override val name: String,
    public val receiver: T? = null,
    private val implementation: (
        interpreter: EvaluatorVisitor, fn: StarBuiltinFunction<T>, args: StarTuple, kwargs: StarDict,
    ) -> StarValue,
    /**
     * A receiver for bound methods, for example `"some_string".startswith`.
     */
) : StarValue, StarCallable {
    override fun toString(): String = "StarBuiltinFunction:$name"
    override val str: StarStr = "<built-in function $name>".toStarStr()
    override val type: StarStr = "builtin_function_or_method".toStarStr()
    override val bool: StarBool = StarBool.True

    override fun call(
        interpreter: EvaluatorVisitor,
        args: StarTuple,
        kwargs: StarDict,
    ): StarValue {
        return implementation(interpreter, this, args, kwargs)
    }

    /**
     * Returns a new builtin value representing a method closure – a built-in function bound to a receiver value.
     *
     * In the example below,
     * the value of `f` is the `string.index` built-in method bound to the receiver value "abc":
     *
     * ```plaintext
     * f = "abc".index
     * f("a")
     * f("b")
     * ```
     */
    public fun bindReceiver(receiver: T): StarBuiltinFunction<T> {
        return StarBuiltinFunction(name, receiver, implementation)
    }
}

/**
 * A special object returned by the built-in `range` function.
 */
internal class StarRange(
    private val end: Int,
    private val start: Int = 0,
    private val step: Int = 1,
) : StarValue, StarCollection {
    override fun toString(): String = "StarRange:${buildRange()}"
    override val str: StarStr = "range${buildRange()}".toStarStr()
    override val type: StarStr = "range".toStarStr()
    override val bool: StarBool =
        StarBool.True // FIXME: "The truth value of a range value is True if its length is non-zero."

    val progression: IntProgression
        get() = (start..<end step step)

    override fun len(): StarInt = progression.count().toStarInt()

    override fun contains(other: StarValue): StarBool {
        if (other !is StarInt) {
            throw RuntimeError(message = "'in <range>' requires int as left operand, not ${other.type.value}")
        }
        return (other.value in progression).toStarBool()
    }

    override fun iterator(): Iterator<StarValue> {
        val iterator = progression.iterator()
        return object : Iterator<StarValue> {
            override fun next(): StarValue = iterator.next().toStarInt()
            override fun hasNext(): Boolean = iterator.hasNext()
        }
    }

    private fun buildRange(): String {
        return if (start != 0 && step != 1) "($start, $end, $step)"
        else if (start != 0) "($start, $end)"
        else "($end)"
    }
}

private fun String.quote(): String = "\"$this\"" // TODO: implement more logic, see syntax/quote.go:236
