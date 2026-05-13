package com.dev.kuntur.controller;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.dev.kuntur.DTO.RegistroRequest;
import com.dev.kuntur.model.Calificacion;
import com.dev.kuntur.model.Reserva;
import com.dev.kuntur.model.Usuario;
import com.dev.kuntur.service.CalificacionService;
import com.dev.kuntur.service.CategoriaService;
import com.dev.kuntur.service.MensajeService;
import com.dev.kuntur.service.ReservaService;
import com.dev.kuntur.service.ResumenCalificacionService;
import com.dev.kuntur.service.ServicioService;
import com.dev.kuntur.service.UsuarioService;

@Controller
public class ViewController {
	
	private final String uploadDir = "src/main/resources/static/images/uploads";
    private final UsuarioService usuarioService;
    private final ServicioService servicioService;
    private final ReservaService reservaService;
    private final MensajeService mensajeService;
    private final CategoriaService categoriaService;
    private final ResumenCalificacionService resumenCalificacionService;
    private final CalificacionService calificacionService;

    @Autowired
    public ViewController(UsuarioService usuarioService, 
                          ServicioService servicioService,
                          ReservaService reservaService,
                          MensajeService mensajeService,
                          CategoriaService categoriaService,
                          ResumenCalificacionService resumenCalificacionService,
                          CalificacionService calificacionService) {
        this.usuarioService = usuarioService;
        this.servicioService = servicioService;
        this.reservaService = reservaService;
        this.mensajeService = mensajeService;
        this.categoriaService = categoriaService;
        this.resumenCalificacionService = resumenCalificacionService;
        this.calificacionService = calificacionService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/registro")
    public String mostrarFormulario(Model model) {
        model.addAttribute("registro", new RegistroRequest());
        return "registro";
    }

    @PostMapping(value = "/registro", consumes = "application/x-www-form-urlencoded")
    public String registrarUsuario(RegistroRequest request, Model model) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            model.addAttribute("error", "Las contraseñas no coinciden");
            model.addAttribute("registro", request);
            return "registro";
        }

        if (usuarioService.buscarPorEmail(request.getEmail()).isPresent()) {
            model.addAttribute("error", "El correo ya está registrado.");
            model.addAttribute("registro", request);
            return "registro";
        }

