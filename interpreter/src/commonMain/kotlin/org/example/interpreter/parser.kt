package org.example.interpreter

import org.example.interpreter.TokenType.*

public class Parser(
    private val tokens: List<Token>,
    private val onError: (errorMessage: String) -> Unit,
) {
    /**
     * A sentinel class used to unwind the parser in case it encounters invalid syntax.
     */
    private class ParseError(override val message: String) : RuntimeException()

    private var current = 0

    /**
     * Returns `null` when a syntax error occurs. This is OK.
     */
    /**
     * Returns `null` when a syntax error occurs. This is OK.
     */
    public fun parse(): Program? {
        try {
            return program()
        } catch (err: ParseError) {
            onError(err.message)
        }

        return null
    }

    private fun program(): Program {
        val statements = mutableListOf<Stmt>()
        while (!isAtEnd()) {
            val stmt = statement()
            if (stmt != null) statements.add(stmt)
        }
        return Program(statements = statements)
    }

    private fun statement(): Stmt? {
        if (match(NL, HASH)) return null
        if (match(PRINT)) return printStmt()
        // TODO: handle assignStmt

        return expressionStatement()
    }

    private fun printStmt(): Stmt {
        consume(LEFT_PAREN, "Expected '(' after print")
        val value = expression()
        consume(RIGHT_PAREN, "Expected ')' after argument to print")
        // consume(NL, "Expected newline after closing of print invocation")
        return PrintStmt(expr = value)
    }

    private fun expressionStatement(): Stmt {
        val expr = expression()
        // consume(NL, "Expected newline after expression statement")
        return ExprStmt(expr = expr)
    }

    private fun expression(): Expr {
        return assignment()
    }

    private fun assignment(): Expr {
        val expr = equality()

        if (match(EQUAL)) {
            val equals = previous()
            val value = assignment()

            if (expr is VariableExpr) {
                return AssignStmt(expr.name)
            }
        }

        return expr
    }

    private fun equality(): Expr {
        var expr = comparison()

        while (match(EQUAL_EQUAL, NOT_EQUAL)) {
            val operator = previous()
            val right = comparison()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun comparison(): Expr {
        var expr = term()

        while (match(GREATER, GREATER_EQUAL, LESS, LESS_EQUAL)) {
            val operator = previous()
            val right = term()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun term(): Expr {
        var expr = factor()

        while (match(PLUS, MINUS)) {
            val operator = previous()
            val right = term()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun factor(): Expr {
        var expr = unary()

        while (match(SLASH, STAR)) {
            val operator = previous()
            val right = factor()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun unary(): Expr {
        val expr = if (match(MINUS)) {
            val operator = previous()
            val right = unary()
            UnaryExpr(operator, right)
        } else if (match(NOT)) {
            val operator = previous()
            val right = expression()
            UnaryExpr(operator, right)
        } else {
            primary()
        }

        return expr
    }

    private fun primary(): Expr {
        if (match(INT, FLOAT, STRING)) {
            return LiteralExpr(previous().literal)
        }

        if (match(IDENT)) {
            return VariableExpr(previous()) // includes Boolean (TRUE, FALSE) and NoneType (NONE)
        }

        if (match(LEFT_PAREN)) {
            val expr = expression()
            consume(RIGHT_PAREN, failMessage = "Expected ')' after expression")
            return expr
        }

        throw createParserError(peek(), "Expected expression")
    }

    /**
     * Similar to [match] in that it checks to see if the next token is of the expected [tokenType].
     *
     * If it's not, throws an exception.
     */
    private fun consume(tokenType: TokenType, failMessage: String): Token {
        if (check(tokenType)) return advance()
        throw createParserError(peek(), failMessage)
    }

    private fun createParserError(token: Token, message: String): ParseError {
        // Reports an error at the given token. It shows the token's location and the token itself.
        val errorMessage = if (token.type == EOF) {
            "Parse error at end: $message"
        } else {
            "Parse error at line ${token.line} at token '${token.lexeme.replace("\n", "SPACE")}': $message"
        }
        return ParseError(message = errorMessage)
    }

    /**
     * Returns if the current token is of any of the types in [tokenTypes].
     *
     * If so, it consumes the token and returns `true`.
     */
    private fun match(vararg tokenTypes: TokenType): Boolean {
        for (tokenType in tokenTypes) {
            if (check(tokenType)) {
                advance()
                return true
            }
        }

        return false
    }

    private fun check(type: TokenType?): Boolean {
        if (isAtEnd()) return false
        return peek().type === type
    }

    /**
     * Consumes the current token and returns it.
     */
    private fun advance(): Token {
        if (!isAtEnd()) current++
        return previous()
    }

    private fun isAtEnd(): Boolean {
        return peek().type == EOF
    }

    /**
     * Returns the current token that we are yet to consume.
     */
    private fun peek(): Token {
        return tokens[current]
    }

    /**
     * Returns the most recently consumed token.
     *
     * It makes it easier to use [match] and then access the just-matched token.
     */
    private fun previous(): Token {
        return tokens[current - 1]
    }
}
