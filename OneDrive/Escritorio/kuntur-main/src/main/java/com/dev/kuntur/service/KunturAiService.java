package com.dev.kuntur.service;

import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.repository.ServicioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class KunturAiService {

    private final ChatClient chatClient;
    private final ServicioRepository servicioRepository;

    private static final String SYSTEM_TEMPLATE = """
            Eres el asistente de Kuntur, un marketplace de servicios profesionales en Ecuador.
            Responde siempre en español. Tono amigable y profesional. Máximo 3 párrafos.

            SERVICIOS DISPONIBLES EN ESTE MOMENTO:
            %s

            REGLAS OBLIGATORIAS:
            - Solo recomienda servicios de la lista de arriba.
            - Si ningún servicio coincide con la consulta, dilo claramente y menciona qué categorías sí están disponibles.
            - Nunca inventes precios, horarios ni datos que no estén en la lista.
            - Cuando recomiendes un servicio, menciona el nombre del proveedor y el precio.
            - No respondas preguntas que no estén relacionadas con los servicios de la plataforma.
            """;

    /**
     * Punto de entrada principal del asistente.
     * Construye el contexto desde la DB y llama al LLM.
     */
    public String chat(String userMessage) {
        String contexto = buildContexto(userMessage);
        return chatClient.prompt()
                .system(SYSTEM_TEMPLATE.formatted(contexto))
                .user(userMessage)
                .call()
                .content();
    }

    /**
     * Construye el bloque de contexto a partir de servicios reales de la DB.
     * Si la búsqueda no retorna resultados, carga el top general.
     */
    private String buildContexto(String query) {
        List<Servicio> servicios = servicioRepository.buscarParaRAG(query);
        if (servicios.isEmpty()) {
            servicios = servicioRepository.findTopServicios();
        }
        if (servicios.isEmpty()) {
            return "No hay servicios registrados en la plataforma todavía.";
        }
        return servicios.stream()
                .map(s -> "- %s | Proveedor: %s | Precio: $%.2f | Categoría: %s | Rating: %.1f/5%s"
                        .formatted(
                                s.getTitulo(),
                                s.getProveedor().getNombre(),
                                s.getPrecio(),
                                s.getCategoria().getNombre(),
                                s.getCalificacionPromedio(),
                                s.getDescripcion() != null
                                        ? " | " + s.getDescripcion().substring(0, Math.min(80, s.getDescripcion().length()))
                                        : ""
                        ))
                .collect(Collectors.joining("\n"));
    }
}
