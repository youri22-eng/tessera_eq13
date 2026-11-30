package com.TESSERA.Eq13Tessera.motor.semantic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SymbolTable {

    private final Map<String, SymbolEntry> tabla = new LinkedHashMap<>();

    public void registrar(SymbolEntry entry) {
        tabla.put(entry.identificador().toLowerCase(), entry);
    }

    public Optional<SymbolEntry> buscar(String identificador) {
        if (identificador == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(tabla.get(identificador.toLowerCase()));
    }

    public boolean existe(String identificador) {
        return buscar(identificador).isPresent();
    }

    public List<SymbolEntry> obtenerTodos() {
        return new ArrayList<>(tabla.values());
    }

    public List<SymbolEntry> obtenerPorTipo(EntityType tipo) {
        return tabla.values().stream()
                .filter(e -> e.tipo() == tipo)
                .toList();
    }
}
