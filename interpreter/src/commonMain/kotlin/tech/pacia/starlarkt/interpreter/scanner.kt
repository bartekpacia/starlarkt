package tech.pacia.starlarkt.interpreter

import tech.pacia.starlarkt.interpreter.TokenType.*
import kotlin.contracts.contract

/**
 * The contents of a Starlark file are broken into a sequence of tokens.
 * There are five kinds of tokens:
 *  - white space (comments are treated as white space too)
 *  - punctuation
 *  - keywords
 *  - identifiers
 *  - literals
 *
 * Each token is formed from the longest sequence of characters that would form a valid token of each kind.
 *
 * See the [relevant spec fragment "Lexical Elements"](https://github.com/bazelbuild/starlark/blob/master/spec.md#lexical-elements).
 */
public enum class TokenType {
    // Single-character tokens
    LEFT_PAREN, RIGHT_PAREN, LEFT_BRACE, RIGHT_BRACE, LEFT_BRACKET, RIGHT_BRACKET, COMMA, DOT, MINUS, PLUS, SLASH, STAR, PERCENT, AMP, PIPE, CARET, TILDE, SEMI, COLON, NL,

    // Multi-character tokens
    EQUAL, NOT_EQUAL, EQUAL_EQUAL, GREATER, GREATER_GREATER, GREATER_EQUAL, LESS, LESS_LESS, LESS_EQUAL, SLASH_SLASH, PLUS_EQUAL, MINUS_EQUAL, STAR_EQUAL, SLASH_EQUAL, PERCENT_EQUAL, SLASH_SLASH_EQUAL,

    // Literals
    INT, FLOAT, STRING, IDENTIFIER,

    // Keywords
    AND, BREAK, CONTINUE, DEF, ELIF, ELSE, FOR, IF, IN, LAMBDA, LOAD, NOT, OR, PASS, RETURN, WHILE, NOT_IN,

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

    override fun toString(): String {
        return if (literal == null) {
            val presentableLexeme = when (type) {
                NL, COMMA, INDENT, DEDENT -> ""
                else -> " $lexeme"
            }
            "$type$presentableLexeme, literal=null, line=$line"
        } else {
            "$type $lexeme literal=$literal, line=$line"
        }
    }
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
    // None, True, and False are identifiers, not keywords (and they can be reassigned)
)

private val restrictedKeywords: Set<String> = setOf(
    "as", "assert", "async", "await", "class", "del", "except", "finally", "from",
    "global", "import", "is", "nonlocal", "raise", "try", "with", "yield",
)

/**
 * Turns Starlark source code into a series of meaningful units called _tokens_,
 * as opposed to just a sequence of characters.
 *
 * Also known as: lexical analyzer, lexer, or tokenizer.
 *
 * To start scanning, call the [scanTokens] method.
 * It scans and continues scanning even in case of errors.
 * After scanning finishes, [scanToken] returns a list of tokens,
 * or throws a [LexicalError] if there was at least one error.
 */
