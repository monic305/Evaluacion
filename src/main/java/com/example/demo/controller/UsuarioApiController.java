package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.example.demo.model.Usuario;
import com.example.demo.model.Cita;
import com.example.demo.model.Servicio;
import com.example.demo.model.Profesional;
import com.example.demo.service.UsuarioService;
import com.example.demo.service.CitaService;
import com.example.demo.service.ServicioService;
import com.example.demo.service.ProfesionalService;
import com.example.demo.repository.CitaRepository;
import com.example.demo.repository.UsuarioRepository;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = "*")
public class UsuarioApiController {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CitaService citaService;

    @Autowired
    private ServicioService servicioService;

    @Autowired
    private ProfesionalService profesionalService;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    // ✅ Método auxiliar para verificar autenticación
    private ResponseEntity<?> verificarAutenticacion(HttpSession session) {
        Integer usuarioId = (Integer) session.getAttribute("usuarioId");
        if (usuarioId == null) {
            return ResponseEntity.status(401).body(crearErrorResponse("Usuario no autenticado"));
        }
        return null;
    }

    // ✅ Registro de nuevo usuario
    @PostMapping("/registro")
    public ResponseEntity<?> registrarUsuario(@RequestBody Map<String, String> usuarioData) {
        try {
            // Validar datos requeridos
            if (!usuarioData.containsKey("nombre") || !usuarioData.containsKey("email") || 
                !usuarioData.containsKey("password")) {
                return ResponseEntity.badRequest().body(crearErrorResponse("Nombre, email y password son requeridos"));
            }

            String nombre = usuarioData.get("nombre");
            String email = usuarioData.get("email");
            String password = usuarioData.get("password");
            String telefono = usuarioData.get("telefono");

            // Verificar si el email ya existe
            Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail(email);
            if (usuarioExistente.isPresent()) {
                return ResponseEntity.badRequest().body(crearErrorResponse("El email ya está registrado"));
            }

            // Crear nuevo usuario
            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setNombre(nombre);
            nuevoUsuario.setEmail(email);
            nuevoUsuario.setPassword(password); // Se encripta automáticamente en el service
            nuevoUsuario.setTelefono(telefono);
            nuevoUsuario.setFechaRegistro(LocalDateTime.now());

            Usuario usuarioGuardado = usuarioService.save(nuevoUsuario);
            
            // Ocultar password en la respuesta
            usuarioGuardado.setPassword(null);

            return ResponseEntity.ok(crearSuccessResponse("Usuario registrado exitosamente", usuarioGuardado));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al registrar usuario: " + e.getMessage()));
        }
    }

    // ✅ Login de usuario
    @PostMapping("/login")
    public ResponseEntity<?> loginUsuario(
            @RequestBody Map<String, String> credentials,
            HttpSession session) {
        
        try {
            String email = credentials.get("email");
            String password = credentials.get("password");
            
            // Validar datos requeridos
            if (email == null || password == null) {
                return ResponseEntity.badRequest().body(crearErrorResponse("Email y password son requeridos"));
            }

            // Buscar usuario por email
            Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(email);
            
            if (usuarioOpt.isEmpty()) {
                return ResponseEntity.status(401).body(crearErrorResponse("Credenciales inválidas"));
            }

            Usuario usuario = usuarioOpt.get();
            
            // Verificar password
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            if (!encoder.matches(password, usuario.getPassword())) {
                return ResponseEntity.status(401).body(crearErrorResponse("Credenciales inválidas"));
            }
            
            // Crear sesión
            session.setAttribute("usuarioId", usuario.getId());
            session.setAttribute("nombreUsuario", usuario.getNombre());
            
            // Ocultar password en respuesta
            usuario.setPassword(null);

            return ResponseEntity.ok(crearSuccessResponse("Login exitoso", usuario));
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error en login"));
        }
    }

    // ✅ Logout de usuario
    @PostMapping("/logout")
    public ResponseEntity<?> logoutUsuario(HttpSession session) {
        try {
            session.invalidate();
            return ResponseEntity.ok(crearSuccessResponse("Logout exitoso", null));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error en logout"));
        }
    }

