package com.TESSERA.Eq13Tessera.motor.exception;

public class SyntaxException extends CompilerException {

    public SyntaxException(String mensaje, int linea, int columna) {
        super("SINTACTICO", mensaje, linea, columna);
    }
}