internal class Scanner(
    private val src: String,
    private val onError: (errorMessage: String) -> Unit = ::println,
) {
    private val tokens = mutableListOf<Token>()
    private var start = 0
    private var current = 0
    private var line = 1

    /**
     * Stack of indents and outdents.
     */
    private var dents = mutableListOf(0)

    /**
     * See [Implicit line joining](https://docs.python.org/3/reference/lexical_analysis.html#implicit-line-joining)
     * (Python Documentation).
     */
    private var implicitLineJoining = false

    /**
     * Number of leading spaces (a tab is worth 8 spaces).
     *
     * If the current line has no leading spaces, and we already hit a non-whitespace token,
     * it's set to -1 to indicate next spaces/tabs must not be considered in calculating indentation.
     */
    private var leadingSpaces = 0

    private val lexicalErrors: MutableList<String> = mutableListOf()

    private fun reportError(message: String) {
        val errorMessage = "Lexical error at line $line: $message"
        lexicalErrors.add(errorMessage)
        onError(errorMessage)
    }

    fun scanTokens(): List<Token> {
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

        if (lexicalErrors.isNotEmpty()) {
            throw LexicalError(lexicalErrors.joinToString("\n"))
        }

        return tokens
    }

    private fun scanToken() {
        // Recognize lexemes
        val c = advance()

        @Suppress("CascadeIf") if (c == ' ') {
            if (leadingSpaces == -1 || implicitLineJoining) return // Ignore spaces....
            leadingSpaces++ // ...unless we are consuming a new indented line
            return
        } else if (c == '\t') {
            if (leadingSpaces == -1 || implicitLineJoining) return // Ignore tabs...
            leadingSpaces += 8 // ...unless we are consuming a new indented line
            return
        } else if (c == '\n') {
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
                    reportError("Unexpected outdent of size $leadingSpaces (does not match any previous indents)")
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
        else if (c == '{') {
            addToken(LEFT_BRACE)
            implicitLineJoining = true
        } else if (c == '}') {
            addToken(RIGHT_BRACE)
            implicitLineJoining = false
        } else if (c == '[') {
            addToken(LEFT_BRACKET)
            implicitLineJoining = true
        } else if (c == ']') {
            addToken(RIGHT_BRACKET)
            implicitLineJoining = false
        } else if (c == ',') addToken(COMMA)
        else if (c == '.') addToken(DOT)
        else if (c == '-') {
            if (match('=')) addToken(MINUS_EQUAL)
            else addToken(MINUS)
        } else if (c == '+') {
            if (match('=')) addToken(PLUS_EQUAL)
            else addToken(PLUS)
        } else if (c == ';') addToken(SEMI)
        else if (c == '*') {
            if (match('=')) addToken(STAR_EQUAL)
            else addToken(STAR)
        } else if (c == '%') addToken(PERCENT)
        else if (c == '/') {
            if (match('/')) {
                if (match('=')) addToken(SLASH_SLASH_EQUAL)
                else addToken(SLASH_SLASH)
            } else if (match('=')) addToken(SLASH_EQUAL)
            else addToken(SLASH)
        } else if (c == ':') addToken(COLON)
        else if (c == '|') addToken(PIPE)
        else if (c == '&') addToken(AMP)
        else if (c == '^') addToken(CARET)
        else if (c == '~') addToken(TILDE)
        else if (c == '!') {
            // In Starlark, the '!' doesn't negate. It's only used for inequality comparison.
            if (match('=')) addToken(NOT_EQUAL)
            else reportError("Unexpected character '$c' (expected '='")
        } else if (c == '=') {
            if (match('=')) addToken(EQUAL_EQUAL)
            else addToken(EQUAL)
        } else if (c == '<') {
            if (match('=')) addToken(LESS_EQUAL)
            else if (match('<')) addToken(LESS_LESS)
            else addToken(LESS)
        } else if (c == '>') {
            if (match('=')) addToken(GREATER_EQUAL)
            else if (match('>')) addToken(GREATER_GREATER)
            else addToken(GREATER)
        } else if (c == '#') {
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
                reportError("Unexpected character '$c'")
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
        if (implicitLineJoining && (type == NL || type == INDENT || type == DEDENT)) return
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
        var endsWithQuote = true
        while (true) {
            val char = advance()
            if (char == startingQuote) break
            if (char == '\n') {
                reportError("Unexpected newline in string literal")
                endsWithQuote = false
                break
            }
        }

        val startIndex = start + 1
        val endIndex = if (endsWithQuote) current - 1 else current // Trim the surrounding quotes
        val value = src.substring(startIndex, endIndex)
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
        if (text in restrictedKeywords) reportError("Restricted keyword '$text' cannot be used as an identifier")

        val tokenType = keywords[text] ?: IDENTIFIER // If not a keyword, then it's an identifier
        addToken(tokenType)
    }
}

private fun Char.isAlpha(): Boolean {
    return this in 'a'..'z' || this in 'A'..'Z' || this == '_'
}

private fun Char.isAlphaNumeric(): Boolean = isAlpha() || isDigit()

/**
 * A lexical error occurs when an input is fed into the Scanner that it doesn't recognize.
 */
internal class LexicalError(
    override val message: String,
) : RuntimeException()
