package com.TESSERA.Eq13Tessera.motor.vm;

import java.util.List;
import java.util.Map;

public record VmResult(
        List<String> trazas,
        List<Map<String, Object>> resultados,
        List<String> notificaciones,
        int instruccionesEjecutadas
) {
}
