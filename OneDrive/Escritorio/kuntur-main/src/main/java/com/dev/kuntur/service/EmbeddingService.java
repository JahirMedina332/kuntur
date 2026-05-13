package com.dev.kuntur.service;

import com.dev.kuntur.model.Servicio;
import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {

    public void generarEmbedding(Servicio servicio) {
        // Embeddings disabled in compatibility mode
    }

    public boolean isReady() {
        return false;
    }
}
