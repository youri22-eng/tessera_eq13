package com.TESSERA.Eq13Tessera.motor.ast;

import java.util.LinkedHashMap;
import java.util.Map;

public record ConditionNode(
        String identificador,
        String atributoExplicito,
        String operador,
        String tipoValor,
        String valor,
        int linea
) implements AstNode {

    @Override
    public String getTipoNodo() {
        return "CONDICION";
    }

    @Override
    public int getLinea() {
        return linea;
    }

    @Override
    public Map<String, Object> toTreeMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nodo", getTipoNodo());
        map.put("operador", operador);
        Map<String, Object> izq = new LinkedHashMap<>();
        izq.put("identificador", identificador);
        izq.put("atributo", atributoExplicito != null ? atributoExplicito : "estado");
        map.put("izquierda", izq);
        Map<String, Object> der = new LinkedHashMap<>();
        der.put("tipo", tipoValor);
        der.put("valor", valor);
        map.put("derecha", der);
        map.put("linea", linea);
        return map;
    }
}
