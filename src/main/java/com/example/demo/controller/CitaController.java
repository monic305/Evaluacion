package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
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

import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/cita")
public class CitaController {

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

	// Agendar cita (desde usuario) - VERSIÓN JSON
	@PostMapping("/agendar")
	@ResponseBody
	public Map<String, String> agendarCita(@RequestBody Map<String, Object> requestData, HttpSession session) {
		Map<String, String> response = new HashMap<>();
		
		try {
			Integer usuarioId = (Integer) session.getAttribute("usuarioId");

			if (usuarioId == null) {
				response.put("status", "error");
				response.put("message", "Sesión no válida");
				return response;
			}

			// Extraer parámetros del JSON
			Integer servicioId = Integer.valueOf(requestData.get("servicioId").toString());
			Integer profesionalId = Integer.valueOf(requestData.get("profesionalId").toString());
			String fecha = (String) requestData.get("fecha");
			String hora = (String) requestData.get("hora");

			Usuario usuario = usuarioService.findById(usuarioId).orElse(null);
			Servicio servicio = servicioService.findById(servicioId).orElse(null);
			Profesional profesional = profesionalService.findById(profesionalId).orElse(null);

			if (usuario == null || servicio == null || profesional == null) {
				response.put("status", "error");
				response.put("message", "Datos inválidos");
				return response;
			}

			Cita cita = new Cita();
			cita.setUsuario(usuario);
			cita.setServicio(servicio);
			cita.setProfesional(profesional);
			cita.setFechaHora(LocalDateTime.parse(fecha + "T" + hora));
			cita.setEstado("pendiente");

			citaService.save(cita);
			
			response.put("status", "success");
			response.put("message", "Cita agendada correctamente");
			response.put("citaId", cita.getId().toString());
			return response;
			
		} catch (Exception e) {
			e.printStackTrace();
			response.put("status", "error");
			response.put("message", "Error interno del servidor: " + e.getMessage());
			return response;
		}
	}

	// Listar citas del usuario (todas las que no estén eliminadas)
	@GetMapping("/usuario/listar")
	@ResponseBody
	public Map<String, Object> listarCitasUsuario(HttpSession session) {
		Map<String, Object> response = new HashMap<>();
		
		Integer usuarioId = (Integer) session.getAttribute("usuarioId");

		if (usuarioId == null) {
			response.put("status", "error");
			response.put("message", "Sesión no válida");
			return response;
		}

		List<Cita> citas = citaRepository.findByUsuarioIdOrderByFechaHoraDesc(usuarioId);
		response.put("status", "success");
		response.put("citas", citas);
		return response;
	}

	// Listar citas del profesional (solo activas: pendientes y confirmadas)
	@GetMapping("/profesional/listar")
	@ResponseBody
	public Map<String, Object> listarCitasProfesional(HttpSession session) {
		Map<String, Object> response = new HashMap<>();
		
		Integer profesionalId = (Integer) session.getAttribute("profesionalId");

		if (profesionalId == null) {
			response.put("status", "error");
			response.put("message", "Sesión no válida");
			return response;
		}

		// Obtener todas las citas que NO estén completadas ni canceladas
		List<Cita> todasCitas = citaRepository.findByProfesionalIdOrderByFechaHoraDesc(profesionalId);
		todasCitas.removeIf(cita -> "completada".equals(cita.getEstado()) || "cancelada".equals(cita.getEstado()));

		response.put("status", "success");
		response.put("citas", todasCitas);
		return response;
	}

	// Confirmar cita (cambia de pendiente a confirmada)
	@PostMapping("/confirmar")
	@ResponseBody
	public Map<String, String> confirmarCita(@RequestBody Map<String, Object> requestData) {
		Map<String, String> response = new HashMap<>();
		
		try {
			Integer citaId = Integer.valueOf(requestData.get("citaId").toString());
			Cita cita = citaService.findById(citaId).orElse(null);

			if (cita == null) {
				response.put("status", "error");
				response.put("message", "Cita no encontrada");
				return response;
			}

			cita.setEstado("confirmada");
			citaService.save(cita);

			response.put("status", "success");
			response.put("message", "Cita confirmada correctamente");
			return response;
			
		} catch (Exception e) {
			e.printStackTrace();
			response.put("status", "error");
			response.put("message", "Error interno del servidor");
			return response;
		}
	}

