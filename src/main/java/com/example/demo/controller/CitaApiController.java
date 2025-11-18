package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.model.Cita;
import com.example.demo.model.Usuario;
import com.example.demo.model.Profesional;
import com.example.demo.model.Servicio;
import com.example.demo.service.CitaService;
import com.example.demo.service.UsuarioService;
import com.example.demo.service.ProfesionalService;
import com.example.demo.service.ServicioService;
import com.example.demo.repository.CitaRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/citas")
@CrossOrigin(origins = "*")
public class CitaApiController {

    @Autowired
    private CitaService citaService;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProfesionalService profesionalService;

    @Autowired
    private ServicioService servicioService;

    // Obtener todas las citas
    @GetMapping
    public ResponseEntity<List<Cita>> getAllCitas() {
        try {
            List<Cita> citas = citaService.findAll();
            return new ResponseEntity<>(citas, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Obtener cita por ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getCitaById(@PathVariable Integer id) {
        try {
            Cita cita = citaService.findById(id).orElse(null);
            if (cita == null) {
                Map<String, String> response = new HashMap<>();
                response.put("status", "error");
                response.put("message", "Cita no encontrada");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(cita, HttpStatus.OK);
        } catch (Exception e) {
            Map<String, String> response = new HashMap<>();
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Crear nueva cita
    @PostMapping
    public ResponseEntity<?> createCita(@RequestBody Map<String, Object> requestData) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Extraer parámetros del JSON
            Integer usuarioId = Integer.valueOf(requestData.get("usuarioId").toString());
            Integer servicioId = Integer.valueOf(requestData.get("servicioId").toString());
            Integer profesionalId = Integer.valueOf(requestData.get("profesionalId").toString());
            String fecha = (String) requestData.get("fecha");
            String hora = (String) requestData.get("hora");

            Usuario usuario = usuarioService.findById(usuarioId).orElse(null);
            Servicio servicio = servicioService.findById(servicioId).orElse(null);
            Profesional profesional = profesionalService.findById(profesionalId).orElse(null);

            if (usuario == null || servicio == null || profesional == null) {
                response.put("status", "error");
                response.put("message", "Datos inválidos: usuario, servicio o profesional no encontrado");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

            Cita cita = new Cita();
            cita.setUsuario(usuario);
            cita.setServicio(servicio);
            cita.setProfesional(profesional);
            cita.setFechaHora(LocalDateTime.parse(fecha + "T" + hora));
            cita.setEstado("pendiente");

            Cita savedCita = citaService.save(cita);
            
            response.put("status", "success");
            response.put("message", "Cita agendada correctamente");
            response.put("citaId", savedCita.getId());
            response.put("cita", savedCita);
            return new ResponseEntity<>(response, HttpStatus.CREATED);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "Error interno del servidor: " + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Actualizar cita
    @PutMapping("/{id}")
    public ResponseEntity<?> updateCita(@PathVariable Integer id, @RequestBody Cita citaDetails) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Cita cita = citaService.findById(id).orElse(null);
            if (cita == null) {
                response.put("status", "error");
                response.put("message", "Cita no encontrada");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }

            // Actualizar campos
            if (citaDetails.getFechaHora() != null) {
                cita.setFechaHora(citaDetails.getFechaHora());
            }
            if (citaDetails.getEstado() != null) {
                cita.setEstado(citaDetails.getEstado());
            }
            if (citaDetails.getUsuario() != null) {
                cita.setUsuario(citaDetails.getUsuario());
            }
            if (citaDetails.getProfesional() != null) {
                cita.setProfesional(citaDetails.getProfesional());
            }
            if (citaDetails.getServicio() != null) {
                cita.setServicio(citaDetails.getServicio());
            }

            Cita updatedCita = citaService.save(cita);
            response.put("status", "success");
            response.put("message", "Cita actualizada correctamente");
            response.put("cita", updatedCita);
            return new ResponseEntity<>(response, HttpStatus.OK);
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Eliminar cita
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCita(@PathVariable Integer id) {
        Map<String, String> response = new HashMap<>();
        
        try {
            Cita cita = citaService.findById(id).orElse(null);
            if (cita == null) {
                response.put("status", "error");
                response.put("message", "Cita no encontrada");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }

            citaService.delete(id);
            response.put("status", "success");
            response.put("message", "Cita eliminada correctamente");
            return new ResponseEntity<>(response, HttpStatus.OK);
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Listar citas por usuario
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<?> getCitasByUsuario(@PathVariable Integer usuarioId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            List<Cita> citas = citaRepository.findByUsuarioIdOrderByFechaHoraDesc(usuarioId);
            response.put("status", "success");
            response.put("citas", citas);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Listar citas por profesional
    @GetMapping("/profesional/{profesionalId}")
    public ResponseEntity<?> getCitasByProfesional(@PathVariable Integer profesionalId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            List<Cita> citas = citaRepository.findByProfesionalIdOrderByFechaHoraDesc(profesionalId);
            response.put("status", "success");
            response.put("citas", citas);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Listar citas activas por profesional (no completadas ni canceladas)
    @GetMapping("/profesional/{profesionalId}/activas")
    public ResponseEntity<?> getCitasActivasByProfesional(@PathVariable Integer profesionalId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            List<Cita> todasCitas = citaRepository.findByProfesionalIdOrderByFechaHoraDesc(profesionalId);
            todasCitas.removeIf(cita -> "completada".equals(cita.getEstado()) || "cancelada".equals(cita.getEstado()));
            
            response.put("status", "success");
            response.put("citas", todasCitas);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Confirmar cita
    @PostMapping("/{id}/confirmar")
    public ResponseEntity<?> confirmarCita(@PathVariable Integer id) {
        Map<String, String> response = new HashMap<>();
        
        try {
            Cita cita = citaService.findById(id).orElse(null);
            if (cita == null) {
                response.put("status", "error");
                response.put("message", "Cita no encontrada");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }

            cita.setEstado("confirmada");
            citaService.save(cita);

            response.put("status", "success");
            response.put("message", "Cita confirmada correctamente");
            return new ResponseEntity<>(response, HttpStatus.OK);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Cancelar cita
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelarCita(@PathVariable Integer id) {
        Map<String, String> response = new HashMap<>();
        
        try {
            Cita cita = citaService.findById(id).orElse(null);
            if (cita == null) {
                response.put("status", "error");
                response.put("message", "Cita no encontrada");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }

            cita.setEstado("cancelada");
            citaService.save(cita);

            response.put("status", "success");
            response.put("message", "Cita cancelada correctamente");
            return new ResponseEntity<>(response, HttpStatus.OK);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Finalizar cita
    @PostMapping("/{id}/finalizar")
    public ResponseEntity<?> finalizarCita(@PathVariable Integer id) {
        Map<String, String> response = new HashMap<>();
        
        try {
            Cita cita = citaService.findById(id).orElse(null);
            if (cita == null) {
                response.put("status", "error");
                response.put("message", "Cita no encontrada");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }

            cita.setEstado("completada");
            citaService.save(cita);

            response.put("status", "success");
            response.put("message", "Cita finalizada correctamente");
            return new ResponseEntity<>(response, HttpStatus.OK);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Reprogramar cita
    @PutMapping("/{id}/reprogramar")
    public ResponseEntity<?> reprogramarCita(@PathVariable Integer id, @RequestBody Map<String, String> requestData) {
        Map<String, String> response = new HashMap<>();
        
        try {
            String fecha = requestData.get("fecha");
            String hora = requestData.get("hora");

            Cita cita = citaService.findById(id).orElse(null);
            if (cita == null) {
                response.put("status", "error");
                response.put("message", "Cita no encontrada");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }

            cita.setFechaHora(LocalDateTime.parse(fecha + "T" + hora));
            cita.setEstado("confirmada");
            citaService.save(cita);

            response.put("status", "success");
            response.put("message", "Cita reprogramada correctamente");
            return new ResponseEntity<>(response, HttpStatus.OK);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "Error interno del servidor");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Obtener estadísticas para profesional
    @GetMapping("/profesional/{profesionalId}/estadisticas")
    public ResponseEntity<?> obtenerEstadisticas(@PathVariable Integer profesionalId) {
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
                    // Asumiendo que Servicio tiene un método getPrecio()
                    ingresosMes += cita.getServicio() != null ? cita.getServicio().getPrecio() : 0;
                }
            }

            stats.put("status", "success");
            stats.put("citasHoy", citasHoy);
            stats.put("citasSemana", citasSemana);
            stats.put("ingresosMes", String.format("$%.0f", ingresosMes));

            return new ResponseEntity<>(stats, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            stats.put("status", "error");
            stats.put("message", "Error interno del servidor");
            stats.put("citasHoy", 0);
            stats.put("citasSemana", 0);
            stats.put("ingresosMes", "0");
            return new ResponseEntity<>(stats, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}