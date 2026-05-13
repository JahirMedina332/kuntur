package com.dev.kuntur.service;

import com.dev.kuntur.DTO.ServicioDTO;
import com.dev.kuntur.model.Servicio;

import java.util.List;
import java.util.Optional;

public interface ServicioService {
    List<Servicio> obtenerTodos();
    Optional<Servicio> obtenerPorId(Long id);
    Servicio crear(ServicioDTO servicioDTO);
    Optional<Servicio> actualizar(Long id, ServicioDTO servicioDTO);
    boolean eliminar(Long id);
    List<Servicio> obtenerPorCategoria(String categoriaNombre);
    List<Servicio> buscarSemantico(String query);
}
