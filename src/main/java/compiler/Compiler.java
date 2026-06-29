package compiler;

import compiler.ast.ASTNode;
import compiler.ast.ASTPrinter;
import compiler.codegen.CodeGenerator;
import compiler.ir.TACGenerator;
import compiler.ir.TACInstruction;
import compiler.ir.TACOptimizer;
import compiler.lexer.Lexer;
import compiler.lexer.Token;
import compiler.parser.Parser;
import compiler.semantic.SemanticAnalyzer;

import java.io.*;
import java.nio.file.*;
import java.util.List;

public class Compiler {

    private boolean printTokens  = false;
    private boolean printAST     = false;
    private boolean printSymbols = false;
    private boolean printIR      = false;
    private boolean optimize     = false;
    private String  outputFile   = "output.s";

    public static void main(String[] args) throws IOException {
        new Compiler().run(args);
    }

    public void run(String[] args) throws IOException {
        if (args.length == 0) {
            printUsage();
            return;
        }

        String inputFile = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "-tokens"   -> printTokens  = true;
                case "-ast"      -> printAST     = true;
                case "-symbols"  -> printSymbols = true;
                case "-ir"       -> printIR      = true;
                case "-optimize" -> optimize     = true;
                case "-o"        -> { if (i + 1 < args.length) outputFile = args[++i]; }
                default          -> inputFile = args[i];
            }
        }

        if (inputFile == null) {
            System.err.println("Erro: nenhum arquivo de entrada especificado.");
            printUsage();
            return;
        }

        String source = Files.readString(Path.of(inputFile));
        compile(source, inputFile);
    }

    public String compile(String source, String sourceName) {
        System.out.println("  Compilando: " + sourceName);

        System.out.println("\n[1/5] Análise Léxica...");
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();

        if (printTokens) {
            System.out.println("  Tokens:");
            tokens.forEach(t -> System.out.println("    " + t));
        }
        System.out.printf("  %d token(s) gerado(s)%n", tokens.size());

        System.out.println("\n[2/5] Análise Sintática...");
        Parser parser = new Parser(tokens);
        ASTNode.Program ast = parser.parse();

        if (parser.hadError()) {
            System.err.println("  Erros sintáticos encontrados. Compilação interrompida.");
            return null;
        }

        if (printAST) {
            System.out.println("  AST:");
            new ASTPrinter().print(ast);
        }
        System.out.println("  AST construída com sucesso.");

        System.out.println("\n[3/5] Análise Semântica...");
        SemanticAnalyzer semantic = new SemanticAnalyzer();
        semantic.analyze(ast);

        if (printSymbols) {
            semantic.getSymbolTable().dump();
        }

        if (semantic.hasErrors()) {
            System.err.println("  Erros semânticos encontrados:");
            semantic.getErrors().forEach(e -> System.err.println("    " + e));
            System.err.println("  Compilação interrompida.");
            return null;
        }
        System.out.println("  Análise semântica concluída sem erros.");

        System.out.println("\n[4/5] Geração de Código Intermediário (TAC)...");
        TACGenerator irGen = new TACGenerator();
        irGen.generate(ast);
        List<TACInstruction> tac = irGen.getInstructions();

        if (optimize) {
            TACOptimizer optim = new TACOptimizer();
            List<TACInstruction> optimTac = optim.optimize(tac);
            optim.dumpComparison(tac, optimTac);
            tac = optimTac;
        }

        if (printIR) {
            irGen.dump();
        }
        System.out.printf("  %d instrução(ões) TAC gerada(s).%n", tac.size());

        System.out.println("\n[5/5] Geração de Código Assembly (x86)...");
        CodeGenerator codeGen = new CodeGenerator(tac);
        String assembly = codeGen.generate();

        try {
            Files.writeString(Path.of(outputFile), assembly);
            System.out.println("  Assembly salvo em: " + outputFile);
        } catch (IOException e) {
            System.err.println("  Erro ao escrever arquivo de saída: " + e.getMessage());
        }

        System.out.println("  Compilação concluída com sucesso!");

        return assembly;
    }

    private void printUsage() {
        System.out.println("""
                Uso: java -cp . compiler.Compiler [opções] <arquivo.src>
                
                Opções:
                  -tokens    Imprime os tokens da análise léxica
                  -ast       Imprime a Árvore de Sintaxe Abstrata
                  -symbols   Imprime a Tabela de Símbolos
                  -ir        Imprime o Código Intermediário (TAC)
                  -optimize  Aplica otimizações no código intermediário
                  -o <file>  Arquivo de saída (padrão: output.s)
                
                Exemplos:
                  java -cp . compiler.Compiler programa.src
                  java -cp . compiler.Compiler -tokens -ast -ir -optimize prog.src
                  java -cp . compiler.Compiler -o saida.s programa.src
                """);
    }
}
