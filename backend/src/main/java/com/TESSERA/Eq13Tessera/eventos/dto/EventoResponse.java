package com.TESSERA.Eq13Tessera.eventos.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class EventoResponse {
    private Long id;
    private String nombre;
    private String descripcion;
    private Long empresaId;
    private String estado;
    private String flyerPrincipal;
    private String flyerSecundario;
    private String flyerTerciario;
    private List<FechaEventoResponse> fechas;
    private List<BoletoEventoResponse> boletos;
}
