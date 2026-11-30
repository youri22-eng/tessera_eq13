package com.TESSERA.Eq13Tessera.motor.controller;

import com.TESSERA.Eq13Tessera.auth.entity.Usuario;
import com.TESSERA.Eq13Tessera.motor.dto.EjecutarComandoRequest;
import com.TESSERA.Eq13Tessera.motor.dto.EjecutarComandoResponse;
import com.TESSERA.Eq13Tessera.motor.entity.HistorialComando;
import com.TESSERA.Eq13Tessera.motor.entity.NotificacionSistema;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolEntry;
import com.TESSERA.Eq13Tessera.motor.service.MotorService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/motor")
public class MotorController {

    private final MotorService motorService;

    public MotorController(MotorService motorService) {
        this.motorService = motorService;
    }

    @PostMapping("/ejecutar")
    public ResponseEntity<EjecutarComandoResponse> ejecutar(
            @Valid @RequestBody EjecutarComandoRequest request,
            Authentication authentication
    ) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(motorService.ejecutarScript(request.getScript(), usuario));
    }

    @GetMapping("/simbolos")
    public ResponseEntity<List<SymbolEntry>> obtenerSimbolos(Authentication authentication) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(motorService.obtenerTablaSimbolos(usuario));
    }

    @GetMapping("/historial")
    public ResponseEntity<List<HistorialComando>> obtenerHistorial(Authentication authentication) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(motorService.obtenerHistorial(usuario));
    }

    @GetMapping("/notificaciones")
    public ResponseEntity<List<NotificacionSistema>> obtenerNotificaciones(Authentication authentication) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        return ResponseEntity.ok(motorService.obtenerNotificaciones(usuario));
    }
}
