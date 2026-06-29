package compiler.parser;

import compiler.ast.ASTNode;
import compiler.lexer.Token;
import compiler.lexer.TokenType;

import java.util.ArrayList;
import java.util.List;


public class Parser {

    private final List<Token> tokens;
    private int current = 0;

    private boolean hadError = false;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public boolean hadError() { return hadError; }


    public ASTNode.Program parse() {
        List<ASTNode.Statement> stmts = new ArrayList<>();
        while (!isAtEnd()) {
            ASTNode.Statement s = parseStatement();
            if (s != null) stmts.add(s);
        }
        return new ASTNode.Program(stmts, 1);
    }

    private ASTNode.Statement parseStatement() {
        try {
            if (check(TokenType.INT) || check(TokenType.BOOL)) return parseVarDecl();
            if (check(TokenType.IF))    return parseIf();
            if (check(TokenType.WHILE)) return parseWhile();
            if (check(TokenType.PRINT)) return parsePrint();
            if (check(TokenType.READ))  return parseRead();
            if (check(TokenType.LBRACE)) return parseBlock();

            if (check(TokenType.IDENTIFIER) && checkNext(TokenType.ASSIGN)) return parseAssign();
            
            return parseExprStmt();
        } catch (ParseException e) {
            hadError = true;
            System.err.println("[Parser] " + e.getMessage());
            synchronize();
            return null;
        }
    }

    private ASTNode.VarDecl parseVarDecl() {
        Token typeToken = advance(); 
        Token name = consume(TokenType.IDENTIFIER, "Esperado nome de variável após '" + typeToken.lexeme + "'");

        ASTNode.Expression init = null;
        if (match(TokenType.ASSIGN)) {
            init = parseExpression();
        }
        consume(TokenType.SEMICOLON, "Esperado ';' após declaração de variável");
        return new ASTNode.VarDecl(typeToken.lexeme, name.lexeme, init, typeToken.line);
    }

    private ASTNode.Assign parseAssign() {
        Token name = advance(); // IDENTIFIER
        consume(TokenType.ASSIGN, "Esperado '='");
        ASTNode.Expression value = parseExpression();
        consume(TokenType.SEMICOLON, "Esperado ';' após atribuição");
        return new ASTNode.Assign(name.lexeme, value, name.line);
    }

    private ASTNode.If parseIf() {
        Token ifToken = consume(TokenType.IF, "");
        consume(TokenType.LPAREN, "Esperado '(' após 'if'");
        ASTNode.Expression cond = parseExpression();
        consume(TokenType.RPAREN, "Esperado ')' após condição do if");
        ASTNode.Statement then = parseStatement();
        ASTNode.Statement els = null;
        if (match(TokenType.ELSE)) {
            els = parseStatement();
        }
        return new ASTNode.If(cond, then, els, ifToken.line);
    }

    private ASTNode.While parseWhile() {
        Token whileToken = consume(TokenType.WHILE, "");
        consume(TokenType.LPAREN, "Esperado '(' após 'while'");
        ASTNode.Expression cond = parseExpression();
        consume(TokenType.RPAREN, "Esperado ')' após condição do while");
        ASTNode.Statement body = parseStatement();
        return new ASTNode.While(cond, body, whileToken.line);
    }

    private ASTNode.Print parsePrint() {
        Token t = consume(TokenType.PRINT, "");
        consume(TokenType.LPAREN, "Esperado '(' após 'print'");
        ASTNode.Expression val = parseExpression();
        consume(TokenType.RPAREN, "Esperado ')' após argumento de print");
        consume(TokenType.SEMICOLON, "Esperado ';' após print");
        return new ASTNode.Print(val, t.line);
    }

    private ASTNode.Read parseRead() {
        Token t = consume(TokenType.READ, "");
        consume(TokenType.LPAREN, "Esperado '(' após 'read'");
        Token name = consume(TokenType.IDENTIFIER, "Esperado identificador em read");
        consume(TokenType.RPAREN, "Esperado ')' após argumento de read");
        consume(TokenType.SEMICOLON, "Esperado ';' após read");
        return new ASTNode.Read(name.lexeme, t.line);
    }

