# Compilador Educacional — Java

Compilador completo para uma linguagem de programação imperativa simples,
implementado em **Java puro** (sem dependências externas).

---

## Estrutura do Projeto

```
compiler/
├── src/
│   ├── main/java/compiler/
│   │   ├── Compiler.java               ← Ponto de entrada / orquestrador
│   │   ├── lexer/
│   │   │   ├── TokenType.java          ← Enumeração de todos os tokens
│   │   │   ├── Token.java              ← Unidade léxica (tipo + lexema + posição)
│   │   │   └── Lexer.java              ← Analisador léxico (AFD)
│   │   ├── ast/
│   │   │   ├── ASTNode.java            ← Hierarquia de nós da AST
│   │   │   └── ASTPrinter.java         ← Impressão formatada da AST
│   │   ├── parser/
│   │   │   └── Parser.java             ← Parser descendente recursivo
│   │   ├── semantic/
│   │   │   ├── SymbolTable.java        ← Tabela de símbolos com escopos
│   │   │   └── SemanticAnalyzer.java   ← Verificação de tipos e escopos
│   │   ├── ir/
│   │   │   ├── TACInstruction.java     ← Instrução TAC (Three-Address Code)
│   │   │   ├── TACGenerator.java       ← Geração do código intermediário
│   │   │   └── TACOptimizer.java       ← Otimizações (constant folding, dead code)
│   │   ├── codegen/
│   │   │   └── CodeGenerator.java      ← Geração de Assembly x86 (AT&T)
│   │   └── util/
│   │       └── CompilerError.java      ← Classe de erro do compilador
│   └── test/java/compiler/
│       └── CompilerTest.java           ← Suite de testes (27 testes)
├── examples/
│   ├── fibonacci.src                   ← Fibonacci iterativo
│   ├── if_else.src                     ← Estruturas de controle
│   ├── counter.src                     ← Laço contador
│   └── errors.src                      ← Programa com erros semânticos
├── Makefile
└── README.md
```
