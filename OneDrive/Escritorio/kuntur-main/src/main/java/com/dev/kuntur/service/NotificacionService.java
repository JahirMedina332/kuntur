package com.dev.kuntur.service;

import com.dev.kuntur.model.Notificacion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificacionService {

    private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    public NotificacionService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void enviarNotificacionPersonalizada(String emailUsuario, String titulo, String mensaje, String tipo, String url) {
        Notificacion noti = Notificacion.builder()
                .titulo(titulo)
                .mensaje(mensaje)
                .tipo(tipo)
                .url(url)
                .build();
        
        // Enviamos al canal privado del usuario
        messagingTemplate.convertAndSendToUser(emailUsuario, "/queue/notificaciones", noti);
    }
}
