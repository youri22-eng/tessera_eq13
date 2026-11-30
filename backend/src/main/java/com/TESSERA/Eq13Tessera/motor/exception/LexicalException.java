package com.TESSERA.Eq13Tessera.motor.exception;

public class LexicalException extends CompilerException {

    public LexicalException(String mensaje, int linea, int columna) {
        super("LEXICO", mensaje, linea, columna);
    }
}
