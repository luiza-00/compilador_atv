package compiler.ir;

import java.util.*;


public class TACOptimizer {

    public List<TACInstruction> optimize(List<TACInstruction> input) {
        List<TACInstruction> pass1 = constantFolding(input);
        List<TACInstruction> pass2 = deadCodeElimination(pass1);
        return pass2;
    }

    private List<TACInstruction> constantFolding(List<TACInstruction> instrs) {
        List<TACInstruction> result = new ArrayList<>();

        for (TACInstruction instr : instrs) {
            TACInstruction folded = tryFold(instr);
            result.add(folded);
        }
        return result;
    }

    private TACInstruction tryFold(TACInstruction instr) {
        if (instr.arg1 == null || instr.arg2 == null) return instr;
        if (instr.result == null) return instr;

        Integer v1 = tryParseInt(instr.arg1);
        Integer v2 = tryParseInt(instr.arg2);
        if (v1 == null || v2 == null) return instr;

        Integer folded = null;
        switch (instr.op) {
            case ADD -> folded = v1 + v2;
            case SUB -> folded = v1 - v2;
            case MUL -> folded = v1 * v2;
            case DIV -> { if (v2 != 0) folded = v1 / v2; }
            case EQ  -> folded = v1.equals(v2) ? 1 : 0;
            case NEQ -> folded = !v1.equals(v2) ? 1 : 0;
            case LT  -> folded = v1 < v2 ? 1 : 0;
            case GT  -> folded = v1 > v2 ? 1 : 0;
            case LE  -> folded = v1 <= v2 ? 1 : 0;
            case GE  -> folded = v1 >= v2 ? 1 : 0;
            default  -> {}
        }

        if (folded != null) {
            return TACInstruction.assign(instr.result, String.valueOf(folded));
        }
        return instr;
    }


    private List<TACInstruction> deadCodeElimination(List<TACInstruction> instrs) {
        List<TACInstruction> result = new ArrayList<>();
        boolean dead = false; 

        for (TACInstruction instr : instrs) {
            if (instr.op == TACInstruction.Op.LABEL) {
                dead = false;
            }

            if (!dead) {
                result.add(instr);
            }

            if (instr.op == TACInstruction.Op.GOTO || instr.op == TACInstruction.Op.RETURN) {
                dead = true;
            }
        }
        return result;
    }


    private Integer tryParseInt(String s) {
        try { return Integer.parseInt(s); }
        catch (NumberFormatException e) { return null; }
    }

    public void dumpComparison(List<TACInstruction> before, List<TACInstruction> after) {
        System.out.println("=== Otimização TAC ===");
        System.out.printf("  Instruções antes: %d | depois: %d%n", before.size(), after.size());
        int removed = before.size() - after.size();
        if (removed > 0)
            System.out.printf("  %d instrução(ões) eliminada(s)%n", removed);
        else
            System.out.println("  Nenhuma instrução eliminada");
        System.out.println("======================");
    }
}
