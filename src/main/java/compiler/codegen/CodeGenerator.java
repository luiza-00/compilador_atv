package compiler.codegen;

import compiler.ir.TACInstruction;

import java.util.*;

public class CodeGenerator {

    private final List<TACInstruction> tac;
    private final StringBuilder asm = new StringBuilder();

    private final Map<String, Integer> varOffset = new LinkedHashMap<>();
    private int nextOffset = -8;

    private final Map<String, String> stringConstants = new LinkedHashMap<>();
    private int stringCounter = 0;

    public CodeGenerator(List<TACInstruction> tac) {
        this.tac = tac;
    }

    
    public String generate() {
        collectVariables();

        emitDataSection();

        emit(".section .text");
        emit(".global main");
        emit("main:");

        emit("  pushq %rbp");
        emit("  movq  %rsp, %rbp");

        int frameSize = align16(varOffset.size() * 8 + 8);
        emit("  subq  $" + frameSize + ", %rsp");
        emitBlank();

        for (TACInstruction instr : tac) {
            emitComment(instr.toString());
            translateInstruction(instr);
        }

        emitBlank();
        emit("  movq $0, %rax       # código de saída 0");
        emit("  movq %rbp, %rsp");
        emit("  popq %rbp");
        emit("  ret");

        emitRuntimeHelpers();

        return asm.toString();
    }


    private void collectVariables() {
        for (TACInstruction i : tac) {
            if (i.result != null && !isLabel(i) && !isConst(i.result))
                allocVar(i.result);
            if (i.arg1 != null && isStringLiteral(i.arg1)) {
                String lbl = ".str" + stringCounter++;
                stringConstants.put(i.arg1, lbl);
            }
        }
    }

    private int allocVar(String name) {
        if (!varOffset.containsKey(name)) {
            varOffset.put(name, nextOffset);
            nextOffset -= 8;
        }
        return varOffset.get(name);
    }

    private int offset(String name) {
        if (!varOffset.containsKey(name)) allocVar(name);
        return varOffset.get(name);
    }


    private void emitDataSection() {
        emit(".section .data");
        emit(".fmt_int:  .string \"%ld\\n\"");
        emit(".fmt_str:  .string \"%s\\n\"");
        emit(".read_buf: .space 32");
        emit(".fmt_read: .string \"%ld\"");
        for (Map.Entry<String, String> e : stringConstants.entrySet()) {
            String val = e.getKey().substring(1, e.getKey().length() - 1); // remove aspas
            emit(e.getValue() + ": .string \"" + val + "\"");
        }
        emitBlank();
    }


    private void translateInstruction(TACInstruction i) {
        switch (i.op) {
            case LABEL  -> emit(i.result + ":");
            case ASSIGN -> emitAssign(i.result, i.arg1);
            case ADD    -> emitBinaryArith(i, "addq");
            case SUB    -> emitBinaryArith(i, "subq");
            case MUL    -> emitMul(i);
            case DIV    -> emitDiv(i);
            case EQ     -> emitCmp(i, "sete");
            case NEQ    -> emitCmp(i, "setne");
            case LT     -> emitCmp(i, "setl");
            case GT     -> emitCmp(i, "setg");
            case LE     -> emitCmp(i, "setle");
            case GE     -> emitCmp(i, "setge");
            case AND    -> emitLogical(i, "andq");
            case OR     -> emitLogical(i, "orq");
            case NOT    -> emitNot(i);
            case NEG    -> emitNeg(i);
            case GOTO   -> emit("  jmp " + i.result);
            case IF_TRUE  -> {
                loadToRax(i.arg1);
                emit("  cmpq $0, %rax");
                emit("  jne " + i.result);
            }
            case IF_FALSE -> {
                loadToRax(i.arg1);
                emit("  cmpq $0, %rax");
                emit("  je " + i.result);
            }
            case PRINT  -> emitPrint(i);
            case READ   -> emitRead(i);
            default     -> emitComment("# [não traduzido] " + i);
        }
        emitBlank();
    }

    private void emitAssign(String dest, String src) {
        loadToRax(src);
        storeRax(dest);
    }

