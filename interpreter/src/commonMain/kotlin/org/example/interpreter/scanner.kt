package org.example.interpreter

import org.example.interpreter.TokenType.AND
import org.example.interpreter.TokenType.BREAK
import org.example.interpreter.TokenType.COLON
import org.example.interpreter.TokenType.COMMA
import org.example.interpreter.TokenType.CONTINUE
import org.example.interpreter.TokenType.DEDENT
import org.example.interpreter.TokenType.DEF
import org.example.interpreter.TokenType.DOT
import org.example.interpreter.TokenType.ELIF
import org.example.interpreter.TokenType.ELSE
import org.example.interpreter.TokenType.EOF
import org.example.interpreter.TokenType.EQUAL
import org.example.interpreter.TokenType.EQUAL_EQUAL
import org.example.interpreter.TokenType.FLOAT
import org.example.interpreter.TokenType.FOR
import org.example.interpreter.TokenType.GREATER
import org.example.interpreter.TokenType.GREATER_EQUAL
import org.example.interpreter.TokenType.IDENTIFIER
import org.example.interpreter.TokenType.IF
import org.example.interpreter.TokenType.IN
import org.example.interpreter.TokenType.INDENT
import org.example.interpreter.TokenType.INT
import org.example.interpreter.TokenType.LAMBDA
import org.example.interpreter.TokenType.LEFT_BRACE
import org.example.interpreter.TokenType.LEFT_BRACKET
import org.example.interpreter.TokenType.LEFT_PAREN
import org.example.interpreter.TokenType.LESS
import org.example.interpreter.TokenType.LESS_EQUAL
import org.example.interpreter.TokenType.LOAD
import org.example.interpreter.TokenType.MINUS
import org.example.interpreter.TokenType.NL
import org.example.interpreter.TokenType.NOT
import org.example.interpreter.TokenType.NOT_EQUAL
import org.example.interpreter.TokenType.OR
import org.example.interpreter.TokenType.PASS
import org.example.interpreter.TokenType.PLUS
import org.example.interpreter.TokenType.PRINT
import org.example.interpreter.TokenType.RETURN
import org.example.interpreter.TokenType.RIGHT_BRACE
import org.example.interpreter.TokenType.RIGHT_BRACKET
import org.example.interpreter.TokenType.RIGHT_PAREN
import org.example.interpreter.TokenType.SEMI
import org.example.interpreter.TokenType.SLASH
import org.example.interpreter.TokenType.STAR
import org.example.interpreter.TokenType.STRING
import org.example.interpreter.TokenType.WHILE

/**
 * The contents of a Starlark file are broken into a sequence of tokens of five kinds:
 *  - white space (comments are treated as white space too)
 *  - punctuation
 *  - keywords
 *  - identifiers
 *  - literals
 *
 *  Each token is formed from the longest sequence of characters that would form a valid token of each kind.
 *
 *  See the [relevant spec fragment "Lexical Elements"](https://github.com/google/starlark-go/blob/master/doc/spec.md#lexical-elements).
 */
public enum class TokenType {
    // Single-character tokens
    LEFT_PAREN, RIGHT_PAREN, LEFT_BRACE, RIGHT_BRACE, LEFT_BRACKET, RIGHT_BRACKET, COMMA, DOT, MINUS, PLUS, SLASH, STAR, SEMI, COLON, NL,

    // Multi-character tokens
    EQUAL, NOT_EQUAL, EQUAL_EQUAL, GREATER, GREATER_EQUAL, LESS, LESS_EQUAL,

    // Literals
    INT, FLOAT, STRING, IDENTIFIER,

    // Keywords
    AND, BREAK, CONTINUE, DEF, ELIF, ELSE, FOR, IF, IN, LAMBDA, LOAD, NOT, OR, PASS, RETURN, WHILE, PRINT,

    INDENT, DEDENT, EOF,
}

/**
 * When we take a _lexeme_ and bundle it together with other data, it results in a _token_.
 *
 * Tokens for literals store the value, but other kinds of lexemes don’t need that state.
 */
