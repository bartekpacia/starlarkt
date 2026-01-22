package tech.pacia.starlarkt.interpreter

public class AstDumpPrinter : ExprVisitor<Unit>, StmtVisitor<Unit> {
    private val out = StringBuilder()
    private var indent = 0

    public fun dump(file: File): String {
        out.clear()
        indent = 0
        file.statements.forEach { it.accept(this) }
        return out.toString()
    }

    private fun heading(s: String) {
        out.appendLine(s)
    }

    private fun field(name: String, render: () -> Unit) {
        out.append("  ".repeat(indent) + "$name: ")
        render()
    }

    override fun visitExprStmt(stmt: ExprStmt) {
        heading("ExprStmt")
        indent++
        field("expr") { stmt.expr.accept(this) }
        indent--
    }

    override fun visitAssignStmt(stmt: AssignStmt) {
        heading("AssignStmt")
        indent++
        field("lhs") { stmt.lhs.accept(this) }
        field("rhs") { stmt.rhs.accept(this) }
        indent--
    }

    override fun visitDefStmt(stmt: DefStmt) {
        heading("DefStmt name='${stmt.name.lexeme}'")
        indent++
        stmt.body.forEachIndexed { i, stmt ->
            field("stmt$i") { stmt.accept(this) }
        }

        indent--
    }

    override fun visitWhileStmt(stmt: WhileStmt) {
        heading("WhileStmt")
        indent++
        field("condition") { stmt.condition.accept(this) }
        stmt.body.forEachIndexed { i, stmt ->
            field("stmt$i") { stmt.accept(this) }
        }
        indent--
    }

    override fun visitForStmt(stmt: ForStmt) {
        heading("ForStmt iterator='${stmt.iterator.lexeme}'")
        indent++
        field("iterable") { stmt.iterable.accept(this) }
        stmt.body.forEachIndexed { i, stmt ->
            field("stmt$i") { stmt.accept(this) }
        }
        indent--
    }

    override fun visitIfStmt(stmt: IfStmt) {
        heading("IfStmt")
        indent++
        field("condition") { stmt.condition.accept(this) }
        stmt.thenBranch.forEachIndexed { i, stmt ->
            field("thenBranch$i") { stmt.accept(this) }
        }
        stmt.elifBranches.forEachIndexed { i, (condition, branch) ->
            field("elifBranch$i condition='${condition.accept(this)}'") { branch.forEach { it.accept(this) } }
        }
        stmt.elseBranch?.forEachIndexed { i, stmt ->
            field("elseBranch$i") { stmt.accept(this) }
        }
        indent--
    }

    override fun visitReturnStmt(stmt: ReturnStmt) {
        heading("ReturnStmt")
        indent++
        stmt.expr?.let { field("expr") { it.accept(this) } }
        indent--
    }

    override fun visitBreakStmt(stmt: BreakStmt) {
        heading("BreakStmt")
    }

    override fun visitContinueStmt(stmt: ContinueStmt) {
        heading("ContinueStmt")
    }

    override fun visitPassStmt(stmt: PassStmt) {
        heading("PassStmt")
    }

    override fun visitLoadStmt(stmt: LoadStmt) {
        heading("LoadStmt")
        indent++
        stmt.literalStrings.forEachIndexed { i, arg ->
            field("arg$i") { heading("'$arg'") }
        }
        indent--
    }

    override fun visitBinaryExpr(expr: BinaryExpr) {
        heading("BinaryExpr operator='${expr.operator.lexeme}'")
        indent++
        field("left") { expr.left.accept(this) }
        field("right") { expr.right.accept(this) }
        indent--
    }

    override fun visitCallExpr(expr: CallExpr) {
        heading("CallExpr")
        indent++
        field("callee") { expr.callee.accept(this) }
        expr.arguments.forEachIndexed { i, arg ->
            field("arg$i") { arg.accept(this) }
        }
        indent--
    }

    override fun visitLambdaExpr(expr: LambdaExpr) {
        heading("LambdaExpr params='${expr.params.joinToString(", ") { it.lexeme }}'")
        indent++
        field("body") { expr.body.accept(this) }
        indent--
    }

    override fun visitIfExpr(expr: IfExpr) {
        heading("IfExpr")
        indent++
        field("condition") { expr.condition.accept(this) }
        field("thenBranch") { expr.thenBranch.accept(this) }
        field("elseBranch") { expr.elseBranch.accept(this) }
        indent--
    }

    override fun visitLiteralExpr(expr: LiteralExpr) {
        heading("LiteralExpr value='${expr.value}'")
    }

    override fun visitUnaryExpr(expr: UnaryExpr) {
        heading("UnaryExpr operator='${expr.operator.lexeme}'")
        indent++
        field("right") { expr.right.accept(this) }
        indent--
    }

    override fun visitVariableExpr(expr: VariableExpr) {
        heading("VariableExpr name='${expr.name.lexeme}'")
    }

    override fun visitAttributeExpr(expr: AttributeExpr) {
        heading("AttributeExpr:${expr.name.lexeme}")
        indent++
        field("callee") { expr.callee.accept(this) }
        indent--
    }

    override fun visitListExpr(expr: ListExpr) {
        heading("ListExpr")
        indent++
        expr.elements.forEachIndexed { i, element ->
            field("element$i") { element.accept(this) }
        }
        indent--
    }

    override fun visitDictExpr(expr: DictExpr) {
        heading("DictExpr")
        indent++
        expr.entries.forEachIndexed { i, entry ->
            field("key$i") { entry.first.accept(this) }
            field("value$i") { entry.second.accept(this) }
        }
        indent--
    }

    override fun visitTupleExpr(expr: TupleExpr) {
        heading("TupleExpr")
        indent++
        expr.elements.forEachIndexed { i, element ->
            field("element$i") { element.accept(this) }
        }
        indent--
    }

    override fun visitSubscriptExpr(expr: SubscriptExpr) {
        heading("SubscriptExpr")
        indent++
        field("callee") { expr.callee.accept(this) }
        field("argument") { expr.argument.accept(this) }
        indent--
    }
}
