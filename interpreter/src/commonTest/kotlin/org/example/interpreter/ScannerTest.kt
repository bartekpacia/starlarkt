package org.example.interpreter

import kotlin.test.Test
import kotlin.test.assertContentEquals

class ScannerTest {

    @Test
    fun `simple add`() {
        val src = "2 + 3\n"
        val expected = listOf(
            Token(TokenType.INT, lexeme = "2", literal = 2, line = 1),
            Token(TokenType.PLUS, lexeme = "+", literal = null, line = 1),
            Token(TokenType.INT, lexeme = "3", literal = 3, line = 1),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 1),
            Token(TokenType.EOF, lexeme = "", literal = null, line = 2),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `simple print`() {
        val src = "print('hey')\n"
        val expected = listOf(
            Token(TokenType.PRINT, lexeme = "print", literal = null, line = 1),
            Token(TokenType.LEFT_PAREN, lexeme = "(", literal = null, line = 1),
            Token(TokenType.STRING, lexeme = "'hey'", literal = "hey", line = 1),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", literal = null, line = 1),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 1),
            Token(TokenType.EOF, lexeme = "", literal = null, line = 2),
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
            Token(TokenType.HASH, lexeme = "#", literal = null, line = 1),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 1),
            Token(TokenType.IDENT, lexeme = "a", literal = null, line = 2),
            Token(TokenType.EQUAL, lexeme = "=", literal = null, line = 2),
            Token(TokenType.INT, lexeme = "4", literal = 4, line = 2),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 2),
            Token(TokenType.EOF, lexeme = "", literal = null, line = 3),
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
            Token(TokenType.PRINT, lexeme = "print", literal = null, line = 1),
            Token(TokenType.LEFT_PAREN, lexeme = "(", literal = null, line = 1),
            Token(TokenType.STRING, lexeme = "'hey'", literal = "hey", line = 1),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", literal = null, line = 1),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 1),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 2),
            Token(TokenType.HASH, lexeme = "#", literal = null, line = 3),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 3),
            Token(TokenType.EOF, lexeme = "", literal = null, line = 4),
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
            Token(TokenType.IDENT, lexeme = "a", literal = null, line = 1),
            Token(TokenType.EQUAL, lexeme = "=", literal = null, line = 1),
            Token(TokenType.INT, lexeme = "1", literal = 1, line = 1),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 1),
            Token(TokenType.IDENT, lexeme = "b", literal = null, line = 2),
            Token(TokenType.EQUAL, lexeme = "=", literal = null, line = 2),
            Token(TokenType.INT, lexeme = "2", literal = 2, line = 2),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 2),
            Token(TokenType.IDENT, lexeme = "c", literal = null, line = 3),
            Token(TokenType.EQUAL, lexeme = "=", literal = null, line = 3),
            Token(TokenType.STRING, lexeme = "'hej'", literal = "hej", line = 3),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 3),
            Token(TokenType.IDENT, lexeme = "d", literal = null, line = 4),
            Token(TokenType.EQUAL, lexeme = "=", literal = null, line = 4),
            Token(TokenType.IDENT, lexeme = "a", literal = null, line = 4),
            Token(TokenType.PLUS, lexeme = "+", literal = null, line = 4),
            Token(TokenType.IDENT, lexeme = "b", literal = null, line = 4),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 4),
            Token(TokenType.EOF, lexeme = "", literal = null, line = 5),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }
}
