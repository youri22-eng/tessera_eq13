package com.TESSERA.Eq13Tessera.motor.semantic;

import java.util.List;

public record SemanticResult(
        List<SemanticAction> acciones,
        List<String> validaciones
) {
}
