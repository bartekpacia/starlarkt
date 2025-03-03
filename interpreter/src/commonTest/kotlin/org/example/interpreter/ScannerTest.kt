package org.example.interpreter

import org.example.interpreter.TokenType.COLON
import org.example.interpreter.TokenType.EOF
import org.example.interpreter.TokenType.EQUAL
import org.example.interpreter.TokenType.IDENT
import org.example.interpreter.TokenType.IF
import org.example.interpreter.TokenType.INDENT
import org.example.interpreter.TokenType.OUTDENT
import org.example.interpreter.TokenType.INT
import org.example.interpreter.TokenType.LEFT_PAREN
import org.example.interpreter.TokenType.NL
import org.example.interpreter.TokenType.PLUS
import org.example.interpreter.TokenType.PRINT
import org.example.interpreter.TokenType.RIGHT_PAREN
import org.example.interpreter.TokenType.STRING
import kotlin.test.Test
import kotlin.test.assertContentEquals

class ScannerTest {

    @Test
    fun `simple add`() {
        val src = "2 + 3\n"
        val expected = listOf(
            Token(INT, lexeme = "2", literal = 2, line = 1),
            Token(PLUS, lexeme = "+", line = 1),
            Token(INT, lexeme = "3", literal = 3, line = 1),
            Token(NL, lexeme = "\n", line = 1),
            Token(EOF, lexeme = "", line = 2),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `simple print`() {
        val src = "print('hey')\n"
        val expected = listOf(
            Token(PRINT, lexeme = "print", line = 1),
            Token(LEFT_PAREN, lexeme = "(", line = 1),
            Token(STRING, lexeme = "'hey'", literal = "hey", line = 1),
            Token(RIGHT_PAREN, lexeme = ")", line = 1),
            Token(NL, lexeme = "\n", line = 1),
            Token(EOF, lexeme = "", line = 2),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `comment and statement`() {
        val src = """
        |# hello
        |a = 4
        """.trimMargin("|") + "\n"
        val expected = listOf(
            Token(NL, lexeme = "\n", line = 1),
            Token(IDENT, lexeme = "a", line = 2),
            Token(EQUAL, lexeme = "=", line = 2),
            Token(INT, lexeme = "4", literal = 4, line = 2),
            Token(NL, lexeme = "\n", line = 2),
            Token(EOF, lexeme = "", line = 3),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `statement and comment with empty line in between`() {
        val src = """
        |print('hey')
        |
        |# hello
        """.trimMargin("|") + "\n"
        val expected = listOf(
            Token(PRINT, lexeme = "print", line = 1),
            Token(LEFT_PAREN, lexeme = "(", line = 1),
            Token(STRING, lexeme = "'hey'", literal = "hey", line = 1),
            Token(RIGHT_PAREN, lexeme = ")", line = 1),
            Token(NL, lexeme = "\n", line = 1),
            Token(NL, lexeme = "\n", line = 2),
            Token(NL, lexeme = "\n", line = 3),
            Token(EOF, lexeme = "", line = 4),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `multiple statements`() {
        val src = """
        |a = 1
        |b = 2
        |c = 'hej'
        |d = a + b
        """.trimMargin("|") + "\n"

        val expected = listOf(
            Token(IDENT, lexeme = "a", line = 1),
            Token(EQUAL, lexeme = "=", line = 1),
            Token(INT, lexeme = "1", literal = 1, line = 1),
            Token(NL, lexeme = "\n", line = 1),
            Token(IDENT, lexeme = "b", line = 2),
            Token(EQUAL, lexeme = "=", line = 2),
            Token(INT, lexeme = "2", literal = 2, line = 2),
            Token(NL, lexeme = "\n", line = 2),
            Token(IDENT, lexeme = "c", line = 3),
            Token(EQUAL, lexeme = "=", line = 3),
            Token(STRING, lexeme = "'hej'", literal = "hej", line = 3),
            Token(NL, lexeme = "\n", line = 3),
            Token(IDENT, lexeme = "d", line = 4),
            Token(EQUAL, lexeme = "=", line = 4),
            Token(IDENT, lexeme = "a", line = 4),
            Token(PLUS, lexeme = "+", line = 4),
            Token(IDENT, lexeme = "b", line = 4),
            Token(NL, lexeme = "\n", line = 4),
            Token(EOF, lexeme = "", line = 5),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `if statement`() {
        val src = """
        |a = 1
        |if a:
        |  print('a is one')
        |print('done')
        """.trimMargin("|").replace("  ", "\t") + "\n"

        val expected = listOf(
            Token(IDENT, lexeme = "a", line = 1),
            Token(EQUAL, lexeme = "=", line = 1),
            Token(INT, lexeme = "1", literal = 1, line = 1),
            Token(NL, lexeme = "\n", line = 1),
            Token(IF, lexeme = "if", line = 2),
            Token(IDENT, lexeme = "a", line = 2),
            Token(COLON, lexeme = ":", line = 2),
            Token(NL, lexeme = "\n", line = 2),
            Token(INDENT, lexeme = "\t", line = 3),
            Token(PRINT, lexeme = "print", line = 3),
            Token(LEFT_PAREN, lexeme = "(", line = 3),
            Token(STRING, lexeme = "'a is one'", literal = "a is one", line = 3),
            Token(RIGHT_PAREN, lexeme = ")", line = 3),
            Token(NL, lexeme = "\n", line = 3),
            Token(OUTDENT, lexeme = "", line = 4),
            Token(PRINT, lexeme = "print", line = 4),
            Token(LEFT_PAREN, lexeme = "(", line = 4),
            Token(STRING, lexeme = "'done'", literal = "done", line = 4),
            Token(RIGHT_PAREN, lexeme = ")", line = 4),
            Token(NL, lexeme = "\n", line = 4),
            Token(EOF, lexeme = "", line = 5),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }
}
