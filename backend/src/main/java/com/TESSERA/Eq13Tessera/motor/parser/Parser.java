package com.TESSERA.Eq13Tessera.motor.parser;

import com.TESSERA.Eq13Tessera.motor.ast.*;
import com.TESSERA.Eq13Tessera.motor.exception.SyntaxException;
import com.TESSERA.Eq13Tessera.motor.lexer.Token;
import com.TESSERA.Eq13Tessera.motor.lexer.TokenType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Fase 1b: Analizador Sintáctico Descendente Recursivo de TesseraScript.
 * Verifica la correspondencia de la secuencia de tokens con la gramática EBNF
 * y construye el Árbol Sintáctico Abstracto (AST).
 */
public class Parser {

    private final List<Token> tokens;
    private int pos = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public ProgramNode parse() {
        List<StatementNode> instrucciones = new ArrayList<>();
        saltarNuevasLineas();

        while (!esFin()) {
            StatementNode stmt = parseInstruccion();
            instrucciones.add(stmt);

            if (!esFin()) {
                if (peek().tipo() == TokenType.NUEVA_LINEA) {
                    saltarNuevasLineas();
                } else {
                    Token inesperado = peek();
                    throw new SyntaxException(
                            "Error sintáctico en línea " + inesperado.linea() + ": token inesperado '" + inesperado.lexema()
                                    + "'. Cada instrucción debe ir en su propia línea.",
                            inesperado.linea(),
                            inesperado.columna()
                    );
                }
            }
        }

        if (instrucciones.isEmpty()) {
            throw new SyntaxException("Error sintáctico: no se ingresó ninguna instrucción válida.", 1, 1);
        }

        return new ProgramNode(instrucciones);
    }

    private StatementNode parseInstruccion() {
        Token actual = peek();
        if (actual.tipo() == TokenType.PALABRA_SI) {
            return parseCondicional();
        }
        return parseInstruccionSimple();
    }

    private StatementNode parseInstruccionSimple() {
        Token actual = peek();
        return switch (actual.tipo()) {
            case COMANDO_PUBLICAR, COMANDO_PAUSAR, COMANDO_CANCELAR -> parseAccionEvento();
            case COMANDO_FIJAR_PRECIO, COMANDO_FIJAR_STOCK -> parseActualizarBoleto();
            case COMANDO_CONSULTAR -> parseConsultar();
            case COMANDO_LISTAR -> parseListar();
            case COMANDO_NOTIFICAR -> parseNotificar();
            case COMANDO_ENVIAR -> parseEnviarCorreo();
            default -> throw new SyntaxException(
                    "Error sintáctico en línea " + actual.linea() + ": se esperaba un comando válido, pero se encontró '" + actual.lexema() + "'.",
                    actual.linea(),
                    actual.columna()
            );
        };
    }

    private EventActionNode parseAccionEvento() {
        Token comando = avanzar();
        Token id = consumir(
                TokenType.IDENTIFICADOR,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba un identificador después de " + comando.lexema() + " (ej. evento1)."
        );
        return new EventActionNode(comando.lexema(), id.lexema(), comando.linea());
    }

    private TicketUpdateNode parseActualizarBoleto() {
        Token comando = avanzar();
        Token id = consumir(
                TokenType.IDENTIFICADOR,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba un identificador de boleto después de " + comando.lexema() + " (ej. boleto1)."
        );
        consumir(
                TokenType.PALABRA_A,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba la palabra reservada 'A' después de '" + id.lexema() + "'."
        );
        Token numero = consumir(
                TokenType.NUMERO,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba un valor numérico después de 'A'."
        );
        return new TicketUpdateNode(
                comando.lexema(),
                id.lexema(),
                new BigDecimal(numero.lexema()),
                numero.lexema(),
                comando.linea()
        );
    }

    private QueryNode parseConsultar() {
        Token comando = avanzar();
        Token id = consumir(
                TokenType.IDENTIFICADOR,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba un identificador después de CONSULTAR."
        );
        String atributo = null;
        if (coincide(TokenType.PUNTO)) {
            Token attrToken = consumir(
                    TokenType.IDENTIFICADOR,
                    "Error sintáctico en línea " + comando.linea() + ": se esperaba un nombre de atributo después de '.' (ej. estado, precio o stock)."
            );
            atributo = attrToken.lexema().toLowerCase();
        }
        return new QueryNode(id.lexema(), atributo, comando.linea());
    }

    private ListNode parseListar() {
        Token comando = avanzar();
        Token siguiente = peek();
        if (siguiente.tipo() == TokenType.ENTIDAD_EVENTOS || siguiente.tipo() == TokenType.ENTIDAD_BOLETOS) {
            avanzar();
            return new ListNode(siguiente.lexema(), comando.linea());
        }
        throw new SyntaxException(
                "Error sintáctico en línea " + comando.linea() + ": después de LISTAR se esperaba 'EVENTOS' o 'BOLETOS'.",
                siguiente.linea(),
                siguiente.columna()
        );
    }

