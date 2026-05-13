package com.dev.kuntur.service;

import com.dev.kuntur.model.Reserva;
import java.util.List;

public interface ReservaService {
    Reserva crearReserva(Long clienteId, Long servicioId, String fechaServicio, String notas);
    List<Reserva> obtenerPorCliente(Long clienteId);
    List<Reserva> obtenerPorProveedor(Long proveedorId);
    Reserva cambiarEstado(Long reservaId, Reserva.EstadoReserva nuevoEstado);
    java.util.Optional<Reserva> obtenerPorId(Long id);
}
