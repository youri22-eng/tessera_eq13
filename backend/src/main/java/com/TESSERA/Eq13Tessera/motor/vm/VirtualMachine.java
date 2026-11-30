package com.TESSERA.Eq13Tessera.motor.vm;

import com.TESSERA.Eq13Tessera.motor.exception.ExecutionException;
import com.TESSERA.Eq13Tessera.motor.ir.IrInstruction;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolEntry;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolTable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fase 5 (Unidad 4 - LyA II): Máquina Virtual (Motor de Ejecución).
 */
public class VirtualMachine {

    private static final int MAX_STEPS = 10_000;

    public VmResult execute(List<IrInstruction> instrucciones, SymbolTable symbolTable, VmExecutionContext context) {
        Map<String, Object> registros = new HashMap<>();
        List<String> trazas = new ArrayList<>();
        List<Map<String, Object>> resultados = new ArrayList<>();
        List<String> notificaciones = new ArrayList<>();

        int pc = 0;
        int pasos = 0;

        while (pc >= 0 && pc < instrucciones.size()) {
            if (++pasos > MAX_STEPS) {
                throw new ExecutionException("Límite máximo de instrucciones ejecutadas excedido.");
            }

            IrInstruction inst = instrucciones.get(pc);

            switch (inst.opCode()) {
                case GET_EVENT_STATE -> {
                    SymbolEntry entry = resolverSimbolo(inst.arg2(), symbolTable);
                    String estado = context.obtenerEstadoEvento(entry.entidadId());
                    registros.put(inst.arg1(), estado);
                    trazas.add("[PC=" + pc + "] GET_EVENT_STATE " + inst.arg1() + " <- " + entry.identificador() + " (" + estado + ")");
                    pc++;
                }
                case SET_EVENT_STATE -> {
                    SymbolEntry entry = resolverSimbolo(inst.arg1(), symbolTable);
                    String nuevoEstado = inst.arg2();
                    context.actualizarEstadoEvento(entry.entidadId(), nuevoEstado);
                    trazas.add("[PC=" + pc + "] SET_EVENT_STATE " + entry.identificador() + " -> " + nuevoEstado);

                    Map<String, Object> res = new LinkedHashMap<>();
                    res.put("operacion", "ACTUALIZAR_ESTADO_EVENTO");
                    res.put("identificador", entry.identificador());
                    res.put("nombre", entry.descripcion());
                    res.put("nuevoEstado", nuevoEstado);
                    res.put("mensaje", "Evento '" + entry.descripcion() + "' (" + entry.identificador() + ") actualizado a " + nuevoEstado + ".");
                    resultados.add(res);
                    pc++;
                }
                case GET_TICKET_ATTR -> {
                    SymbolEntry entry = resolverSimbolo(inst.arg2(), symbolTable);
                    String attr = inst.arg3();
                    Object valor = "precio".equals(attr)
                            ? context.obtenerPrecioBoleto(entry.entidadId())
                            : BigDecimal.valueOf(context.obtenerStockBoleto(entry.entidadId()));
                    registros.put(inst.arg1(), valor);
                    trazas.add("[PC=" + pc + "] GET_TICKET_ATTR " + inst.arg1() + " <- " + entry.identificador() + "." + attr + " (" + valor + ")");
                    pc++;
                }
                case SET_TICKET_PRICE -> {
                    SymbolEntry entry = resolverSimbolo(inst.arg1(), symbolTable);
                    BigDecimal nuevoPrecio = new BigDecimal(inst.arg2());
                    context.actualizarPrecioBoleto(entry.entidadId(), nuevoPrecio);
                    trazas.add("[PC=" + pc + "] SET_TICKET_PRICE " + entry.identificador() + " -> $" + nuevoPrecio);

                    Map<String, Object> res = new LinkedHashMap<>();
                    res.put("operacion", "ACTUALIZAR_PRECIO_BOLETO");
                    res.put("identificador", entry.identificador());
                    res.put("nuevoPrecio", nuevoPrecio);
                    res.put("mensaje", "Boleto " + entry.identificador() + " actualizado con precio $" + nuevoPrecio + ".");
                    resultados.add(res);
                    pc++;
                }
                case SET_TICKET_STOCK -> {
                    SymbolEntry entry = resolverSimbolo(inst.arg1(), symbolTable);
                    Integer nuevoStock = Integer.parseInt(inst.arg2());
                    context.actualizarStockBoleto(entry.entidadId(), nuevoStock);
                    trazas.add("[PC=" + pc + "] SET_TICKET_STOCK " + entry.identificador() + " -> " + nuevoStock);

                    Map<String, Object> res = new LinkedHashMap<>();
                    res.put("operacion", "ACTUALIZAR_STOCK_BOLETO");
                    res.put("identificador", entry.identificador());
                    res.put("nuevoStock", nuevoStock);
                    res.put("mensaje", "Boleto " + entry.identificador() + " actualizado con stock disponible = " + nuevoStock + ".");
                    resultados.add(res);
                    pc++;
                }
                case COMPARE -> {
                    Object izquierdo = registros.get(inst.arg2());
                    String operador = inst.arg3();
                    String derecho = inst.arg4();
                    boolean resultado = evaluarComparacion(izquierdo, operador, derecho);
                    registros.put(inst.arg1(), resultado);
                    trazas.add("[PC=" + pc + "] COMPARE " + inst.arg1() + " <- (" + izquierdo + " " + operador + " " + derecho + ") = " + resultado);
                    pc++;
                }
                case JUMP_IF_FALSE -> {
                    boolean cond = Boolean.TRUE.equals(registros.get(inst.arg1()));
                    int target = Integer.parseInt(inst.arg2());
                    if (!cond) {
                        trazas.add("[PC=" + pc + "] JUMP_IF_FALSE " + inst.arg1() + " es FALSE -> salto a PC=" + target);
                        pc = target;
                    } else {
                        trazas.add("[PC=" + pc + "] JUMP_IF_FALSE " + inst.arg1() + " es TRUE -> continúa en PC=" + (pc + 1));
                        pc++;
                    }
                }
                case QUERY_ENTITY -> {
                    SymbolEntry entry = resolverSimbolo(inst.arg1(), symbolTable);
                    Map<String, Object> consulta = context.consultarEntidad(entry, inst.arg2());
                    trazas.add("[PC=" + pc + "] QUERY_ENTITY " + entry.identificador());
                    resultados.add(consulta);
                    pc++;
                }
                case LIST_ENTITIES -> {
                    List<Map<String, Object>> lista = context.listarEntidades(inst.arg1());
                    trazas.add("[PC=" + pc + "] LIST_ENTITIES " + inst.arg1() + " (" + lista.size() + " registros)");

                    Map<String, Object> res = new LinkedHashMap<>();
                    res.put("operacion", "LISTAR_" + inst.arg1());
                    res.put("total", lista.size());
                    res.put("elementos", lista);
                    res.put("mensaje", "Se listaron " + lista.size() + " registros de " + inst.arg1() + ".");
                    resultados.add(res);
                    pc++;
                }
                case NOTIFY -> {
                    String mensaje = inst.arg1();
                    context.registrarNotificacion(mensaje);
                    notificaciones.add(mensaje);
                    trazas.add("[PC=" + pc + "] NOTIFY \"" + mensaje + "\"");

                    Map<String, Object> res = new LinkedHashMap<>();
                    res.put("operacion", "NOTIFICAR");
                    res.put("mensaje", "Notificación registrada: " + mensaje);
                    resultados.add(res);
                    pc++;
                }
                case SEND_EMAIL -> {
                    String destinatario = inst.arg1();
                    String mensaje = inst.arg2();
                    String detalleEnvio = context.enviarCorreo(destinatario, mensaje);
                    trazas.add("[PC=" + pc + "] SEND_EMAIL -> " + destinatario + " (" + detalleEnvio + ")");

                    Map<String, Object> res = new LinkedHashMap<>();
                    res.put("operacion", "ENVIAR_CORREO");
                    res.put("destinatario", destinatario);
                    res.put("mensaje", detalleEnvio);
                    resultados.add(res);
                    pc++;
                }
                case HALT -> {
                    trazas.add("[PC=" + pc + "] HALT (Fin de ejecución)");
                    return new VmResult(trazas, resultados, notificaciones, pasos);
                }
            }
        }

        return new VmResult(trazas, resultados, notificaciones, pasos);
    }

