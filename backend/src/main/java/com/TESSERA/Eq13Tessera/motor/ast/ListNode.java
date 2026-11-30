package com.TESSERA.Eq13Tessera.motor.ast;

import java.util.LinkedHashMap;
import java.util.Map;

public record ListNode(
        String categoria,
        int linea
) implements StatementNode {

    @Override
    public String getTipoNodo() {
        return "LISTAR";
    }

    @Override
    public int getLinea() {
        return linea;
    }

    @Override
    public Map<String, Object> toTreeMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nodo", getTipoNodo());
        map.put("categoria", categoria);
        map.put("linea", linea);
        return map;
    }
}
