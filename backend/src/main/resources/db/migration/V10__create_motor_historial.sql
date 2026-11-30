-- V10: Tablas de soporte para el Motor de Comandos TesseraScript (Lenguajes y Autómatas II)

CREATE TABLE historial_comandos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    script TEXT NOT NULL,
    exito BOOLEAN NOT NULL,
    fase_error VARCHAR(30) NULL,
    resumen TEXT NULL,
    instrucciones_originales INT NOT NULL DEFAULT 0,
    instrucciones_optimizadas INT NOT NULL DEFAULT 0,
    creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_historial_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE notificacion_sistema (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    mensaje VARCHAR(500) NOT NULL,
    creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notificacion_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_historial_usuario ON historial_comandos(usuario_id);
CREATE INDEX idx_notificacion_usuario ON notificacion_sistema(usuario_id);
