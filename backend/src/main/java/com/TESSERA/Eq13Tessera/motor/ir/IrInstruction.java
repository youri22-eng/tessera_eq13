package com.TESSERA.Eq13Tessera.motor.ir;

import java.util.Objects;

public record IrInstruction(
        int index,
        OpCode opCode,
        String arg1,
        String arg2,
        String arg3,
        String arg4
) {
    public IrInstruction withIndex(int newIndex) {
        return new IrInstruction(newIndex, opCode, arg1, arg2, arg3, arg4);
    }

    public IrInstruction withJumpTarget(int newTarget) {
        return new IrInstruction(index, opCode, arg1, String.valueOf(newTarget), arg3, arg4);
    }

    public String toTacString() {
        StringBuilder sb = new StringBuilder();
        sb.append(index).append(": ").append(opCode.name());
        if (arg1 != null) sb.append(" ").append(arg1);
        if (arg2 != null) sb.append(", ").append(arg2);
        if (arg3 != null) sb.append(", ").append(arg3);
        if (arg4 != null) sb.append(", ").append(arg4);
        return sb.toString();
    }

    public boolean mismaOperacionYOperandos(IrInstruction otra) {
        return this.opCode == otra.opCode
                && Objects.equals(this.arg1, otra.arg1)
                && Objects.equals(this.arg2, otra.arg2)
                && Objects.equals(this.arg3, otra.arg3)
                && Objects.equals(this.arg4, otra.arg4);
    }
}
