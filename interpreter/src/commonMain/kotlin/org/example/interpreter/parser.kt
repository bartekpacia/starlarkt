package org.example.interpreter

import org.example.interpreter.TokenType.COLON
import org.example.interpreter.TokenType.DEDENT
import org.example.interpreter.TokenType.EOF
import org.example.interpreter.TokenType.EQUAL
import org.example.interpreter.TokenType.EQUAL_EQUAL
import org.example.interpreter.TokenType.FLOAT
import org.example.interpreter.TokenType.GREATER
import org.example.interpreter.TokenType.GREATER_EQUAL
import org.example.interpreter.TokenType.IDENTIFIER
import org.example.interpreter.TokenType.IF
import org.example.interpreter.TokenType.INDENT
import org.example.interpreter.TokenType.INT
import org.example.interpreter.TokenType.LEFT_PAREN
import org.example.interpreter.TokenType.LESS
import org.example.interpreter.TokenType.LESS_EQUAL
import org.example.interpreter.TokenType.MINUS
import org.example.interpreter.TokenType.NL
import org.example.interpreter.TokenType.NOT
import org.example.interpreter.TokenType.NOT_EQUAL
import org.example.interpreter.TokenType.PLUS
import org.example.interpreter.TokenType.PRINT
import org.example.interpreter.TokenType.RIGHT_PAREN
import org.example.interpreter.TokenType.SEMI
import org.example.interpreter.TokenType.SLASH
import org.example.interpreter.TokenType.STAR
import org.example.interpreter.TokenType.STRING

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
    public fun parse(): File? {
        try {
            return file()
        } catch (err: ParseError) {
            onError(err.message)
        }

        return null
    }

    private fun file(): File {
        val statements = mutableListOf<Stmt>()
        while (!isAtEnd()) {
            if (match(NL)) continue
            val stmts = statement()
            statements.addAll(stmts)
        }
        return File(statements = statements)
    }

    private fun statement(): List<Stmt> {
        if (match(IF)) return listOf(ifStmt())
        if (match(PRINT)) return listOf(printStmt())

        return simpleStmt()
    }

    private fun ifStmt(): Stmt {
        val condition = expression()
        consume(COLON, "Expected ':' after 'if' statement condition")
        val thenBody = suite()

        val elseBody = if (match(TokenType.ELSE)) {
            consume(COLON, "Expected ':' after 'else' statement condition")
            suite()
        } else null

        return IfStmt(
            condition = condition,
            thenBranch = thenBody,
            elseBranch = elseBody,
        )
    }

    private fun suite(): List<Stmt> {
        if (match(NL)) {
            consume(INDENT, "Expected indentation")

            val stmts = mutableListOf<Stmt>()
            while (peek().type != DEDENT && peek().type != EOF && peek().type != NL) {
                stmts.addAll(statement())
                consume(NL, "Expected newline after statement")
            }

            consume(DEDENT, "Expected outdent")
            return stmts
        }

        return simpleStmt()
    }

    private fun printStmt(): Stmt {
        consume(LEFT_PAREN, "Expected '(' after print")
        val value = expression()
        consume(RIGHT_PAREN, "Expected ')' after argument to print")
        return PrintStmt(expr = value)
    }

    private fun simpleStmt(): List<Stmt> {
        val stmts = mutableListOf<Stmt>()
        val firstStmt = smallStmt()

        stmts.add(firstStmt)

        while (match(SEMI)) {
            stmts.add(smallStmt())
        }

        match(SEMI)

        consume(NL, "Expected newline after expression statement")

        return stmts
    }

    private fun smallStmt(): Stmt {
        val expr = expression()

        if (match(EQUAL)) {
            val equals = previous()
            val value = expression()

            if (expr is VariableExpr) {
                return AssignStmt(name = expr.name, initializer = value)
            }

            throw createParserError(equals, "Invalid assignment target")
        }

        return ExprStmt(expr)
    }

    private fun expression(): Expr {
        return equality()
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

        if (match(IDENTIFIER)) {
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
            val readableToken = if (token.type == NL) "newline"
            else if (token.type == INDENT) "indent"
            else token.lexeme
            "Parse error at line ${token.line} at token '$readableToken': $message"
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
