package com.TESSERA.Eq13Tessera.motor.ast;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ProgramNode(List<StatementNode> instrucciones) implements AstNode {

    @Override
    public String getTipoNodo() {
        return "PROGRAMA";
    }

    @Override
    public int getLinea() {
        return instrucciones.isEmpty() ? 1 : instrucciones.get(0).getLinea();
    }

    @Override
    public Map<String, Object> toTreeMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nodo", getTipoNodo());
        map.put("totalInstrucciones", instrucciones.size());
        map.put("instrucciones", instrucciones.stream().map(AstNode::toTreeMap).toList());
        return map;
    }
}
