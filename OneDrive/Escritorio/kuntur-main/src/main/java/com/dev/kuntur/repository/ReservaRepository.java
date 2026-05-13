package com.dev.kuntur.repository;

import com.dev.kuntur.model.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    List<Reserva> findByClienteIdOrderByFechaReservaDesc(Long clienteId);
    List<Reserva> findByProveedorIdOrderByFechaReservaDesc(Long proveedorId);
}