public data class Token(
    val type: TokenType,
    /**
     * A raw substring of the source code.
     */
    val lexeme: String,
    val literal: Any? = null,
    var line: Int,
) {

    // override fun toString(): String {
    //     return "$type $lexeme literal=$literal"
    //
    //     return if (literal == null) {
    //         "$type ${if (lexeme == "\n") "" else lexeme}, literal=null, line=$line"
    //     } else {
    //         "$type $lexeme literal=$literal, line=$line"
    //     }
    // }
}

private val keywords: Map<String, TokenType> = mapOf(
    "and" to AND,
    "break" to BREAK,
    "continue" to CONTINUE,
    "def" to DEF,
    "elif" to ELIF,
    "else" to ELSE,
    "for" to FOR,
    "if" to IF,
    "in" to IN,
    "lambda" to LAMBDA,
    "load" to LOAD,
    "not" to NOT,
    "or" to OR,
    "pass" to PASS,
    "return" to RETURN,
    "while" to WHILE, // see some discussion about while loops in #4
    "print" to PRINT, // TODO: remove this hack. print should not be special
    // None, True, and False are identifiers, not keywords (and they can be reassigned)
)

private val restrictedKeywords: Set<String> = setOf(
    "as", "assert", "async", "await", "class", "del", "except", "finally", "from",
    "global", "import", "is", "nonlocal", "raise", "try", "while", "with", "yield",
)

/**
 * Turns Starlark source code into a series of tokens that can be viewed as meaningful units called _tokens_, as
 * opposed to just a sequence of characters.
 */
