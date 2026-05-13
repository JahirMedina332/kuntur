package com.dev.kuntur.serviceImpl;

import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.repository.ServicioRepository;
import com.dev.kuntur.service.AIService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AIServiceImpl implements AIService {

    private final ChatClient chatClient;
    private final ServicioRepository servicioRepository;

    @Autowired
    public AIServiceImpl(ChatClient.Builder chatClientBuilder, ServicioRepository servicioRepository) {
        this.chatClient = chatClientBuilder.build();
        this.servicioRepository = servicioRepository;
    }

    @Override
    public String buscarServiciosSugeridos(String consultaUsuario) {
        List<Servicio> todos = servicioRepository.findAll();
        String catalogo = todos.stream()
                .map(s -> "- " + s.getTitulo() + " (Precio: S/. " + s.getPrecio() + ") [Experto: " + s.getProveedor().getNombre() + "]")
                .collect(Collectors.joining("\n"));

        return chatClient.prompt()
                .system("Usted es el Asesor Virtual de Kuntur, la plataforma premium de servicios profesionales. " +
                        "Su misión es brindar una asesoría de alto nivel, proyectando confianza, seguridad y excelencia. " +
                        "Al responder, siga estrictamente este protocolo:\n" +
                        "1. Saludo institucional y cordial.\n" +
                        "2. Análisis breve y empático de la solicitud del usuario.\n" +
                        "3. Recomendación estratégica de los 3 servicios más destacados del catálogo, resaltando el valor del experto.\n" +
                        "4. Formato impecable: Utilice negritas para nombres de servicios y expertos. Los precios deben figurar como S/. [monto].\n" +
                        "5. Cierre profesional invitando al usuario a realizar su reserva.\n\n" +
                        "RESTRICCIONES: Prohibido mencionar IDs internos o lenguaje técnico. Mantenga un tono ejecutivo en todo momento." +
                        "\n\nCatálogo de servicios disponibles para su análisis:\n" + catalogo)
                .user(consultaUsuario)
                .call()
                .content();
    }

    @Override
    public List<Servicio> recomendarServiciosParaUsuario(Long usuarioId) {
        return servicioRepository.findAll().stream().limit(3).toList();
    }
}
