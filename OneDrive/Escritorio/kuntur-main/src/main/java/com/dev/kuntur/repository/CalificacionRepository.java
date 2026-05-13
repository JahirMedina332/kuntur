package com.dev.kuntur.repository;

import com.dev.kuntur.model.Calificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {

    // Calificaciones de un servicio específico
    List<Calificacion> findByServicioId(Long servicioId);

    // Calificaciones hechas por un autor
    List<Calificacion> findByAutorId(Long autorId);

    // Calificaciones recibidas por un receptor
    List<Calificacion> findByReceptorId(Long receptorId);

    // Promedio de calificaciones de un servicio
    @Query("SELECT AVG(c.puntuacion) FROM Calificacion c WHERE c.servicio.id = :servicioId")
    Double calcularPromedioPorServicio(@Param("servicioId") Long servicioId);

    // Promedio de calificaciones de un usuario (reputación)
    @Query("SELECT AVG(c.puntuacion) FROM Calificacion c WHERE c.receptor.id = :usuarioId")
    Double calcularPromedioPorUsuario(@Param("usuarioId") Long usuarioId);

    List<Calificacion> findByServicioOrderByFechaCalificacionDesc(com.dev.kuntur.model.Servicio servicio);

    // Verificar si un autor ya calificó a un receptor por una reserva específica
    boolean existsByAutorIdAndReceptorIdAndReservaId(Long autorId, Long receptorId, Long reservaId);
}
