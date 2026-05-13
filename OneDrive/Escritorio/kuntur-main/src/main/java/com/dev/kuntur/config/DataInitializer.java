package com.dev.kuntur.config;

import com.dev.kuntur.model.Categoria;
import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.model.Usuario;
import com.dev.kuntur.repository.CategoriaRepository;
import com.dev.kuntur.repository.ServicioRepository;
import com.dev.kuntur.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ServicioRepository servicioRepository;
    private final com.dev.kuntur.repository.CalificacionRepository calificacionRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UsuarioRepository usuarioRepository,
                           CategoriaRepository categoriaRepository,
                           ServicioRepository servicioRepository,
                           com.dev.kuntur.repository.CalificacionRepository calificacionRepository,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.servicioRepository = servicioRepository;
        this.calificacionRepository = calificacionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        // 1. Asegurar Categorías
        ensureCategoria("Carpintería", "Muebles y trabajos en madera");
        ensureCategoria("Pintura", "Pintado de interiores y exteriores");
        ensureCategoria("Albañilería", "Construcción y remodelaciones");
        ensureCategoria("Plomería", "Servicios de fontanería");
        ensureCategoria("Electricidad", "Instalaciones eléctricas");
        ensureCategoria("Limpieza", "Servicios de limpieza general");

        // 2. Asegurar que haya suficientes proveedores y servicios
        System.out.println("Verificando catálogo de servicios...");
        
        // Obtener Categorías
        Categoria plomeria = categoriaRepository.findByNombre("Plomería").orElse(null);
        Categoria electricidad = categoriaRepository.findByNombre("Electricidad").orElse(null);
        Categoria limpieza = categoriaRepository.findByNombre("Limpieza").orElse(null);
        Categoria carpinteria = categoriaRepository.findByNombre("Carpintería").orElse(null);
        Categoria pintura = categoriaRepository.findByNombre("Pintura").orElse(null);

        // Proveedores
        Usuario prov3 = createProvider("Carlos Muebles", "carlos.muebles@email.com", "Carpintero artesanal con acabados finos.");
        Usuario prov4 = createProvider("Elena Pinturas", "elena.pintora@email.com", "Especialista en decoración y murales.");
        Usuario prov5 = createProvider("Roberto Tubos", "roberto.plomero@email.com", "Soluciones hidráulicas industriales y domésticas.");

        // Servicios
        Servicio s1 = saveService("Armado de Closets a medida", "Diseño y montaje de armarios empotrados.", 450.0, carpinteria, prov3);
        Servicio s5 = saveService("Detección de Filtraciones con Geófono", "Uso de tecnología para hallar fugas sin romper paredes.", 150.0, plomeria, prov5);
        
        // Asegurar otros servicios básicos
        saveService("Reparación de Sillas y Mesas", "Restauración de muebles antiguos de madera.", 60.0, carpinteria, prov3);
        saveService("Pintado de Fachadas", "Pintura exterior resistente al clima con garantía.", 350.0, pintura, prov4);
        saveService("Mantenimiento de Interiores", "Pintado de paredes y techos, incluye empastado.", 200.0, pintura, prov4);
        saveService("Limpieza de Tanques de Agua", "Desinfección y limpieza profunda de cisternas.", 120.0, plomeria, prov5);
        saveService("Revisión de Tableros Eléctricos", "Mantenimiento preventivo para evitar cortocircuitos.", 70.0, electricidad, prov4);

        // 3. Crear Clientes para reseñas
        Usuario cli1 = createCustomer("Juan Pérez", "juan.cliente@email.com");
        Usuario cli2 = createCustomer("Maria Garcia", "maria.cliente@email.com");
        Usuario cli3 = createCustomer("Luis Rodriguez", "luis.cliente@email.com");

        // 4. Asegurar Reseñas (F2 requiere al menos 3 reseñas para generar resumen)
        if (calificacionRepository.count() == 0) {
            System.out.println("Creando reseñas iniciales para probar IA...");
            
            createReview(s5, cli1, 5, "Excelente trabajo, muy profesional y rápido. Encontró la fuga de inmediato.");
            createReview(s5, cli2, 4, "Buen servicio, aunque tardó un poco más de lo esperado en llegar.");
            createReview(s5, cli3, 5, "Muy amable Roberto, usó equipo moderno y no rompió nada.");

            createReview(s1, cli1, 5, "Mi closet quedó espectacular, acabados de primera.");
            createReview(s1, cli2, 5, "Carlos es un maestro, muy detallista con la madera.");
            createReview(s1, cli3, 4, "Hermoso trabajo, el precio vale la calidad.");

            System.out.println("¡Reseñas creadas con éxito!");
        }
    }

    private Usuario createCustomer(String nombre, String email) {
        return usuarioRepository.findByEmail(email).orElseGet(() -> {
            Usuario u = new Usuario();
            u.setNombre(nombre);
            u.setEmail(email);
            u.setPassword(passwordEncoder.encode("cliente123"));
            u.setRol(Usuario.Rol.CLIENTE);
            u.setFechaRegistro(LocalDateTime.now());
            return usuarioRepository.save(u);
        });
    }

    private void createReview(Servicio s, Usuario c, int puntos, String comentario) {
        com.dev.kuntur.model.Calificacion cal = new com.dev.kuntur.model.Calificacion();
        cal.setServicio(s);
        cal.setAutor(c);
        cal.setReceptor(s.getProveedor());
        cal.setPuntuacion(puntos);
        cal.setComentario(comentario);
        cal.setFechaCalificacion(LocalDateTime.now());
        calificacionRepository.save(cal);
        
        // Actualizar promedio del servicio
        Double promedio = calificacionRepository.calcularPromedioPorServicio(s.getId());
        s.setCalificacionPromedio(promedio != null ? promedio : 0.0);
        servicioRepository.save(s);
    }

    private Servicio saveService(String titulo, String desc, Double precio, Categoria cat, Usuario prov) {
        return servicioRepository.findByTitulo(titulo).orElseGet(() -> {
            Servicio s = new Servicio();
            s.setTitulo(titulo);
            s.setDescripcion(desc);
            s.setPrecio(precio);
            s.setCategoria(cat);
            s.setProveedor(prov);
            s.setFechaCreacion(LocalDateTime.now());
            return servicioRepository.save(s);
        });
    }

    private void ensureCategoria(String nombre, String descripcion) {
        if (categoriaRepository.findByNombre(nombre).isEmpty()) {
            Categoria cat = new Categoria();
            cat.setNombre(nombre);
            cat.setDescripcion(descripcion);
            categoriaRepository.save(cat);
        }
    }

    private Usuario createProvider(String nombre, String email, String desc) {
        return usuarioRepository.findByEmail(email).orElseGet(() -> {
            Usuario u = new Usuario();
            u.setNombre(nombre);
            u.setEmail(email);
            u.setPassword(passwordEncoder.encode("proveedor123"));
            u.setRol(Usuario.Rol.PROVEEDOR);
            u.setDescripcion(desc);
            u.setFechaRegistro(LocalDateTime.now());
            return usuarioRepository.save(u);
        });
    }
}
