package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.example.demo.model.Usuario;
import com.example.demo.model.Profesional;
import com.example.demo.service.UsuarioService;
import com.example.demo.service.ProfesionalService;
import com.example.demo.repository.UsuarioRepository;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProfesionalService profesionalService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    // ✅ Login de usuario
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody Map<String, String> credentials,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        try {
            String email = credentials.get("email");
            String password = credentials.get("password");

            if (email == null || password == null || email.isEmpty() || password.isEmpty()) {
                response.put("success", false);
                response.put("message", "Email y password son requeridos");
                return ResponseEntity.badRequest().body(response);
            }

            // Buscar usuario por email
            Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(email);
            if (usuarioOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Usuario no encontrado");
                return ResponseEntity.status(404).body(response);
            }

            Usuario usuario = usuarioOpt.get();

            // Verificar password - intenta ambos métodos
            boolean passwordMatches = false;
            
            // Método 1: Verificar si la password está encriptada con BCrypt
            if (usuario.getPassword().startsWith("$2a$")) {
                BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
                passwordMatches = passwordEncoder.matches(password, usuario.getPassword());
            } 
            // Método 2: Verificación directa (sin encriptación)
            else {
                passwordMatches = usuario.getPassword().equals(password);
            }

            if (!passwordMatches) {
                response.put("success", false);
                response.put("message", "Credenciales inválidas");
                return ResponseEntity.status(401).body(response);
            }

            // CREAR SESIÓN
            session.setAttribute("usuarioId", usuario.getId());
            session.setAttribute("nombreUsuario", usuario.getNombre());
            session.setAttribute("emailUsuario", usuario.getEmail());

            // Configurar tiempo de expiración
            session.setMaxInactiveInterval(30 * 60); // 30 minutos

            // Preparar respuesta
            Map<String, Object> usuarioData = new HashMap<>();
            usuarioData.put("id", usuario.getId());
            usuarioData.put("nombre", usuario.getNombre());
            usuarioData.put("email", usuario.getEmail());
            usuarioData.put("telefono", usuario.getTelefono());

            response.put("success", true);
            response.put("message", "Login exitoso");
            response.put("usuario", usuarioData);
            response.put("sessionId", session.getId());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error en el servidor: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // ✅ Registrar nuevo usuario (con encriptación)
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> userData) {
        Map<String, Object> response = new HashMap<>();

        try {
            String nombre = userData.get("nombre");
            String email = userData.get("email");
            String password = userData.get("password");
            String telefono = userData.get("telefono");

            if (nombre == null || email == null || password == null) {
                response.put("success", false);
                response.put("message", "Nombre, email y password son requeridos");
                return ResponseEntity.badRequest().body(response);
            }

            // Verificar si el email ya existe
            Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail(email);
            if (usuarioExistente.isPresent()) {
                response.put("success", false);
                response.put("message", "El email ya está registrado");
                return ResponseEntity.badRequest().body(response);
            }

            // Crear nuevo usuario
            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setNombre(nombre);
            nuevoUsuario.setEmail(email);
            nuevoUsuario.setPassword(password);
            nuevoUsuario.setTelefono(telefono != null ? telefono : "");
            nuevoUsuario.setFechaRegistro(LocalDateTime.now());

            // Usar el service que maneja la encriptación
            Usuario usuarioGuardado = usuarioService.save(nuevoUsuario);

            // Preparar respuesta
            Map<String, Object> usuarioResponse = new HashMap<>();
            usuarioResponse.put("id", usuarioGuardado.getId());
            usuarioResponse.put("nombre", usuarioGuardado.getNombre());
            usuarioResponse.put("email", usuarioGuardado.getEmail());
            usuarioResponse.put("telefono", usuarioGuardado.getTelefono());
            usuarioResponse.put("fechaRegistro", usuarioGuardado.getFechaRegistro());

            response.put("success", true);
            response.put("message", "Usuario registrado exitosamente");
            response.put("usuario", usuarioResponse);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error al registrar usuario: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // ✅ Registrar usuario SIN encriptación (solo para pruebas)
    @PostMapping("/register-plain")
    public ResponseEntity<Map<String, Object>> registerPlain(@RequestBody Map<String, String> userData) {
        Map<String, Object> response = new HashMap<>();

        try {
            String nombre = userData.get("nombre");
            String email = userData.get("email");
            String password = userData.get("password");
            String telefono = userData.get("telefono");

            if (nombre == null || email == null || password == null) {
                response.put("success", false);
                response.put("message", "Nombre, email y password son requeridos");
                return ResponseEntity.badRequest().body(response);
            }

            // Verificar si el email ya existe
            Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail(email);
            if (usuarioExistente.isPresent()) {
                response.put("success", false);
                response.put("message", "El email ya está registrado");
                return ResponseEntity.badRequest().body(response);
            }

            // Crear nuevo usuario SIN encriptar password
            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setNombre(nombre);
            nuevoUsuario.setEmail(email);
            nuevoUsuario.setPassword(password); // Password SIN encriptar
            nuevoUsuario.setTelefono(telefono != null ? telefono : "");
            nuevoUsuario.setFechaRegistro(LocalDateTime.now());

            // Guardar directamente con el repository para evitar encriptación
            Usuario usuarioGuardado = usuarioRepository.save(nuevoUsuario);

            // Preparar respuesta
            Map<String, Object> usuarioResponse = new HashMap<>();
            usuarioResponse.put("id", usuarioGuardado.getId());
            usuarioResponse.put("nombre", usuarioGuardado.getNombre());
            usuarioResponse.put("email", usuarioGuardado.getEmail());
            usuarioResponse.put("telefono", usuarioGuardado.getTelefono());
            usuarioResponse.put("fechaRegistro", usuarioGuardado.getFechaRegistro());

            response.put("success", true);
            response.put("message", "Usuario registrado exitosamente (sin encriptación)");
            response.put("usuario", usuarioResponse);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error al registrar usuario: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // ✅ Verificar sesión
    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> checkSession(HttpSession session) {
        Map<String, Object> response = new HashMap<>();

        try {
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");
            
            if (usuarioId == null) {
                response.put("authenticated", false);
                response.put("message", "No hay sesión activa");
                return ResponseEntity.ok(response);
            }

            Optional<Usuario> usuarioOpt = usuarioService.findById(usuarioId);
            if (usuarioOpt.isEmpty()) {
                session.invalidate();
                response.put("authenticated", false);
                response.put("message", "Usuario no encontrado");
                return ResponseEntity.ok(response);
            }

            Usuario usuario = usuarioOpt.get();

            Map<String, Object> usuarioData = new HashMap<>();
            usuarioData.put("id", usuario.getId());
            usuarioData.put("nombre", usuario.getNombre());
            usuarioData.put("email", usuario.getEmail());
            usuarioData.put("telefono", usuario.getTelefono());

            response.put("authenticated", true);
            response.put("message", "Sesión activa");
            response.put("usuario", usuarioData);
            response.put("sessionId", session.getId());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("authenticated", false);
            response.put("message", "Error al verificar sesión");
            return ResponseEntity.status(500).body(response);
        }
    }

    // ✅ Logout
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpSession session) {
        Map<String, Object> response = new HashMap<>();

        try {
            session.invalidate();
            response.put("success", true);
            response.put("message", "Logout exitoso");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error al hacer logout");
            return ResponseEntity.status(500).body(response);
        }
    }

    // ✅ Endpoint para debug - ver usuarios en la base de datos
    @GetMapping("/debug-users")
    public ResponseEntity<?> debugUsers() {
        try {
            List<Usuario> usuarios = usuarioService.findAll();
            List<Map<String, Object>> usuariosDebug = new ArrayList<>();
            
            for (Usuario usuario : usuarios) {
                Map<String, Object> userData = new HashMap<>();
                userData.put("id", usuario.getId());
                userData.put("nombre", usuario.getNombre());
                userData.put("email", usuario.getEmail());
                userData.put("password", usuario.getPassword());
                userData.put("passwordLength", usuario.getPassword() != null ? usuario.getPassword().length() : 0);
                userData.put("isEncrypted", usuario.getPassword() != null && usuario.getPassword().startsWith("$2a$"));
                userData.put("telefono", usuario.getTelefono());
                userData.put("fechaRegistro", usuario.getFechaRegistro());
                usuariosDebug.add(userData);
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("totalUsers", usuariosDebug.size());
            result.put("users", usuariosDebug);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Error: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }

    // ✅ Crear usuario de prueba rápido
    @PostMapping("/create-test-user")
    public ResponseEntity<Map<String, Object>> createTestUser() {
        Map<String, Object> response = new HashMap<>();

        try {
            // Verificar si ya existe el usuario de prueba
            Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail("test@example.com");
            if (usuarioExistente.isPresent()) {
                response.put("success", false);
                response.put("message", "El usuario de prueba ya existe");
                return ResponseEntity.badRequest().body(response);
            }

            // Crear usuario de prueba SIN encriptación
            Usuario testUser = new Usuario();
            testUser.setNombre("Usuario Test");
            testUser.setEmail("test@example.com");
            testUser.setPassword("123456"); // Password sin encriptar
            testUser.setTelefono("123456789");
            testUser.setFechaRegistro(LocalDateTime.now());

            Usuario usuarioGuardado = usuarioRepository.save(testUser);

            Map<String, Object> usuarioResponse = new HashMap<>();
            usuarioResponse.put("id", usuarioGuardado.getId());
            usuarioResponse.put("nombre", usuarioGuardado.getNombre());
            usuarioResponse.put("email", usuarioGuardado.getEmail());
            usuarioResponse.put("telefono", usuarioGuardado.getTelefono());
            usuarioResponse.put("password", "123456"); // Mostrar la password para testing

            response.put("success", true);
            response.put("message", "Usuario de prueba creado exitosamente");
            response.put("usuario", usuarioResponse);
            response.put("loginInstructions", "Usa email: test@example.com, password: 123456");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error al crear usuario de prueba: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // =============================================
    // MÉTODOS PARA PROFESIONALES
    // =============================================

    // ✅ Login de profesional
    @PostMapping("/profesional/login")
    public ResponseEntity<Map<String, Object>> loginProfesional(
            @RequestBody Map<String, String> credentials,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        try {
            String email = credentials.get("email");
            String password = credentials.get("password");

            if (email == null || password == null || email.isEmpty() || password.isEmpty()) {
                response.put("success", false);
                response.put("message", "Email y password son requeridos");
                return ResponseEntity.badRequest().body(response);
            }

            // Buscar usuario por email
            Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(email);
            if (usuarioOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Usuario no encontrado");
                return ResponseEntity.status(404).body(response);
            }

            Usuario usuario = usuarioOpt.get();

            // Verificar si el usuario es un profesional
            if (usuario.getProfesional() == null) {
                response.put("success", false);
                response.put("message", "El usuario no es un profesional");
                return ResponseEntity.status(403).body(response);
            }

            Profesional profesional = usuario.getProfesional();

            // Verificar password - usa la misma lógica que el login normal
            boolean passwordMatches = false;
            
            if (usuario.getPassword().startsWith("$2a$")) {
                BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
                passwordMatches = passwordEncoder.matches(password, usuario.getPassword());
            } else {
                passwordMatches = usuario.getPassword().equals(password);
            }

            if (!passwordMatches) {
                response.put("success", false);
                response.put("message", "Credenciales inválidas");
                return ResponseEntity.status(401).body(response);
            }

            // CREAR SESIÓN DE PROFESIONAL
            session.setAttribute("usuarioId", usuario.getId());
            session.setAttribute("profesionalId", profesional.getId());
            session.setAttribute("nombreUsuario", usuario.getNombre());
            session.setAttribute("emailUsuario", usuario.getEmail());
            session.setAttribute("tipoUsuario", "profesional");

            session.setMaxInactiveInterval(30 * 60);

            // Preparar respuesta
            Map<String, Object> profesionalData = new HashMap<>();
            profesionalData.put("id", profesional.getId());
            profesionalData.put("especialidad", profesional.getEspecialidad());
            profesionalData.put("descripcion", profesional.getDescripcion());
            profesionalData.put("calificacion", profesional.getCalificacion());
            
            Map<String, Object> usuarioData = new HashMap<>();
            usuarioData.put("id", usuario.getId());
            usuarioData.put("nombre", usuario.getNombre());
            usuarioData.put("email", usuario.getEmail());
            usuarioData.put("telefono", usuario.getTelefono());

            response.put("success", true);
            response.put("message", "Login de profesional exitoso");
            response.put("profesional", profesionalData);
            response.put("usuario", usuarioData);
            response.put("sessionId", session.getId());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error en el servidor: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // ✅ Registrar nuevo profesional
    @PostMapping("/profesional/register")
    public ResponseEntity<Map<String, Object>> registerProfesional(@RequestBody Map<String, String> userData) {
        Map<String, Object> response = new HashMap<>();

        try {
            String nombre = userData.get("nombre");
            String email = userData.get("email");
            String password = userData.get("password");
            String telefono = userData.get("telefono");
            String especialidad = userData.get("especialidad");
            String descripcion = userData.get("descripcion");

            if (nombre == null || email == null || password == null || especialidad == null) {
                response.put("success", false);
                response.put("message", "Nombre, email, password y especialidad son requeridos");
                return ResponseEntity.badRequest().body(response);
            }

            // Verificar si el email ya existe
            Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail(email);
            if (usuarioExistente.isPresent()) {
                response.put("success", false);
                response.put("message", "El email ya está registrado");
                return ResponseEntity.badRequest().body(response);
            }

            // Crear nuevo usuario (usa el mismo método que register normal)
            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setNombre(nombre);
            nuevoUsuario.setEmail(email);
            nuevoUsuario.setPassword(password);
            nuevoUsuario.setTelefono(telefono != null ? telefono : "");
            nuevoUsuario.setFechaRegistro(LocalDateTime.now());

            // Usar el service normal que maneja la encriptación
            Usuario usuarioGuardado = usuarioService.save(nuevoUsuario);

            // Crear profesional asociado
            Profesional nuevoProfesional = new Profesional();
            nuevoProfesional.setEspecialidad(especialidad);
            nuevoProfesional.setDescripcion(descripcion != null ? descripcion : "");
            nuevoProfesional.setCalificacion(0.0);
            nuevoProfesional.setUsuario(usuarioGuardado);

            // Guardar profesional
            Profesional profesionalGuardado = profesionalService.save(nuevoProfesional);

            // Preparar respuesta
            Map<String, Object> usuarioResponse = new HashMap<>();
            usuarioResponse.put("id", usuarioGuardado.getId());
            usuarioResponse.put("nombre", usuarioGuardado.getNombre());
            usuarioResponse.put("email", usuarioGuardado.getEmail());
            usuarioResponse.put("telefono", usuarioGuardado.getTelefono());

            Map<String, Object> profesionalResponse = new HashMap<>();
            profesionalResponse.put("id", profesionalGuardado.getId());
            profesionalResponse.put("especialidad", profesionalGuardado.getEspecialidad());
            profesionalResponse.put("descripcion", profesionalGuardado.getDescripcion());
            profesionalResponse.put("calificacion", profesionalGuardado.getCalificacion());

            response.put("success", true);
            response.put("message", "Profesional registrado exitosamente");
            response.put("usuario", usuarioResponse);
            response.put("profesional", profesionalResponse);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error al registrar profesional: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // ✅ Verificar sesión de profesional
    @GetMapping("/profesional/check")
    public ResponseEntity<Map<String, Object>> checkProfesionalSession(HttpSession session) {
        Map<String, Object> response = new HashMap<>();

        try {
            Integer profesionalId = (Integer) session.getAttribute("profesionalId");
            Integer usuarioId = (Integer) session.getAttribute("usuarioId");
            
            if (profesionalId == null || usuarioId == null) {
                response.put("authenticated", false);
                response.put("message", "No hay sesión activa de profesional");
                return ResponseEntity.ok(response);
            }

            Optional<Profesional> profesionalOpt = profesionalService.findById(profesionalId);
            Optional<Usuario> usuarioOpt = usuarioService.findById(usuarioId);

            if (profesionalOpt.isEmpty() || usuarioOpt.isEmpty()) {
                session.invalidate();
                response.put("authenticated", false);
                response.put("message", "Profesional o usuario no encontrado");
                return ResponseEntity.ok(response);
            }

            Profesional profesional = profesionalOpt.get();
            Usuario usuario = usuarioOpt.get();

            Map<String, Object> profesionalData = new HashMap<>();
            profesionalData.put("id", profesional.getId());
            profesionalData.put("especialidad", profesional.getEspecialidad());
            profesionalData.put("descripcion", profesional.getDescripcion());
            profesionalData.put("calificacion", profesional.getCalificacion());
            
            Map<String, Object> usuarioData = new HashMap<>();
            usuarioData.put("id", usuario.getId());
            usuarioData.put("nombre", usuario.getNombre());
            usuarioData.put("email", usuario.getEmail());
            usuarioData.put("telefono", usuario.getTelefono());

            response.put("authenticated", true);
            response.put("message", "Sesión de profesional activa");
            response.put("profesional", profesionalData);
            response.put("usuario", usuarioData);
            response.put("sessionId", session.getId());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("authenticated", false);
            response.put("message", "Error al verificar sesión");
            return ResponseEntity.status(500).body(response);
        }
    }

    // ✅ Crear profesional de prueba rápido
    @PostMapping("/profesional/create-test")
    public ResponseEntity<Map<String, Object>> createTestProfesional() {
        Map<String, Object> response = new HashMap<>();

        try {
            // Verificar si ya existe el profesional de prueba
            Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail("profesional@test.com");
            if (usuarioExistente.isPresent()) {
                response.put("success", false);
                response.put("message", "El profesional de prueba ya existe");
                return ResponseEntity.badRequest().body(response);
            }

            // Crear usuario de prueba SIN encriptación (igual que create-test-user)
            Usuario testUser = new Usuario();
            testUser.setNombre("Profesional Test");
            testUser.setEmail("profesional@test.com");
            testUser.setPassword("123456"); // Password sin encriptar
            testUser.setTelefono("987654321");
            testUser.setFechaRegistro(LocalDateTime.now());

            Usuario usuarioGuardado = usuarioRepository.save(testUser);

            // Crear profesional asociado
            Profesional testProfesional = new Profesional();
            testProfesional.setEspecialidad("Masajes Terapéuticos");
            testProfesional.setDescripcion("Especialista en masajes relajantes y terapéuticos");
            testProfesional.setCalificacion(4.8);
            testProfesional.setUsuario(usuarioGuardado);

            Profesional profesionalGuardado = profesionalService.save(testProfesional);

            Map<String, Object> usuarioResponse = new HashMap<>();
            usuarioResponse.put("id", usuarioGuardado.getId());
            usuarioResponse.put("nombre", usuarioGuardado.getNombre());
            usuarioResponse.put("email", usuarioGuardado.getEmail());
            usuarioResponse.put("telefono", usuarioGuardado.getTelefono());

            Map<String, Object> profesionalResponse = new HashMap<>();
            profesionalResponse.put("id", profesionalGuardado.getId());
            profesionalResponse.put("especialidad", profesionalGuardado.getEspecialidad());
            profesionalResponse.put("descripcion", profesionalGuardado.getDescripcion());
            profesionalResponse.put("calificacion", profesionalGuardado.getCalificacion());

            response.put("success", true);
            response.put("message", "Profesional de prueba creado exitosamente");
            response.put("usuario", usuarioResponse);
            response.put("profesional", profesionalResponse);
            response.put("loginInstructions", "Usa email: profesional@test.com, password: 123456");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error al crear profesional de prueba: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}