public class Scanner(
    private val src: String,
    private val onError: (errorMessage: String) -> Unit, // = { _, _ -> },
) {
    private val tokens = mutableListOf<Token>()
    private var start = 0
    private var current = 0
    private var line = 1

    /**
     * Stack of indents and outdents.
     */
    private var dents = mutableListOf<Int>(0)

    /**
     * Number of leading spaces (a tab is worth 8 spaces).
     *
     * If the current line has no leading spaces and we already hit a non-whitespace token,
     * it's set to -1 to indicate next spaces/tabs must not be considered in calculating indentation.
     */
    private var leadingSpaces = 0

    private fun _onError(message: String, line: Int) {
        onError("LexicalError at line $line: $message")
    }

    public fun scanTokens(): List<Token> {
        // In each turn of this loop, we scan a single token
        while (!isAtEnd()) {
            // We are at the beginning of the next lexeme
            start = current
            scanToken()
        }

        // Generate remaining outdents
        while (dents.last() > 0) {
            dents.removeLast()
            addToken(DEDENT, lexeme = "")
        }

        tokens.add(Token(EOF, "", null, line))
        return tokens
    }

    private fun scanToken() {
        // Recognize lexemes
        val c = advance()

        if (c == ' ') {
            if (leadingSpaces == -1) return // Ignore spaces....
            leadingSpaces++ // ...unless we are consuming a new indented line
            return
        } else if (c == '\t') {
            if (leadingSpaces == -1) return // Ignore tabs...
            leadingSpaces += 8 // ...unless we are consuming a new indented line
            return
        } else if (c == '\n') {
            // if (src[current - 2] != '\n') addToken(NL)
            if (tokens.lastOrNull()?.type != NL) addToken(NL)
            line++
            leadingSpaces = 0
            return
        }

        if (leadingSpaces != -1) {
            // If we reached here, then convert accumulated leading whitespace (if any) into indents/outdents
            val prevIndent = dents.last()
            if (leadingSpaces == prevIndent) {
                // nothing happens
            } else if (leadingSpaces > prevIndent) {
                dents.add(leadingSpaces)
                addToken(INDENT, lexeme = "    ")
            } else if (leadingSpaces < prevIndent) {
                // Assert that one of the indents on the stack matches the current outdent we've just encountered
                if (dents.none { it == leadingSpaces }) {
                    _onError("Unexpected outdent of size $leadingSpaces (does not match any previous indents)", line)
                    return
                }

                while (dents.last() > leadingSpaces) {
                    dents.removeLast()
                    addToken(DEDENT, lexeme = "")
                }
            }
        }

        leadingSpaces = -1 // Set a sentinel value to signal that leading whitespace in line has been consumed

        if (c == '(') addToken(LEFT_PAREN)
        else if (c == ')') addToken(RIGHT_PAREN)
        else if (c == '{') addToken(LEFT_BRACE)
        else if (c == '}') addToken(RIGHT_BRACE)
        else if (c == '[') addToken(LEFT_BRACKET)
        else if (c == ']') addToken(RIGHT_BRACKET)
        else if (c == ',') addToken(COMMA)
        else if (c == '.') addToken(DOT)
        else if (c == '-') addToken(MINUS)
        else if (c == '+') addToken(PLUS)
        else if (c == ';') addToken(SEMI)
        else if (c == '*') addToken(STAR)
        else if (c == '/') addToken(SLASH)
        else if (c == ':') addToken(COLON)
        else if (c == '!') {
            // In Starlark, the '!' doesn't negate. It's only used for inequality comparison.
            if (match('=')) addToken(NOT_EQUAL)
            else _onError("Unexpected character '$c' (expected '='", line)
        } else if (c == '=') addToken(if (match('=')) EQUAL_EQUAL else EQUAL)
        else if (c == '<') addToken(if (match('=')) LESS_EQUAL else LESS)
        else if (c == '>') addToken(if (match('=')) GREATER_EQUAL else GREATER)
        else if (c == '#') {
            // Consume to the end of the line
            while (peek() != '\n') {
                advance(ignore = true)
            }
        } else if (c == '\'' || c == '"') string(c)
        else {
            if (c.isDigit()) {
                number()
            } else if (c.isAlpha()) {
                identifier()
            } else {
                _onError("Unexpected character '$c'", line)
            }
        }

    }

    private fun isAtEnd(): Boolean = current >= src.length

    private fun advance(ignore: Boolean = false): Char {
        if (ignore) start++
        val currentChar = src[current]
        current++
        return currentChar
    }

    private fun peek(): Char {
        if (isAtEnd()) return 0.toChar()
        return src[current]
    }

    private fun peekNext(): Char {
        if (isAtEnd()) return '\u0000'
        return src[current + 1]
    }

    private fun addToken(type: TokenType, literal: Any? = null, lexeme: String? = null) {
        val lexeme = lexeme ?: src.substring(start, current)
        tokens.add(Token(type, lexeme, literal, line))
    }

    private fun match(expected: Char): Boolean {
        if (isAtEnd()) return false
        if (src[current] != expected) return false
        current++
        return true
    }

    private fun string(startingQuote: Char) {
        if (startingQuote == '\'') {
            var currentChar = peek()
            while (currentChar != '\'') {
                currentChar = advance()
            }
        } else if (startingQuote == '"') {
            var currentChar = peek()
            while (currentChar != '"') {
                currentChar = advance()
            }
        }

        // if (isAtEnd()) {
        //     _onError("Unexpected string", line)
        // }

        val value = src.substring(start + 1, current - 1) // Trim the surrounding quotes
        addToken(STRING, literal = value)
    }

    private fun number() {
        while (peek().isDigit()) {
            advance()
        }

        // Look for a fractional part
        var isFloat = false
        if (peek() == '.' && peekNext().isDigit()) {
            advance() // Consume the "."
            isFloat = true

            while (peek().isDigit()) {
                advance()
            }
        }

        if (isFloat) {
            addToken(FLOAT, literal = src.substring(start, current).toFloat())
        } else {
            addToken(INT, literal = src.substring(start, current).toInt())
        }
    }

    private fun identifier() {
        while (peek().isAlphaNumeric()) advance()

        val text = src.substring(start, current)
        val tokenType = keywords[text] ?: IDENTIFIER // If not a keyword, then it's an identifier
        addToken(tokenType)
    }
}

private fun Char.isAlpha(): Boolean {
    return this in 'a'..'z' || this in 'A'..'Z' || this == '_'
}

private fun Char.isAlphaNumeric(): Boolean = isAlpha() || isDigit()

/**
 * A lexical error occurs when an input is feeded into the Scanner that it doesn't recognize.
 */
public class LexicalError(
    public val line: Int,
    public override val message: String,
) : Exception()
