package com.dev.kuntur.serviceImpl;

import com.dev.kuntur.exception.ResourceNotFoundException;
import com.dev.kuntur.model.Mensaje;
import com.dev.kuntur.model.Usuario;
import com.dev.kuntur.repository.MensajeRepository;
import com.dev.kuntur.repository.UsuarioRepository;
import com.dev.kuntur.service.MensajeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class MensajeServiceImpl implements MensajeService {

    private final MensajeRepository mensajeRepository;
    private final UsuarioRepository usuarioRepository;
    private final com.dev.kuntur.service.NotificacionService notificacionService;

    @Autowired
    public MensajeServiceImpl(MensajeRepository mensajeRepository, 
                              UsuarioRepository usuarioRepository,
                              com.dev.kuntur.service.NotificacionService notificacionService) {
        this.mensajeRepository = mensajeRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionService = notificacionService;
    }

    @Override
    @Transactional
    public Mensaje enviarMensaje(Long emisorId, Long receptorId, String contenido) {
        Usuario emisor = usuarioRepository.findById(emisorId)
                .orElseThrow(() -> new ResourceNotFoundException("Emisor no encontrado"));
        Usuario receptor = usuarioRepository.findById(receptorId)
                .orElseThrow(() -> new ResourceNotFoundException("Receptor no encontrado"));

        Mensaje mensaje = new Mensaje();
        mensaje.setEmisor(emisor);
        mensaje.setReceptor(receptor);
        mensaje.setContenido(contenido);
        mensaje.setFechaEnvio(LocalDateTime.now());
        mensaje.setLeido(false);

        Mensaje guardado = mensajeRepository.save(mensaje);

        // Notificar al receptor en tiempo real
        notificacionService.enviarNotificacionPersonalizada(
                receptor.getEmail(),
                "Nuevo mensaje de " + emisor.getNombre(),
                contenido.length() > 50 ? contenido.substring(0, 47) + "..." : contenido,
                "MENSAJE",
                "/mensajes?contactoId=" + emisorId
        );

        return guardado;
    }

    @Override
    @Transactional
    public List<Mensaje> obtenerConversacion(Long userId1, Long userId2) {
        List<Mensaje> conversacion = mensajeRepository.findConversation(userId1, userId2);
        
        // Marcar como leídos los mensajes donde el usuario actual es el receptor
        // Aquí asumimos que userId1 es el que consulta la conversación
        for (Mensaje m : conversacion) {
            if (m.getReceptor().getId().equals(userId1)) {
                m.setLeido(true);
            }
        }
        mensajeRepository.saveAll(conversacion);
        
        return conversacion;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> obtenerContactos(Long userId) {
        return mensajeRepository.findContacts(userId);
    }
}
