package com.TESSERA.Eq13Tessera.motor.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MotorMailService {

    private static final Logger log = LoggerFactory.getLogger(MotorMailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${mail.remitente:no-reply@tessera.com}")
    private String remitente;

    public MotorMailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    public String enviarCorreoComando(String destinatario, String mensaje) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            log.warn("[MOTOR SMTP SIMULADO] JavaMailSender no configurado. Correo a {}: {}", destinatario, mensaje);
            return "Correo simulado a " + destinatario + " (configura spring.mail.host para SMTP/Mailpit).";
        }

        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(remitente);
            mail.setTo(destinatario);
            mail.setSubject("Notificación TesseraScript - Tessera");
            mail.setText(mensaje);
            sender.send(mail);
            log.info("[MOTOR SMTP] Correo enviado a {} vía SMTP", destinatario);
            return "Correo enviado correctamente vía SMTP a " + destinatario + ".";
        } catch (Exception e) {
            log.error("[MOTOR SMTP] Error al conectar con servidor SMTP para {}: {}", destinatario, e.getMessage());
            return "No se pudo conectar al servidor SMTP (" + e.getMessage()
                    + "). Verifica que Mailpit esté ejecutándose en el puerto configurado.";
        }
    }
}
