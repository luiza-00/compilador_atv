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

---

## A Linguagem

### Tipos de Dados
| Tipo   | Descrição          | Exemplo         |
|--------|--------------------|-----------------|
| `int`  | Inteiro 64 bits    | `int x = 42;`  |
| `bool` | Booleano           | `bool f = true;`|

### Operadores
| Categoria    | Operadores                        |
|--------------|-----------------------------------|
| Aritméticos  | `+`, `-`, `*`, `/`                |
| Relacionais  | `==`, `!=`, `<`, `>`, `<=`, `>=` |
| Lógicos      | `&&`, `\|\|`, `!`                 |
| Atribuição   | `=`                               |

### Estruturas de Controle
```
if (condição) { ... } else { ... }
while (condição) { ... }
```

### Entrada / Saída
```
print(expressão);   // saída
read(variável);     // entrada
```

### Comentários
```
// comentário de linha
/* comentário de bloco */
```

### Exemplo Completo
```
int soma = 0;
int i = 1;

while (i <= 100) {
    soma = soma + i;
    i = i + 1;
}

print(soma);   // imprime 5050
```

---

## Pipeline de Compilação

```
Código-fonte (.src)
       │
       ▼
┌─────────────┐
│    LEXER    │  Expressões Regulares / AFD
│  (Scanner)  │  → Sequência de Tokens
└─────────────┘
       │
       ▼
┌─────────────┐
│   PARSER    │  Parser Descendente Recursivo
│             │  → Árvore de Sintaxe Abstrata (AST)
└─────────────┘
       │
       ▼
┌─────────────┐
│  SEMANTIC   │  Tabela de Símbolos + Verificação de Tipos
│  ANALYZER   │  → AST anotada
└─────────────┘
       │
       ▼
┌─────────────┐
│  IR  GEN    │  Código de Três Endereços (TAC)
│             │  → Lista de TACInstruction
└─────────────┘
       │
       ▼ (opcional)
┌─────────────┐
│  OPTIMIZER  │  Constant Folding + Dead Code Elimination
└─────────────┘
       │
       ▼
┌─────────────┐
│  CODE  GEN  │  Assembly x86-64 (AT&T syntax)
│             │  → arquivo .s
└─────────────┘
       │
       ▼
  output.s → gcc → executável
```

---

## Como Compilar e Executar

### Pré-requisitos
- Java 17+ (com `--enable-preview` para records)
- GNU Make (opcional, mas recomendado)

### Compilar o Projeto
```bash
make compile
# ou manualmente:
javac --enable-preview --release 17 -d build/classes \
      $(find src -name "*.java")
```

### Executar os Testes
```bash
make test
```

### Compilar um Programa
```bash
# Exemplo básico
make run FILE=examples/fibonacci.src

# Com todas as informações de debug
make debug FILE=examples/fibonacci.src

# Manualmente
java --enable-preview -cp build/classes compiler.Compiler \
     -tokens -ast -ir -optimize \
     -o output.s examples/fibonacci.src
```

### Gerar o Executável (Linux x86-64)
```bash
# 1. Compile com o nosso compilador
make run FILE=examples/fibonacci.src   # gera output.s

# 2. Monte e linke com GCC
gcc -o fibonacci output.s -no-pie

# 3. Execute
./fibonacci
```

---

## Fases e Teoria Aplicada

### A) Análise Léxica (Lexer.java)
Implementa um **AFD** (Autômato Finito Determinístico) com estados para:
- Palavras reservadas (tabela hash de lookup)
- Identificadores: `[a-zA-Z_][a-zA-Z0-9_]*`
- Inteiros: `[0-9]+`
- Strings: `"[^"]*"`
- Operadores de um e dois caracteres (`==`, `!=`, `<=`, `>=`, `&&`, `||`)
- Comentários: `//` (linha) e `/* */` (bloco)

### B) Análise Sintática (Parser.java)
**Parser Descendente Recursivo** seguindo a gramática LL(1).
Cada não-terminal da gramática corresponde a um método privado.
A hierarquia de métodos impõe a precedência correta dos operadores.

### C) Análise Semântica (SemanticAnalyzer.java)
- **Tabela de Símbolos** com pilha de escopos (`SymbolTable.java`)
- **Verificação de tipos** em expressões binárias, atribuições e condições
- **Detecção** de: variáveis não declaradas, redeclaração, condições não-booleanas

### D) Código Intermediário (TACGenerator.java)
Gera **Código de Três Endereços (TAC)**:
```
t0 = a + b
t1 = t0 * 2
if t1 > 10 goto L1
```
Cada `if`/`while` gera rótulos e saltos condicionais.

### E) Otimização (TACOptimizer.java)
- **Constant Folding**: `t0 = 3 + 4` → `t0 = 7`
- **Dead Code Elimination**: remove código após `goto` antes do próximo rótulo

### F) Geração de Código (CodeGenerator.java)
Traduz TAC para **Assembly x86-64** (sintaxe AT&T):
- Variáveis na stack frame (offsets de `%rbp`)
- `printf` / `scanf` para E/S
- Instruções: `movq`, `addq`, `subq`, `imulq`, `idivq`, `cmpq`, `setcc`

---

## Critérios de Avaliação

| Critério                   | Peso | Implementado em |
|---------------------------|------|-----------------|
| Corretude Léxica/Sintática | 30%  | `Lexer`, `Parser` |
| Análise Semântica          | 20%  | `SemanticAnalyzer`, `SymbolTable` |
| Geração de Código          | 30%  | `TACGenerator`, `CodeGenerator` |
| Documentação/Código        | 20%  | Javadoc em todos os arquivos |

---

## Exemplo de Saída do TAC

Para o programa `int x = 3 + 4 * 2; print(x);`:

```
t0 = 4 * 2
t1 = 3 + t0
x = t1
print x
```

Com otimização (`-optimize`), após constant folding:
```
t0 = 8     (4 * 2 dobrado)
t1 = 11    (3 + 8 dobrado)
x = t1
print x
```
