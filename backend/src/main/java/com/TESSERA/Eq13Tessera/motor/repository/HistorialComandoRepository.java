package com.TESSERA.Eq13Tessera.motor.repository;

import com.TESSERA.Eq13Tessera.motor.entity.HistorialComando;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialComandoRepository extends JpaRepository<HistorialComando, Long> {
    List<HistorialComando> findTop20ByUsuarioIdOrderByIdDesc(Long usuarioId);
    List<HistorialComando> findTop20ByOrderByIdDesc();
}