    private SymbolEntry resolverSimbolo(String identificador, SymbolTable symbolTable) {
        return symbolTable.buscar(identificador)
                .orElseThrow(() -> new ExecutionException("Símbolo no encontrado en tiempo de ejecución: " + identificador));
    }

    private boolean evaluarComparacion(Object izquierdo, String operador, String derecho) {
        if (izquierdo instanceof Number || izquierdo instanceof BigDecimal) {
            BigDecimal leftNum = (izquierdo instanceof BigDecimal bd)
                    ? bd
                    : new BigDecimal(izquierdo.toString());
            BigDecimal rightNum = new BigDecimal(derecho);
            int cmp = leftNum.compareTo(rightNum);
            return switch (operador) {
                case "==" -> cmp == 0;
                case "!=" -> cmp != 0;
                case "<" -> cmp < 0;
                case ">" -> cmp > 0;
                case "<=" -> cmp <= 0;
                case ">=" -> cmp >= 0;
                default -> throw new ExecutionException("Operador numérico no soportado: " + operador);
            };
        }

        String leftStr = izquierdo == null ? "" : izquierdo.toString().toUpperCase();
        String rightStr = derecho == null ? "" : derecho.toUpperCase();
        return switch (operador) {
            case "==" -> leftStr.equals(rightStr);
            case "!=" -> !leftStr.equals(rightStr);
            default -> throw new ExecutionException("Operador de estado no soportado: " + operador);
        };
    }
}
