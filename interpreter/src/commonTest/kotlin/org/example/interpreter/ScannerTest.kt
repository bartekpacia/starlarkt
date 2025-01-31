package org.example.interpreter

import kotlin.test.Test
import kotlin.test.assertContentEquals

class ScannerTest {

    @Test
    fun `simple add`() {
        val src = "2 + 3\n"
        val expected = listOf(
            Token(TokenType.NUMBER, lexeme = "2", literal = 2.0, line = 1),
            Token(TokenType.PLUS, lexeme = "+", literal = null, line = 1),
            Token(TokenType.NUMBER, lexeme = "3", literal = 3.0, line = 1),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 1),
            Token(TokenType.EOF, lexeme = "", literal = null, line = 2),
        )

        val scanner = Scanner(src)

        assertContentEquals(expected, scanner.scanTokens())
    }

    @Test
    fun `simple print`() {
        val src = "print('hey')\n"
        val expected = listOf(
            Token(TokenType.IDENT, lexeme = "print", literal = null, line = 1),
            Token(TokenType.LEFT_PAREN, lexeme = "(", literal = null, line = 1),
            Token(TokenType.STRING, lexeme = "'hey'", literal = "hey", line = 1),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", literal = null, line = 1),
            Token(TokenType.NL, lexeme = "\n", literal = null, line = 1),
            Token(TokenType.EOF, lexeme = "", literal = null, line = 2),
        )

        val scanner = Scanner(src)

        assertContentEquals(expected, scanner.scanTokens())
    }
}
