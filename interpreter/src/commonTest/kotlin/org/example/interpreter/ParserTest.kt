import org.example.interpreter.AssignStmt
import org.example.interpreter.BinaryExpr
import org.example.interpreter.LiteralExpr
import org.example.interpreter.Parser
import org.example.interpreter.PrintStmt
import org.example.interpreter.Program
import org.example.interpreter.Scanner
import org.example.interpreter.Token
import org.example.interpreter.TokenType
import org.example.interpreter.VariableExpr
import kotlin.test.Test
import kotlin.test.assertContentEquals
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
        val parser = Parser(tokens, onError = { errorMessage -> throw AssertionError(errorMessage) })

        val actual = parser.parse()

        val expected = Program(
            statements = listOf(
                PrintStmt(
                    expr = BinaryExpr(
                        left = LiteralExpr(2),
                        operator = Token(TokenType.PLUS, lexeme = "+", literal = null, line = 1),
                        right = LiteralExpr(4),
                    ),
                ),
                PrintStmt(
                    expr = BinaryExpr(
                        left = LiteralExpr("hello "),
                        operator = Token(TokenType.PLUS, lexeme = "+", literal = null, line = 2),
                        right = LiteralExpr("world"),
                    )
                )
            ),
        )

        assertEquals<Program?>(expected, actual)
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
        val parser = Parser(tokens, onError = { errorMessage -> throw AssertionError(errorMessage) })

        val actual = parser.parse()

        val expected = Program(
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
        val parser = Parser(tokens, onError = { errorMessage -> throw AssertionError(errorMessage) })

        val actual = parser.parse()

        val expected = Program(
            statements = listOf(
                PrintStmt(
                    expr = VariableExpr(
                        name = Token(
                            type = TokenType.IDENT,
                            lexeme = "a",
                            literal = null,
                            line = 1,
                        )
                    )
                ),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `comments`() {
        val src = """
        |print(2 + 4)
        |print('hello ' + 'world')
        """.trimMargin("|") + "\n"

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage -> throw AssertionError(errorMessage) })

        val actual = parser.parse()

        val expected = Program(
            statements = listOf(
                PrintStmt(
                    expr = BinaryExpr(
                        left = LiteralExpr(2),
                        operator = Token(TokenType.PLUS, lexeme = "+", literal = null, line = 1),
                        right = LiteralExpr(4),
                    ),
                ),
                PrintStmt(
                    expr = BinaryExpr(
                        left = LiteralExpr("hello "),
                        operator = Token(TokenType.PLUS, lexeme = "+", literal = null, line = 2),
                        right = LiteralExpr("world"),
                    )
                )
            ),
        )

        assertEquals<Program?>(expected, actual)
    }

    @Test
    fun `assignment statements`() {
        val src = """
        |a = 1
        """.trimMargin("|") + "\n"

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage -> throw AssertionError(errorMessage) })

        val actual = parser.parse()

        val expected = Program(
            statements = listOf(
                AssignStmt(
                    name = Token(TokenType.IDENT, lexeme = "a", literal = null, line = 1),
                    initializer = LiteralExpr(value = 1),
                )
            ),
        )


        assertEquals<Program?>(expected, actual)
    }
}
