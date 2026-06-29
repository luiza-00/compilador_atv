package compiler.ast;

import java.util.List;


public abstract class ASTNode {

    public int line;

    public static class Program extends ASTNode {
        public final List<Statement> statements;
        public Program(List<Statement> statements, int line) {
            this.statements = statements;
            this.line = line;
        }
    }

    public abstract static class Statement extends ASTNode {}

    public static class Block extends Statement {
        public final List<Statement> statements;
        public Block(List<Statement> statements, int line) {
            this.statements = statements;
            this.line = line;
        }
    }

    public static class VarDecl extends Statement {
        public final String type;       
        public final String name;
        public final Expression init;   
        public VarDecl(String type, String name, Expression init, int line) {
            this.type = type; this.name = name; this.init = init; this.line = line;
        }
    }

    
    public static class Assign extends Statement {
        public final String name;
        public final Expression value;
        public Assign(String name, Expression value, int line) {
            this.name = name; this.value = value; this.line = line;
        }
    }

    public static class If extends Statement {
        public final Expression condition;
        public final Statement  thenBranch;
        public final Statement  elseBranch; // pode ser null
        public If(Expression condition, Statement thenBranch, Statement elseBranch, int line) {
            this.condition = condition;
            this.thenBranch = thenBranch;
            this.elseBranch = elseBranch;
            this.line = line;
        }
    }

    public static class While extends Statement {
        public final Expression condition;
        public final Statement  body;
        public While(Expression condition, Statement body, int line) {
            this.condition = condition; this.body = body; this.line = line;
        }
    }

    public static class Print extends Statement {
        public final Expression value;
        public Print(Expression value, int line) {
            this.value = value; this.line = line;
        }
    }

    public static class Read extends Statement {
        public final String name;
        public Read(String name, int line) {
            this.name = name; this.line = line;
        }
    }

    public static class ExprStmt extends Statement {
        public final Expression expr;
        public ExprStmt(Expression expr, int line) {
            this.expr = expr; this.line = line;
        }
    }

    
    public abstract static class Expression extends ASTNode {
        public String resolvedType;
    }

    public static class IntLiteral extends Expression {
        public final int value;
        public IntLiteral(int value, int line) {
            this.value = value; this.line = line; this.resolvedType = "int";
        }
    }

    public static class BoolLiteral extends Expression {
        public final boolean value;
        public BoolLiteral(boolean value, int line) {
            this.value = value; this.line = line; this.resolvedType = "bool";
        }
    }

    public static class StringLiteral extends Expression {
        public final String value;
        public StringLiteral(String value, int line) {
            this.value = value; this.line = line; this.resolvedType = "string";
        }
    }

    public static class Variable extends Expression {
        public final String name;
        public Variable(String name, int line) {
            this.name = name; this.line = line;
        }
    }

    public static class BinaryOp extends Expression {
        public final Expression left;
        public final String     op;   // "+", "-", "*", "/", "==", "!=", "<", ">", "<=", ">=", "&&", "||"
        public final Expression right;
        public BinaryOp(Expression left, String op, Expression right, int line) {
            this.left = left; this.op = op; this.right = right; this.line = line;
        }
    }

    public static class UnaryOp extends Expression {
        public final String     op;
        public final Expression operand;
        public UnaryOp(String op, Expression operand, int line) {
            this.op = op; this.operand = operand; this.line = line;
        }
    }
}
