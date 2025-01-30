package org.example.interpreter

import org.example.interpreter.TokenType.EOF

/**
 * The contents of a Starlark file are broken into a sequence of tokens of five kinds:
 *  - white space
 *  - punctuation
 *  - keywords
 *  - identifiers
 *  - literals
 *
 *  See the [relevant spec fragment](https://github.com/google/starlark-go/blob/master/doc/spec.md#lexical-elements).
 */
public enum class TokenType {
    // Single-character tokens
    LEFT_PAREN, RIGHT_PAREN, LEFT_BRACE, RIGHT_BRACE,
    COMMA, DOT, MINUS, PLUS, SLASH, STAR,

    // Multi-character tokens
    EQUAL, EQUAL_EQUAL,
    GREATER, GREATER_EQUAL,
    LESS, LESS_EQUAL,

    // Literals
    IDENT, STRING, NUMBER,

    // Keywords
    AND, ELSE,

    EOF,
}

public data class Token(
    val type: TokenType,
    val lexeme: String,
    val literal: String?,
    var line: Int,
) {
    override fun toString(): String = "$type $lexeme $literal"
}

public class Scanner(private val source: String) {
    private val tokens: MutableList<Token> = mutableListOf()
    private var start = 0
    private var current = 0
    private var line = 1

    private fun isAtEnd(): Boolean = current >= source.length

    private fun advance(): Char = source[current++]

    public fun scanTokens(): List<Token> {
        while (!isAtEnd()) {
            // We are at the beginning of the next lexeme
            start = current
            scanToken()
        }

        tokens.add(Token(EOF, "", null, line))
        return tokens
    }

    private fun scanToken() {
        val c = advance()
    }
}
