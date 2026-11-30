package com.TESSERA.Eq13Tessera.motor.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "historial_comandos")
public class HistorialComando {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "script", nullable = false, columnDefinition = "TEXT")
    private String script;

    @Column(name = "exito", nullable = false)
    private Boolean exito;

    @Column(name = "fase_error", length = 30)
    private String faseError;

    @Column(name = "resumen", columnDefinition = "TEXT")
    private String resumen;

    @Column(name = "instrucciones_originales", nullable = false)
    private Integer instruccionesOriginales = 0;

    @Column(name = "instrucciones_optimizadas", nullable = false)
    private Integer instruccionesOptimizadas = 0;

    @Column(name = "creado_en", insertable = false, updatable = false)
    private LocalDateTime creadoEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    public String getScript() { return script; }
    public void setScript(String script) { this.script = script; }

    public Boolean getExito() { return exito; }
    public void setExito(Boolean exito) { this.exito = exito; }

    public String getFaseError() { return faseError; }
    public void setFaseError(String faseError) { this.faseError = faseError; }

    public String getResumen() { return resumen; }
    public void setResumen(String resumen) { this.resumen = resumen; }

    public Integer getInstruccionesOriginales() { return instruccionesOriginales; }
    public void setInstruccionesOriginales(Integer instruccionesOriginales) { this.instruccionesOriginales = instruccionesOriginales; }

    public Integer getInstruccionesOptimizadas() { return instruccionesOptimizadas; }
    public void setInstruccionesOptimizadas(Integer instruccionesOptimizadas) { this.instruccionesOptimizadas = instruccionesOptimizadas; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
}
