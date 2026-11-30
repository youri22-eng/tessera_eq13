package com.TESSERA.Eq13Tessera.motor.optimizer;

import com.TESSERA.Eq13Tessera.motor.ir.IrInstruction;
import com.TESSERA.Eq13Tessera.motor.ir.OpCode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fase 4 (Unidad 3 - LyA II): Optimizador de Código Intermedio.
 * Implementa:
 * 1) Eliminación de instrucciones redundantes consecutivas (idempotencia).
 * 2) Eliminación de asignaciones sobrescritas sin lectura ni efecto observable intermedio.
 */
public class IrOptimizer {

    public OptimizationReport optimize(List<IrInstruction> irOriginal) {
        List<String> logOptimizaciones = new ArrayList<>();
        List<IrInstruction> paso1 = eliminarRedundantes(irOriginal, logOptimizaciones);
        List<IrInstruction> paso2 = eliminarAsignacionesSobrescritas(paso1, logOptimizaciones);

        int eliminadas = irOriginal.size() - paso2.size();
        return new OptimizationReport(
                List.copyOf(irOriginal),
                List.copyOf(paso2),
                List.copyOf(logOptimizaciones),
                eliminadas
        );
    }

    private List<IrInstruction> eliminarRedundantes(List<IrInstruction> instrucciones, List<String> log) {
        Set<Integer> destinosSalto = recolectarDestinosSalto(instrucciones);
        boolean[] eliminar = new boolean[instrucciones.size()];

        for (int i = 1; i < instrucciones.size(); i++) {
            IrInstruction prev = instrucciones.get(i - 1);
            IrInstruction curr = instrucciones.get(i);

            if (destinosSalto.contains(i)) {
                continue;
            }

            if (esEscrituraIdempotente(prev.opCode()) && prev.mismaOperacionYOperandos(curr)) {
                eliminar[i] = true;
                log.add("[Opt 1 - Redundancia] Se eliminó '" + curr.toTacString()
                        + "' por ser duplicado idempotente consecutivo de '" + prev.toTacString() + "'.");
            }
        }

        return compactarYReindexar(instrucciones, eliminar);
    }

    private List<IrInstruction> eliminarAsignacionesSobrescritas(List<IrInstruction> instrucciones, List<String> log) {
        Set<Integer> destinosSalto = recolectarDestinosSalto(instrucciones);
        boolean[] eliminar = new boolean[instrucciones.size()];
        Map<String, Integer> ultimaEscrituraPorClave = new HashMap<>();

        for (int i = 0; i < instrucciones.size(); i++) {
            if (destinosSalto.contains(i)) {
                ultimaEscrituraPorClave.clear();
            }

            IrInstruction inst = instrucciones.get(i);
            OpCode op = inst.opCode();

            if (esEscrituraIdempotente(op)) {
                String clave = op.name() + ":" + inst.arg1();
                if (ultimaEscrituraPorClave.containsKey(clave)) {
                    int indiceSobrescrito = ultimaEscrituraPorClave.get(clave);
                    IrInstruction anterior = instrucciones.get(indiceSobrescrito);
                    eliminar[indiceSobrescrito] = true;
                    log.add("[Opt 2 - Asignación sobrescrita] Se eliminó '" + anterior.toTacString()
                            + "' porque es sobrescrita por '" + inst.toTacString()
                            + "' sin lecturas ni efectos observables intermedios.");
                }
                ultimaEscrituraPorClave.put(clave, i);
            } else if (op == OpCode.GET_EVENT_STATE || op == OpCode.GET_TICKET_ATTR || op == OpCode.QUERY_ENTITY) {
                String entidadLeida = (op == OpCode.QUERY_ENTITY) ? inst.arg1() : inst.arg2();
                if (entidadLeida != null) {
                    String sufijo = ":" + entidadLeida;
                    ultimaEscrituraPorClave.keySet().removeIf(k -> k.endsWith(sufijo));
                }
            } else if (op == OpCode.LIST_ENTITIES || op == OpCode.JUMP_IF_FALSE
                    || op == OpCode.NOTIFY || op == OpCode.SEND_EMAIL || op == OpCode.HALT) {
                ultimaEscrituraPorClave.clear();
            }
        }

        return compactarYReindexar(instrucciones, eliminar);
    }

    private boolean esEscrituraIdempotente(OpCode op) {
        return op == OpCode.SET_EVENT_STATE
                || op == OpCode.SET_TICKET_PRICE
                || op == OpCode.SET_TICKET_STOCK;
    }

    private Set<Integer> recolectarDestinosSalto(List<IrInstruction> instrucciones) {
        Set<Integer> destinos = new HashSet<>();
        for (IrInstruction inst : instrucciones) {
            if (inst.opCode() == OpCode.JUMP_IF_FALSE && inst.arg2() != null) {
                destinos.add(Integer.parseInt(inst.arg2()));
            }
        }
        return destinos;
    }

    private List<IrInstruction> compactarYReindexar(List<IrInstruction> original, boolean[] eliminar) {
        int n = original.size();
        int[] nuevoIndicePorViejo = new int[n + 1];
        int contador = 0;

        for (int i = 0; i < n; i++) {
            nuevoIndicePorViejo[i] = contador;
            if (!eliminar[i]) {
                contador++;
            }
        }
        nuevoIndicePorViejo[n] = contador;

        List<IrInstruction> resultado = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (eliminar[i]) {
                continue;
            }
            IrInstruction inst = original.get(i).withIndex(resultado.size());
            if (inst.opCode() == OpCode.JUMP_IF_FALSE && inst.arg2() != null) {
                int viejoDestino = Integer.parseInt(inst.arg2());
                int nuevoDestino = (viejoDestino >= 0 && viejoDestino <= n)
                        ? nuevoIndicePorViejo[viejoDestino]
                        : resultado.size();
                inst = inst.withJumpTarget(nuevoDestino);
            }
            resultado.add(inst);
        }
        return resultado;
    }
}
