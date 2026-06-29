package compiler.lexer;


public enum TokenType {

    IF,       
    ELSE,   
    WHILE,     
    PRINT,     
    READ,      
    INT,      
    BOOL,       
    TRUE,       
    FALSE,      
    RETURN,     

    IDENTIFIER,
    INT_LITERAL,
    STRING_LITERAL,

    PLUS,       
    MINUS,     
    STAR,       
    SLASH,    

    EQ,         
    NEQ,        
    LT,         
    GT,         
    LE,      
    GE,        
    AND,      
    OR,       
    NOT,       

    ASSIGN,  

    LPAREN,     
    RPAREN,    
    LBRACE,     
    RBRACE,     
    SEMICOLON, 
    COMMA,      

    EOF,       
    ERROR       
}
