package com.dev.kuntur.service;

import com.dev.kuntur.model.Calificacion;
import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.repository.CalificacionRepository;
import com.dev.kuntur.repository.ServicioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ResumenCalificacionService {

    private static final Logger log = LoggerFactory.getLogger(ResumenCalificacionService.class);

    private final ChatClient chatClient;
    private final CalificacionRepository calificacionRepository;
    private final ServicioRepository servicioRepository;

    public ResumenCalificacionService(ChatClient chatClient, 
                                     CalificacionRepository calificacionRepository, 
                                     ServicioRepository servicioRepository) {
        this.chatClient = chatClient;
        this.calificacionRepository = calificacionRepository;
        this.servicioRepository = servicioRepository;
    }

    /** Número mínimo de reseñas para generar resumen */
    private static final int MIN_CALIFICACIONES = 3;

    /** Horas que se mantiene válido el resumen en caché */
    private static final int HORAS_CACHE = 24;

    @Transactional
    public String obtenerResumen(Servicio servicio) {
        if (!debeRegenerarResumen(servicio)) {
            return servicio.getResumenCalificaciones();
        }
        String nuevoResumen = generarResumen(servicio);
        if (nuevoResumen != null) {
            servicio.setResumenCalificaciones(nuevoResumen);
            servicio.setResumenActualizadoEn(LocalDateTime.now());
            servicioRepository.save(servicio);
        }
        return nuevoResumen;
    }

    public void invalidarCache(Servicio servicio) {
        servicio.setResumenActualizadoEn(null);
        servicioRepository.save(servicio);
        log.debug("Caché de resumen invalidado para servicio id={}", servicio.getId());
    }

    private boolean debeRegenerarResumen(Servicio s) {
        if (s.getResumenCalificaciones() == null) return true;
        if (s.getResumenActualizadoEn() == null) return true;
        return s.getResumenActualizadoEn().isBefore(LocalDateTime.now().minusHours(HORAS_CACHE));
    }

    private String generarResumen(Servicio servicio) {
        List<Calificacion> calificaciones =
                calificacionRepository.findByServicioOrderByFechaCalificacionDesc(servicio);

        if (calificaciones.size() < MIN_CALIFICACIONES) {
            log.debug("Servicio id={} tiene menos de {} reseñas, no se genera resumen",
                    servicio.getId(), MIN_CALIFICACIONES);
            return null;
        }

        String reseñasTexto = calificaciones.stream()
                .filter(c -> c.getComentario() != null && !c.getComentario().isBlank())
                .map(c -> "- [%d estrellas] %s".formatted(c.getPuntuacion(), c.getComentario()))
                .collect(Collectors.joining("\n"));

        if (reseñasTexto.isBlank()) {
            return null;
        }

        String prompt = """
                Analiza las siguientes %d reseñas del servicio "%s" y escribe un resumen de exactamente 2 oraciones.
                Primera oración: menciona los aspectos positivos más recurrentes.
                Segunda oración: menciona aspectos a mejorar si los hay, o condiciones especiales del servicio.
                Tono neutral y objetivo. Solo el resumen, sin introducción ni cierre.

                Reseñas:
                %s
                """.formatted(calificaciones.size(), servicio.getTitulo(), reseñasTexto);

        try {
            return chatClient.prompt().user(prompt).call().content();
        } catch (Exception e) {
            log.error("Error generando resumen para servicio id={}: {}", servicio.getId(), e.getMessage());
            return null;
        }
    }
}
