package tech.pacia.starlarkt.interpreter

import tech.pacia.starlarkt.interpreter.TokenType.IDENTIFIER
import tech.pacia.starlarkt.interpreter.TokenType.PLUS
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
                PrintStmt(
                    expr = BinaryExpr(
                        left = LiteralExpr(2),
                        operator = Token(PLUS, lexeme = "+", line = 1),
                        right = LiteralExpr(4),
                    ),
                ),
                PrintStmt(
                    expr = BinaryExpr(
                        left = LiteralExpr("hello "),
                        operator = Token(PLUS, lexeme = "+", line = 2),
                        right = LiteralExpr("world"),
                    ),
                ),
            ),
        )

        assertEquals(expected, actual)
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
                PrintStmt(expr = LiteralExpr("hey")),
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
                PrintStmt(
                    expr = VariableExpr(
                        name = Token(
                            type = IDENTIFIER,
                            lexeme = "a",
                            line = 1,
                        ),
                    ),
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
                PrintStmt(
                    expr = BinaryExpr(
                        left = LiteralExpr(2),
                        operator = Token(PLUS, lexeme = "+", line = 1),
                        right = LiteralExpr(4),
                    ),
                ),
                PrintStmt(
                    expr = BinaryExpr(
                        left = LiteralExpr("hello "),
                        operator = Token(PLUS, lexeme = "+", line = 2),
                        right = LiteralExpr("world"),
                    ),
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
                        PrintStmt(expr = LiteralExpr("foo called")),
                        PrintStmt(expr = LiteralExpr("yo")),
                    ),
                ),
                PrintStmt(expr = LiteralExpr("ok")),
            ),
        )

        assertEquals(expected, actual)
    }


}
