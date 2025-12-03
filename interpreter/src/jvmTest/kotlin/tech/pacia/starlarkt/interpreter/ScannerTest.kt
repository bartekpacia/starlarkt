package tech.pacia.starlarkt.interpreter

import kotlin.test.Test
import kotlin.test.assertContentEquals

class ScannerTest {

    @Test
    fun `simple add`() {
        val src = "2 + 3\n"
        val expected = listOf(
            Token(TokenType.INT, lexeme = "2", literal = 2, line = 1),
            Token(TokenType.PLUS, lexeme = "+", line = 1),
            Token(TokenType.INT, lexeme = "3", literal = 3, line = 1),
            Token(TokenType.NL, lexeme = "\n", line = 1),
            Token(TokenType.EOF, lexeme = "", line = 2),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `simple print`() {
        val src = "print('hey')\n"
        val expected = listOf(
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 1),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 1),
            Token(TokenType.STRING, lexeme = "'hey'", literal = "hey", line = 1),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 1),
            Token(TokenType.NL, lexeme = "\n", line = 1),
            Token(TokenType.EOF, lexeme = "", line = 2),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `empty string with single quotes`() {
        val src = "print('')\n"
        val expected = listOf(
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 1),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 1),
            Token(TokenType.STRING, lexeme = "''", literal = "", line = 1),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 1),
            Token(TokenType.NL, lexeme = "\n", line = 1),
            Token(TokenType.EOF, lexeme = "", line = 2),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `empty string with double quotes`() {
        val src = "print(\"\")\n"
        val expected = listOf(
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 1),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 1),
            Token(TokenType.STRING, lexeme = "\"\"", literal = "", line = 1),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 1),
            Token(TokenType.NL, lexeme = "\n", line = 1),
            Token(TokenType.EOF, lexeme = "", line = 2),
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
            Token(TokenType.NL, lexeme = "\n", line = 1),
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 2),
            Token(TokenType.EQUAL, lexeme = "=", line = 2),
            Token(TokenType.INT, lexeme = "4", literal = 4, line = 2),
            Token(TokenType.NL, lexeme = "\n", line = 2),
            Token(TokenType.EOF, lexeme = "", line = 3),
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
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 1),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 1),
            Token(TokenType.STRING, lexeme = "'hey'", literal = "hey", line = 1),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 1),
            Token(TokenType.NL, lexeme = "\n", line = 1), // completely empty lines are ignored
            Token(TokenType.EOF, lexeme = "", line = 4),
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
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 1),
            Token(TokenType.EQUAL, lexeme = "=", line = 1),
            Token(TokenType.INT, lexeme = "1", literal = 1, line = 1),
            Token(TokenType.NL, lexeme = "\n", line = 1),
            Token(TokenType.IDENTIFIER, lexeme = "b", line = 2),
            Token(TokenType.EQUAL, lexeme = "=", line = 2),
            Token(TokenType.INT, lexeme = "2", literal = 2, line = 2),
            Token(TokenType.NL, lexeme = "\n", line = 2),
            Token(TokenType.IDENTIFIER, lexeme = "c", line = 3),
            Token(TokenType.EQUAL, lexeme = "=", line = 3),
            Token(TokenType.STRING, lexeme = "'hej'", literal = "hej", line = 3),
            Token(TokenType.NL, lexeme = "\n", line = 3),
            Token(TokenType.IDENTIFIER, lexeme = "d", line = 4),
            Token(TokenType.EQUAL, lexeme = "=", line = 4),
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 4),
            Token(TokenType.PLUS, lexeme = "+", line = 4),
            Token(TokenType.IDENTIFIER, lexeme = "b", line = 4),
            Token(TokenType.NL, lexeme = "\n", line = 4),
            Token(TokenType.EOF, lexeme = "", line = 5),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `if statements`() {
        val src = """
        |a = 1
        |if a:
        |  print('a is one')
        |print('done')
        |if not a:
        |  print('a is not one')
        """.trimMargin("|").replace("  ", "\t") + "\n"

        val expected = listOf(
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 1),
            Token(TokenType.EQUAL, lexeme = "=", line = 1),
            Token(TokenType.INT, lexeme = "1", literal = 1, line = 1),
            Token(TokenType.NL, lexeme = "\n", line = 1),

            Token(TokenType.IF, lexeme = "if", line = 2),
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 2),
            Token(TokenType.COLON, lexeme = ":", line = 2),
            Token(TokenType.NL, lexeme = "\n", line = 2),

            Token(TokenType.INDENT, lexeme = "    ", line = 3),
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 3),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 3),
            Token(TokenType.STRING, lexeme = "'a is one'", literal = "a is one", line = 3),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 3),
            Token(TokenType.NL, lexeme = "\n", line = 3),

            Token(TokenType.DEDENT, lexeme = "", line = 4),
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 4),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 4),
            Token(TokenType.STRING, lexeme = "'done'", literal = "done", line = 4),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 4),
            Token(TokenType.NL, lexeme = "\n", line = 4),

            Token(TokenType.IF, lexeme = "if", line = 5),
            Token(TokenType.NOT, lexeme = "not", line = 5),
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 5),
            Token(TokenType.COLON, lexeme = ":", line = 5),
            Token(TokenType.NL, lexeme = "\n", line = 5),

            Token(TokenType.INDENT, lexeme = "    ", line = 6),
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 6),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 6),
            Token(TokenType.STRING, lexeme = "'a is not one'", literal = "a is not one", line = 6),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 6),
            Token(TokenType.NL, lexeme = "\n", line = 6),

            Token(TokenType.DEDENT, lexeme = "", line = 7),
            Token(TokenType.EOF, lexeme = "", line = 7),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `nested if statements`() {
        val src = """
        |a = 1
        |if a:
        |  print('a is truthy')
        |  if a == 2:
        |    print('a is two')
        |
        |
        |print('done')
        """.trimMargin("|").replace("  ", "\t") + "\n"

        val expected = listOf(
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 1),
            Token(TokenType.EQUAL, lexeme = "=", line = 1),
            Token(TokenType.INT, lexeme = "1", literal = 1, line = 1),
            Token(TokenType.NL, lexeme = "\n", line = 1),

            Token(TokenType.IF, lexeme = "if", line = 2),
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 2),
            Token(TokenType.COLON, lexeme = ":", line = 2),
            Token(TokenType.NL, lexeme = "\n", line = 2),

            Token(TokenType.INDENT, lexeme = "    ", line = 3),
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 3),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 3),
            Token(TokenType.STRING, lexeme = "'a is truthy'", literal = "a is truthy", line = 3),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 3),
            Token(TokenType.NL, lexeme = "\n", line = 3),

            Token(TokenType.IF, lexeme = "if", line = 4),
            Token(TokenType.IDENTIFIER, lexeme = "a", line = 4),
            Token(TokenType.EQUAL_EQUAL, lexeme = "==", line = 4),
            Token(TokenType.INT, lexeme = "2", literal = 2, line = 4),
            Token(TokenType.COLON, lexeme = ":", line = 4),
            Token(TokenType.NL, lexeme = "\n", line = 4),

            Token(TokenType.INDENT, lexeme = "    ", line = 5),
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 5),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 5),
            Token(TokenType.STRING, lexeme = "'a is two'", literal = "a is two", line = 5),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 5),
            Token(TokenType.NL, lexeme = "\n", line = 5),

            Token(TokenType.DEDENT, lexeme = "", line = 8),
            Token(TokenType.DEDENT, lexeme = "", line = 8),
            Token(TokenType.IDENTIFIER, lexeme = "print", line = 8),
            Token(TokenType.LEFT_PAREN, lexeme = "(", line = 8),
            Token(TokenType.STRING, lexeme = "'done'", literal = "done", line = 8),
            Token(TokenType.RIGHT_PAREN, lexeme = ")", line = 8),
            Token(TokenType.NL, lexeme = "\n", line = 8),

            Token(TokenType.EOF, lexeme = "", line = 9),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }
}