package com.dev.kuntur.service;

import com.dev.kuntur.model.Mensaje;
import com.dev.kuntur.model.Usuario;
import java.util.List;

public interface MensajeService {
    Mensaje enviarMensaje(Long emisorId, Long receptorId, String contenido);
    List<Mensaje> obtenerConversacion(Long userId1, Long userId2);
    List<Usuario> obtenerContactos(Long userId);
}
