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

New grammar:

```renderscript
File        = (Statement | "\n")* eof .
Statement   = (IfStmt | SimpleStmt | PrintStmt ) .
DefStmt     = "def" identifier "(" (Parameters (",")? )? ")" ":" BlockStmt .
Parameters  = Parameter ("," Parameter)*
IfStmt      = "if" Expression ":" BlockStmt .
BlockStmt   = "\n" ident Statement 
PrintStmt   = "print" "(" Expression ")" "\n" . # hacky hacky!
SimpleStmt  = SmallStmt (";" SmallStmt)* [";"] "\n" .
SmallStmt   = AssignStmt
            | ExprStmt
            .
AssignStmt  = Expression ("=") Expression .
ExprStmt    = Expression .

# productions to resolve ambiguity in expressions
Expression  = Equality ;
Equality    = Comparison ( ( "!=" | "==" ) Comparison )* .
Comparison  = Term ( ( ">" | ">=" | "<" | "<=" ) Term )* .
Term        = Factor ( ( "-" | "+" ) Factor )* .
Factor      = Unary ( ( "/" | "*" ) Unary )* .
Unary       = ( "-" | "not" ) Unary
            | Call ;
Call        = Primary ( "(" arguments? ")" | "." identifier
Primary     = INT | FLOAT | STRING | IDENT | "(" Expression ")" ; s
```

Starlark's grammar says:

> Ambiguity is resolved using operator precedence.

Here, we design the grammar to be unambiguous.
