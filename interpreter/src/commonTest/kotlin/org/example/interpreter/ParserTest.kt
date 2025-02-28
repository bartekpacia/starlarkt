import org.example.interpreter.AssignStmt
import org.example.interpreter.Parser
import org.example.interpreter.Program
import org.example.interpreter.Scanner
import org.example.interpreter.Token
import org.example.interpreter.TokenType
import kotlin.test.Test
import kotlin.test.assertContentEquals

class ParserTest {

    @Test
    fun `simple add`() {
        val src = "2 + 3\n"
        // val expected = listOf(
        //     Token(TokenType.NUMBER, lexeme = "2", literal = 2, line = 1),
        //     Token(TokenType.PLUS, lexeme = "+", literal = null, line = 1),
        //     Token(TokenType.NUMBER, lexeme = "3", literal = 3, line = 1),
        //     Token(TokenType.NL, lexeme = "\n", literal = null, line = 1),
        //     Token(TokenType.EOF, lexeme = "", literal = null, line = 2),
        // )

        val scanner = Scanner(src, onError = { errorMessage, _ -> throw AssertionError(errorMessage) })
        val tokens = scanner.scanTokens()
        val parser = Parser(tokens, onError = { errorMessage, _ -> throw AssertionError(errorMessage) })
        val expr = parser.parse()

        val expected = Program(
            statements = listOf(
                AssignStmt(name = Token(TokenType.IDENT, lexeme = ""))
            ),
        )


        assertContentEquals(expected, actual)
    }
}
