package compiler.semantic;

import java.util.*;


public class SymbolTable {


    public static class Symbol {
        public final String name;
        public final String type;       
        public final int    declaredLine;
        public boolean      initialized;

        public String irAddress;

        public Symbol(String name, String type, int declaredLine) {
            this.name = name;
            this.type = type;
            this.declaredLine = declaredLine;
            this.initialized = false;
        }

        @Override
        public String toString() {
            return String.format("Symbol{name='%s', type='%s', line=%d, init=%b}",
                    name, type, declaredLine, initialized);
        }
    }

    private final Deque<Map<String, Symbol>> scopes = new ArrayDeque<>();

    public SymbolTable() {
        pushScope(); // escopo global
    }

    public void pushScope() {
        scopes.push(new LinkedHashMap<>());
    }

    public void popScope() {
        if (scopes.size() > 1) scopes.pop();
        else throw new IllegalStateException("Tentativa de remover o escopo global");
    }

    
    public boolean declare(String name, String type, int line) {
        Map<String, Symbol> current = scopes.peek();
        if (current.containsKey(name)) return false; 
        current.put(name, new Symbol(name, type, line));
        return true;
    }

    
    public Symbol lookup(String name) {
        for (Map<String, Symbol> scope : scopes) {
            if (scope.containsKey(name)) return scope.get(name);
        }
        return null;
    }

    public void markInitialized(String name) {
        Symbol s = lookup(name);
        if (s != null) s.initialized = true;
    }

    public void dump() {
        System.out.println("=== Tabela de Símbolos ===");
        int level = 0;
        for (Map<String, Symbol> scope : scopes) {
            System.out.printf("  Escopo nível %d:%n", level++);
            for (Symbol sym : scope.values()) {
                System.out.printf("    %s%n", sym);
            }
        }
    }
}
