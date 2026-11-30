package com.TESSERA.Eq13Tessera.motor.dto;

import jakarta.validation.constraints.NotBlank;

public class EjecutarComandoRequest {

    @NotBlank(message = "El script de comandos no puede estar vacío")
    private String script;

    public String getScript() {
        return script;
    }

    public void setScript(String script) {
        this.script = script;
    }
}
