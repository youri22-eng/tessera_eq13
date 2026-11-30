package com.TESSERA.Eq13Tessera.motor.semantic;

import java.util.Map;

public record SemanticAction(
        String tipo,
        String operacion,
        String objetivo,
        Map<String, Object> detalles,
        int linea
) {
}
