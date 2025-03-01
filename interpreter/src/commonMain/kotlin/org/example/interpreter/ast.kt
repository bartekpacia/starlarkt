package org.example.interpreter

public interface ExprVisitor<R> {
    public fun visitBinaryExpr(expr: BinaryExpr?): R
    public fun visitGroupingExpr(expr: GroupingExpr?): R
    public fun visitLiteralExpr(expr: LiteralExpr?): R
    public fun visitUnaryExpr(expr: UnaryExpr?): R
    public fun visitVariableExpr(expr: VariableExpr?): R
}

public data class Program(
    public val statements: List<Stmt>,
)

public abstract class Expr {
    public abstract fun <R> accept(visitor: ExprVisitor<R>): R
}

public data class BinaryExpr(
    public val left: Expr,
    public val operator: Token,
    public val right: Expr,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitBinaryExpr(this)
    }
}

public data class GroupingExpr(
    public val expr: Expr,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitGroupingExpr(this)
    }
}

public data class LiteralExpr(
    public var value: Any?,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitLiteralExpr(this)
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

// IDEA(bartekpacia): Rename to VariableRefExpr, or IdentifierRefExpr?
public data class VariableExpr(
    public var name: Token,
) : Expr() {
    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitVariableExpr(this)
    }
}

public interface StmtVisitor<R> {
    public fun visitBlockStmt(stmt: BlockStmt): R
    public fun visitExprStmt(stmt: ExprStmt): R
    public fun visitPrintStmt(stmt: PrintStmt): R
    public fun visitAssignStmt(stmt: AssignStmt): R
}

public abstract class Stmt {
    public abstract fun <R> accept(visitor: StmtVisitor<R>): R
}

public data class BlockStmt(
    public val statements: List<Stmt>,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitBlockStmt(this)
    }
}

public data class ExprStmt(
    public val expr: Expr,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitExprStmt(this)
    }
}

public data class PrintStmt(
    public var expr: Expr,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitPrintStmt(this)
    }
}

// https://craftinginterpreters.com/appendix-ii.html#variable-statement
public data class AssignStmt(
    public val name: Token,
    public val initializer: Expr,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitAssignStmt(this)
    }
}
