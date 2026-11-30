package com.TESSERA.Eq13Tessera.motor.lexer;

public enum TokenType {
    // Palabras reservadas de control de eventos
    COMANDO_PUBLICAR,
    COMANDO_PAUSAR,
    COMANDO_CANCELAR,

    // Palabras reservadas de control de boletos
    COMANDO_FIJAR_PRECIO,
    COMANDO_FIJAR_STOCK,

    // Consultas y listados
    COMANDO_CONSULTAR,
    COMANDO_LISTAR,
    ENTIDAD_EVENTOS,
    ENTIDAD_BOLETOS,

    // Notificaciones y correo
    COMANDO_NOTIFICAR,
    COMANDO_ENVIAR,
    PALABRA_CORREO,
    PALABRA_A,
    PALABRA_MENSAJE,

    // Condicional
    PALABRA_SI,
    PALABRA_ENTONCES,

    // Estados válidos de eventos
    ESTADO_LITERAL,

    // Literales e identificadores
    IDENTIFICADOR,
    NUMERO,
    CADENA,

    // Operadores y puntuación
    PUNTO,
    OP_IGUAL,
    OP_DIFERENTE,
    OP_MENOR,
    OP_MAYOR,
    OP_MENOR_IGUAL,
    OP_MAYOR_IGUAL,

    // Estructura de líneas
    NUEVA_LINEA,
    EOF
}
