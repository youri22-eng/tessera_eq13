package com.TESSERA.Eq13Tessera.motor.semantic;

import com.TESSERA.Eq13Tessera.motor.ast.*;
import com.TESSERA.Eq13Tessera.motor.exception.SemanticException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Fase 2 (Unidad 1 - LyA II): Analizador Semántico.
 */
public class SemanticAnalyzer {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public SemanticResult analyze(ProgramNode program, SymbolTable symbolTable) {
        List<SemanticAction> acciones = new ArrayList<>();
        List<String> validaciones = new ArrayList<>();

        for (StatementNode stmt : program.instrucciones()) {
            validarInstruccion(stmt, symbolTable, acciones, validaciones);
        }

        return new SemanticResult(acciones, validaciones);
    }

    private void validarInstruccion(
            StatementNode stmt,
            SymbolTable symbolTable,
            List<SemanticAction> acciones,
            List<String> validaciones
    ) {
        if (stmt instanceof EventActionNode node) {
            SymbolEntry entry = obtenerOBotar(node.identificador(), node.linea(), symbolTable);
            verificarOperacionPermitida(entry, node.accion(), node.linea());

            Map<String, Object> detalles = new LinkedHashMap<>();
            detalles.put("tipoEntidad", entry.tipo().name());
            detalles.put("entidadId", entry.entidadId());
            detalles.put("estadoDestino", mapearEstadoDestino(node.accion()));

            acciones.add(new SemanticAction("CONTROL_EVENTO", node.accion(), entry.identificador(), detalles, node.linea()));
            validaciones.add("Línea " + node.linea() + ": " + entry.identificador() + " (EVENTO) admite " + node.accion() + ".");
            return;
        }

        if (stmt instanceof TicketUpdateNode node) {
            SymbolEntry entry = obtenerOBotar(node.identificador(), node.linea(), symbolTable);
            verificarOperacionPermitida(entry, node.accion(), node.linea());

            if (node.valor().compareTo(BigDecimal.ZERO) < 0) {
                throw new SemanticException(
                        "Error semántico en línea " + node.linea() + ": el valor para " + node.accion()
                                + " no puede ser negativo (" + node.valor() + ").",
                        node.linea()
                );
            }

            if ("FIJAR_STOCK".equals(node.accion()) && node.valor().stripTrailingZeros().scale() > 0) {
                throw new SemanticException(
                        "Error semántico en línea " + node.linea() + ": FIJAR_STOCK requiere un número entero, se recibió " + node.valorTexto() + ".",
                        node.linea()
                );
            }

            Map<String, Object> detalles = new LinkedHashMap<>();
            detalles.put("tipoEntidad", entry.tipo().name());
            detalles.put("entidadId", entry.entidadId());
            detalles.put("valor", node.valor());

            acciones.add(new SemanticAction("CONTROL_BOLETO", node.accion(), entry.identificador(), detalles, node.linea()));
            validaciones.add("Línea " + node.linea() + ": " + entry.identificador() + " (BOLETO) admite " + node.accion() + " = " + node.valor() + ".");
            return;
        }

        if (stmt instanceof QueryNode node) {
            SymbolEntry entry = obtenerOBotar(node.identificador(), node.linea(), symbolTable);
            if (node.atributoOpcional() != null) {
                validarAtributo(entry, node.atributoOpcional(), node.linea());
            }

            Map<String, Object> detalles = new LinkedHashMap<>();
            detalles.put("tipoEntidad", entry.tipo().name());
            detalles.put("entidadId", entry.entidadId());
            if (node.atributoOpcional() != null) {
                detalles.put("atributo", node.atributoOpcional());
            }

            acciones.add(new SemanticAction("CONSULTA_ENTIDAD", "CONSULTAR", entry.identificador(), detalles, node.linea()));
            validaciones.add("Línea " + node.linea() + ": consulta válida sobre " + entry.identificador() + " (" + entry.tipo() + ").");
            return;
        }

        if (stmt instanceof ListNode node) {
            Map<String, Object> detalles = Map.of("categoria", node.categoria());
            acciones.add(new SemanticAction("LISTADO_CATALOGO", "LISTAR", node.categoria(), detalles, node.linea()));
            validaciones.add("Línea " + node.linea() + ": listado de catálogo " + node.categoria() + " validado.");
            return;
        }

        if (stmt instanceof NotifyNode node) {
            if (node.mensaje() == null || node.mensaje().isBlank()) {
                throw new SemanticException(
                        "Error semántico en línea " + node.linea() + ": el mensaje de NOTIFICAR no puede estar vacío.",
                        node.linea()
                );
            }
            acciones.add(new SemanticAction("NOTIFICACION", "NOTIFICAR", "sistema", Map.of("mensaje", node.mensaje()), node.linea()));
            validaciones.add("Línea " + node.linea() + ": notificación interna válida.");
            return;
        }

        if (stmt instanceof SendEmailNode node) {
            if (node.destinatario() == null || !EMAIL_PATTERN.matcher(node.destinatario()).matches()) {
                throw new SemanticException(
                        "Error semántico en línea " + node.linea() + ": estructura de correo inválida ('" + node.destinatario() + "').",
                        node.linea()
                );
            }
            if (node.mensaje() == null || node.mensaje().isBlank()) {
                throw new SemanticException(
                        "Error semántico en línea " + node.linea() + ": el cuerpo del correo no puede estar vacío.",
                        node.linea()
                );
            }
            Map<String, Object> detalles = new LinkedHashMap<>();
            detalles.put("destinatario", node.destinatario());
            detalles.put("mensaje", node.mensaje());
            acciones.add(new SemanticAction("SERVICIO_CORREO", "ENVIAR_CORREO", node.destinatario(), detalles, node.linea()));
            validaciones.add("Línea " + node.linea() + ": correo destinatario '" + node.destinatario() + "' con estructura válida.");
            return;
        }

        if (stmt instanceof IfNode node) {
            validarCondicion(node.condicion(), symbolTable, validaciones);

            Map<String, Object> detalles = new LinkedHashMap<>();
            detalles.put("condicion", node.condicion().toTreeMap());
            detalles.put("accionCondicional", node.accion().getTipoNodo());
            acciones.add(new SemanticAction("EVALUACION_CONDICIONAL", "SI_ENTONCES", node.condicion().identificador(), detalles, node.linea()));

            validarInstruccion(node.accion(), symbolTable, acciones, validaciones);
        }
    }

