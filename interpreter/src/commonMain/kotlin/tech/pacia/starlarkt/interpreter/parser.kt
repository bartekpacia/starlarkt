package tech.pacia.starlarkt.interpreter

/**
 * Turns a sequence of tokens into an AST.
 *
 * Also known as: syntactic analyzer.
 */
public class Parser(
    private val tokens: List<Token>,
    private val onError: (errorMessage: String, cause: Throwable) -> Unit,
    private val onDebug: (message: String) -> Unit = {},
) {
    private var current = 0

    /**
     * Returns `null` when a syntax error occurs. This is OK.
     */
    public fun parse(): File? {
        onDebug("TOKENS START")
        tokens.forEachIndexed { i, token -> onDebug("${i.toString().padStart(2, '0')} $token") }
        onDebug("TOKENS END")

        try {
            val cst = file()
            onDebug(cst.toString())
            return cst
        } catch (err: ParseError) {
            onError(err.message, err)
        }

        return null
    }

    //region Productions for statements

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
        if (match(TokenType.FOR)) return listOf(forStmt())
        if (match(TokenType.WHILE)) return listOf(whileStmt())

        return simpleStmt()
    }

    private fun defStmt(): Stmt {
        fun parameters(): List<Token> {
            if (check(TokenType.RIGHT_PAREN)) return emptyList()

            val params = mutableListOf(parameter())
            while (match(TokenType.COMMA)) {
                params.add(parameter())
            }

            return params
        }

        val name = consume(TokenType.IDENTIFIER, "Expected function name after 'def'")
        consume(TokenType.LEFT_PAREN, "Expected '(' after function name")
        val params = parameters()
        consume(TokenType.RIGHT_PAREN, "Expected ')' after parameter list")

        consume(TokenType.COLON, "Expected ':' after parameter list")

        val body = suite()

        return DefStmt(
            name = name,
            params = params,
            body = body,
        )
    }

    private fun parameter(): Token {
        return consume(TokenType.IDENTIFIER, "Expected parameter name")
        // TODO: Implement identifier '=' Test
        //  '*'
        //  '*' identifier
        //  '**' identifier
    }

    private fun ifStmt(): Stmt {
        val condition = expression()
        consume(TokenType.COLON, "Expected ':' after 'if' statement condition")
        val thenBody = suite()

        val elifBranches = mutableListOf<Pair<Expr, List<Stmt>>>()
        while (match(TokenType.ELIF)) {
            val condition = expression()
            consume(TokenType.COLON, "Expected ':' after 'elif' statement condition")
            val elifBody = suite()
            elifBranches.add(Pair(condition, elifBody))
        }

        val elseBody = if (match(TokenType.ELSE)) {
            consume(TokenType.COLON, "Expected ':' after 'else' statement condition")
            suite()
        } else null

        return IfStmt(
            condition = condition,
            thenBranch = thenBody,
            elifBranches = elifBranches,
            elseBranch = elseBody,
        )
    }

    private fun forStmt(): Stmt {
        val name = consume(TokenType.IDENTIFIER, "Expected variable name after 'for' statement")
        consume(TokenType.IN, "Expected 'in' after variable name")
        val iterable = expression()
        consume(TokenType.COLON, "Expected ':' after 'in' expression")
        val body = suite()

        return ForStmt(
            iterator = name,
            iterable = iterable,
            body = body,
        )
    }

    private fun whileStmt(): Stmt {
        val condition = expression()
        consume(TokenType.COLON, "Expected ':' after 'while' statement condition")
        val body = suite()

        return WhileStmt(
            condition = condition,
            body = body,
        )
    }

    private fun suite(): List<Stmt> {
        if (match(TokenType.NL)) {
            consume(TokenType.INDENT, "Expected indentation")

            val stmts = mutableListOf<Stmt>()
            while (peek().type != TokenType.DEDENT && peek().type != TokenType.EOF && peek().type != TokenType.NL) {
                val statements = statement()
                stmts.addAll(statements)

                // Check if the current token is a newline before trying to consume it
                if (check(TokenType.NL)) {
                    consume(TokenType.NL, "Expected newline after statement")
                }
            }

            consume(TokenType.DEDENT, "Expected outdent")
            return stmts
        }

        return simpleStmt()
    }

    private fun returnStmt(): Stmt {
        val keyword = previous()
        val returnValue = if (!check(TokenType.NL)) expression() else null
        return ReturnStmt(keyword = keyword, expr = returnValue)
    }

    private fun simpleStmt(): List<Stmt> {
        val stmts = mutableListOf(smallStmt())

        while (match(TokenType.SEMI)) {
            stmts.add(smallStmt())
        }

        match(TokenType.SEMI)

        consume(TokenType.NL, "Expected newline after expression statement")

        return stmts
    }

    private fun smallStmt(): Stmt {
        if (match(TokenType.RETURN)) return returnStmt()
        if (match(TokenType.BREAK)) return BreakStmt(previous())
        if (match(TokenType.CONTINUE)) return ContinueStmt(previous())
        if (match(TokenType.PASS)) return PassStmt(previous())
        if (match(TokenType.LOAD)) return loadStmt()

        // TODO: Implement shorthands: PLUS_EQUAL, MINUS_EQUAL, STAR_EQUAL, SLASH_EQUAL, PERCENT_EQUAL
        val expr = expression()
        if (match(TokenType.EQUAL)) {
            val op = previous()
            val value = expression()

            return AssignStmt(
                lhs = expr,
                op = op,
                rhs = value,
            )
        }


        return ExprStmt(expr)
    }

    private fun loadStmt(): Stmt {
        val keywordToken = previous()
        consume(TokenType.LEFT_PAREN, "Expected '(' after 'load'")
        val literalStrings = mutableListOf<String>()
        while (!check(TokenType.RIGHT_PAREN)) {
            if (match(TokenType.STRING)) {
                literalStrings.add(previous().lexeme.drop(1).dropLast(1))
            }
            if (!match(TokenType.COMMA)) {
                break
            }
        }
        consume(TokenType.RIGHT_PAREN, "Expected ')' after load value")
        return LoadStmt(
            keyword = keywordToken,
            literalStrings = literalStrings,
            namedLiteralStrings = listOf(),
        )
    }

    //endregion

    //region Productions for expressions (taking precedence into account)

    // The precedence of these productions conforms to Python.
    // See https://docs.python.org/3/reference/expressions.html#operator-precedence
    // (Not 100% sure but pretty sure) 

    private fun expression(): Expr {
        return lambdaExpr()
    }

    private fun lambdaExpr(): Expr {
        if (match(TokenType.LAMBDA)) {
            val lambdaToken = previous()

            fun parameters(): List<Token> {
                val params = mutableListOf(parameter())
                while (match(TokenType.COMMA)) {
                    params.add(parameter())
                }

                return params
            }

            val parameters = parameters()
            consume(TokenType.COLON, "Expected ':' after lambda parameter list")
            val body = ifExpr()
            return LambdaExpr(
                params = parameters,
                body = body,
                lambdaToken = lambdaToken,
            )
        }

        return ifExpr()
    }

    private fun ifExpr(): Expr {
        val maybeThenExpr = or()

        if (match(TokenType.IF)) {
            val condition = expression()
            consume(TokenType.ELSE, "Expected 'else' after 'if' statement condition")
            val elseExpr = or()

            return IfExpr(
                condition = condition,
                thenBranch = maybeThenExpr,
                elseBranch = elseExpr,
            )
        }

        return maybeThenExpr
    }

    private fun or(): Expr {
        var expr = and()

        while (match(TokenType.OR)) {
            val operator = previous()
            val right = or()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun and(): Expr {
        var expr = not()

        while (match(TokenType.AND)) {
            val operator = previous()
            val right = and()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun not(): Expr {
        if (match(TokenType.NOT)) {
            val operator = previous()
            val right = not()
            return UnaryExpr(operator, right)
        }

        return comparison()
    }

    /**
     * Comparisons, including membership tests and identity tests
     */
    private fun comparison(): Expr {
        var expr = bitwiseOr()

        while (match(
                TokenType.EQUAL_EQUAL,
                TokenType.NOT_EQUAL,
                TokenType.LESS,
                TokenType.GREATER,
                TokenType.LESS_EQUAL,
                TokenType.GREATER_EQUAL,
                TokenType.IN,
                TokenType.NOT,
            )
        ) {
            var operator = previous()
            if (operator.type == TokenType.NOT) {
                consume(TokenType.IN, "Expected 'in' after 'not'")
                operator = operator.copy(type = TokenType.NOT_IN, lexeme = "not in")
            }
            val right = comparison()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    // TODO: Implement bitwise OR, XOR, AND, SHIFT

    private fun bitwiseOr(): Expr {
        var expr = bitwiseXor()

        if (match(TokenType.PIPE)) {
            val operator = previous()
            val right = bitwiseXor()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun bitwiseXor(): Expr {
        var expr = bitwiseAnd()

        if (match(TokenType.CARET)) {
            val operator = previous()
            val right = bitwiseXor()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun bitwiseAnd(): Expr {
        var expr = shift()

        if (match(TokenType.AMP)) {
            val operator = previous()
            val right = bitwiseAnd()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    private fun shift(): Expr {
        var expr = term()

        while (match(TokenType.LESS_LESS, TokenType.GREATER_GREATER)) {
            val operator = previous()
            val right = shift()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    // Higher precedence than shift
    private fun term(): Expr {
        var expr = factor()

        while (match(TokenType.PLUS, TokenType.MINUS)) {
            val operator = previous()
            val right = factor()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    // Higher precedence than "term"
    private fun factor(): Expr {
        var expr = unary()

        while (match(TokenType.STAR, TokenType.PERCENT, TokenType.SLASH, TokenType.SLASH_SLASH)) {
            val operator = previous()
            val right = unary()
            expr = BinaryExpr(expr, operator, right)
        }

        return expr
    }

    // TODO: Implement Positive, negative, bitwise NOT

    // Higher precedence than "factor"
    private fun unary(): Expr {
        val expr = if (match(TokenType.MINUS, TokenType.PLUS, TokenType.TILDE)) {
            val operator = previous()
            val right = unary()
            UnaryExpr(operator, right)
        } else {
            call()
        }

        return expr
    }

    /**
     * Subscription, slicing, call, attribute reference
     */
    // Higher precedence than "unary"
    private fun call(): Expr {
        var expr = operand()
        while (true) {
            expr = if (match(TokenType.LEFT_PAREN)) {
                finishCall(callee = expr)
            } else if (match(TokenType.LEFT_BRACKET)) {
                finishSubscript(callee = expr)
            } else if (match(TokenType.DOT)) {
                val name = consume(TokenType.IDENTIFIER, "Expected property name after '.'")
                AttributeExpr(callee = expr, name = name)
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
                if (peek().type == TokenType.RIGHT_PAREN) {
                    break // Allow for trailing comma
                }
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

    private fun finishSubscript(callee: Expr): Expr {
        val expr = expression()
        val closingBracket = consume(TokenType.RIGHT_BRACKET, "Expected ']' after subscript argument")

        return SubscriptExpr(
            callee = callee,
            closingBracket = closingBracket,
            argument = expr,
        )
    }

    private fun operand(): Expr {
        if (match(TokenType.IDENTIFIER)) {
            return VariableExpr(name = previous()) // includes Boolean (TRUE, FALSE) and NoneType (NONE)
        }

        if (match(TokenType.INT, TokenType.FLOAT, TokenType.STRING)) {
            return LiteralExpr(value = previous().literal)
        }

        // TODO: Implement bytes

        if (match(TokenType.LEFT_BRACKET)) {
            val elements = mutableListOf<Expr>()
            while (!match(TokenType.RIGHT_BRACKET)) {
                elements.add(expression())
                match(TokenType.COMMA)
            }
            return ListExpr(elements = elements)
        }

        if (match(TokenType.LEFT_PAREN)) {
            val expressions = mutableListOf<Expr>()
            var hasComma = false
            while (!match(TokenType.RIGHT_PAREN)) {
                expressions.add(expression())
                if (match(TokenType.COMMA)) {
                    hasComma = true
                }
                match(TokenType.NL)
                while (peek().type == TokenType.INDENT) {
                    match(TokenType.INDENT)
                }
            }
            return if (hasComma || expressions.size > 1) TupleExpr(elements = expressions) else expressions[0]
        }

        // TODO: Implement ListComp

        if (match(TokenType.LEFT_BRACE)) {
            val entries = mutableListOf<Pair<Expr, Expr>>()
            while (!match(TokenType.RIGHT_BRACE)) {
                val key = expression()
                consume(TokenType.COLON, "Expected ':' after dictionary key")
                val value = expression()
                entries.add(Pair(key, value))
                match(TokenType.COMMA)
            }
            return DictExpr(entries = entries)
        }

        // TODO: Implement DictComp

        if (match(TokenType.LEFT_PAREN)) {
            val expr = expression()
            consume(TokenType.RIGHT_PAREN, failMessage = "Expected ')' after expression")
            return expr
        }

        throw ParseError(peek(), "Expected expression")
    }

    //endregion

    //region Parser machinery

    /**
     * Similar to [match] in that it checks to see if the next token is of the expected [tokenType].
     *
     * If it's not, throws an exception.
     */
    private fun consume(tokenType: TokenType, failMessage: String): Token {
        if (check(tokenType)) return advance()
        throw ParseError(peek(), failMessage)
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
        val prev = previous()
        onDebug("current token: index: ${current - 1}, token: $prev")
        return prev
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

    //endregion
}

/**
 * A sentinel class used to unwind the parser in case it encounters invalid syntax.
 */
internal class ParseError(token: Token, message: String) : RuntimeException() {
    override val message: String = if (token.type == TokenType.EOF) {
        "Parse error at end: $message"
    } else {
        val readableToken = when (token.type) {
            TokenType.NL -> "newline"
            TokenType.INDENT -> "indent"
            TokenType.DEDENT -> "dedent"
            else -> token.lexeme
        }
        "Parse error at line ${token.line} at token '$readableToken': $message"
    }
}
