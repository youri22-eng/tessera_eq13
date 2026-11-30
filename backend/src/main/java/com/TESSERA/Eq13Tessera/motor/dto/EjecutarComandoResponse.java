package com.TESSERA.Eq13Tessera.motor.dto;

import com.TESSERA.Eq13Tessera.motor.lexer.Token;
import com.TESSERA.Eq13Tessera.motor.semantic.SemanticAction;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolEntry;

import java.util.List;
import java.util.Map;

public class EjecutarComandoResponse {

    private boolean exito;
    private String faseError;
    private String mensajeError;
    private Integer lineaError;
    private Integer columnaError;

    private List<Token> tokens;
    private Map<String, Object> ast;
    private List<SemanticAction> accionesSemanticas;
    private List<String> validacionesSemanticas;
    private List<String> irOriginal;
    private List<String> irOptimizado;
    private List<String> optimizacionesAplicadas;
    private int instruccionesEliminadas;
    private List<String> trazasEjecucion;
    private List<Map<String, Object>> resultados;
    private List<String> notificaciones;
    private List<SymbolEntry> tablaSimbolos;

    public boolean isExito() { return exito; }
    public void setExito(boolean exito) { this.exito = exito; }

    public String getFaseError() { return faseError; }
    public void setFaseError(String faseError) { this.faseError = faseError; }

    public String getMensajeError() { return mensajeError; }
    public void setMensajeError(String mensajeError) { this.mensajeError = mensajeError; }

    public Integer getLineaError() { return lineaError; }
    public void setLineaError(Integer lineaError) { this.lineaError = lineaError; }

    public Integer getColumnaError() { return columnaError; }
    public void setColumnaError(Integer columnaError) { this.columnaError = columnaError; }

    public List<Token> getTokens() { return tokens; }
    public void setTokens(List<Token> tokens) { this.tokens = tokens; }

    public Map<String, Object> getAst() { return ast; }
    public void setAst(Map<String, Object> ast) { this.ast = ast; }

    public List<SemanticAction> getAccionesSemanticas() { return accionesSemanticas; }
    public void setAccionesSemanticas(List<SemanticAction> accionesSemanticas) { this.accionesSemanticas = accionesSemanticas; }

    public List<String> getValidacionesSemanticas() { return validacionesSemanticas; }
    public void setValidacionesSemanticas(List<String> validacionesSemanticas) { this.validacionesSemanticas = validacionesSemanticas; }

    public List<String> getIrOriginal() { return irOriginal; }
    public void setIrOriginal(List<String> irOriginal) { this.irOriginal = irOriginal; }

    public List<String> getIrOptimizado() { return irOptimizado; }
    public void setIrOptimizado(List<String> irOptimizado) { this.irOptimizado = irOptimizado; }

    public List<String> getOptimizacionesAplicadas() { return optimizacionesAplicadas; }
    public void setOptimizacionesAplicadas(List<String> optimizacionesAplicadas) { this.optimizacionesAplicadas = optimizacionesAplicadas; }

    public int getInstruccionesEliminadas() { return instruccionesEliminadas; }
    public void setInstruccionesEliminadas(int instruccionesEliminadas) { this.instruccionesEliminadas = instruccionesEliminadas; }

    public List<String> getTrazasEjecucion() { return trazasEjecucion; }
    public void setTrazasEjecucion(List<String> trazasEjecucion) { this.trazasEjecucion = trazasEjecucion; }

    public List<Map<String, Object>> getResultados() { return resultados; }
    public void setResultados(List<Map<String, Object>> resultados) { this.resultados = resultados; }

    public List<String> getNotificaciones() { return notificaciones; }
    public void setNotificaciones(List<String> notificaciones) { this.notificaciones = notificaciones; }

    public List<SymbolEntry> getTablaSimbolos() { return tablaSimbolos; }
    public void setTablaSimbolos(List<SymbolEntry> tablaSimbolos) { this.tablaSimbolos = tablaSimbolos; }
}
