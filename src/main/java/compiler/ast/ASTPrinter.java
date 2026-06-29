package compiler.ast;

public class ASTPrinter {

    private int depth = 0;

    private String indent() {
        return "  ".repeat(depth);
    }

    public void print(ASTNode.Program program) {
        System.out.println("Program");
        depth++;
        for (ASTNode.Statement s : program.statements) printStmt(s);
        depth--;
    }

    private void printStmt(ASTNode.Statement stmt) {
        if (stmt instanceof ASTNode.Block b) {
            System.out.println(indent() + "Block");
            depth++;
            for (ASTNode.Statement s : b.statements) printStmt(s);
            depth--;
        } else if (stmt instanceof ASTNode.VarDecl v) {
            System.out.printf("%sVarDecl(%s %s)%n", indent(), v.type, v.name);
            if (v.init != null) { depth++; printExpr(v.init); depth--; }
        } else if (stmt instanceof ASTNode.Assign a) {
            System.out.printf("%sAssign(%s)%n", indent(), a.name);
            depth++; printExpr(a.value); depth--;
        } else if (stmt instanceof ASTNode.If i) {
            System.out.println(indent() + "If");
            depth++;
            System.out.println(indent() + "[cond]");
            depth++; printExpr(i.condition); depth--;
            System.out.println(indent() + "[then]");
            depth++; printStmt(i.thenBranch); depth--;
            if (i.elseBranch != null) {
                System.out.println(indent() + "[else]");
                depth++; printStmt(i.elseBranch); depth--;
            }
            depth--;
        } else if (stmt instanceof ASTNode.While w) {
            System.out.println(indent() + "While");
            depth++;
            System.out.println(indent() + "[cond]");
            depth++; printExpr(w.condition); depth--;
            System.out.println(indent() + "[body]");
            depth++; printStmt(w.body); depth--;
            depth--;
        } else if (stmt instanceof ASTNode.Print p) {
            System.out.println(indent() + "Print");
            depth++; printExpr(p.value); depth--;
        } else if (stmt instanceof ASTNode.Read r) {
            System.out.printf("%sRead(%s)%n", indent(), r.name);
        } else if (stmt instanceof ASTNode.ExprStmt e) {
            printExpr(e.expr);
        }
    }

    private void printExpr(ASTNode.Expression expr) {
        if (expr instanceof ASTNode.IntLiteral i) {
            System.out.printf("%sIntLiteral(%d)%n", indent(), i.value);
        } else if (expr instanceof ASTNode.BoolLiteral b) {
            System.out.printf("%sBoolLiteral(%b)%n", indent(), b.value);
        } else if (expr instanceof ASTNode.StringLiteral s) {
            System.out.printf("%sStringLiteral(%s)%n", indent(), s.value);
        } else if (expr instanceof ASTNode.Variable v) {
            System.out.printf("%sVariable(%s)%n", indent(), v.name);
        } else if (expr instanceof ASTNode.BinaryOp b) {
            System.out.printf("%sBinaryOp(%s)%n", indent(), b.op);
            depth++;
            printExpr(b.left);
            printExpr(b.right);
            depth--;
        } else if (expr instanceof ASTNode.UnaryOp u) {
            System.out.printf("%sUnaryOp(%s)%n", indent(), u.op);
            depth++; printExpr(u.operand); depth--;
        }
    }
}
