package com.TESSERA.Eq13Tessera.motor.exception;

public class ExecutionException extends CompilerException {

    public ExecutionException(String mensaje) {
        super("EJECUCION", mensaje, null, null);
    }
}