	// Cancelar cita (desde profesional o usuario)
	@PostMapping("/cancelar")
	@ResponseBody
	public Map<String, String> cancelarCita(@RequestBody Map<String, Object> requestData) {
		Map<String, String> response = new HashMap<>();
		
		try {
			Integer citaId = Integer.valueOf(requestData.get("citaId").toString());
			Cita cita = citaService.findById(citaId).orElse(null);

			if (cita == null) {
				response.put("status", "error");
				response.put("message", "Cita no encontrada");
				return response;
			}

			cita.setEstado("cancelada");
			citaService.save(cita);

			response.put("status", "success");
			response.put("message", "Cita cancelada correctamente");
			return response;
			
		} catch (Exception e) {
			e.printStackTrace();
			response.put("status", "error");
			response.put("message", "Error interno del servidor");
			return response;
		}
	}

	// Reprogramar cita (desde profesional)
	@PostMapping("/reprogramar")
	@ResponseBody
	public Map<String, String> reprogramarCita(@RequestBody Map<String, Object> requestData) {
		Map<String, String> response = new HashMap<>();
		
		try {
			Integer citaId = Integer.valueOf(requestData.get("citaId").toString());
			String fecha = (String) requestData.get("fecha");
			String hora = (String) requestData.get("hora");

			Cita cita = citaService.findById(citaId).orElse(null);

			if (cita == null) {
				response.put("status", "error");
				response.put("message", "Cita no encontrada");
				return response;
			}

			cita.setFechaHora(LocalDateTime.parse(fecha + "T" + hora));
			cita.setEstado("confirmada");
			citaService.save(cita);

			response.put("status", "success");
			response.put("message", "Cita reprogramada correctamente");
			return response;
			
		} catch (Exception e) {
			e.printStackTrace();
			response.put("status", "error");
			response.put("message", "Error interno del servidor");
			return response;
		}
	}

	// Finalizar cita (cambia estado a completada - se oculta de la vista pero sigue en BD)
	@PostMapping("/finalizar")
	@ResponseBody
	public Map<String, String> finalizarCita(@RequestBody Map<String, Object> requestData) {
		Map<String, String> response = new HashMap<>();
		
		try {
			Integer citaId = Integer.valueOf(requestData.get("citaId").toString());
			Cita cita = citaService.findById(citaId).orElse(null);

			if (cita == null) {
				response.put("status", "error");
				response.put("message", "Cita no encontrada");
				return response;
			}

			cita.setEstado("completada");
			citaService.save(cita);

			response.put("status", "success");
			response.put("message", "Cita finalizada correctamente");
			return response;
			
		} catch (Exception e) {
			e.printStackTrace();
			response.put("status", "error");
			response.put("message", "Error interno del servidor");
			return response;
		}
	}

	// Obtener estadísticas para el dashboard del profesional
	@GetMapping("/profesional/estadisticas")
	@ResponseBody
	public Map<String, Object> obtenerEstadisticas(HttpSession session) {
		Map<String, Object> stats = new HashMap<>();

		try {
			Integer profesionalId = (Integer) session.getAttribute("profesionalId");

			if (profesionalId == null) {
				stats.put("status", "error");
				stats.put("message", "Sesión no válida");
				stats.put("citasHoy", 0);
				stats.put("citasSemana", 0);
				stats.put("ingresosMes", "0");
				return stats;
			}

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
				// No contar citas canceladas en las estadísticas
				if ("cancelada".equals(cita.getEstado())) {
					continue;
				}

				LocalDateTime fechaCita = cita.getFechaHora();

				// Contar citas de hoy (pendientes y confirmadas)
				if (fechaCita.isAfter(inicioHoy) && fechaCita.isBefore(finHoy)) {
					citasHoy++;
				}

				// Contar citas de la semana (pendientes y confirmadas)
				if (fechaCita.isAfter(inicioSemana)) {
					citasSemana++;
				}

				// Sumar ingresos del mes (solo citas completadas)
				if ("completada".equals(cita.getEstado()) && fechaCita.isAfter(inicioMes)) {
					ingresosMes += cita.getServicio().getPrecio();
				}
			}

			stats.put("status", "success");
			stats.put("citasHoy", citasHoy);
			stats.put("citasSemana", citasSemana);
			stats.put("ingresosMes", String.format("$%.0f", ingresosMes));

			return stats;
		} catch (Exception e) {
			e.printStackTrace();
			stats.put("status", "error");
			stats.put("message", "Error interno del servidor");
			stats.put("citasHoy", 0);
			stats.put("citasSemana", 0);
			stats.put("ingresosMes", "0");
			return stats;
		}
	}
}