package org.example.interpreter

/**
 * Implements the interpreter. It walks the AST in the post-order traversal fashion (each node evaluates its children
 * before doing its own work)
 */
public class EvaluatorVisitor : Visitor<Any?> {
    public fun interpret(expr: Expr?): Any? {
        val value = evaluate(expr)
        println(value)

        return value

        /*try {

        } catch (err: RuntimeError) {

        }*/
    }

    override fun visitBinaryExpr(expr: BinaryExpr?): Any {
        if (expr == null) throw UnsupportedOperationException("expression must not be null")

        val left: Any? = evaluate(expr.left)
        val right: Any? = evaluate(expr.right)
        return when (expr.operator.type) {
            TokenType.MINUS -> (left as Double) - (right as Double)
            TokenType.SLASH -> (left as Double) / (right as Double)
            TokenType.STAR -> {
                if (left is Double && right is Double) left * right
                else if (left is String && right is Double) left.repeat(right.toInt())
                else throw UnsupportedOperationException("operands '$left' and '$right' aren't supported by operator '*' (star/multiply)")
            }

            TokenType.PLUS -> {
                if (left is Double && right is Double) left + right
                else if (left is String && right is String) left + right
                else throw UnsupportedOperationException("operands '$left' and '$right' aren't supported by operator '+' (plus)")
            }

            TokenType.GREATER -> (left as Double) > (right as Double)
            TokenType.GREATER_EQUAL -> (left as Double) >= (right as Double)
            TokenType.LESS -> (left as Double) < (right as Double)
            TokenType.LESS_EQUAL -> (left as Double) <= (right as Double)
            TokenType.NOT_EQUAL -> return !isEqual(left, right)
            TokenType.EQUAL_EQUAL -> return isEqual(left, right)

            else -> throw UnsupportedOperationException("'${expr.operator}' is not a valid operator")
        }
    }

    override fun visitGroupingExpr(expr: GroupingExpr?): Any? {
        if (expr == null) throw UnsupportedOperationException("expression must not be null")
        return evaluate(expr.expr)
    }

    override fun visitLiteralExpr(expr: LiteralExpr?): Any? {
        return expr?.value
    }

    override fun visitUnaryExpr(expr: UnaryExpr?): Any? {
        if (expr == null) throw UnsupportedOperationException("expression must not be null")

        val right: Any? = evaluate(expr.right)

        if (expr.operator.type == TokenType.MINUS) {
            return -(right as Double)
        } else if (expr.operator.type == TokenType.NOT) {
            return !isTruthy(right)
        }

        throw UnsupportedOperationException("Unsupported operator type '${expr.operator.type}'")
    }

    override fun visitVariableExpr(expr: VariableExpr?): Any? {
        if (expr == null) throw UnsupportedOperationException("expression must not be null")
        if (expr.name.type != TokenType.IDENT) throw UnsupportedOperationException("VariableExpr '${expr.name}' must be of type '${TokenType.IDENT}'")

        when (expr.name.lexeme) {
            "True" -> return true
            "False" -> return false
            "None" -> return null
        }

        throw UnsupportedOperationException("Variable '${expr.name}' is not a valid variable")
    }

    private fun evaluate(expr: Expr?): Any? {
        return expr?.accept(this)
    }

    /**
     * Follows Python's notion of truthiness and falsiness.
     */
    private fun isTruthy(obj: Any?): Boolean {
        if (obj == null) return false
        if (obj is Boolean) return obj
        if (obj is String) return obj.isEmpty()
        return true
    }

    private fun isEqual(left: Any?, right: Any?): Boolean {
        if (left == null && right == null) return true
        if (left == null) return false
        return left == right
    }
}
