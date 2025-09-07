package tech.pacia.starlarkt.interpreter

/**
 * Represents a lexical environment. Blocks nest.
 */
internal class Block(
    val parent: Block? = null, // null for file block
    val children: MutableList<Block> = mutableListOf(),
    val uses: MutableList<Use> = mutableListOf(),
)

internal class Binding(

)

/**
 * Records an identifier and the environment in which it appears.
 */
internal class Use(val name: String, val block: Block) {}


/**
 * A static analysis / resolver pass.
 *
 * ### Lexical blocks
 *
 * > The environment of a Starlark program is structured as a tree of _lexical blocks_, each of which may contain name bindings.
 * > The tree of blocks is parallel to the syntax tree.
 *
 * @see <a href="https://github.com/google/starlark-go/blob/master/doc/spec.md#name-binding-and-variables">Name binding and variables (Starlark Spec)</a>
 */
public class ResolverVisitor : ExprVisitor<Unit>, StmtVisitor<Unit> {
    /**
     * The current local environment: a linked list of blocks, innermost first. The tail of the list is the file block.
     */
    private val env: Block
    private val file: Block // file block (contains load bindings)

    public constructor() {
        this.file = Block()
        this.env = this.file
    }

    //region Expressions

    override fun visitBinaryExpr(expr: BinaryExpr) {
        TODO("Not yet implemented")
    }

    override fun visitCallExpr(expr: CallExpr) {
        TODO("Not yet implemented")
    }

    override fun visitGroupingExpr(expr: GroupingExpr) {
        TODO("Not yet implemented")
    }

    override fun visitLiteralExpr(expr: LiteralExpr) {
        TODO("Not yet implemented")
    }

    override fun visitUnaryExpr(expr: UnaryExpr) {
        TODO("Not yet implemented")
    }

    override fun visitVariableExpr(expr: VariableExpr) {
    }

    override fun visitAttributeExpr(expr: AttributeExpr) {
        TODO("Not yet implemented")
    }

    override fun visitListExpr(expr: ListExpr) {
        TODO("Not yet implemented")
    }

    override fun visitTupleExpr(expr: TupleExpr) {
        TODO("Not yet implemented")
    }

    override fun visitSubscriptExpr(expr: SubscriptExpr) {
        TODO("Not yet implemented")
    }

    //endregion

    //region Statements

    override fun visitExprStmt(stmt: ExprStmt) {
        resolve(stmt.expr)
    }

    override fun visitAssignStmt(stmt: AssignStmt) {
        TODO("Not yet implemented")
    }

    override fun visitDefStmt(stmt: DefStmt) {

    }

    override fun visitWhileStmt(stmt: WhileStmt) {
        TODO("Not yet implemented")
    }

    override fun visitIfStmt(stmt: IfStmt) {
        TODO("Not yet implemented")
    }

    override fun visitReturnStmt(stmt: ReturnStmt) {
        TODO("Not yet implemented")
    }

    override fun visitPassStmt(stmt: PassStmt) {
        TODO("Not yet implemented")
    }

    //endregion

    private fun resolve(stmt: Stmt) {
        stmt.accept(this)
    }

    private fun resolve(expr: Expr) {
        expr.accept(this)
    }

}