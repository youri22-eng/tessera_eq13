package com.TESSERA.Eq13Tessera.motor.exception;

public class SemanticException extends CompilerException {

    public SemanticException(String mensaje, int linea) {
        super("SEMANTICO", mensaje, linea, null);
    }
}
