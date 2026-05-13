package com.dev.kuntur.serviceImpl;

import com.dev.kuntur.DTO.ServicioDTO;
import com.dev.kuntur.exception.ResourceNotFoundException;
import com.dev.kuntur.mapper.ServicioMapper;
import com.dev.kuntur.model.Categoria;
import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.model.Usuario;
import com.dev.kuntur.repository.CategoriaRepository;
import com.dev.kuntur.repository.ServicioRepository;
import com.dev.kuntur.repository.UsuarioRepository;
import com.dev.kuntur.service.ServicioService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@lombok.RequiredArgsConstructor
public class ServicioServiceImpl implements ServicioService {

    private final ServicioRepository servicioRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicioMapper servicioMapper;
    private final com.dev.kuntur.service.EmbeddingService embeddingService;
    private final com.dev.kuntur.service.BusquedaSemanticaService busquedaSemanticaService;

    @Override
    @Transactional(readOnly = true)
    public List<Servicio> obtenerTodos() {
        return servicioRepository.findAllWithRelations();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Servicio> obtenerPorId(Long id) {
        return Optional.ofNullable(servicioRepository.findByIdWithRelations(id)
                .orElseThrow(() -> new ResourceNotFoundException("Servicio no encontrado con id: " + id)));
    }

    @Override
    @Transactional
    public Servicio crear(ServicioDTO dto) {
        Servicio servicio = servicioMapper.toEntity(dto);
        servicio.setFechaCreacion(LocalDateTime.now());

        if (dto.getCategoria() != null && dto.getCategoria().getId() != null) {
            Categoria categoria = categoriaRepository.findById(dto.getCategoria().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
            servicio.setCategoria(categoria);
        }

        // Obtener el usuario autenticado para asignarlo como proveedor
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario proveedor = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado"));
        servicio.setProveedor(proveedor);

        Servicio saved = servicioRepository.save(servicio);
        return saved;
    }

    @Override
    @Transactional
    public Optional<Servicio> actualizar(Long id, ServicioDTO dto) {
        return Optional.of(servicioRepository.findById(id).map(existing -> {
            existing.setTitulo(dto.getTitulo());
            existing.setDescripcion(dto.getDescripcion());
            existing.setPrecio(dto.getPrecio());

            if (dto.getCategoria() != null && dto.getCategoria().getId() != null) {
                Categoria categoria = categoriaRepository.findById(dto.getCategoria().getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
                existing.setCategoria(categoria);
            }

            return servicioRepository.save(existing);
        }).orElseThrow(() -> new ResourceNotFoundException("Servicio no encontrado para actualizar con id: " + id)));
    }

    @Override
    @Transactional
    public boolean eliminar(Long id) {
        if (!servicioRepository.existsById(id)) {
            throw new ResourceNotFoundException("No se puede eliminar: Servicio no encontrado con id: " + id);
        }
        servicioRepository.deleteById(id);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Servicio> obtenerPorCategoria(String categoriaNombre) {
        return servicioRepository.findByNombreCategoria(categoriaNombre);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Servicio> buscarSemantico(String query) {
        return busquedaSemanticaService.buscar(query);
    }
}