    // ✅ Obtener perfil del usuario autenticado
    @GetMapping("/perfil")
    public ResponseEntity<?> obtenerPerfil(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");
            Optional<Usuario> usuarioOpt = usuarioService.findById(usuarioId);
            
            if (usuarioOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Usuario no encontrado"));
            }

            Usuario usuario = usuarioOpt.get();
            // Ocultar password por seguridad
            usuario.setPassword(null);

            return ResponseEntity.ok(crearSuccessResponse("Perfil obtenido", usuario));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener perfil"));
        }
    }

    // ✅ Actualizar perfil del usuario
    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(
            @RequestBody Map<String, String> datosActualizacion,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");
            Optional<Usuario> usuarioOpt = usuarioService.findById(usuarioId);
            
            if (usuarioOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Usuario no encontrado"));
            }

            Usuario usuario = usuarioOpt.get();
            
            // Actualizar campos permitidos
            if (datosActualizacion.containsKey("nombre")) {
                usuario.setNombre(datosActualizacion.get("nombre"));
            }
            if (datosActualizacion.containsKey("email")) {
                usuario.setEmail(datosActualizacion.get("email"));
            }
            if (datosActualizacion.containsKey("telefono")) {
                usuario.setTelefono(datosActualizacion.get("telefono"));
            }

            usuarioService.save(usuario);

            // Actualizar sesión si se cambió el nombre
            if (datosActualizacion.containsKey("nombre")) {
                session.setAttribute("nombreUsuario", usuario.getNombre());
            }

            // Ocultar password en la respuesta
            usuario.setPassword(null);

            return ResponseEntity.ok(crearSuccessResponse("Perfil actualizado exitosamente", usuario));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al actualizar perfil"));
        }
    }

    // ✅ Eliminar cuenta de usuario
    @DeleteMapping("/cuenta")
    public ResponseEntity<?> eliminarCuenta(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");
            usuarioService.delete(usuarioId);
            session.invalidate();

            return ResponseEntity.ok(crearSuccessResponse("Cuenta eliminada exitosamente", null));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al eliminar cuenta"));
        }
    }

    // ✅ Obtener todos los servicios disponibles
    @GetMapping("/servicios")
    public ResponseEntity<?> obtenerServicios(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            List<Servicio> servicios = servicioService.findAll();
            return ResponseEntity.ok(crearSuccessResponse("Servicios obtenidos", servicios));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener servicios"));
        }
    }

    // ✅ Obtener todos los profesionales
    @GetMapping("/profesionales")
    public ResponseEntity<?> obtenerProfesionales(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            List<Profesional> profesionales = profesionalService.findAll();
            return ResponseEntity.ok(crearSuccessResponse("Profesionales obtenidos", profesionales));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener profesionales"));
        }
    }

    // ✅ Obtener profesionales por servicio
    @GetMapping("/servicios/{servicioId}/profesionales")
    public ResponseEntity<?> obtenerProfesionalesPorServicio(
            @PathVariable Integer servicioId,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Optional<Servicio> servicioOpt = servicioService.findById(servicioId);
            if (servicioOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Servicio no encontrado"));
            }

            Servicio servicio = servicioOpt.get();
            Profesional profesional = servicio.getProfesional();
            
            return ResponseEntity.ok(crearSuccessResponse("Profesional obtenido", List.of(profesional)));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener profesional"));
        }
    }

    // ✅ Obtener detalles de un servicio específico
    @GetMapping("/servicios/{servicioId}")
    public ResponseEntity<?> obtenerServicio(
            @PathVariable Integer servicioId,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Optional<Servicio> servicioOpt = servicioService.findById(servicioId);
            if (servicioOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Servicio no encontrado"));
            }

            return ResponseEntity.ok(crearSuccessResponse("Servicio obtenido", servicioOpt.get()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener servicio"));
        }
    }

    // ✅ Obtener citas del usuario autenticado
    @GetMapping("/citas")
    public ResponseEntity<?> obtenerCitasUsuario(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");
            List<Cita> citas = citaRepository.findByUsuarioIdOrderByFechaHoraDesc(usuarioId);
            return ResponseEntity.ok(crearSuccessResponse("Citas obtenidas", citas));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener citas"));
        }
    }

    // ✅ Agendar nueva cita
    @PostMapping("/citas/agendar")
    public ResponseEntity<?> agendarCita(
            @RequestBody Map<String, Object> citaData,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");

            // Validar datos requeridos
            if (!citaData.containsKey("servicioId") || !citaData.containsKey("profesionalId") ||
                !citaData.containsKey("fecha") || !citaData.containsKey("hora")) {
                return ResponseEntity.badRequest().body(crearErrorResponse("Datos incompletos para agendar cita"));
            }

            Integer servicioId = (Integer) citaData.get("servicioId");
            Integer profesionalId = (Integer) citaData.get("profesionalId");
            String fecha = (String) citaData.get("fecha");
            String hora = (String) citaData.get("hora");

            Optional<Usuario> usuarioOpt = usuarioService.findById(usuarioId);
            Optional<Servicio> servicioOpt = servicioService.findById(servicioId);
            Optional<Profesional> profesionalOpt = profesionalService.findById(profesionalId);

            if (usuarioOpt.isEmpty() || servicioOpt.isEmpty() || profesionalOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(crearErrorResponse("Datos inválidos o no encontrados"));
            }

            // Validar formato de fecha/hora
            LocalDateTime fechaHora;
            try {
                fechaHora = LocalDateTime.parse(fecha + "T" + hora);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(crearErrorResponse("Formato de fecha/hora inválido. Use YYYY-MM-DD y HH:MM"));
            }

            // Validar que la cita sea en el futuro
            if (fechaHora.isBefore(LocalDateTime.now())) {
                return ResponseEntity.badRequest().body(crearErrorResponse("No se pueden agendar citas en fechas pasadas"));
            }

            Cita cita = new Cita();
            cita.setUsuario(usuarioOpt.get());
            cita.setServicio(servicioOpt.get());
            cita.setProfesional(profesionalOpt.get());
            cita.setFechaHora(fechaHora);
            cita.setEstado("pendiente");

            Cita citaGuardada = citaService.save(cita);

            Map<String, Object> response = crearSuccessResponse("Cita agendada exitosamente", citaGuardada);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al agendar la cita: " + e.getMessage()));
        }
    }

    // ✅ Cancelar cita del usuario
    @PutMapping("/citas/{citaId}/cancelar")
    public ResponseEntity<?> cancelarCita(
            @PathVariable Integer citaId,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");

            Optional<Cita> citaOpt = citaService.findById(citaId);
            if (citaOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Cita no encontrada"));
            }

            Cita cita = citaOpt.get();

            // Verificar que la cita pertenezca al usuario
            if (!cita.getUsuario().getId().equals(usuarioId)) {
                return ResponseEntity.status(403).body(crearErrorResponse("No tienes permiso para cancelar esta cita"));
            }

            cita.setEstado("cancelada");
            citaService.save(cita);

            return ResponseEntity.ok(crearSuccessResponse("Cita cancelada exitosamente", null));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al cancelar la cita"));
        }
    }

    // ✅ Obtener dashboard del usuario (resumen)
    @GetMapping("/dashboard")
    public ResponseEntity<?> obtenerDashboard(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");

            // Obtener datos para el dashboard
            List<Cita> citas = citaRepository.findByUsuarioIdOrderByFechaHoraDesc(usuarioId);
            List<Servicio> servicios = servicioService.findAll();
            Optional<Usuario> usuarioOpt = usuarioService.findById(usuarioId);

            if (usuarioOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Usuario no encontrado"));
            }

            Usuario usuario = usuarioOpt.get();
            usuario.setPassword(null); // Ocultar password

            // Estadísticas básicas
            long citasPendientes = citas.stream().filter(c -> "pendiente".equals(c.getEstado())).count();
            long citasConfirmadas = citas.stream().filter(c -> "confirmada".equals(c.getEstado())).count();
            long citasCompletadas = citas.stream().filter(c -> "completada".equals(c.getEstado())).count();
            long citasCanceladas = citas.stream().filter(c -> "cancelada".equals(c.getEstado())).count();

            Map<String, Object> dashboard = new HashMap<>();
            dashboard.put("usuario", usuario);
            dashboard.put("totalCitas", citas.size());
            dashboard.put("citasPendientes", citasPendientes);
            dashboard.put("citasConfirmadas", citasConfirmadas);
            dashboard.put("citasCompletadas", citasCompletadas);
            dashboard.put("citasCanceladas", citasCanceladas);
            dashboard.put("serviciosDisponibles", servicios.size());
            dashboard.put("ultimasCitas", citas.stream().limit(5).toList());

            return ResponseEntity.ok(crearSuccessResponse("Dashboard obtenido", dashboard));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener dashboard"));
        }
    }

    // ✅ Obtener cita específica por ID
    @GetMapping("/citas/{citaId}")
    public ResponseEntity<?> obtenerCitaPorId(
            @PathVariable Integer citaId,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacion(session);
        if (authResponse != null) return authResponse;

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");

            Optional<Cita> citaOpt = citaService.findById(citaId);
            if (citaOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Cita no encontrada"));
            }

            Cita cita = citaOpt.get();

            // Verificar que la cita pertenezca al usuario
            if (!cita.getUsuario().getId().equals(usuarioId)) {
                return ResponseEntity.status(403).body(crearErrorResponse("No tienes permiso para ver esta cita"));
            }

            return ResponseEntity.ok(crearSuccessResponse("Cita obtenida", cita));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener cita"));
        }
    }

    // Métodos auxiliares para respuestas estandarizadas
    private Map<String, Object> crearSuccessResponse(String message, Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        response.put("data", data);
        return response;
    }

    private Map<String, Object> crearErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}