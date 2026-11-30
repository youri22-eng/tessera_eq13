package com.TESSERA.Eq13Tessera.motor.lexer;

public record Token(
        TokenType tipo,
        String lexema,
        int linea,
        int columna
) {
}