    private void validarCondicion(ConditionNode cond, SymbolTable symbolTable, List<String> validaciones) {
        SymbolEntry entry = obtenerOBotar(cond.identificador(), cond.linea(), symbolTable);

        String atributoEfectivo;
        if (cond.atributoExplicito() != null) {
            atributoEfectivo = cond.atributoExplicito();
            validarAtributo(entry, atributoEfectivo, cond.linea());
        } else {
            if (entry.tipo() == EntityType.EVENTO) {
                atributoEfectivo = "estado";
            } else {
                throw new SemanticException(
                        "Error semántico en línea " + cond.linea() + ": para comparar un BOLETO debes indicar el atributo '"
                                + entry.identificador() + ".stock' o '" + entry.identificador() + ".precio'.",
                        cond.linea()
                );
            }
        }

        if ("estado".equals(atributoEfectivo)) {
            if (!"==".equals(cond.operador()) && !"!=".equals(cond.operador())) {
                throw new SemanticException(
                        "Error semántico en línea " + cond.linea() + ": el atributo 'estado' solo admite operadores '==' o '!=', no '" + cond.operador() + "'.",
                        cond.linea()
                );
            }
            if (!"ESTADO".equals(cond.tipoValor())) {
                throw new SemanticException(
                        "Error semántico en línea " + cond.linea() + ": incompatibilidad de tipos. El atributo 'estado' debe compararse con un estado válido (PROGRAMADO, PAUSADO, AGOTADO, CANCELADO).",
                        cond.linea()
                );
            }
        } else {
            if (!"NUMERO".equals(cond.tipoValor())) {
                throw new SemanticException(
                        "Error semántico en línea " + cond.linea() + ": incompatibilidad de tipos. El atributo numérico '"
                                + atributoEfectivo + "' solo puede compararse contra un número, no contra '" + cond.valor() + "'.",
                        cond.linea()
                );
            }
        }

        validaciones.add("Línea " + cond.linea() + ": condición semánticamente válida ("
                + entry.identificador() + "." + atributoEfectivo + " " + cond.operador() + " " + cond.valor() + ").");
    }

    private SymbolEntry obtenerOBotar(String identificador, int linea, SymbolTable symbolTable) {
        return symbolTable.buscar(identificador)
                .orElseThrow(() -> new SemanticException(
                        "Error semántico en línea " + linea + ": el identificador '" + identificador
                                + "' no existe en la tabla de símbolos (o no pertenece a tu catálogo).",
                        linea
                ));
    }

    private void verificarOperacionPermitida(SymbolEntry entry, String operacion, int linea) {
        if (!entry.operacionesPermitidas().contains(operacion)) {
            throw new SemanticException(
                    "Error semántico en línea " + linea + ": operación incompatible. '" + entry.identificador()
                            + "' es de tipo " + entry.tipo() + " y no admite '" + operacion
                            + "'. Operaciones válidas: " + entry.operacionesPermitidas() + ".",
                    linea
            );
        }
    }

    private void validarAtributo(SymbolEntry entry, String atributo, int linea) {
        if (entry.tipo() == EntityType.EVENTO && !"estado".equals(atributo)) {
            throw new SemanticException(
                    "Error semántico en línea " + linea + ": el evento '" + entry.identificador()
                            + "' solo admite el atributo 'estado', no '" + atributo + "'.",
                    linea
            );
        }
        if (entry.tipo() == EntityType.BOLETO && !"stock".equals(atributo) && !"precio".equals(atributo)) {
            throw new SemanticException(
                    "Error semántico en línea " + linea + ": el boleto '" + entry.identificador()
                            + "' solo admite los atributos 'stock' o 'precio', no '" + atributo + "'.",
                    linea
            );
        }
    }

    public static String mapearEstadoDestino(String accion) {
        return switch (accion) {
            case "PUBLICAR" -> "PROGRAMADO";
            case "PAUSAR" -> "PAUSADO";
            case "CANCELAR" -> "CANCELADO";
            default -> throw new IllegalArgumentException("Acción de evento no soportada: " + accion);
        };
    }
}
