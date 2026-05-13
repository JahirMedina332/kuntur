package com.dev.kuntur.service;

import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.repository.ServicioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BusquedaSemanticaService {

    private static final Logger log = LoggerFactory.getLogger(BusquedaSemanticaService.class);

    private final ServicioRepository servicioRepository;

    public BusquedaSemanticaService(ServicioRepository servicioRepository) {
        this.servicioRepository = servicioRepository;
    }

    private static final int LIMITE_DEFAULT = 12;

    public List<Servicio> buscar(String query) {
        return buscar(query, LIMITE_DEFAULT);
    }

    public List<Servicio> buscar(String query, int limite) {
        log.debug("Usando búsqueda LIKE para: {}", query);
        return servicioRepository.buscarParaRAG(query);
    }
}
