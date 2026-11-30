package com.TESSERA.Eq13Tessera.motor.semantic;

import java.math.BigDecimal;
import java.util.Set;

public record SymbolEntry(
        String identificador,
        EntityType tipo,
        Long entidadId,
        String descripcion,
        String estado,
        BigDecimal precio,
        Integer stock,
        Long eventoRelacionadoId,
        Set<String> operacionesPermitidas
) {
    public static final Set<String> OPERACIONES_EVENTO = Set.of(
            "PUBLICAR", "PAUSAR", "CANCELAR", "CONSULTAR"
    );

    public static final Set<String> OPERACIONES_BOLETO = Set.of(
            "FIJAR_PRECIO", "FIJAR_STOCK", "CONSULTAR"
    );

    public static SymbolEntry evento(Long id, String nombre, String estado) {
        return new SymbolEntry(
                "evento" + id,
                EntityType.EVENTO,
                id,
                nombre,
                estado,
                null,
                null,
                id,
                OPERACIONES_EVENTO
        );
    }

    public static SymbolEntry boleto(Long id, Long eventoId, String descripcion, BigDecimal precio, Integer stock) {
        return new SymbolEntry(
                "boleto" + id,
                EntityType.BOLETO,
                id,
                descripcion,
                null,
                precio,
                stock,
                eventoId,
                OPERACIONES_BOLETO
        );
    }
}
