package compiler.ir;

import compiler.ast.ASTNode;

import java.util.ArrayList;
import java.util.List;


public class TACGenerator {

    private final List<TACInstruction> instructions = new ArrayList<>();
    private int tempCounter  = 0;
    private int labelCounter = 0;

    public List<TACInstruction> getInstructions() { return instructions; }


    private String newTemp()  { return "t" + tempCounter++;  }
    private String newLabel() { return "L" + labelCounter++; }

    private void emit(TACInstruction instr) { instructions.add(instr); }


    public void generate(ASTNode.Program program) {
        for (ASTNode.Statement stmt : program.statements) {
            generateStatement(stmt);
        }
    }


    private void generateStatement(ASTNode.Statement stmt) {
        if (stmt == null) return;

        if (stmt instanceof ASTNode.Block b) {
            for (ASTNode.Statement s : b.statements) generateStatement(s);

        } else if (stmt instanceof ASTNode.VarDecl v) {
            if (v.init != null) {
                String src = generateExpression(v.init);
                emit(TACInstruction.assign(v.name, src));
            }

        } else if (stmt instanceof ASTNode.Assign a) {
            String src = generateExpression(a.value);
            emit(TACInstruction.assign(a.name, src));

        } else if (stmt instanceof ASTNode.If i) {
            generateIf(i);

        } else if (stmt instanceof ASTNode.While w) {
            generateWhile(w);

        } else if (stmt instanceof ASTNode.Print p) {
            String arg = generateExpression(p.value);
            emit(TACInstruction.print(arg));

        } else if (stmt instanceof ASTNode.Read r) {
            emit(TACInstruction.read(r.name));

        } else if (stmt instanceof ASTNode.ExprStmt e) {
            generateExpression(e.expr);
        }
    }

   
    private void generateIf(ASTNode.If i) {
        String condTemp = generateExpression(i.condition);
        String labelElse = newLabel();
        String labelEnd  = newLabel();

        emit(TACInstruction.ifFalse(condTemp, labelElse));
        generateStatement(i.thenBranch);
        emit(TACInstruction.gotoLabel(labelEnd));
        emit(TACInstruction.label(labelElse));
        if (i.elseBranch != null) generateStatement(i.elseBranch);
        emit(TACInstruction.label(labelEnd));
    }

    private void generateWhile(ASTNode.While w) {
        String labelStart = newLabel();
        String labelEnd   = newLabel();

        emit(TACInstruction.label(labelStart));
        String condTemp = generateExpression(w.condition);
        emit(TACInstruction.ifFalse(condTemp, labelEnd));
        generateStatement(w.body);
        emit(TACInstruction.gotoLabel(labelStart));
        emit(TACInstruction.label(labelEnd));
    }

    private String generateExpression(ASTNode.Expression expr) {
        if (expr instanceof ASTNode.IntLiteral i) {
            return String.valueOf(i.value);
        }

        if (expr instanceof ASTNode.BoolLiteral b) {
            return b.value ? "1" : "0"; // bool como inteiro na IR
        }

        if (expr instanceof ASTNode.StringLiteral s) {
            return "\"" + s.value + "\"";
        }

        if (expr instanceof ASTNode.Variable v) {
            return v.name;
        }

        if (expr instanceof ASTNode.UnaryOp u) {
            String operand = generateExpression(u.operand);
            String t = newTemp();
            TACInstruction.Op op = u.op.equals("!") ? TACInstruction.Op.NOT : TACInstruction.Op.NEG;
            emit(TACInstruction.unary(op, t, operand));
            return t;
        }

        if (expr instanceof ASTNode.BinaryOp b) {
            String left  = generateExpression(b.left);
            String right = generateExpression(b.right);
            String t = newTemp();
            TACInstruction.Op op = mapOp(b.op);
            emit(TACInstruction.binary(op, t, left, right));
            return t;
        }

        throw new RuntimeException("Expressão desconhecida no gerador IR: " + expr.getClass());
    }

    private TACInstruction.Op mapOp(String op) {
        return switch (op) {
            case "+"  -> TACInstruction.Op.ADD;
            case "-"  -> TACInstruction.Op.SUB;
            case "*"  -> TACInstruction.Op.MUL;
            case "/"  -> TACInstruction.Op.DIV;
            case "==" -> TACInstruction.Op.EQ;
            case "!=" -> TACInstruction.Op.NEQ;
            case "<"  -> TACInstruction.Op.LT;
            case ">"  -> TACInstruction.Op.GT;
            case "<=" -> TACInstruction.Op.LE;
            case ">=" -> TACInstruction.Op.GE;
            case "&&" -> TACInstruction.Op.AND;
            case "||" -> TACInstruction.Op.OR;
            default   -> throw new RuntimeException("Operador desconhecido: " + op);
        };
    }


    public void dump() {
        System.out.println("=== Código Intermediário (TAC) ===");
        for (TACInstruction instr : instructions) {
            if (instr.op == TACInstruction.Op.LABEL)
                System.out.println(instr);
            else
                System.out.println("  " + instr);
        }
    }
}
