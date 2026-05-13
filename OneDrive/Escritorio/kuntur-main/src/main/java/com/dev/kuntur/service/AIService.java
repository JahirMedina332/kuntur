package com.dev.kuntur.service;

import com.dev.kuntur.model.Servicio;
import java.util.List;

public interface AIService {
    String buscarServiciosSugeridos(String consultaUsuario);
    List<Servicio> recomendarServiciosParaUsuario(Long usuarioId);
}
