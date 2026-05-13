package com.dev.kuntur.service;


import com.dev.kuntur.DTO.RegistroRequest;
import com.dev.kuntur.model.Usuario;
import java.util.List;
import java.util.Optional;

public interface UsuarioService {
    List<Usuario> obtenerTodos();
    Usuario obtenerPorId(Long id);
    Usuario crear(Usuario usuario);
    Usuario actualizar(Long id, Usuario usuario);
    void eliminar(Long id);
    
    Optional<Usuario> buscarPorEmail(String email);
    Usuario registrar(RegistroRequest request);
}
