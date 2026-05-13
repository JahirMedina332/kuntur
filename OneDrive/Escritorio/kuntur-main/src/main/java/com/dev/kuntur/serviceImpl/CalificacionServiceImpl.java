package com.dev.kuntur.serviceImpl;

import com.dev.kuntur.model.Calificacion;
import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.model.Usuario;
import com.dev.kuntur.repository.CalificacionRepository;
import com.dev.kuntur.repository.ServicioRepository;
import com.dev.kuntur.repository.UsuarioRepository;
import com.dev.kuntur.service.CalificacionService;
import com.dev.kuntur.service.ResumenCalificacionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CalificacionServiceImpl implements CalificacionService {

    private final CalificacionRepository calificacionRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ResumenCalificacionService resumenService;

    public CalificacionServiceImpl(CalificacionRepository calificacionRepository, 
                                  ServicioRepository servicioRepository,
                                  UsuarioRepository usuarioRepository,
                                  ResumenCalificacionService resumenService) {
        this.calificacionRepository = calificacionRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.resumenService = resumenService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Calificacion> obtenerTodas() {
        return calificacionRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Calificacion obtenerPorId(Long id) {
        return calificacionRepository.findById(id).orElse(null);
    }

    @Override
    @Transactional
    public Calificacion crear(Calificacion calificacion) {
        Calificacion saved = calificacionRepository.save(calificacion);

        // 1. Si es calificación de servicio, recalcular promedio del servicio
        if (calificacion.getServicio() != null) {
            Servicio servicio = calificacion.getServicio();
            Double promedioServicio = calificacionRepository.calcularPromedioPorServicio(servicio.getId());
            servicio.setCalificacionPromedio(promedioServicio != null ? promedioServicio : 0.0);
            servicioRepository.save(servicio);
            
            // Invalidar caché del resumen IA
            resumenService.invalidarCache(servicio);
        }

        // 2. Recalcular reputación global del receptor
        Usuario receptor = calificacion.getReceptor();
        Double reputacionGlobal = calificacionRepository.calcularPromedioPorUsuario(receptor.getId());
        receptor.setReputacion(reputacionGlobal != null ? reputacionGlobal : 0.0);
        receptor.setTotalCalificaciones(calificacionRepository.findByReceptorId(receptor.getId()).size());
        usuarioRepository.save(receptor);

        return saved;
    }

    @Override
    @Transactional
    public Calificacion actualizar(Long id, Calificacion calificacion) {
        return calificacionRepository.findById(id).map(existente -> {
            calificacion.setId(id);
            return calificacionRepository.save(calificacion);
        }).orElse(null);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        calificacionRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Calificacion> obtenerPorServicio(Long servicioId) {
        return calificacionRepository.findByServicioId(servicioId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Calificacion> obtenerPorCliente(Long clienteId) {
        return calificacionRepository.findByAutorId(clienteId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Calificacion> obtenerPorProveedor(Long proveedorId) {
        return calificacionRepository.findByReceptorId(proveedorId);
    }

    @Override
    @Transactional(readOnly = true)
    public Double obtenerPromedioPorServicio(Long servicioId) {
        return calificacionRepository.calcularPromedioPorServicio(servicioId);
    }
}
