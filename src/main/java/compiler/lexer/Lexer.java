package compiler.lexer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Lexer {

    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();
    static {
        KEYWORDS.put("if",     TokenType.IF);
        KEYWORDS.put("else",   TokenType.ELSE);
        KEYWORDS.put("while",  TokenType.WHILE);
        KEYWORDS.put("print",  TokenType.PRINT);
        KEYWORDS.put("read",   TokenType.READ);
        KEYWORDS.put("int",    TokenType.INT);
        KEYWORDS.put("bool",   TokenType.BOOL);
        KEYWORDS.put("true",   TokenType.TRUE);
        KEYWORDS.put("false",  TokenType.FALSE);
        KEYWORDS.put("return", TokenType.RETURN);
    }

    private final String source;   
    private final List<Token> tokens = new ArrayList<>();

    private int start   = 0; 
    private int current = 0;  
    private int line    = 1;  
    private int lineStart = 0; 

    public Lexer(String source) {
        this.source = source;
    }


    public List<Token> tokenize() {
        while (!isAtEnd()) {
            start = current;
            scanToken();
        }
        tokens.add(new Token(TokenType.EOF, "", line, column()));
        return tokens;
    }


    private void scanToken() {
        char c = advance();

        switch (c) {
            case '(': addToken(TokenType.LPAREN);    break;
            case ')': addToken(TokenType.RPAREN);    break;
            case '{': addToken(TokenType.LBRACE);    break;
            case '}': addToken(TokenType.RBRACE);    break;
            case ';': addToken(TokenType.SEMICOLON); break;
            case ',': addToken(TokenType.COMMA);     break;

            case '+': addToken(TokenType.PLUS);  break;
            case '-': addToken(TokenType.MINUS); break;
            case '*': addToken(TokenType.STAR);  break;

            case '/':
                if (match('/')) {
                    while (!isAtEnd() && peek() != '\n') advance();
                } else if (match('*')) {
                    blockComment();
                } else {
                    addToken(TokenType.SLASH);
                }
                break;

            case '=': addToken(match('=') ? TokenType.EQ     : TokenType.ASSIGN); break;
            case '!': addToken(match('=') ? TokenType.NEQ    : TokenType.NOT);    break;
            case '<': addToken(match('=') ? TokenType.LE     : TokenType.LT);     break;
            case '>': addToken(match('=') ? TokenType.GE     : TokenType.GT);     break;
            case '&':
                if (match('&')) addToken(TokenType.AND);
                else addToken(TokenType.ERROR);
                break;
            case '|':
                if (match('|')) addToken(TokenType.OR);
                else addToken(TokenType.ERROR);
                break;

            case '"': stringLiteral(); break;

            case ' ': case '\r': case '\t': break;
            case '\n':
                line++;
                lineStart = current;
                break;

            default:
                if (isDigit(c)) {
                    intLiteral();
                } else if (isAlpha(c)) {
                    identifier();
                } else {
                    addToken(TokenType.ERROR);
                    System.err.printf("[Lexer] Caractere inesperado '%c' na linha %d, coluna %d%n",
                            c, line, column());
                }
        }
    }


    private void intLiteral() {
        while (!isAtEnd() && isDigit(peek())) advance();
        addToken(TokenType.INT_LITERAL);
    }

    private void stringLiteral() {
        while (!isAtEnd() && peek() != '"') {
            if (peek() == '\n') { line++; lineStart = current + 1; }
            advance();
        }
        if (isAtEnd()) {
            System.err.printf("[Lexer] String não terminada na linha %d%n", line);
            addToken(TokenType.ERROR);
            return;
        }
        advance(); 
        addToken(TokenType.STRING_LITERAL);
    }

    private void identifier() {
        while (!isAtEnd() && isAlphaNumeric(peek())) advance();
        String text = source.substring(start, current);
        TokenType type = KEYWORDS.getOrDefault(text, TokenType.IDENTIFIER);
        addToken(type);
    }

    private void blockComment() {
        while (!isAtEnd()) {
            if (peek() == '\n') { line++; lineStart = current + 1; }
            if (peek() == '*' && peekNext() == '/') {
                advance(); advance(); 
                return;
            }
            advance();
        }
        System.err.printf("[Lexer] Comentário de bloco não fechado%n");
    }


    private char advance()  { return source.charAt(current++); }
    private char peek()     { return isAtEnd() ? '\0' : source.charAt(current); }
    private char peekNext() { return (current + 1 >= source.length()) ? '\0' : source.charAt(current + 1); }
    private boolean isAtEnd() { return current >= source.length(); }

    private boolean match(char expected) {
        if (isAtEnd() || source.charAt(current) != expected) return false;
        current++;
        return true;
    }

    private boolean isDigit(char c)      { return c >= '0' && c <= '9'; }
    private boolean isAlpha(char c)      { return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_'; }
    private boolean isAlphaNumeric(char c) { return isAlpha(c) || isDigit(c); }

    private int column() { return start - lineStart + 1; }

    private void addToken(TokenType type) {
        String lexeme = source.substring(start, current);
        tokens.add(new Token(type, lexeme, line, column()));
    }
}
