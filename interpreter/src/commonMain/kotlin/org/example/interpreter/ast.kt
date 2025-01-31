package org.example.interpreter

public interface Visitor<R> {
    public fun visitBinaryExpr(expr: BinaryExpr): R
    public fun visitGroupingExpr(expr: GroupingExpr): R
    public fun visitLiteralExpr(expr: LiteralExpr): R
    public fun visitUnaryExpr(expr: UnaryExpr): R
}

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
