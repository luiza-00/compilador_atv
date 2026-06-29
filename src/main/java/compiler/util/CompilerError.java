package compiler.util;

public class CompilerError {

    public enum Phase { LEXER, PARSER, SEMANTIC, IR, CODEGEN }

    public final Phase  phase;
    public final int    line;
    public final String message;

    public CompilerError(Phase phase, int line, String message) {
        this.phase   = phase;
        this.line    = line;
        this.message = message;
    }

    @Override
    public String toString() {
        return String.format("[%s] Linha %d: %s", phase, line, message);
    }
}
