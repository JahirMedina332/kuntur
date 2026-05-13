package com.dev.kuntur.controller;

import com.dev.kuntur.service.KunturAiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

    private final KunturAiService kunturAiService;

    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> body) {
        String mensaje = body.getOrDefault("mensaje", "").trim();
        if (mensaje.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "El mensaje no puede estar vacío"));
        }
        String respuesta = kunturAiService.chat(mensaje);
        return ResponseEntity.ok(Map.of("respuesta", respuesta));
    }
}
