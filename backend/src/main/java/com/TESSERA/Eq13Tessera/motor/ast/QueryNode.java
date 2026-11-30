package com.TESSERA.Eq13Tessera.motor.ast;

import java.util.LinkedHashMap;
import java.util.Map;

public record QueryNode(
        String identificador,
        String atributoOpcional,
        int linea
) implements StatementNode {

    @Override
    public String getTipoNodo() {
        return "CONSULTAR";
    }

    @Override
    public int getLinea() {
        return linea;
    }

    @Override
    public Map<String, Object> toTreeMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nodo", getTipoNodo());
        map.put("identificador", identificador);
        if (atributoOpcional != null) {
            map.put("atributo", atributoOpcional);
        }
        map.put("linea", linea);
        return map;
    }
}
