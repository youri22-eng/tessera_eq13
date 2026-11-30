package com.TESSERA.Eq13Tessera.motor.optimizer;

import com.TESSERA.Eq13Tessera.motor.ir.IrInstruction;

import java.util.List;

public record OptimizationReport(
        List<IrInstruction> irOriginal,
        List<IrInstruction> irOptimizado,
        List<String> optimizacionesAplicadas,
        int instruccionesEliminadas
) {
}