    private NotifyNode parseNotificar() {
        Token comando = avanzar();
        Token mensaje = consumir(
                TokenType.CADENA,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba un mensaje entre comillas después de NOTIFICAR."
        );
        return new NotifyNode(mensaje.lexema(), comando.linea());
    }

    private SendEmailNode parseEnviarCorreo() {
        Token comando = avanzar();
        consumir(
                TokenType.PALABRA_CORREO,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba la palabra 'CORREO' después de ENVIAR."
        );
        consumir(
                TokenType.PALABRA_A,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba la palabra 'A' después de ENVIAR CORREO."
        );
        Token destinatario = consumir(
                TokenType.CADENA,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba el correo destinatario entre comillas."
        );
        consumir(
                TokenType.PALABRA_MENSAJE,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba la palabra 'MENSAJE' después del destinatario."
        );
        Token mensaje = consumir(
                TokenType.CADENA,
                "Error sintáctico en línea " + comando.linea() + ": se esperaba el texto del mensaje entre comillas."
        );
        return new SendEmailNode(destinatario.lexema(), mensaje.lexema(), comando.linea());
    }

    private IfNode parseCondicional() {
        Token siToken = avanzar();
        ConditionNode condicion = parseCondicion(siToken.linea());
        consumir(
                TokenType.PALABRA_ENTONCES,
                "Error sintáctico en línea " + siToken.linea() + ": se esperaba la palabra reservada 'ENTONCES' después de la condición."
        );
        StatementNode accion = parseInstruccionSimple();
        return new IfNode(condicion, accion, siToken.linea());
    }

    private ConditionNode parseCondicion(int lineaSi) {
        Token id = consumir(
                TokenType.IDENTIFICADOR,
                "Error sintáctico en línea " + lineaSi + ": se esperaba un identificador en la condición después de SI."
        );
        String atributoExplicito = null;
        if (coincide(TokenType.PUNTO)) {
            Token attrToken = consumir(
                    TokenType.IDENTIFICADOR,
                    "Error sintáctico en línea " + lineaSi + ": se esperaba un atributo después de '.' (ej. estado, stock, precio)."
            );
            atributoExplicito = attrToken.lexema().toLowerCase();
        }

        Token op = peek();
        if (!esOperadorRelacional(op.tipo())) {
            throw new SyntaxException(
                    "Error sintáctico en línea " + op.linea() + ": se esperaba un operador relacional (==, !=, <, >, <=, >=).",
                    op.linea(),
                    op.columna()
            );
        }
        avanzar();

        Token valor = peek();
        String tipoValor;
        if (valor.tipo() == TokenType.ESTADO_LITERAL) {
            tipoValor = "ESTADO";
            avanzar();
        } else if (valor.tipo() == TokenType.NUMERO) {
            tipoValor = "NUMERO";
            avanzar();
        } else if (valor.tipo() == TokenType.CADENA) {
            tipoValor = "CADENA";
            avanzar();
        } else {
            throw new SyntaxException(
                    "Error sintáctico en línea " + valor.linea() + ": se esperaba un valor de comparación válido (estado, número o cadena).",
                    valor.linea(),
                    valor.columna()
            );
        }

        return new ConditionNode(id.lexema(), atributoExplicito, op.lexema(), tipoValor, valor.lexema(), lineaSi);
    }

    private boolean esOperadorRelacional(TokenType tipo) {
        return tipo == TokenType.OP_IGUAL
                || tipo == TokenType.OP_DIFERENTE
                || tipo == TokenType.OP_MENOR
                || tipo == TokenType.OP_MAYOR
                || tipo == TokenType.OP_MENOR_IGUAL
                || tipo == TokenType.OP_MAYOR_IGUAL;
    }

    private void saltarNuevasLineas() {
        while (!esFin() && peek().tipo() == TokenType.NUEVA_LINEA) {
            avanzar();
        }
    }

    private boolean coincide(TokenType tipo) {
        if (peek().tipo() == tipo) {
            avanzar();
            return true;
        }
        return false;
    }

    private Token consumir(TokenType esperado, String mensajeError) {
        Token actual = peek();
        if (actual.tipo() == esperado) {
            return avanzar();
        }
        throw new SyntaxException(mensajeError, actual.linea(), actual.columna());
    }

    private Token avanzar() {
        Token actual = tokens.get(pos);
        if (pos < tokens.size() - 1) {
            pos++;
        }
        return actual;
    }

    private Token peek() {
        return tokens.get(pos);
    }

    private boolean esFin() {
        return peek().tipo() == TokenType.EOF;
    }
}
