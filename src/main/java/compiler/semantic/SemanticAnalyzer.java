package compiler.semantic;

import compiler.ast.ASTNode;

import java.util.ArrayList;
import java.util.List;

public class SemanticAnalyzer {

    private final SymbolTable symbolTable = new SymbolTable();
    private final List<String> errors = new ArrayList<>();

    public SymbolTable getSymbolTable() { return symbolTable; }
    public List<String> getErrors()     { return errors;      }
    public boolean hasErrors()           { return !errors.isEmpty(); }


    public void analyze(ASTNode.Program program) {
        for (ASTNode.Statement stmt : program.statements) {
            analyzeStatement(stmt);
        }
    }

    private void analyzeStatement(ASTNode.Statement stmt) {
        if (stmt == null) return;

        if (stmt instanceof ASTNode.Block b) {
            symbolTable.pushScope();
            for (ASTNode.Statement s : b.statements) analyzeStatement(s);
            symbolTable.popScope();

        } else if (stmt instanceof ASTNode.VarDecl v) {
            analyzeVarDecl(v);

        } else if (stmt instanceof ASTNode.Assign a) {
            analyzeAssign(a);

        } else if (stmt instanceof ASTNode.If i) {
            String condType = analyzeExpression(i.condition);
            if (!condType.equals("bool") && !condType.equals("error")) {
                error(i.line, "Condição do 'if' deve ser booleana, mas é '" + condType + "'");
            }
            analyzeStatement(i.thenBranch);
            if (i.elseBranch != null) analyzeStatement(i.elseBranch);

        } else if (stmt instanceof ASTNode.While w) {
            String condType = analyzeExpression(w.condition);
            if (!condType.equals("bool") && !condType.equals("error")) {
                error(w.line, "Condição do 'while' deve ser booleana, mas é '" + condType + "'");
            }
            analyzeStatement(w.body);

        } else if (stmt instanceof ASTNode.Print p) {
            analyzeExpression(p.value); 

        } else if (stmt instanceof ASTNode.Read r) {
            SymbolTable.Symbol sym = symbolTable.lookup(r.name);
            if (sym == null) {
                error(r.line, "Variável '" + r.name + "' não declarada");
            } else {
                symbolTable.markInitialized(r.name);
            }

        } else if (stmt instanceof ASTNode.ExprStmt e) {
            analyzeExpression(e.expr);
        }
    }

    private void analyzeVarDecl(ASTNode.VarDecl v) {
        if (!symbolTable.declare(v.name, v.type, v.line)) {
            error(v.line, "Variável '" + v.name + "' já declarada neste escopo");
        }
        if (v.init != null) {
            String initType = analyzeExpression(v.init);
            if (!initType.equals("error") && !typesCompatible(v.type, initType)) {
                error(v.line, "Tipo incompatível na inicialização de '" + v.name
                        + "': esperado '" + v.type + "', encontrado '" + initType + "'");
            }
            symbolTable.markInitialized(v.name);
        }
    }

    private void analyzeAssign(ASTNode.Assign a) {
        SymbolTable.Symbol sym = symbolTable.lookup(a.name);
        if (sym == null) {
            error(a.line, "Variável '" + a.name + "' não declarada");
            analyzeExpression(a.value);
            return;
        }
        String valueType = analyzeExpression(a.value);
        if (!valueType.equals("error") && !typesCompatible(sym.type, valueType)) {
            error(a.line, "Tipo incompatível na atribuição a '" + a.name
                    + "': esperado '" + sym.type + "', encontrado '" + valueType + "'");
        }
        symbolTable.markInitialized(a.name);
    }


    private String analyzeExpression(ASTNode.Expression expr) {
        if (expr == null) return "error";
        String type = resolveType(expr);
        expr.resolvedType = type;
        return type;
    }

    private String resolveType(ASTNode.Expression expr) {

        if (expr instanceof ASTNode.IntLiteral)    return "int";
        if (expr instanceof ASTNode.BoolLiteral)   return "bool";
        if (expr instanceof ASTNode.StringLiteral) return "string";

        if (expr instanceof ASTNode.Variable v) {
            SymbolTable.Symbol sym = symbolTable.lookup(v.name);
            if (sym == null) {
                error(v.line, "Variável '" + v.name + "' não declarada");
                return "error";
            }
            return sym.type;
        }

        if (expr instanceof ASTNode.UnaryOp u) {
            String opType = analyzeExpression(u.operand);
            return switch (u.op) {
                case "-" -> {
                    if (!opType.equals("int") && !opType.equals("error"))
                        error(u.line, "Operador '-' unário requer int, encontrado '" + opType + "'");
                    yield "int";
                }
                case "!" -> {
                    if (!opType.equals("bool") && !opType.equals("error"))
                        error(u.line, "Operador '!' requer bool, encontrado '" + opType + "'");
                    yield "bool";
                }
                default -> "error";
            };
        }

        if (expr instanceof ASTNode.BinaryOp b) {
            String leftType  = analyzeExpression(b.left);
            String rightType = analyzeExpression(b.right);
            return checkBinaryOp(b.op, leftType, rightType, b.line);
        }

        return "error";
    }

    private String checkBinaryOp(String op, String left, String right, int line) {
        if (left.equals("error") || right.equals("error")) return "error";

        return switch (op) {
            case "+", "-", "*", "/" -> {
                if (!left.equals("int") || !right.equals("int")) {
                    error(line, "Operador '" + op + "' requer dois inteiros, "
                            + "encontrados '" + left + "' e '" + right + "'");
                    yield "error";
                }
                yield "int";
            }
            case "==", "!=" -> {
                if (!left.equals(right)) {
                    error(line, "Comparação '" + op + "' entre tipos diferentes: '"
                            + left + "' e '" + right + "'");
                    yield "error";
                }
                yield "bool";
            }
            case "<", ">", "<=", ">=" -> {
                if (!left.equals("int") || !right.equals("int")) {
                    error(line, "Operador '" + op + "' requer dois inteiros");
                    yield "error";
                }
                yield "bool";
            }
            case "&&", "||" -> {
                if (!left.equals("bool") || !right.equals("bool")) {
                    error(line, "Operador '" + op + "' requer dois booleanos, "
                            + "encontrados '" + left + "' e '" + right + "'");
                    yield "error";
                }
                yield "bool";
            }
            default -> "error";
        };
    }


    private boolean typesCompatible(String declared, String actual) {
        return declared.equals(actual);
    }

    private void error(int line, String message) {
        String msg = "[Semântico] Linha " + line + ": " + message;
        errors.add(msg);
        System.err.println(msg);
    }
}
