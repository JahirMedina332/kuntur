package com.dev.kuntur.serviceImpl;

import com.dev.kuntur.exception.ResourceNotFoundException;
import com.dev.kuntur.model.Reserva;
import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.model.Usuario;
import com.dev.kuntur.repository.ReservaRepository;
import com.dev.kuntur.repository.ServicioRepository;
import com.dev.kuntur.repository.UsuarioRepository;
import com.dev.kuntur.service.ReservaService;
import com.dev.kuntur.service.NotificacionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReservaServiceImpl implements ReservaService {

    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicioRepository servicioRepository;
    private final NotificacionService notificacionService;

    @Autowired
    public ReservaServiceImpl(ReservaRepository reservaRepository,
                              UsuarioRepository usuarioRepository,
                              ServicioRepository servicioRepository,
                              NotificacionService notificacionService) {
        this.reservaRepository = reservaRepository;
        this.usuarioRepository = usuarioRepository;
        this.servicioRepository = servicioRepository;
        this.notificacionService = notificacionService;
    }

    @Override
    @Transactional
    public Reserva crearReserva(Long clienteId, Long servicioId, String fechaServicioStr, String notas) {
        Usuario cliente = usuarioRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));

        Servicio servicio = servicioRepository.findById(servicioId)
                .orElseThrow(() -> new ResourceNotFoundException("Servicio no encontrado"));

        Reserva reserva = new Reserva();
        reserva.setCliente(cliente);
        reserva.setServicio(servicio);
        reserva.setProveedor(servicio.getProveedor());
        reserva.setFechaReserva(LocalDateTime.now());

        // Parsear fecha - maneja formatos ISO-8601 como yyyy-MM-ddTHH:mm
        try {
            reserva.setFechaServicio(LocalDateTime.parse(fechaServicioStr));
        } catch (Exception e) {
            // Fallback para otros formatos comunes si es necesario
            reserva.setFechaServicio(LocalDateTime.now().plusDays(1)); 
        }

        reserva.setEstado(Reserva.EstadoReserva.PENDIENTE);
        reserva.setNotas(notas);

        Reserva guardada = reservaRepository.save(reserva);

        // Notificar al proveedor en tiempo real
        notificacionService.enviarNotificacionPersonalizada(
                reserva.getProveedor().getEmail(),
                "Nueva Reserva Recibida",
                "El cliente " + cliente.getNombre() + " ha solicitado el servicio: " + servicio.getTitulo(),
                "RESERVA",
                "/reservas"
        );

        return guardada;
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Optional<Reserva> obtenerPorId(Long id) {
        return reservaRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reserva> obtenerPorCliente(Long clienteId) {
        return reservaRepository.findByClienteIdOrderByFechaReservaDesc(clienteId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reserva> obtenerPorProveedor(Long proveedorId) {
        return reservaRepository.findByProveedorIdOrderByFechaReservaDesc(proveedorId);
    }

    @Override
    @Transactional
    public Reserva cambiarEstado(Long reservaId, Reserva.EstadoReserva nuevoEstado) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada"));
        reserva.setEstado(nuevoEstado);
        Reserva guardada = reservaRepository.save(reserva);

        // Notificar al cliente sobre el cambio de estado
        notificacionService.enviarNotificacionPersonalizada(
                reserva.getCliente().getEmail(),
                "Actualización de Reserva",
                "Tu reserva de " + reserva.getServicio().getTitulo() + " ahora está " + nuevoEstado,
                "RESERVA",
                "/reservas"
        );

        return guardada;
    }
}
