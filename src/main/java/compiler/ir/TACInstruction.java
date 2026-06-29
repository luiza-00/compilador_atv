package compiler.ir;

public class TACInstruction {

    public enum Op {
        ADD, SUB, MUL, DIV,
        EQ, NEQ, LT, GT, LE, GE,
        AND, OR, NOT, NEG,
        LABEL, GOTO, IF_TRUE, IF_FALSE,
        ASSIGN,
        PRINT, READ,
        PARAM, CALL, RETURN
    }

    public final Op     op;
    public final String result; 
    public final String arg1;
    public final String arg2;   

    public TACInstruction(Op op, String result, String arg1, String arg2) {
        this.op     = op;
        this.result = result;
        this.arg1   = arg1;
        this.arg2   = arg2;
    }


    public static TACInstruction binary(Op op, String result, String a1, String a2) {
        return new TACInstruction(op, result, a1, a2);
    }

    public static TACInstruction unary(Op op, String result, String a1) {
        return new TACInstruction(op, result, a1, null);
    }

    public static TACInstruction assign(String result, String src) {
        return new TACInstruction(Op.ASSIGN, result, src, null);
    }

    public static TACInstruction label(String name) {
        return new TACInstruction(Op.LABEL, name, null, null);
    }

    public static TACInstruction gotoLabel(String lbl) {
        return new TACInstruction(Op.GOTO, lbl, null, null);
    }

    public static TACInstruction ifTrue(String cond, String lbl) {
        return new TACInstruction(Op.IF_TRUE, lbl, cond, null);
    }

    public static TACInstruction ifFalse(String cond, String lbl) {
        return new TACInstruction(Op.IF_FALSE, lbl, cond, null);
    }

    public static TACInstruction print(String arg) {
        return new TACInstruction(Op.PRINT, null, arg, null);
    }

    public static TACInstruction read(String dest) {
        return new TACInstruction(Op.READ, dest, null, null);
    }


    @Override
    public String toString() {
        return switch (op) {
            case LABEL    -> result + ":";
            case GOTO     -> "goto " + result;
            case IF_TRUE  -> "if " + arg1 + " goto " + result;
            case IF_FALSE -> "ifFalse " + arg1 + " goto " + result;
            case ASSIGN   -> result + " = " + arg1;
            case ADD      -> result + " = " + arg1 + " + " + arg2;
            case SUB      -> result + " = " + arg1 + " - " + arg2;
            case MUL      -> result + " = " + arg1 + " * " + arg2;
            case DIV      -> result + " = " + arg1 + " / " + arg2;
            case EQ       -> result + " = " + arg1 + " == " + arg2;
            case NEQ      -> result + " = " + arg1 + " != " + arg2;
            case LT       -> result + " = " + arg1 + " < " + arg2;
            case GT       -> result + " = " + arg1 + " > " + arg2;
            case LE       -> result + " = " + arg1 + " <= " + arg2;
            case GE       -> result + " = " + arg1 + " >= " + arg2;
            case AND      -> result + " = " + arg1 + " && " + arg2;
            case OR       -> result + " = " + arg1 + " || " + arg2;
            case NOT      -> result + " = !" + arg1;
            case NEG      -> result + " = -" + arg1;
            case PRINT    -> "print " + arg1;
            case READ     -> "read " + result;
            case PARAM    -> "param " + arg1;
            case CALL     -> result + " = call " + arg1 + ", " + arg2;
            case RETURN   -> "return " + (arg1 != null ? arg1 : "");
        };
    }
}
