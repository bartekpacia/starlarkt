package tech.pacia.starlarkt.interpreter

import tech.pacia.starlarkt.interpreter.TokenType.IDENTIFIER
import tech.pacia.starlarkt.interpreter.TokenType.PLUS
import tech.pacia.starlarkt.interpreter.TokenType.RIGHT_PAREN
import kotlin.test.Test
import kotlin.test.assertEquals

class ParserTest {

    @Test
    fun `print statements`() {
        val src = """
        |print(2 + 4)
        |print('hello ' + 'world')
        """.trimMargin("|") + "\n"

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) })

        val actual = parser.parse()

        val expected = File(
            statements = listOf(
                ExprStmt(
                    expr = CallExpr(
                        callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 1)),
                        arguments = listOf(
                            BinaryExpr(
                                left = LiteralExpr(2),
                                operator = Token(PLUS, lexeme = "+", line = 1),
                                right = LiteralExpr(4),
                            ),
                        ),
                        closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 1),
                    )
                ),
                ExprStmt(
                    expr = CallExpr(
                        callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 2)),
                        arguments = listOf(
                            BinaryExpr(
                                left = LiteralExpr("hello "),
                                operator = Token(PLUS, lexeme = "+", line = 2),
                                right = LiteralExpr("world"),
                            ),
                        ),
                        closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 2),
                    )
                ),
            ),
        )

        assertEquals(
            expected, actual
        )
    }

    @Test
    fun `statement and comment with empty line in between`() {
        val src = """
        |print('hey') # lol
        |
        |# hello
        """.trimMargin("|") + "\n"
        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) })

        val actual = parser.parse()

        val expected = File(
            statements = listOf(
                ExprStmt(
                    expr = CallExpr(
                        callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 1)),
                        arguments = listOf(
                            LiteralExpr("hey")
                        ),
                        closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 1),
                    )
                ),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `variable expr`() {
        val src = """
        |print(a)
        """.trimMargin("|") + "\n"
        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) })

        val actual = parser.parse()

        val expected = File(
            statements = listOf(
                ExprStmt(
                    expr = CallExpr(
                        callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 1)),
                        arguments = listOf(
                            VariableExpr(
                                name = Token(
                                    type = IDENTIFIER,
                                    lexeme = "a",
                                    line = 1,
                                ),
                            )
                        ),
                        closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 1),
                    )
                ),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `statements and comments`() {
        val src = """
        |print(2 + 4) # hey ho
        |print('hello ' + 'world')
        """.trimMargin("|") + "\n"

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) })

        val actual = parser.parse()

        val expected = File(
            statements = listOf(
                ExprStmt(
                    expr = CallExpr(
                        callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 1)),
                        arguments = listOf(
                            BinaryExpr(
                                left = LiteralExpr(2),
                                operator = Token(PLUS, lexeme = "+", line = 1),
                                right = LiteralExpr(4),
                            ),
                        ),
                        closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 1),
                    )
                ),
                ExprStmt(
                    expr = CallExpr(
                        callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 2)),
                        arguments = listOf(
                            BinaryExpr(
                                left = LiteralExpr("hello "),
                                operator = Token(PLUS, lexeme = "+", line = 2),
                                right = LiteralExpr("world"),
                            ),
                        ),
                        closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 2),
                    )
                ),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `assignment statements`() {
        val src = """
        |a = 1
        |b = 2
        |c = a + b
        """.trimMargin("|") + "\n"

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) })

        val actual = parser.parse()

        val expected = File(
            statements = listOf(
                AssignStmt(
                    name = Token(IDENTIFIER, lexeme = "a", line = 1),
                    initializer = LiteralExpr(value = 1),
                ),
                AssignStmt(
                    name = Token(IDENTIFIER, lexeme = "b", line = 2),
                    initializer = LiteralExpr(value = 2),
                ),
                AssignStmt(
                    name = Token(IDENTIFIER, lexeme = "c", line = 3),
                    initializer = BinaryExpr(
                        left = VariableExpr(name = Token(IDENTIFIER, lexeme = "a", line = 3)),
                        operator = Token(type = PLUS, lexeme = "+", line = 3),
                        right = VariableExpr(name = Token(IDENTIFIER, lexeme = "b", line = 3)),
                    ),
                ),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `function statement`() {
        val src = """
        |def foo():
        |  print("foo called")
        |  print("yo")
        |print("ok")
        """.trimMargin("|") + "\n"

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) })

        val actual = parser.parse()

        val expected = File(
            statements = listOf(
                DefStmt(
                    name = Token(IDENTIFIER, lexeme = "foo", line = 1),
                    params = emptyList(),
                    body = listOf(
                        ExprStmt(
                            expr = CallExpr(
                                callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 2)),
                                arguments = listOf(
                                    LiteralExpr("foo called")
                                ),
                                closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 2),
                            )
                        ),
                        ExprStmt(
                            expr = CallExpr(
                                callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 3)),
                                arguments = listOf(
                                    LiteralExpr("yo")
                                ),
                                closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 3),
                            )
                        ),
                    ),
                ),
                ExprStmt(
                    expr = CallExpr(
                        callee = VariableExpr(name = Token(IDENTIFIER, lexeme = "print", line = 4)),
                        arguments = listOf(
                            LiteralExpr("ok")
                        ),
                        closingParen = Token(RIGHT_PAREN, lexeme = ")", line = 4),
                    )
                ),
            ),
        )

        assertEquals(expected, actual)
    }
}
