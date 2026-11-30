package com.TESSERA.Eq13Tessera.motor.ir;

import com.TESSERA.Eq13Tessera.motor.ast.*;
import com.TESSERA.Eq13Tessera.motor.semantic.EntityType;
import com.TESSERA.Eq13Tessera.motor.semantic.SemanticAnalyzer;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolEntry;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolTable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fase 3 (Unidad 2 - LyA II): Generador de Código Intermedio (TAC).
 */
public class IrGenerator {

    private int tempCounter = 1;

    public List<IrInstruction> generate(ProgramNode program, SymbolTable symbolTable) {
        tempCounter = 1;
        List<IrInstruction> code = new ArrayList<>();

        for (StatementNode stmt : program.instrucciones()) {
            emitStatement(stmt, symbolTable, code);
        }

        code.add(new IrInstruction(code.size(), OpCode.HALT, null, null, null, null));
        return code;
    }

    private void emitStatement(StatementNode stmt, SymbolTable symbolTable, List<IrInstruction> code) {
        if (stmt instanceof EventActionNode node) {
            String idNormalizado = normalizarId(node.identificador(), symbolTable);
            String estadoDestino = SemanticAnalyzer.mapearEstadoDestino(node.accion());
            code.add(new IrInstruction(code.size(), OpCode.SET_EVENT_STATE, idNormalizado, estadoDestino, null, null));
            return;
        }

        if (stmt instanceof TicketUpdateNode node) {
            String idNormalizado = normalizarId(node.identificador(), symbolTable);
            if ("FIJAR_PRECIO".equals(node.accion())) {
                code.add(new IrInstruction(code.size(), OpCode.SET_TICKET_PRICE, idNormalizado, node.valor().toPlainString(), null, null));
            } else {
                code.add(new IrInstruction(code.size(), OpCode.SET_TICKET_STOCK, idNormalizado, String.valueOf(node.valor().intValue()), null, null));
            }
            return;
        }

        if (stmt instanceof QueryNode node) {
            String idNormalizado = normalizarId(node.identificador(), symbolTable);
            code.add(new IrInstruction(code.size(), OpCode.QUERY_ENTITY, idNormalizado, node.atributoOpcional(), null, null));
            return;
        }

        if (stmt instanceof ListNode node) {
            code.add(new IrInstruction(code.size(), OpCode.LIST_ENTITIES, node.categoria(), null, null, null));
            return;
        }

        if (stmt instanceof NotifyNode node) {
            code.add(new IrInstruction(code.size(), OpCode.NOTIFY, node.mensaje(), null, null, null));
            return;
        }

        if (stmt instanceof SendEmailNode node) {
            code.add(new IrInstruction(code.size(), OpCode.SEND_EMAIL, node.destinatario(), node.mensaje(), null, null));
            return;
        }

        if (stmt instanceof IfNode node) {
            ConditionNode cond = node.condicion();
            SymbolEntry entry = symbolTable.buscar(cond.identificador()).orElseThrow();

            String tVal = nextTemp();
            if (entry.tipo() == EntityType.EVENTO) {
                code.add(new IrInstruction(code.size(), OpCode.GET_EVENT_STATE, tVal, entry.identificador(), null, null));
            } else {
                code.add(new IrInstruction(code.size(), OpCode.GET_TICKET_ATTR, tVal, entry.identificador(), cond.atributoExplicito(), null));
            }

            String tCond = nextTemp();
            code.add(new IrInstruction(code.size(), OpCode.COMPARE, tCond, tVal, cond.operador(), cond.valor()));

            int jumpIndex = code.size();
            code.add(new IrInstruction(jumpIndex, OpCode.JUMP_IF_FALSE, tCond, "-1", null, null));

            emitStatement(node.accion(), symbolTable, code);

            int targetAfterBody = code.size();
            code.set(jumpIndex, code.get(jumpIndex).withJumpTarget(targetAfterBody));
        }
    }

    private String normalizarId(String id, SymbolTable symbolTable) {
        return symbolTable.buscar(id).map(SymbolEntry::identificador).orElse(id.toLowerCase());
    }

    private String nextTemp() {
        return "t" + (tempCounter++);
    }
}
