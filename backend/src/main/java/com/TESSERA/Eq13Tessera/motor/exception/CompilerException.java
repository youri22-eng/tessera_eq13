package com.TESSERA.Eq13Tessera.motor.exception;

public abstract class CompilerException extends RuntimeException {

    private final String fase;
    private final Integer linea;
    private final Integer columna;

    protected CompilerException(String fase, String mensaje, Integer linea, Integer columna) {
        super(mensaje);
        this.fase = fase;
        this.linea = linea;
        this.columna = columna;
    }

    public String getFase() {
        return fase;
    }

    public Integer getLinea() {
        return linea;
    }

    public Integer getColumna() {
        return columna;
    }
}
