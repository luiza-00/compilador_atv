package compiler;

import compiler.ast.ASTNode;
import compiler.ast.ASTPrinter;
import compiler.ir.TACGenerator;
import compiler.ir.TACOptimizer;
import compiler.lexer.Lexer;
import compiler.lexer.Token;
import compiler.lexer.TokenType;
import compiler.parser.Parser;
import compiler.semantic.SemanticAnalyzer;

import java.util.List;


public class CompilerTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║        TESTES DO COMPILADOR              ║");
        System.out.println("╚══════════════════════════════════════════╝\n");

        testLexer();
        testParser();
        testSemantic();
        testIRGeneration();
        testOptimizer();
        testFullPipeline();

        System.out.println("\n══════════════════════════════════════════");
        System.out.printf("  Resultado: %d passaram, %d falharam%n", passed, failed);
    }

    static void testLexer() {
        section("ANÁLISE LÉXICA");

        {
            List<Token> tokens = lex("if else while print read int bool true false");
            assertEq("Palavras reservadas",
                    List.of(TokenType.IF, TokenType.ELSE, TokenType.WHILE, TokenType.PRINT,
                            TokenType.READ, TokenType.INT, TokenType.BOOL, TokenType.TRUE,
                            TokenType.FALSE),
                    tokens.stream().filter(t -> t.type != TokenType.EOF)
                          .map(t -> t.type).toList());
        }

        {
            List<Token> tokens = lex("0 42 1000");
            assertTokenTypes("Literais inteiros", tokens,
                    TokenType.INT_LITERAL, TokenType.INT_LITERAL, TokenType.INT_LITERAL);
        }

        {
            List<Token> tokens = lex("+ - * / == != < > <= >= && || !");
            assertEq("Operadores", 13, countNonEOF(tokens));
        }

        {
            List<Token> tokens = lex("minhaVar _x x123");
            assertTokenTypes("Identificadores", tokens,
                    TokenType.IDENTIFIER, TokenType.IDENTIFIER, TokenType.IDENTIFIER);
        }

        {
            List<Token> tokens = lex("int x = 1; // comentário ignorado\n int y = 2;");
            long idCount = tokens.stream().filter(t -> t.type == TokenType.INT).count();
            assertTrue("Comentário de linha ignorado", idCount == 2);
        }

        {
            List<Token> tokens = lex("int /* bloco */ x;");
            assertEq("Comentário de bloco ignorado", 3, countNonEOF(tokens));
        }

        {
            List<Token> tokens = lex("\"hello world\"");
            assertTokenTypes("String literal", tokens, TokenType.STRING_LITERAL);
        }
    }


    static void testParser() {
        section("ANÁLISE SINTÁTICA");

        {
            ASTNode.Program p = parse("int x = 5;");
            assertTrue("VarDecl gerada", p.statements.get(0) instanceof ASTNode.VarDecl);
        }

        {
            ASTNode.Program p = parse("if (x < 10) { print(x); } else { print(x); }");
            assertTrue("If-else gerado", p.statements.get(0) instanceof ASTNode.If);
            ASTNode.If ifNode = (ASTNode.If) p.statements.get(0);
            assertTrue("Else presente", ifNode.elseBranch != null);
        }

        {
            ASTNode.Program p = parse("while (i < 10) { i = i + 1; }");
            assertTrue("While gerado", p.statements.get(0) instanceof ASTNode.While);
        }

        {
            ASTNode.Program p = parse("int r = 2 + 3 * 4;");
            ASTNode.VarDecl v = (ASTNode.VarDecl) p.statements.get(0);
            assertTrue("Precedência: + antes de *", v.init instanceof ASTNode.BinaryOp);
            ASTNode.BinaryOp add = (ASTNode.BinaryOp) v.init;
            assertTrue("Multiplicação é subárvore direita", add.right instanceof ASTNode.BinaryOp);
        }

        {
            Parser p = new Parser(new Lexer("int x = ;").tokenize());
            p.parse();
            assertTrue("Erro sintático detectado", p.hadError());
        }
    }

    static void testSemantic() {
        section("ANÁLISE SEMÂNTICA");

        {
            assertTrue("Programa válido sem erros",
                    !semantic("int x = 5; int y = x + 3;").hasErrors());
        }

        {
            assertTrue("Variável não declarada detectada",
                    semantic("int y = z + 1;").hasErrors());
        }

        {
            assertTrue("Tipo incompatível detectado",
                    semantic("int x = 1; bool b = true; int y = x + b;").hasErrors());
        }

        {
            assertTrue("Redeclaração detectada",
                    semantic("int x = 1; int x = 2;").hasErrors());
        }

        {
            assertTrue("Condição if não-bool detectada",
                    semantic("int x = 5; if (x) { print(x); }").hasErrors());
        }

        {
            SemanticAnalyzer sa = semantic("int x = 1; { int y = 2; } int z = x;");
            assertTrue("Escopo de bloco correto", !sa.hasErrors());
        }

        {
            assertTrue("&& com int detectado",
                    semantic("int a = 1; int b = 0; bool r = a && b;").hasErrors());
        }
    }


    static void testIRGeneration() {
        section("GERAÇÃO DE CÓDIGO INTERMEDIÁRIO (TAC)");

        {
            var tac = generateTAC("int x = 42;");
            assertTrue("ASSIGN gerado",
                    tac.stream().anyMatch(i -> i.op == compiler.ir.TACInstruction.Op.ASSIGN));
        }

        {
            var tac = generateTAC("int i = 0; while (i < 5) { i = i + 1; }");
            long labels = tac.stream()
                    .filter(i -> i.op == compiler.ir.TACInstruction.Op.LABEL).count();
            assertTrue("While gera rótulos de controle", labels >= 2);
        }

        {
            var tac = generateTAC("int x = 1; if (x == 1) { print(x); } else { print(x); }");
            assertTrue("If gera IF_FALSE",
                    tac.stream().anyMatch(i -> i.op == compiler.ir.TACInstruction.Op.IF_FALSE));
            assertTrue("If gera GOTO",
                    tac.stream().anyMatch(i -> i.op == compiler.ir.TACInstruction.Op.GOTO));
        }

        {
            var tac = generateTAC("int x = 7; print(x);");
            assertTrue("PRINT gerado",
                    tac.stream().anyMatch(i -> i.op == compiler.ir.TACInstruction.Op.PRINT));
        }
    }


    static void testOptimizer() {
        section("OTIMIZADOR (CONSTANT FOLDING + DEAD CODE)");

        {
            var tac = generateTAC("int x = 3 + 4;");
            var optTac = new TACOptimizer().optimize(tac);
            boolean hasConstAdd = optTac.stream().anyMatch(i ->
                    i.op == compiler.ir.TACInstruction.Op.ADD
                    && isIntStr(i.arg1) && isIntStr(i.arg2));
            assertTrue("Constant folding eliminou ADD com constantes", !hasConstAdd);
        }

        {
            var raw = List.of(
                    compiler.ir.TACInstruction.gotoLabel("Lend"),
                    compiler.ir.TACInstruction.assign("x", "1"),  // código morto
                    compiler.ir.TACInstruction.label("Lend")
            );
            var opt = new TACOptimizer().optimize(raw);
            assertEq("Dead code eliminado", 2, opt.size()); // goto + label
        }
    }


    static void testFullPipeline() {
        section("PIPELINE COMPLETO");

        {
            String src = """
                int a = 0;
                int b = 1;
                int i = 0;
                int temp = 0;
                while (i < 8) {
                    temp = a + b;
                    a = b;
                    b = temp;
                    i = i + 1;
                }
                print(b);
            """;
            String asm = new Compiler().compile(src, "<test_fibonacci>");
            assertTrue("Fibonacci: assembly gerado", asm != null && !asm.isBlank());
        }

        {
            String src = "int x = undeclaredVar + 1;";
            String asm = new Compiler().compile(src, "<test_error>");
            assertTrue("Erro semântico bloqueia geração de código", asm == null);
        }
    }


    static List<Token> lex(String src) {
        return new Lexer(src).tokenize();
    }

    static ASTNode.Program parse(String src) {
        return new Parser(lex(src)).parse();
    }

    static SemanticAnalyzer semantic(String src) {
        SemanticAnalyzer sa = new SemanticAnalyzer();
        sa.analyze(parse(src));
        return sa;
    }

    static List<compiler.ir.TACInstruction> generateTAC(String src) {
        ASTNode.Program ast = parse(src);
        SemanticAnalyzer sa = new SemanticAnalyzer();
        sa.analyze(ast);
        TACGenerator gen = new TACGenerator();
        gen.generate(ast);
        return gen.getInstructions();
    }

    static int countNonEOF(List<Token> tokens) {
        return (int) tokens.stream().filter(t -> t.type != TokenType.EOF).count();
    }

    static void assertEq(String name, Object expected, Object actual) {
        if (expected.equals(actual)) {
            pass(name);
        } else {
            fail(name, "Esperado: " + expected + " | Encontrado: " + actual);
        }
    }

    static void assertTrue(String name, boolean cond) {
        if (cond) pass(name);
        else      fail(name, "Condição falsa");
    }

    static void assertTokenTypes(String name, List<Token> tokens, TokenType... types) {
        List<TokenType> actual = tokens.stream()
                .filter(t -> t.type != TokenType.EOF)
                .map(t -> t.type).toList();
        assertEq(name, List.of(types), actual);
    }

    static boolean isIntStr(String s) {
        if (s == null) return false;
        try { Integer.parseInt(s); return true; } catch (NumberFormatException e) { return false; }
    }

    static void section(String name) {
        System.out.println("\n─── " + name + " ───────────────────");
    }

    static void pass(String name) {
        System.out.println("  ✓ " + name);
        passed++;
    }

    static void fail(String name, String reason) {
        System.out.println("  ✗ " + name + " ← " + reason);
        failed++;
    }
}
