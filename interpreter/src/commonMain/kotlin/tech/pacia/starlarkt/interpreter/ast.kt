package tech.pacia.starlarkt.interpreter

public data class File(
    public val statements: List<Stmt>,
)

//region Expressions

public interface ExprVisitor<R> {
    public fun visitBinaryExpr(expr: BinaryExpr): R
    public fun visitCallExpr(expr: CallExpr): R
    public fun visitLambdaExpr(expr: LambdaExpr): R
    public fun visitIfExpr(expr: IfExpr): R
    public fun visitLiteralExpr(expr: LiteralExpr): R
    public fun visitUnaryExpr(expr: UnaryExpr): R
    public fun visitVariableExpr(expr: VariableExpr): R
    public fun visitAttributeExpr(expr: AttributeExpr): R
    public fun visitListExpr(expr: ListExpr): R
    public fun visitDictExpr(expr: DictExpr): R
    public fun visitTupleExpr(expr: TupleExpr): R
    public fun visitSubscriptExpr(expr: SubscriptExpr): R
}

public abstract class Expr {
    public abstract fun <R> accept(visitor: ExprVisitor<R>): R
}

/**
 * See [Binary operators precedence](https://github.com/bazelbuild/starlark/blob/master/spec.md#binary-operators).
 */
public data class BinaryExpr(
    public val left: Expr,
    public val operator: Token,
    public val right: Expr,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitBinaryExpr(this)
    }
}

/**
 * See [Functions](https://github.com/bazelbuild/starlark/blob/master/spec.md#functions).
 */
public data class CallExpr(
    public val callee: Expr,
    public val closingParen: Token,
    public val arguments: List<Expr>,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitCallExpr(this)
    }
}

public data class SubscriptExpr(
    public val callee: Expr,
    public val closingBracket: Token,
    public val argument: Expr,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitSubscriptExpr(this)
    }
}

public data class LiteralExpr(
    public var value: Any?, // TODO: ~~Replace with StarValue~~ NO: It has to be materialized into StarValue at runtime
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitLiteralExpr(this)
    }
}

public data class LambdaExpr(
    public val params: List<Token>,
    public val body: Expr,
    public val lambdaToken: Token,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitLambdaExpr(this)
    }
}

public data class IfExpr(
    public val condition: Expr,
    public val thenBranch: Expr,
    public val elseBranch: Expr,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitIfExpr(this)
    }
}

public data class UnaryExpr(
    public val operator: Token,
    public val right: Expr,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitUnaryExpr(this)
    }
}

// TODO: Rename to VariableRefExpr, or IdentifierRefExpr?
public data class VariableExpr(
    public var name: Token,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitVariableExpr(this)
    }
}

public data class AttributeExpr(
    public val callee: Expr,
    public val name: Token,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitAttributeExpr(this)
    }
}

public data class ListExpr(
    public val elements: List<Expr>,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitListExpr(this)
    }
}

public data class DictExpr(
    public val entries: List<Pair<Expr, Expr>>,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitDictExpr(this)
    }
}

public data class TupleExpr(
    public val elements: List<Expr>,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitTupleExpr(this)
    }
}

//endregion

//region Statements

public interface StmtVisitor<R> {
    public fun visitExprStmt(stmt: ExprStmt): R
    public fun visitAssignStmt(stmt: AssignStmt): R
    public fun visitDefStmt(stmt: DefStmt): R
    public fun visitWhileStmt(stmt: WhileStmt): R
    public fun visitForStmt(stmt: ForStmt): R
    public fun visitIfStmt(stmt: IfStmt): R
    public fun visitReturnStmt(stmt: ReturnStmt): R
    public fun visitBreakStmt(stmt: BreakStmt): R
    public fun visitContinueStmt(stmt: ContinueStmt): R
    public fun visitPassStmt(stmt: PassStmt): R
    public fun visitLoadStmt(stmt: LoadStmt): R
}

public abstract class Stmt {
    public abstract fun <R> accept(visitor: StmtVisitor<R>): R
}

/**
 * See [Function definitions](https://github.com/bazelbuild/starlark/blob/master/spec.md#function-definitions).
 */
public data class DefStmt(
    public val name: Token,
    public val params: List<Token>,
    public val body: List<Stmt>,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitDefStmt(this)
    }
}

public data class WhileStmt(
    public val condition: Expr,
    public val body: List<Stmt>,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitWhileStmt(this)
    }
}

public data class ForStmt(
    public var iterator: Token,
    public val iterable: Expr,
    public val body: List<Stmt>,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitForStmt(this)
    }
}


public data class IfStmt(
    public val condition: Expr,
    public val thenBranch: List<Stmt>,
    public val elifBranches: List<Pair<Expr, List<Stmt>>>,
    public val elseBranch: List<Stmt>?,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitIfStmt(this)
    }
}

// https://craftinginterpreters.com/appendix-ii.html#variable-statement
public data class AssignStmt(
    public val lhs: Expr,
    public val op: Token, // EQ, PLUS_EQ, MINUS_EQ, STAR_EQ, PERCENT_EQ
    public val rhs: Expr,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitAssignStmt(this)
    }
}

public data class ExprStmt(
    public val expr: Expr,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitExprStmt(this)
    }
}

public data class ReturnStmt(
    public val keyword: Token,
    public val expr: Expr?,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitReturnStmt(this)
    }
}

public data class BreakStmt(
    public val keyword: Token,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitBreakStmt(this)
    }
}

public data class ContinueStmt(
    public val keyword: Token,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitContinueStmt(this)
    }
}

public data class PassStmt(
    public val keyword: Token,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitPassStmt(this)
    }
}

public data class LoadStmt(
    public val keyword: Token,
    public val literalStrings: List<String>,
    public val namedLiteralStrings: List<Pair<String, String>>,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitLoadStmt(this)
    }
}

//endregion
