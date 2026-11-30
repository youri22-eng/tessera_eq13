package com.TESSERA.Eq13Tessera.motor.ast;

import java.util.LinkedHashMap;
import java.util.Map;

public record SendEmailNode(
        String destinatario,
        String mensaje,
        int linea
) implements StatementNode {

    @Override
    public String getTipoNodo() {
        return "ENVIAR_CORREO";
    }

    @Override
    public int getLinea() {
        return linea;
    }

    @Override
    public Map<String, Object> toTreeMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nodo", getTipoNodo());
        map.put("destinatario", destinatario);
        map.put("mensaje", mensaje);
        map.put("linea", linea);
        return map;
    }
}
