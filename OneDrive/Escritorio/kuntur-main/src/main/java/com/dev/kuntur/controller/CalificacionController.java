package com.dev.kuntur.controller;

import com.dev.kuntur.model.Calificacion;
import com.dev.kuntur.service.CalificacionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/calificaciones")
@CrossOrigin(origins = "*")
public class CalificacionController {

    private final CalificacionService calificacionService;

    @Autowired
    public CalificacionController(CalificacionService calificacionService) {
        this.calificacionService = calificacionService;
    }

    @GetMapping
    public ResponseEntity<List<Calificacion>> getAll() {
        return ResponseEntity.ok(calificacionService.obtenerTodas());
    }

    @GetMapping("/servicio/{servicioId}")
    public ResponseEntity<List<Calificacion>> getByServicio(@PathVariable Long servicioId) {
        return ResponseEntity.ok(calificacionService.obtenerPorServicio(servicioId));
    }

    @GetMapping("/cliente/{clienteId}")
    public ResponseEntity<List<Calificacion>> getByCliente(@PathVariable Long clienteId) {
        return ResponseEntity.ok(calificacionService.obtenerPorCliente(clienteId));
    }

    @GetMapping("/proveedor/{proveedorId}")
    public ResponseEntity<List<Calificacion>> getByProveedor(@PathVariable Long proveedorId) {
        return ResponseEntity.ok(calificacionService.obtenerPorProveedor(proveedorId));
    }

    @GetMapping("/promedio/{servicioId}")
    public ResponseEntity<Double> getPromedioPorServicio(@PathVariable Long servicioId) {
        return ResponseEntity.ok(calificacionService.obtenerPromedioPorServicio(servicioId));
    }

    @PostMapping
    public ResponseEntity<Calificacion> create(@RequestBody Calificacion calificacion) {
        return ResponseEntity.ok(calificacionService.crear(calificacion));
    }
}
