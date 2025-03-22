package tech.pacia.starlarkt.interpreter

import kotlin.math.exp

public class Parser(
    private val tokens: List<Token>,
    private val onError: (errorMessage: String, cause: Throwable) -> Unit,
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
            onError(err.message, err)
        }

        return null
    }

    private fun file(): File {
        val statements = mutableListOf<Stmt>()
        while (!isAtEnd()) {
            if (match(TokenType.NL)) continue
            val stmts = statement()
            statements.addAll(stmts)
        }
        return File(statements = statements)
    }

    private fun statement(): List<Stmt> {
        if (match(TokenType.DEF)) return listOf(defStmt())
        if (match(TokenType.IF)) return listOf(ifStmt())
        if (match(TokenType.PRINT)) return listOf(printStmt())
        if (match(TokenType.RETURN)) return listOf(returnStmt())

        return simpleStmt()
    }

    private fun defStmt(): Stmt {
        consume(TokenType.IDENTIFIER, "Expected function name after 'def'")
        val name = previous()
        consume(TokenType.LEFT_PAREN, "Expected '(' after function name")
        val params = mutableListOf<Token>()
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                val param = consume(TokenType.IDENTIFIER, "Expected parameter name")
                params.add(param)
            } while (match(TokenType.COMMA))
        }
        consume(TokenType.RIGHT_PAREN, "Expected ')' after parameter list")

        consume(TokenType.COLON, "Expected ':' after parameter list")

        val body = suite()

        return DefStmt(
            name = name,
            params = params,
            body = body,
        )
    }

    private fun ifStmt(): Stmt {
        val condition = expression()
        consume(TokenType.COLON, "Expected ':' after 'if' statement condition")
        val thenBody = suite()

        val elseBody = if (match(TokenType.ELSE)) {
            consume(TokenType.COLON, "Expected ':' after 'else' statement condition")
            suite()
        } else null

        return IfStmt(
            condition = condition,
            thenBranch = thenBody,
            elseBranch = elseBody,
        )
    }

    private fun suite(): List<Stmt> {
        if (match(TokenType.NL)) {
            consume(TokenType.INDENT, "Expected indentation")

            val stmts = mutableListOf<Stmt>()
            while (peek().type != TokenType.DEDENT && peek().type != TokenType.EOF && peek().type != TokenType.NL) {
                stmts.addAll(statement())
                consume(TokenType.NL, "Expected newline after statement")
            }

            consume(TokenType.DEDENT, "Expected outdent")
            return stmts
        }

        return simpleStmt()
    }

    private fun printStmt(): Stmt {
        consume(TokenType.LEFT_PAREN, "Expected '(' after print")
        val value = expression()
        consume(TokenType.RIGHT_PAREN, "Expected ')' after argument to print")
        return PrintStmt(expr = value)
    }
    
    private fun returnStmt(): Stmt {
        val keyword = previous()
        val returnValue = if (!check(TokenType.NL)) expression() else null
        return ReturnStmt(keyword = keyword, value = returnValue)
    }
    

    private fun simpleStmt(): List<Stmt> {
        val stmts = mutableListOf<Stmt>()
        val firstStmt = smallStmt()

        stmts.add(firstStmt)

        while (match(TokenType.SEMI)) {
            stmts.add(smallStmt())
        }

        match(TokenType.SEMI)

        consume(TokenType.NL, "Expected newline after expression statement")

        return stmts
    }

    private fun smallStmt(): Stmt {
        val expr = expression()

        if (match(TokenType.EQUAL)) {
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

        while (match(TokenType.EQUAL_EQUAL, TokenType.NOT_EQUAL)) {
            val operator = previous()
            val right = comparison()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun comparison(): Expr {
        var expr = term()

        while (match(TokenType.GREATER, TokenType.GREATER_EQUAL, TokenType.LESS, TokenType.LESS_EQUAL)) {
            val operator = previous()
            val right = term()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun term(): Expr {
        var expr = factor()

        while (match(TokenType.PLUS, TokenType.MINUS)) {
            val operator = previous()
            val right = term()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun factor(): Expr {
        var expr = unary()

        while (match(TokenType.SLASH, TokenType.STAR)) {
            val operator = previous()
            val right = factor()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun unary(): Expr {
        val expr = if (match(TokenType.MINUS)) {
            val operator = previous()
            val right = unary()
            UnaryExpr(operator, right)
        } else if (match(TokenType.NOT)) {
            val operator = previous()
            val right = expression()
            UnaryExpr(operator, right)
        } else {
            call()
        }

        return expr
    }

    private fun call(): Expr {
        var expr = primary()
        while (true) {
            if (match(TokenType.LEFT_PAREN)) {
                expr = finishCall(expr)
            } else {
                break
            }
        }

        return expr
    }

    private fun finishCall(callee: Expr): Expr {
        val args = mutableListOf<Expr>()
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                args.add(expression())
            } while (match(TokenType.COMMA))
        }

        val closingParen = consume(TokenType.RIGHT_PAREN, "Expected ')' after function call argument list")

        return CallExpr(
            callee = callee,
            closingParen = closingParen,
            arguments = args,
        )
    }

    private fun primary(): Expr {
        if (match(TokenType.INT, TokenType.FLOAT, TokenType.STRING)) {
            return LiteralExpr(previous().literal)
        }

        if (match(TokenType.IDENTIFIER)) {
            return VariableExpr(previous()) // includes Boolean (TRUE, FALSE) and NoneType (NONE)
        }

        if (match(TokenType.LEFT_PAREN)) {
            val expr = expression()
            consume(TokenType.RIGHT_PAREN, failMessage = "Expected ')' after expression")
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
        val errorMessage = if (token.type == TokenType.EOF) {
            "Parse error at end: $message"
        } else {
            val readableToken = if (token.type == TokenType.NL) "newline"
            else if (token.type == TokenType.INDENT) "indent"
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

    /**
     * Returns `true` if the current token (that we are yet to consume) is of the given [tokenType].
     *
     * @see peek
     */
    private fun check(tokenType: TokenType?): Boolean {
        if (isAtEnd()) return false
        return peek().type === tokenType
    }

    /**
     * Consumes the current token and returns it.
     */
    private fun advance(): Token {
        if (!isAtEnd()) current++
        return previous()
    }

    private fun isAtEnd(): Boolean {
        return peek().type == TokenType.EOF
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
