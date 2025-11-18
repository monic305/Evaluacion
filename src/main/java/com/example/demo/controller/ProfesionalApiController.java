package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.model.Usuario;
import com.example.demo.model.Profesional;
import com.example.demo.model.Servicio;
import com.example.demo.model.Cita;
import com.example.demo.service.UsuarioService;
import com.example.demo.service.ProfesionalService;
import com.example.demo.service.ServicioService;
import com.example.demo.service.CitaService;
import com.example.demo.repository.CitaRepository;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/profesionales")
@CrossOrigin(origins = "*")
public class ProfesionalApiController {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProfesionalService profesionalService;

    @Autowired
    private ServicioService servicioService;

    @Autowired
    private CitaService citaService;

    @Autowired
    private CitaRepository citaRepository;

    // ✅ Método auxiliar para verificar autenticación de profesional
    private ResponseEntity<?> verificarAutenticacionProfesional(HttpSession session) {
        Integer profesionalId = (Integer) session.getAttribute("profesionalId");
        if (profesionalId == null) {
            return ResponseEntity.status(401).body(crearErrorResponse("Profesional no autenticado"));
        }
        return null;
    }

    // ✅ Login temporal para profesionales (para testing)
    @PostMapping("/login")
    public ResponseEntity<?> loginProfesional(
            @RequestBody Map<String, String> credentials,
            HttpSession session) {
        
        try {
            String email = credentials.get("email");
            String password = credentials.get("password");
            
            // Buscar cualquier profesional (para testing)
            List<Profesional> profesionales = profesionalService.findAll();
            if (profesionales.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("No hay profesionales registrados"));
            }
            
            // Usar el primer profesional encontrado (para testing)
            Profesional profesional = profesionales.get(0);
            
            // Crear sesión de profesional
            session.setAttribute("profesionalId", profesional.getId());
            session.setAttribute("nombreProfesional", profesional.getUsuario().getNombre());
            session.setAttribute("usuarioId", profesional.getUsuario().getId());
            
            // Ocultar datos sensibles
            Profesional respuesta = new Profesional();
            respuesta.setId(profesional.getId());
            respuesta.setEspecialidad(profesional.getEspecialidad());
            respuesta.setDescripcion(profesional.getDescripcion());
            respuesta.setCalificacion(profesional.getCalificacion());
            
            return ResponseEntity.ok(crearSuccessResponse("Login profesional exitoso", respuesta));
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error en login profesional"));
        }
    }

    // ✅ Logout profesional
    @PostMapping("/logout")
    public ResponseEntity<?> logoutProfesional(HttpSession session) {
        try {
            session.invalidate();
            return ResponseEntity.ok(crearSuccessResponse("Logout profesional exitoso", null));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error en logout"));
        }
    }

    // ✅ Obtener perfil del profesional autenticado
    @GetMapping("/perfil")
    public ResponseEntity<?> obtenerPerfil(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            Optional<Profesional> profesionalOpt = profesionalService.findById(profesionalId);
            
            if (profesionalOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Profesional no encontrado"));
            }

            Profesional profesional = profesionalOpt.get();
            return ResponseEntity.ok(crearSuccessResponse("Perfil profesional obtenido", profesional));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener perfil"));
        }
    }

    // ✅ Actualizar perfil del profesional
    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(
            @RequestBody Map<String, String> datosActualizacion,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            Optional<Profesional> profesionalOpt = profesionalService.findById(profesionalId);
            
            if (profesionalOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Profesional no encontrado"));
            }

            Profesional profesional = profesionalOpt.get();
            
            // Actualizar campos del profesional
            if (datosActualizacion.containsKey("especialidad")) {
                profesional.setEspecialidad(datosActualizacion.get("especialidad"));
            }
            if (datosActualizacion.containsKey("descripcion")) {
                profesional.setDescripcion(datosActualizacion.get("descripcion"));
            }
            if (datosActualizacion.containsKey("calificacion")) {
                profesional.setCalificacion(Double.valueOf(datosActualizacion.get("calificacion")));
            }

            // Actualizar datos del usuario asociado
            if (profesional.getUsuario() != null) {
                Usuario usuario = profesional.getUsuario();
                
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
                    session.setAttribute("nombreProfesional", usuario.getNombre());
                }
            }

            Profesional profesionalActualizado = profesionalService.save(profesional);
            return ResponseEntity.ok(crearSuccessResponse("Perfil actualizado exitosamente", profesionalActualizado));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al actualizar perfil"));
        }
    }

    // ✅ Obtener dashboard del profesional
    @GetMapping("/dashboard")
    public ResponseEntity<?> obtenerDashboard(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");

            // Obtener datos para el dashboard
            Profesional profesional = profesionalService.buscarPorId(profesionalId);
            List<Cita> citas = citaRepository.findByProfesionalIdOrderByFechaHoraDesc(profesionalId);
            List<Servicio> servicios = servicioService.findByProfesionalId(profesionalId);

            if (profesional == null) {
                return ResponseEntity.status(404).body(crearErrorResponse("Profesional no encontrado"));
            }

            // Filtrar citas activas
            List<Cita> citasActivas = citas.stream()
                    .filter(c -> !"completada".equals(c.getEstado()) && !"cancelada".equals(c.getEstado()))
                    .toList();

            // Calcular estadísticas
            Map<String, Object> estadisticas = calcularEstadisticas(profesionalId);

            Map<String, Object> dashboard = new HashMap<>();
            dashboard.put("profesional", profesional);
            dashboard.put("citasActivas", citasActivas);
            dashboard.put("totalServicios", servicios.size());
            dashboard.put("estadisticas", estadisticas);
            dashboard.put("proximasCitas", citasActivas.stream().limit(5).toList());

            return ResponseEntity.ok(crearSuccessResponse("Dashboard obtenido", dashboard));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener dashboard"));
        }
    }

    // ✅ Obtener citas del profesional
    @GetMapping("/citas")
    public ResponseEntity<?> obtenerCitasProfesional(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            List<Cita> citas = citaRepository.findByProfesionalIdOrderByFechaHoraDesc(profesionalId);
            return ResponseEntity.ok(crearSuccessResponse("Citas obtenidas", citas));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener citas"));
        }
    }

    // ✅ Obtener citas activas del profesional
    @GetMapping("/citas/activas")
    public ResponseEntity<?> obtenerCitasActivas(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            List<Cita> todasCitas = citaRepository.findByProfesionalIdOrderByFechaHoraDesc(profesionalId);
            
            List<Cita> citasActivas = todasCitas.stream()
                    .filter(c -> !"completada".equals(c.getEstado()) && !"cancelada".equals(c.getEstado()))
                    .toList();
            
            return ResponseEntity.ok(crearSuccessResponse("Citas activas obtenidas", citasActivas));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener citas activas"));
        }
    }

    // ✅ Confirmar cita
    @PutMapping("/citas/{citaId}/confirmar")
    public ResponseEntity<?> confirmarCita(
            @PathVariable Integer citaId,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Optional<Cita> citaOpt = citaService.findById(citaId);
            if (citaOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Cita no encontrada"));
            }

            Cita cita = citaOpt.get();

            // Verificar que la cita pertenezca al profesional
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            if (!cita.getProfesional().getId().equals(profesionalId)) {
                return ResponseEntity.status(403).body(crearErrorResponse("No tienes permiso para confirmar esta cita"));
            }

            cita.setEstado("confirmada");
            citaService.save(cita);

            return ResponseEntity.ok(crearSuccessResponse("Cita confirmada exitosamente", cita));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al confirmar la cita"));
        }
    }

    // ✅ Cancelar cita
    @PutMapping("/citas/{citaId}/cancelar")
    public ResponseEntity<?> cancelarCita(
            @PathVariable Integer citaId,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Optional<Cita> citaOpt = citaService.findById(citaId);
            if (citaOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Cita no encontrada"));
            }

            Cita cita = citaOpt.get();

            // Verificar que la cita pertenezca al profesional
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            if (!cita.getProfesional().getId().equals(profesionalId)) {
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

    // ✅ Finalizar cita
    @PutMapping("/citas/{citaId}/finalizar")
    public ResponseEntity<?> finalizarCita(
            @PathVariable Integer citaId,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Optional<Cita> citaOpt = citaService.findById(citaId);
            if (citaOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Cita no encontrada"));
            }

            Cita cita = citaOpt.get();

            // Verificar que la cita pertenezca al profesional
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            if (!cita.getProfesional().getId().equals(profesionalId)) {
                return ResponseEntity.status(403).body(crearErrorResponse("No tienes permiso para finalizar esta cita"));
            }

            cita.setEstado("completada");
            citaService.save(cita);

            return ResponseEntity.ok(crearSuccessResponse("Cita finalizada exitosamente", null));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al finalizar la cita"));
        }
    }

    // ✅ Reprogramar cita
    @PutMapping("/citas/{citaId}/reprogramar")
    public ResponseEntity<?> reprogramarCita(
            @PathVariable Integer citaId,
            @RequestBody Map<String, String> reprogramacionData,
            HttpSession session) {

        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Optional<Cita> citaOpt = citaService.findById(citaId);
            if (citaOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Cita no encontrada"));
            }

            Cita cita = citaOpt.get();

            // Verificar que la cita pertenezca al profesional
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            if (!cita.getProfesional().getId().equals(profesionalId)) {
                return ResponseEntity.status(403).body(crearErrorResponse("No tienes permiso para reprogramar esta cita"));
            }

            // Validar datos de reprogramación
            if (!reprogramacionData.containsKey("fecha") || !reprogramacionData.containsKey("hora")) {
                return ResponseEntity.badRequest().body(crearErrorResponse("Fecha y hora son requeridos"));
            }

            String fecha = reprogramacionData.get("fecha");
            String hora = reprogramacionData.get("hora");

            // Validar formato de fecha/hora
            LocalDateTime nuevaFechaHora;
            try {
                nuevaFechaHora = LocalDateTime.parse(fecha + "T" + hora);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(crearErrorResponse("Formato de fecha/hora inválido. Use YYYY-MM-DD y HH:MM"));
            }

            // Validar que la nueva fecha sea en el futuro
            if (nuevaFechaHora.isBefore(LocalDateTime.now())) {
                return ResponseEntity.badRequest().body(crearErrorResponse("No se pueden reprogramar citas en fechas pasadas"));
            }

            cita.setFechaHora(nuevaFechaHora);
            cita.setEstado("confirmada");
            citaService.save(cita);

            return ResponseEntity.ok(crearSuccessResponse("Cita reprogramada exitosamente", cita));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al reprogramar la cita"));
        }
    }

    // ✅ Obtener servicios del profesional
    @GetMapping("/servicios")
    public ResponseEntity<?> obtenerServiciosProfesional(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            List<Servicio> servicios = servicioService.findByProfesionalId(profesionalId);
            return ResponseEntity.ok(crearSuccessResponse("Servicios obtenidos", servicios));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener servicios"));
        }
    }

    // ✅ Obtener estadísticas del profesional
    @GetMapping("/estadisticas")
    public ResponseEntity<?> obtenerEstadisticas(HttpSession session) {
        // Verificar autenticación primero
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            Map<String, Object> estadisticas = calcularEstadisticas(profesionalId);
            return ResponseEntity.ok(crearSuccessResponse("Estadísticas obtenidas", estadisticas));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener estadísticas"));
        }
    }

    // ✅ Listar todos los profesionales (público)
    @GetMapping("/listar")
    public ResponseEntity<?> listarProfesionales() {
        try {
            List<Profesional> profesionales = profesionalService.findAll();
            return ResponseEntity.ok(crearSuccessResponse("Profesionales obtenidos", profesionales));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener profesionales"));
        }
    }

    // ✅ Obtener profesional por ID (público)
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerProfesional(@PathVariable Integer id) {
        try {
            Optional<Profesional> profesionalOpt = profesionalService.findById(id);
            if (profesionalOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Profesional no encontrado"));
            }
            return ResponseEntity.ok(crearSuccessResponse("Profesional obtenido", profesionalOpt.get()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener profesional"));
        }
    }

    // Método auxiliar para calcular estadísticas
    private Map<String, Object> calcularEstadisticas(Integer profesionalId) {
        Map<String, Object> stats = new HashMap<>();

        try {
            List<Cita> todasLasCitas = citaRepository.findByProfesionalIdOrderByFechaHoraDesc(profesionalId);

            int citasHoy = 0;
            int citasSemana = 0;
            double ingresosMes = 0;

            LocalDateTime ahora = LocalDateTime.now();
            LocalDateTime inicioHoy = ahora.toLocalDate().atStartOfDay();
            LocalDateTime finHoy = inicioHoy.plusDays(1);
            LocalDateTime inicioSemana = ahora.minusDays(7);
            LocalDateTime inicioMes = ahora.minusMonths(1);

            for (Cita cita : todasLasCitas) {
                if ("cancelada".equals(cita.getEstado())) {
                    continue;
                }

                LocalDateTime fechaCita = cita.getFechaHora();

                if (fechaCita.isAfter(inicioHoy) && fechaCita.isBefore(finHoy)) {
                    citasHoy++;
                }

                if (fechaCita.isAfter(inicioSemana)) {
                    citasSemana++;
                }

                if ("completada".equals(cita.getEstado()) && fechaCita.isAfter(inicioMes)) {
                    ingresosMes += cita.getServicio().getPrecio();
                }
            }

            stats.put("citasHoy", citasHoy);
            stats.put("citasSemana", citasSemana);
            stats.put("ingresosMes", ingresosMes);
            stats.put("totalCitas", todasLasCitas.size());
            
        } catch (Exception e) {
            e.printStackTrace();
            stats.put("citasHoy", 0);
            stats.put("citasSemana", 0);
            stats.put("ingresosMes", 0);
            stats.put("totalCitas", 0);
        }

        return stats;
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