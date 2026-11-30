package com.TESSERA.Eq13Tessera.motor.ast;

import java.util.LinkedHashMap;
import java.util.Map;

public record EventActionNode(
        String accion,
        String identificador,
        int linea
) implements StatementNode {

    @Override
    public String getTipoNodo() {
        return "ACCION_EVENTO";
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
        map.put("linea", linea);
        return map;
    }
}
