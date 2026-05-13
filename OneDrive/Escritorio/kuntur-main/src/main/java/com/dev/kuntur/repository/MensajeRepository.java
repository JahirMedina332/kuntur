package com.dev.kuntur.repository;

import com.dev.kuntur.model.Mensaje;
import com.dev.kuntur.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MensajeRepository extends JpaRepository<Mensaje, Long> {
    
    @Query("SELECT m FROM Mensaje m WHERE (m.emisor.id = :u1 AND m.receptor.id = :u2) OR (m.emisor.id = :u2 AND m.receptor.id = :u1) ORDER BY m.fechaEnvio ASC")
    List<Mensaje> findConversation(@Param("u1") Long userId1, @Param("u2") Long userId2);

    List<Mensaje> findByReceptorIdAndLeidoFalse(Long receptorId);
    
    @Query(value = "SELECT DISTINCT u.* FROM usuarios u " +
                   "JOIN mensajes m ON (u.id = m.emisor_id OR u.id = m.receptor_id) " +
                   "WHERE (m.emisor_id = :id OR m.receptor_id = :id) AND u.id != :id", 
           nativeQuery = true)
    List<Usuario> findContacts(@Param("id") Long userId);
}
