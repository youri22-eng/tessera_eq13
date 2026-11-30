package com.TESSERA.Eq13Tessera.motor.lexer;

import com.TESSERA.Eq13Tessera.motor.exception.LexicalException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fase 1a: Analizador Léxico (Tokenizador) de TesseraScript.
 * Convierte el texto plano ingresado en consola en una secuencia formal de tokens,
 * detectando caracteres inválidos o literales mal formados.
 */
public class Lexer {

    private static final Map<String, TokenType> PALABRAS_RESERVADAS = Map.ofEntries(
            Map.entry("PUBLICAR", TokenType.COMANDO_PUBLICAR),
            Map.entry("PAUSAR", TokenType.COMANDO_PAUSAR),
            Map.entry("CANCELAR", TokenType.COMANDO_CANCELAR),
            Map.entry("FIJAR_PRECIO", TokenType.COMANDO_FIJAR_PRECIO),
            Map.entry("FIJAR_STOCK", TokenType.COMANDO_FIJAR_STOCK),
            Map.entry("CONSULTAR", TokenType.COMANDO_CONSULTAR),
            Map.entry("LISTAR", TokenType.COMANDO_LISTAR),
            Map.entry("EVENTOS", TokenType.ENTIDAD_EVENTOS),
            Map.entry("BOLETOS", TokenType.ENTIDAD_BOLETOS),
            Map.entry("NOTIFICAR", TokenType.COMANDO_NOTIFICAR),
            Map.entry("ENVIAR", TokenType.COMANDO_ENVIAR),
            Map.entry("CORREO", TokenType.PALABRA_CORREO),
            Map.entry("A", TokenType.PALABRA_A),
            Map.entry("MENSAJE", TokenType.PALABRA_MENSAJE),
            Map.entry("SI", TokenType.PALABRA_SI),
            Map.entry("ENTONCES", TokenType.PALABRA_ENTONCES)
    );

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            "PROGRAMADO",
            "PAUSADO",
            "AGOTADO",
            "CANCELADO"
    );

    public List<Token> tokenize(String entrada) {
        if (entrada == null) {
            return List.of(new Token(TokenType.EOF, "", 1, 1));
        }

        List<Token> tokens = new ArrayList<>();
        int length = entrada.length();
        int i = 0;
        int linea = 1;
        int columna = 1;

        while (i < length) {
            char c = entrada.charAt(i);

            if (c == ' ' || c == '\t' || c == '\r') {
                i++;
                columna++;
                continue;
            }

            if (c == '\n') {
                tokens.add(new Token(TokenType.NUEVA_LINEA, "\n", linea, columna));
                i++;
                linea++;
                columna = 1;
                continue;
            }

            // Comentarios de línea: # ... o // ...
            if (c == '#' || (c == '/' && i + 1 < length && entrada.charAt(i + 1) == '/')) {
                while (i < length && entrada.charAt(i) != '\n') {
                    i++;
                    columna++;
                }
                continue;
            }

            // Cadenas de texto
            if (c == '"' || c == '\'') {
                char delimitador = c;
                int inicioLinea = linea;
                int inicioColumna = columna;
                i++;
                columna++;
                StringBuilder sb = new StringBuilder();
                boolean cerrada = false;

                while (i < length) {
                    char actual = entrada.charAt(i);
                    if (actual == '\n') {
                        break;
                    }
                    if (actual == '\\' && i + 1 < length) {
                        char siguiente = entrada.charAt(i + 1);
                        if (siguiente == delimitador || siguiente == '\\') {
                            sb.append(siguiente);
                            i += 2;
                            columna += 2;
                            continue;
                        }
                    }
                    if (actual == delimitador) {
                        cerrada = true;
                        i++;
                        columna++;
                        break;
                    }
                    sb.append(actual);
                    i++;
                    columna++;
                }

                if (!cerrada) {
                    throw new LexicalException(
                            "Error léxico: cadena de texto sin cerrar en línea " + inicioLinea + ", columna " + inicioColumna,
                            inicioLinea,
                            inicioColumna
                    );
                }

                tokens.add(new Token(TokenType.CADENA, sb.toString(), inicioLinea, inicioColumna));
                continue;
            }

            // Operadores relacionales
            if (c == '=') {
                if (i + 1 < length && entrada.charAt(i + 1) == '=') {
                    tokens.add(new Token(TokenType.OP_IGUAL, "==", linea, columna));
                    i += 2;
                    columna += 2;
                    continue;
                }
                throw new LexicalException(
                        "Error léxico: operador '=' no reconocido en línea " + linea + ", columna " + columna + ". Usa '=='.",
                        linea,
                        columna
                );
            }

            if (c == '!') {
                if (i + 1 < length && entrada.charAt(i + 1) == '=') {
                    tokens.add(new Token(TokenType.OP_DIFERENTE, "!=", linea, columna));
                    i += 2;
                    columna += 2;
                    continue;
                }
                throw new LexicalException(
                        "Error léxico: carácter '!' no reconocido en línea " + linea + ", columna " + columna + ". Usa '!='.",
                        linea,
                        columna
                );
            }

            if (c == '<') {
                if (i + 1 < length && entrada.charAt(i + 1) == '=') {
                    tokens.add(new Token(TokenType.OP_MENOR_IGUAL, "<=", linea, columna));
                    i += 2;
                    columna += 2;
                } else {
                    tokens.add(new Token(TokenType.OP_MENOR, "<", linea, columna));
                    i++;
                    columna++;
                }
                continue;
            }

            if (c == '>') {
                if (i + 1 < length && entrada.charAt(i + 1) == '=') {
                    tokens.add(new Token(TokenType.OP_MAYOR_IGUAL, ">=", linea, columna));
                    i += 2;
                    columna += 2;
                } else {
                    tokens.add(new Token(TokenType.OP_MAYOR, ">", linea, columna));
                    i++;
                    columna++;
                }
                continue;
            }

            if (c == '.') {
                tokens.add(new Token(TokenType.PUNTO, ".", linea, columna));
                i++;
                columna++;
                continue;
            }

            // Números (enteros o decimales, permite signo negativo para validación semántica)
            if (Character.isDigit(c) || (c == '-' && i + 1 < length && Character.isDigit(entrada.charAt(i + 1)))) {
                int inicioColumna = columna;
                StringBuilder sb = new StringBuilder();
                if (c == '-') {
                    sb.append(c);
                    i++;
                    columna++;
                }
                boolean tienePunto = false;
                while (i < length) {
                    char actual = entrada.charAt(i);
                    if (Character.isDigit(actual)) {
                        sb.append(actual);
                        i++;
                        columna++;
                    } else if (actual == '.' && !tienePunto && i + 1 < length && Character.isDigit(entrada.charAt(i + 1))) {
                        tienePunto = true;
                        sb.append(actual);
                        i++;
                        columna++;
                    } else {
                        break;
                    }
                }
                tokens.add(new Token(TokenType.NUMERO, sb.toString(), linea, inicioColumna));
                continue;
            }

            // Identificadores y palabras reservadas
            if (Character.isLetter(c) || c == '_') {
                int inicioColumna = columna;
                StringBuilder sb = new StringBuilder();
                while (i < length && (Character.isLetterOrDigit(entrada.charAt(i)) || entrada.charAt(i) == '_')) {
                    sb.append(entrada.charAt(i));
                    i++;
                    columna++;
                }
                String lexemaOriginal = sb.toString();
                String mayusculas = lexemaOriginal.toUpperCase();

                if (PALABRAS_RESERVADAS.containsKey(mayusculas)) {
                    tokens.add(new Token(PALABRAS_RESERVADAS.get(mayusculas), mayusculas, linea, inicioColumna));
                } else if (ESTADOS_VALIDOS.contains(mayusculas)) {
                    tokens.add(new Token(TokenType.ESTADO_LITERAL, mayusculas, linea, inicioColumna));
                } else {
                    tokens.add(new Token(TokenType.IDENTIFICADOR, lexemaOriginal, linea, inicioColumna));
                }
                continue;
            }

            throw new LexicalException(
                    "Error léxico: carácter '" + c + "' no reconocido en línea " + linea + ", columna " + columna,
                    linea,
                    columna
            );
        }

        tokens.add(new Token(TokenType.EOF, "", linea, columna));
        return tokens;
    }
}
