package com.TESSERA.Eq13Tessera.motor.vm;

import com.TESSERA.Eq13Tessera.motor.semantic.SymbolEntry;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface VmExecutionContext {

    String obtenerEstadoEvento(Long eventoId);

    void actualizarEstadoEvento(Long eventoId, String nuevoEstado);

    BigDecimal obtenerPrecioBoleto(Long boletoId);

    Integer obtenerStockBoleto(Long boletoId);

    void actualizarPrecioBoleto(Long boletoId, BigDecimal nuevoPrecio);

    void actualizarStockBoleto(Long boletoId, Integer nuevoStock);

    Map<String, Object> consultarEntidad(SymbolEntry entry, String atributoOpcional);

    List<Map<String, Object>> listarEntidades(String categoria);

    void registrarNotificacion(String mensaje);

    String enviarCorreo(String destinatario, String mensaje);
}
