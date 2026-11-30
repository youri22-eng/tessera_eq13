package com.TESSERA.Eq13Tessera.motor.ast;

import java.util.Map;

public interface AstNode {
    String getTipoNodo();
    int getLinea();
    Map<String, Object> toTreeMap();
}