    private ASTNode.Block parseBlock() {
        Token brace = consume(TokenType.LBRACE, "Esperado '{'");
        List<ASTNode.Statement> stmts = new ArrayList<>();
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            ASTNode.Statement s = parseStatement();
            if (s != null) stmts.add(s);
        }
        consume(TokenType.RBRACE, "Esperado '}' para fechar bloco");
        return new ASTNode.Block(stmts, brace.line);
    }

    private ASTNode.ExprStmt parseExprStmt() {
        ASTNode.Expression e = parseExpression();
        consume(TokenType.SEMICOLON, "Esperado ';' após expressão");
        return new ASTNode.ExprStmt(e, e.line);
    }


    private ASTNode.Expression parseExpression() { return parseOr(); }

    private ASTNode.Expression parseOr() {
        ASTNode.Expression left = parseAnd();
        while (match(TokenType.OR)) {
            int line = previous().line;
            ASTNode.Expression right = parseAnd();
            left = new ASTNode.BinaryOp(left, "||", right, line);
        }
        return left;
    }

    private ASTNode.Expression parseAnd() {
        ASTNode.Expression left = parseEquality();
        while (match(TokenType.AND)) {
            int line = previous().line;
            ASTNode.Expression right = parseEquality();
            left = new ASTNode.BinaryOp(left, "&&", right, line);
        }
        return left;
    }

    private ASTNode.Expression parseEquality() {
        ASTNode.Expression left = parseComparison();
        while (check(TokenType.EQ) || check(TokenType.NEQ)) {
            String op = advance().lexeme;
            int line = previous().line;
            ASTNode.Expression right = parseComparison();
            left = new ASTNode.BinaryOp(left, op, right, line);
        }
        return left;
    }

    private ASTNode.Expression parseComparison() {
        ASTNode.Expression left = parseTerm();
        while (check(TokenType.LT) || check(TokenType.GT)
                || check(TokenType.LE) || check(TokenType.GE)) {
            String op = advance().lexeme;
            int line = previous().line;
            ASTNode.Expression right = parseTerm();
            left = new ASTNode.BinaryOp(left, op, right, line);
        }
        return left;
    }

    private ASTNode.Expression parseTerm() {
        ASTNode.Expression left = parseFactor();
        while (check(TokenType.PLUS) || check(TokenType.MINUS)) {
            String op = advance().lexeme;
            int line = previous().line;
            ASTNode.Expression right = parseFactor();
            left = new ASTNode.BinaryOp(left, op, right, line);
        }
        return left;
    }

    private ASTNode.Expression parseFactor() {
        ASTNode.Expression left = parseUnary();
        while (check(TokenType.STAR) || check(TokenType.SLASH)) {
            String op = advance().lexeme;
            int line = previous().line;
            ASTNode.Expression right = parseUnary();
            left = new ASTNode.BinaryOp(left, op, right, line);
        }
        return left;
    }

    private ASTNode.Expression parseUnary() {
        if (check(TokenType.NOT) || check(TokenType.MINUS)) {
            Token op = advance();
            ASTNode.Expression operand = parseUnary();
            return new ASTNode.UnaryOp(op.lexeme, operand, op.line);
        }
        return parsePrimary();
    }

    private ASTNode.Expression parsePrimary() {
        if (match(TokenType.INT_LITERAL)) {
            return new ASTNode.IntLiteral(Integer.parseInt(previous().lexeme), previous().line);
        }
        if (match(TokenType.TRUE))  return new ASTNode.BoolLiteral(true,  previous().line);
        if (match(TokenType.FALSE)) return new ASTNode.BoolLiteral(false, previous().line);

        if (match(TokenType.STRING_LITERAL)) {
            String raw = previous().lexeme;
            String val = raw.substring(1, raw.length() - 1);
            return new ASTNode.StringLiteral(val, previous().line);
        }

        if (match(TokenType.IDENTIFIER)) {
            return new ASTNode.Variable(previous().lexeme, previous().line);
        }

        if (match(TokenType.LPAREN)) {
            ASTNode.Expression expr = parseExpression();
            consume(TokenType.RPAREN, "Esperado ')' após expressão");
            return expr;
        }

        Token bad = peek();
        throw new ParseException(
                String.format("Expressão inesperada '%s' na linha %d", bad.lexeme, bad.line));
    }


    private boolean match(TokenType type) {
        if (check(type)) { advance(); return true; }
        return false;
    }

    private boolean check(TokenType type) {
        return !isAtEnd() && peek().type == type;
    }

    private boolean checkNext(TokenType type) {
        if (current + 1 >= tokens.size()) return false;
        return tokens.get(current + 1).type == type;
    }

    private Token advance() {
        if (!isAtEnd()) current++;
        return previous();
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        Token bad = peek();
        throw new ParseException(
                String.format("%s (encontrado '%s') na linha %d", message, bad.lexeme, bad.line));
    }

    private Token peek()     { return tokens.get(current); }
    private Token previous() { return tokens.get(current - 1); }
    private boolean isAtEnd() { return peek().type == TokenType.EOF; }

    private void synchronize() {
        advance();
        while (!isAtEnd()) {
            if (previous().type == TokenType.SEMICOLON) return;
            switch (peek().type) {
                case IF, WHILE, PRINT, READ, INT, BOOL, RBRACE -> { return; }
                default -> advance();
            }
        }
    }

    public static class ParseException extends RuntimeException {
        public ParseException(String msg) { super(msg); }
    }
}