        try {
            usuarioService.registrar(request);
            return "redirect:/login?registroExitoso";
        } catch (Exception e) {
            model.addAttribute("error", "Error al registrar el usuario: " + e.getMessage());
            model.addAttribute("registro", request);
            return "registro";
        }
    }
    
    @GetMapping("/profile/edit")
    public String mostrarEditarPerfil(Model model, Principal principal) {
        if (principal == null) {
            return "redirect:/login";
        }

        Usuario usuario = usuarioService.buscarPorEmail(principal.getName())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        model.addAttribute("usuario", usuario);
        return "edit-profile";
    }
    
    @PostMapping("/profile/edit")
    public String actualizarPerfil(
            @RequestParam("nombre") String nombre,
            @RequestParam("telefono") String telefono,
            @RequestParam("direccion") String direccion,
            @RequestParam("descripcion") String descripcion,
            @RequestParam("foto") MultipartFile foto,
            Principal principal,
            Model model) {

        Usuario usuario = usuarioService.buscarPorEmail(principal.getName())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        usuario.setNombre(nombre);
        usuario.setTelefono(telefono);
        usuario.setDireccion(direccion);
        usuario.setDescripcion(descripcion);

        if (!foto.isEmpty()) {
            try {
                String fileName = System.currentTimeMillis() + "_" + foto.getOriginalFilename();
                Path path = Paths.get(uploadDir + "/" + fileName);
                foto.transferTo(path);
                usuario.setFotoPerfil("/images/uploads/" + fileName);
            } catch (IOException e) {
                model.addAttribute("error", "Error al subir la imagen");
                model.addAttribute("usuario", usuario);
                return "edit-profile";
            }
        }

        usuarioService.actualizar(usuario.getId(), usuario);
        return "redirect:/dashboard";
    }
    
    @GetMapping("/dashboard")
    public String dashboard(Model model, Principal principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        
        Usuario user = usuarioService.buscarPorEmail(principal.getName())
            .orElse(null);
        
        if (user == null) {
            return "redirect:/login?error";
        }

        model.addAttribute("user", user);
        if (user.getRol() == Usuario.Rol.PROVEEDOR) {
            model.addAttribute("servicios", servicioService.obtenerTodos().stream()
                .filter(s -> s.getProveedor().getId().equals(user.getId()))
                .toList());
            return "dashboard-proveedor";
        } else {
            model.addAttribute("servicios", servicioService.obtenerTodos());
            return "dashboard-cliente";
        }
    }
    
    @GetMapping("/services/create")
    public String showCreateServiceForm(Model model) {
        model.addAttribute("categorias", categoriaService.obtenerTodas());
        return "create-service";
    }

    @GetMapping("/mensajes")
    public String verMensajes(Model model, Principal principal, @RequestParam(required = false) Long contactoId) {
        Usuario user = usuarioService.buscarPorEmail(principal.getName()).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("contactos", mensajeService.obtenerContactos(user.getId()));
        
        if (contactoId != null) {
            model.addAttribute("conversacion", mensajeService.obtenerConversacion(user.getId(), contactoId));
            model.addAttribute("receptor", usuarioService.obtenerPorId(contactoId));
        }
        
        return "mensajes";
    }

    @PostMapping("/mensajes/enviar")
    public String enviarMensaje(@RequestParam Long receptorId, @RequestParam String contenido, Principal principal) {
        Usuario user = usuarioService.buscarPorEmail(principal.getName()).orElseThrow();
        mensajeService.enviarMensaje(user.getId(), receptorId, contenido);
        return "redirect:/mensajes?contactoId=" + receptorId;
    }

    @GetMapping("/reservas")
    public String verReservas(Model model, Principal principal) {
        Usuario user = usuarioService.buscarPorEmail(principal.getName()).orElseThrow();
        model.addAttribute("user", user);
        
        if (user.getRol() == Usuario.Rol.PROVEEDOR) {
            model.addAttribute("reservas", reservaService.obtenerPorProveedor(user.getId()));
        } else {
            model.addAttribute("reservas", reservaService.obtenerPorCliente(user.getId()));
        }
        
        return "reservas";
    }

    @PostMapping("/reservas/crear")
    public String crearReserva(@RequestParam Long servicioId, 
                               @RequestParam String fechaServicio, 
                               @RequestParam(required = false) String notas, 
                               Principal principal) {
        Usuario user = usuarioService.buscarPorEmail(principal.getName()).orElseThrow();
        reservaService.crearReserva(user.getId(), servicioId, fechaServicio, notas);
        return "redirect:/reservas";
    }

    @PostMapping("/reservas/estado")
    public String cambiarEstadoReserva(@RequestParam Long reservaId, @RequestParam String estado, Principal principal) {
        reservaService.cambiarEstado(reservaId, Reserva.EstadoReserva.valueOf(estado));
        return "redirect:/reservas";
    }

    @PostMapping("/calificaciones/crear")
    public String crearCalificacion(@RequestParam Long reservaId,
                                    @RequestParam Long receptorId,
                                    @RequestParam(required = false) Long servicioId,
                                    @RequestParam Integer puntuacion,
                                    @RequestParam String comentario,
                                    Principal principal) {
        Usuario autor = usuarioService.buscarPorEmail(principal.getName()).orElseThrow();
        Usuario receptor = usuarioService.obtenerPorId(receptorId);
        
        Calificacion cal = new Calificacion();
        cal.setAutor(autor);
        cal.setReceptor(receptor);
        cal.setPuntuacion(puntuacion);
        cal.setComentario(comentario);
        
        if (reservaId != null) {
            cal.setReserva(reservaService.obtenerPorId(reservaId).orElse(null));
        }
        
        if (servicioId != null) {
            cal.setServicio(servicioService.obtenerPorId(servicioId).orElse(null));
        }
        
        calificacionService.crear(cal);
        
        return "redirect:/reservas";
    }

    @GetMapping("/servicios/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        com.dev.kuntur.model.Servicio servicio = servicioService.obtenerPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        String resumen = resumenCalificacionService.obtenerResumen(servicio);

        model.addAttribute("servicio", servicio);
        model.addAttribute("resumenCalificaciones", resumen);
        return "servicios/detalle";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "acceso-denegado";
    }
}
