package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.model.Servicio;
import com.example.demo.model.Profesional;
import com.example.demo.service.ServicioService;
import com.example.demo.service.ProfesionalService;

import jakarta.servlet.http.HttpSession;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/servicios")
@CrossOrigin(origins = "*")
public class ServicioApiController {

    @Autowired
    private ServicioService servicioService;

    @Autowired
    private ProfesionalService profesionalService;

    // ✅ Método auxiliar para verificar autenticación de profesional
    private ResponseEntity<?> verificarAutenticacionProfesional(HttpSession session) {
        Integer profesionalId = (Integer) session.getAttribute("profesionalId");
        if (profesionalId == null) {
            return ResponseEntity.status(401).body(crearErrorResponse("Profesional no autenticado"));
        }
        return null;
    }

    // ✅ 1. RUTAS SIN PARÁMETROS PRIMERO (para evitar conflictos)

    // Obtener todos los servicios (público - no requiere autenticación)
    @GetMapping("/listar")
    public ResponseEntity<?> listarServicios() {
        try {
            List<Servicio> servicios = servicioService.findAll();
            return ResponseEntity.ok(crearSuccessResponse("Servicios obtenidos", servicios));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener servicios"));
        }
    }

    // Obtener servicios del profesional autenticado
    @GetMapping("/mis-servicios")
    public ResponseEntity<?> listarMisServicios(HttpSession session) {
        // Verificar autenticación de profesional
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            List<Servicio> servicios = servicioService.findByProfesionalId(profesionalId);
            return ResponseEntity.ok(crearSuccessResponse("Servicios del profesional obtenidos", servicios));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener servicios del profesional"));
        }
    }

    // Crear servicio (solo para profesionales autenticados)
    @PostMapping("/crear")
    public ResponseEntity<?> crearServicio(
            @RequestBody Map<String, Object> servicioData,
            HttpSession session) {

        // Verificar autenticación de profesional
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");

            // Validar datos requeridos
            if (!servicioData.containsKey("nombre") || !servicioData.containsKey("descripcion") ||
                !servicioData.containsKey("duracion") || !servicioData.containsKey("precio")) {
                return ResponseEntity.badRequest().body(crearErrorResponse("Todos los campos son requeridos"));
            }

            String nombre = (String) servicioData.get("nombre");
            String descripcion = (String) servicioData.get("descripcion");
            String duracion = (String) servicioData.get("duracion");
            Double precio = Double.valueOf(servicioData.get("precio").toString());

            Profesional profesional = profesionalService.findById(profesionalId).orElse(null);

            if (profesional == null) {
                return ResponseEntity.status(404).body(crearErrorResponse("Profesional no encontrado"));
            }

            Servicio servicio = new Servicio();
            servicio.setNombre(nombre);
            servicio.setDescripcion(descripcion);
            servicio.setDuracion(duracion);
            servicio.setPrecio(precio);
            servicio.setProfesional(profesional);

            Servicio servicioGuardado = servicioService.save(servicio);
            return ResponseEntity.ok(crearSuccessResponse("Servicio creado exitosamente", servicioGuardado));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al crear servicio: " + e.getMessage()));
        }
    }

    // ✅ 2. RUTAS CON PARÁMETROS DESPUÉS

    // Obtener servicio por ID (público - no requiere autenticación)
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerServicio(@PathVariable Integer id) {
        try {
            Optional<Servicio> servicioOpt = servicioService.findById(id);
            if (servicioOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Servicio no encontrado"));
            }
            return ResponseEntity.ok(crearSuccessResponse("Servicio obtenido", servicioOpt.get()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener servicio"));
        }
    }

    // Obtener servicios por profesional ID (público)
    @GetMapping("/profesional/{profesionalId}")
    public ResponseEntity<?> listarServiciosPorProfesional(@PathVariable Integer profesionalId) {
        try {
            List<Servicio> servicios = servicioService.findByProfesionalId(profesionalId);
            return ResponseEntity.ok(crearSuccessResponse("Servicios del profesional obtenidos", servicios));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al obtener servicios del profesional"));
        }
    }

    // Actualizar servicio (solo para profesionales autenticados)
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizarServicio(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> servicioData,
            HttpSession session) {

        // Verificar autenticación de profesional
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Optional<Servicio> servicioOpt = servicioService.findById(id);
            if (servicioOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Servicio no encontrado"));
            }

            Servicio servicio = servicioOpt.get();

            // Verificar que el servicio pertenezca al profesional autenticado
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            if (!servicio.getProfesional().getId().equals(profesionalId)) {
                return ResponseEntity.status(403).body(crearErrorResponse("No tienes permiso para actualizar este servicio"));
            }

            // Actualizar campos
            if (servicioData.containsKey("nombre")) {
                servicio.setNombre((String) servicioData.get("nombre"));
            }
            if (servicioData.containsKey("descripcion")) {
                servicio.setDescripcion((String) servicioData.get("descripcion"));
            }
            if (servicioData.containsKey("duracion")) {
                servicio.setDuracion((String) servicioData.get("duracion"));
            }
            if (servicioData.containsKey("precio")) {
                servicio.setPrecio(Double.valueOf(servicioData.get("precio").toString()));
            }

            Servicio servicioActualizado = servicioService.save(servicio);
            return ResponseEntity.ok(crearSuccessResponse("Servicio actualizado exitosamente", servicioActualizado));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al actualizar servicio"));
        }
    }

    // Eliminar servicio (solo para profesionales autenticados)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarServicio(
            @PathVariable Integer id,
            HttpSession session) {

        // Verificar autenticación de profesional
        ResponseEntity<?> authResponse = verificarAutenticacionProfesional(session);
        if (authResponse != null) return authResponse;

        try {
            Optional<Servicio> servicioOpt = servicioService.findById(id);
            if (servicioOpt.isEmpty()) {
                return ResponseEntity.status(404).body(crearErrorResponse("Servicio no encontrado"));
            }

            Servicio servicio = servicioOpt.get();

            // Verificar que el servicio pertenezca al profesional autenticado
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            if (!servicio.getProfesional().getId().equals(profesionalId)) {
                return ResponseEntity.status(403).body(crearErrorResponse("No tienes permiso para eliminar este servicio"));
            }

            servicioService.delete(id);
            return ResponseEntity.ok(crearSuccessResponse("Servicio eliminado exitosamente", null));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error al eliminar servicio"));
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
 // ✅ MÉTODO TEMPORAL PARA TESTING - ELIMINAR DESPUÉS
    @PostMapping("/login-profesional")
    public ResponseEntity<?> loginProfesionalTesting(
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
            
            // Usar el primer profesional encontrado
            Profesional profesional = profesionales.get(0);
            
            // Crear sesión de profesional
            session.setAttribute("profesionalId", profesional.getId());
            session.setAttribute("nombreProfesional", profesional.getNombre());
            
            return ResponseEntity.ok(crearSuccessResponse("Login profesional exitoso (TESTING)", profesional));
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(crearErrorResponse("Error en login profesional"));
        }
    }
}