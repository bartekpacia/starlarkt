# Grammar

Here is documented the grammar currently implemented by `starlarkt`.

As we progress with implementation, we will approach [the official spec].

[the official spec]: https://github.com/google/starlark-go/blob/master/doc/spec.md

```renderscript # renderscript just so happens to have nice syntax highlighting
program             → (statement)* EOF;
statement           → assignStatement | expressionStatement;
assignStatement     → IDENT "=" expression;
expressionStatement → expression NL;
expression          → equality ;
equality            → comparison ( ( "!=" | "==" ) comparison )* ;
comparison          → term ( ( ">" | ">=" | "<" | "<=" ) term )* ;
term                → factor ( ( "-" | "+" ) factor )* ;
factor              → unary ( ( "/" | "*" ) unary )* ;
unary               → ( "-" | "not" ) expression
                    | primary ;
primary             → INT | FLOAT | STRING | IDENT | "(" expression ")" ;
```
