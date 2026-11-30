package com.TESSERA.Eq13Tessera.motor.repository;

import com.TESSERA.Eq13Tessera.motor.entity.NotificacionSistema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacionSistemaRepository extends JpaRepository<NotificacionSistema, Long> {
    List<NotificacionSistema> findTop20ByUsuarioIdOrderByIdDesc(Long usuarioId);
    List<NotificacionSistema> findTop20ByOrderByIdDesc();
}