    private void emitBinaryArith(TACInstruction i, String opcode) {
        loadToRax(i.arg1);
        emit("  movq %rax, %rcx");
        loadToRax(i.arg2);
        emit("  " + opcode + " %rcx, %rax");

        if (opcode.equals("subq")) {
            emit("  movq %rcx, %rbx");
            emit("  subq %rax, %rbx");
            emit("  movq %rbx, %rax");
        }
        storeRax(i.result);
    }

    private void emitMul(TACInstruction i) {
        loadToRax(i.arg1);
        emit("  movq %rax, %rcx");
        loadToRax(i.arg2);
        emit("  imulq %rcx, %rax");
        storeRax(i.result);
    }

    private void emitDiv(TACInstruction i) {
        loadToRax(i.arg1);
        emit("  cqto              # estende %rax para %rdx:%rax");
        emit("  movq %rax, %rcx");
        loadToRax(i.arg2);
        emit("  movq %rax, %rbx");
        emit("  movq %rcx, %rax");
        emit("  cqto");
        emit("  idivq %rbx        # quociente em %rax, resto em %rdx");
        storeRax(i.result);
    }

    private void emitCmp(TACInstruction i, String setcc) {
        loadToRax(i.arg1);
        emit("  movq %rax, %rcx");
        loadToRax(i.arg2);
        emit("  cmpq %rax, %rcx");
        emit("  " + setcc + " %al");
        emit("  movzbq %al, %rax");
        storeRax(i.result);
    }

    private void emitLogical(TACInstruction i, String opcode) {
        loadToRax(i.arg1);
        emit("  movq %rax, %rcx");
        loadToRax(i.arg2);
        emit("  " + opcode + " %rcx, %rax");
        storeRax(i.result);
    }

    private void emitNot(TACInstruction i) {
        loadToRax(i.arg1);
        emit("  cmpq $0, %rax");
        emit("  sete %al");
        emit("  movzbq %al, %rax");
        storeRax(i.result);
    }

    private void emitNeg(TACInstruction i) {
        loadToRax(i.arg1);
        emit("  negq %rax");
        storeRax(i.result);
    }

    private void emitPrint(TACInstruction i) {
        String arg = i.arg1;
        if (isStringLiteral(arg)) {
            String lbl = stringConstants.get(arg);
            emit("  leaq .fmt_str(%rip), %rdi");
            emit("  leaq " + lbl + "(%rip), %rsi");
        } else {
            loadToRax(arg);
            emit("  movq %rax, %rsi");
            emit("  leaq .fmt_int(%rip), %rdi");
        }
        emit("  xorq %rax, %rax");
        emit("  call printf");
    }

    private void emitRead(TACInstruction i) {
        emit("  leaq .fmt_read(%rip), %rdi");
        emit("  leaq .read_buf(%rip), %rsi");
        emit("  xorq %rax, %rax");
        emit("  call scanf");
        emit("  movq .read_buf(%rip), %rax");
        storeRax(i.result);
    }


    private void loadToRax(String src) {
        if (src == null) return;
        if (isStringLiteral(src)) {
            String lbl = stringConstants.get(src);
            emit("  leaq " + (lbl != null ? lbl : src) + "(%rip), %rax");
        } else if (isConst(src)) {
            emit("  movq $" + src + ", %rax");
        } else {
            emit("  movq " + offset(src) + "(%rbp), %rax");
        }
    }

    private void storeRax(String dest) {
        if (dest == null) return;
        emit("  movq %rax, " + offset(dest) + "(%rbp)");
    }


    private void emitRuntimeHelpers() {
    }


    private boolean isConst(String s) {
        if (s == null) return false;
        try { Integer.parseInt(s); return true; } catch (NumberFormatException e) { return false; }
    }

    private boolean isStringLiteral(String s) {
        return s != null && s.startsWith("\"") && s.endsWith("\"");
    }

    private boolean isLabel(TACInstruction i) {
        return i.op == TACInstruction.Op.LABEL;
    }

    private int align16(int n) {
        return (n + 15) & ~15;
    }

    private void emit(String line)         { asm.append(line).append("\n"); }
    private void emitBlank()               { asm.append("\n"); }
    private void emitComment(String c)     { asm.append("  # ").append(c).append("\n"); }
}
