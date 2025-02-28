package org.example.interpreter

public interface Visitor<R> {
    public fun visitBinaryExpr(expr: BinaryExpr?): R
    public fun visitGroupingExpr(expr: GroupingExpr?): R
    public fun visitLiteralExpr(expr: LiteralExpr?): R
    public fun visitUnaryExpr(expr: UnaryExpr?): R
    public fun visitVariableExpr(expr: VariableExpr?): R
}

public class Program(
    public val statements: List<Stmt>,
)

public abstract class Expr {
    public abstract fun <R> accept(visitor: Visitor<R>): R
}

public class BinaryExpr(
    public val left: Expr,
    public val operator: Token,
    public val right: Expr,
) : Expr() {
    override fun <R> accept(visitor: Visitor<R>): R {
        return visitor.visitBinaryExpr(this)
    }
}

public class GroupingExpr(
    public val expr: Expr,
) : Expr() {
    override fun <R> accept(visitor: Visitor<R>): R {
        return visitor.visitGroupingExpr(this)
    }
}

public class LiteralExpr(
    public var value: Any?,
) : Expr() {
    override fun <R> accept(visitor: Visitor<R>): R {
        return visitor.visitLiteralExpr(this)
    }
}

public class UnaryExpr(
    public val operator: Token,
    public val right: Expr,
) : Expr() {
    override fun <R> accept(visitor: Visitor<R>): R {
        return visitor.visitUnaryExpr(this)
    }
}

// IDEA(bartekpacia): Rename to VariableRefExpr, or IdentifierRefExpr?
public class VariableExpr(
    public var name: Token,
) : Expr() {
    override fun <R> accept(visitor: Visitor<R>): R {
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

public class BlockStmt(
    public val statements: List<Stmt>,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitBlockStmt(this)
    }
}

public class ExprStmt(
    public val expr: Expr,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitExprStmt(this)
    }
}

public class PrintStmt(
    public var expr: Expr,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitPrintStmt(this)
    }
}

// https://craftinginterpreters.com/appendix-ii.html#variable-statement
public class AssignStmt(
    public val name: Token,
    public val initializer: Expr,
) : Stmt() {
    override fun <R> accept(visitor: StmtVisitor<R>): R {
        return visitor.visitAssignStmt(this)
    }
}
