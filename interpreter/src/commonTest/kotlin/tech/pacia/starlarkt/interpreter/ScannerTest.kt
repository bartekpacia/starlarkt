package tech.pacia.starlarkt.interpreter

import tech.pacia.starlarkt.interpreter.TokenType.*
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
            Token(IDENTIFIER, lexeme = "print", line = 1),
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
    fun `empty string with single quotes`() {
        val src = "print('')\n"
        val expected = listOf(
            Token(IDENTIFIER, lexeme = "print", line = 1),
            Token(LEFT_PAREN, lexeme = "(", line = 1),
            Token(STRING, lexeme = "''", literal = "", line = 1),
            Token(RIGHT_PAREN, lexeme = ")", line = 1),
            Token(NL, lexeme = "\n", line = 1),
            Token(EOF, lexeme = "", line = 2),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }

    @Test
    fun `empty string with double quotes`() {
        val src = "print(\"\")\n"
        val expected = listOf(
            Token(IDENTIFIER, lexeme = "print", line = 1),
            Token(LEFT_PAREN, lexeme = "(", line = 1),
            Token(STRING, lexeme = "\"\"", literal = "", line = 1),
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
            Token(IDENTIFIER, lexeme = "a", line = 2),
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
            Token(IDENTIFIER, lexeme = "print", line = 1),
            Token(LEFT_PAREN, lexeme = "(", line = 1),
            Token(STRING, lexeme = "'hey'", literal = "hey", line = 1),
            Token(RIGHT_PAREN, lexeme = ")", line = 1),
            Token(NL, lexeme = "\n", line = 1), // completely empty lines are ignored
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
            Token(IDENTIFIER, lexeme = "a", line = 1),
            Token(EQUAL, lexeme = "=", line = 1),
            Token(INT, lexeme = "1", literal = 1, line = 1),
            Token(NL, lexeme = "\n", line = 1),
            Token(IDENTIFIER, lexeme = "b", line = 2),
            Token(EQUAL, lexeme = "=", line = 2),
            Token(INT, lexeme = "2", literal = 2, line = 2),
            Token(NL, lexeme = "\n", line = 2),
            Token(IDENTIFIER, lexeme = "c", line = 3),
            Token(EQUAL, lexeme = "=", line = 3),
            Token(STRING, lexeme = "'hej'", literal = "hej", line = 3),
            Token(NL, lexeme = "\n", line = 3),
            Token(IDENTIFIER, lexeme = "d", line = 4),
            Token(EQUAL, lexeme = "=", line = 4),
            Token(IDENTIFIER, lexeme = "a", line = 4),
            Token(PLUS, lexeme = "+", line = 4),
            Token(IDENTIFIER, lexeme = "b", line = 4),
            Token(NL, lexeme = "\n", line = 4),
            Token(EOF, lexeme = "", line = 5),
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
            Token(IDENTIFIER, lexeme = "a", line = 1),
            Token(EQUAL, lexeme = "=", line = 1),
            Token(INT, lexeme = "1", literal = 1, line = 1),
            Token(NL, lexeme = "\n", line = 1),

            Token(IF, lexeme = "if", line = 2),
            Token(IDENTIFIER, lexeme = "a", line = 2),
            Token(COLON, lexeme = ":", line = 2),
            Token(NL, lexeme = "\n", line = 2),

            Token(INDENT, lexeme = "    ", line = 3),
            Token(IDENTIFIER, lexeme = "print", line = 3),
            Token(LEFT_PAREN, lexeme = "(", line = 3),
            Token(STRING, lexeme = "'a is one'", literal = "a is one", line = 3),
            Token(RIGHT_PAREN, lexeme = ")", line = 3),
            Token(NL, lexeme = "\n", line = 3),

            Token(DEDENT, lexeme = "", line = 4),
            Token(IDENTIFIER, lexeme = "print", line = 4),
            Token(LEFT_PAREN, lexeme = "(", line = 4),
            Token(STRING, lexeme = "'done'", literal = "done", line = 4),
            Token(RIGHT_PAREN, lexeme = ")", line = 4),
            Token(NL, lexeme = "\n", line = 4),

            Token(IF, lexeme = "if", line = 5),
            Token(NOT, lexeme = "not", line = 5),
            Token(IDENTIFIER, lexeme = "a", line = 5),
            Token(COLON, lexeme = ":", line = 5),
            Token(NL, lexeme = "\n", line = 5),

            Token(INDENT, lexeme = "    ", line = 6),
            Token(IDENTIFIER, lexeme = "print", line = 6),
            Token(LEFT_PAREN, lexeme = "(", line = 6),
            Token(STRING, lexeme = "'a is not one'", literal = "a is not one", line = 6),
            Token(RIGHT_PAREN, lexeme = ")", line = 6),
            Token(NL, lexeme = "\n", line = 6),

            Token(DEDENT, lexeme = "", line = 7),
            Token(EOF, lexeme = "", line = 7),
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
            Token(IDENTIFIER, lexeme = "a", line = 1),
            Token(EQUAL, lexeme = "=", line = 1),
            Token(INT, lexeme = "1", literal = 1, line = 1),
            Token(NL, lexeme = "\n", line = 1),

            Token(IF, lexeme = "if", line = 2),
            Token(IDENTIFIER, lexeme = "a", line = 2),
            Token(COLON, lexeme = ":", line = 2),
            Token(NL, lexeme = "\n", line = 2),

            Token(INDENT, lexeme = "    ", line = 3),
            Token(IDENTIFIER, lexeme = "print", line = 3),
            Token(LEFT_PAREN, lexeme = "(", line = 3),
            Token(STRING, lexeme = "'a is truthy'", literal = "a is truthy", line = 3),
            Token(RIGHT_PAREN, lexeme = ")", line = 3),
            Token(NL, lexeme = "\n", line = 3),

            Token(IF, lexeme = "if", line = 4),
            Token(IDENTIFIER, lexeme = "a", line = 4),
            Token(EQUAL_EQUAL, lexeme = "==", line = 4),
            Token(INT, lexeme = "2", literal = 2, line = 4),
            Token(COLON, lexeme = ":", line = 4),
            Token(NL, lexeme = "\n", line = 4),

            Token(INDENT, lexeme = "    ", line = 5),
            Token(IDENTIFIER, lexeme = "print", line = 5),
            Token(LEFT_PAREN, lexeme = "(", line = 5),
            Token(STRING, lexeme = "'a is two'", literal = "a is two", line = 5),
            Token(RIGHT_PAREN, lexeme = ")", line = 5),
            Token(NL, lexeme = "\n", line = 5),

            Token(DEDENT, lexeme = "", line = 8),
            Token(DEDENT, lexeme = "", line = 8),
            Token(IDENTIFIER, lexeme = "print", line = 8),
            Token(LEFT_PAREN, lexeme = "(", line = 8),
            Token(STRING, lexeme = "'done'", literal = "done", line = 8),
            Token(RIGHT_PAREN, lexeme = ")", line = 8),
            Token(NL, lexeme = "\n", line = 8),

            Token(EOF, lexeme = "", line = 9),
        )

        val scanner = Scanner(src, onError = { errorMessage -> throw AssertionError(errorMessage) })
        val actual = scanner.scanTokens()

        assertContentEquals(expected, actual)
    }
}
