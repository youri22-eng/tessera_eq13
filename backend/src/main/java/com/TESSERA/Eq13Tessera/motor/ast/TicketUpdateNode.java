package com.TESSERA.Eq13Tessera.motor.ast;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public record TicketUpdateNode(
        String accion,
        String identificador,
        BigDecimal valor,
        String valorTexto,
        int linea
) implements StatementNode {

    @Override
    public String getTipoNodo() {
        return "ACTUALIZAR_BOLETO";
    }

    @Override
    public int getLinea() {
        return linea;
    }

    @Override
    public Map<String, Object> toTreeMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nodo", getTipoNodo());
        map.put("accion", accion);
        map.put("identificador", identificador);
        map.put("valor", valor);
        map.put("linea", linea);
        return map;
    }
}
