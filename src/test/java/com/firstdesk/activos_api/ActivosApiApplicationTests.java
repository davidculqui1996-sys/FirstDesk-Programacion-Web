package com.firstdesk.activos_api;

import com.firstdesk.activos_api.dto.*;
import com.firstdesk.activos_api.exception.BusinessRuleException;
import com.firstdesk.activos_api.model.SolicitudPrestamo;
import com.firstdesk.activos_api.model.Usuario;
import com.firstdesk.activos_api.repository.AuditoriaSeguridadRepository;
import com.firstdesk.activos_api.repository.SolicitudPrestamoRepository;
import com.firstdesk.activos_api.repository.UsuarioRepository;
import com.firstdesk.activos_api.service.ActivoService;
import com.firstdesk.activos_api.service.AreaService;
import com.firstdesk.activos_api.service.CategoriaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de integración para el CRUD, roles de acceso, préstamos y seguridad HTTP.
 */
@SpringBootTest
@ActiveProfiles("test")
class ActivosApiApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private AreaService areaService;

    @Autowired
    private ActivoService activoService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private SolicitudPrestamoRepository solicitudRepository;

    @Autowired
    private AuditoriaSeguridadRepository auditoriaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setupMockMvc() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .build();
    }

    private String obtenerTokenCsrfReal() throws Exception {
        var res = mockMvc.perform(get("/login.html"))
            .andExpect(status().isOk())
            .andExpect(cookie().exists("XSRF-TOKEN"))
            .andReturn();
        return res.getResponse().getCookie("XSRF-TOKEN").getValue();
    }

    @Test
    void crudCompletoTresTablasYCifradoBcrypt() {
        // Verifica que los usuarios iniciales usen hash BCrypt y nunca contraseñas en texto plano
        Usuario admin = usuarioRepository.findByUsernameIgnoreCase("admin").orElseThrow();
        assertThat(admin.getPasswordHash()).startsWith("$2a$");
        assertThat(passwordEncoder.matches(TestDataInitializer.TEST_ADMIN_PASS, admin.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("claveIncorrecta", admin.getPasswordHash())).isFalse();

        // CRUD completo sobre categorías, sedes y recursos solidarios
        CategoriaDTO cat = categoriaService.crear(new CategoriaRequest("Kits STEM Test", "Robótica escolar", true));
        CategoriaDTO catEdit = categoriaService.actualizar(cat.id(), new CategoriaRequest("Kits STEM Huancayo", "Actualizado", true));
        assertThat(catEdit.nombre()).isEqualTo("Kits STEM Huancayo");

        AreaDTO sede = areaService.crear(new AreaRequest("I.E. Piloto Huancayo", "Jr. Real 850, Huancayo", "Prof. Luis Tovar"));
        AreaDTO sedeEdit = areaService.actualizar(sede.id(), new AreaRequest("I.E. Piloto El Tambo", "Av. Ferrocarril 500", "Prof. Luis Tovar"));
        assertThat(sedeEdit.nombre()).isEqualTo("I.E. Piloto El Tambo");

        ActivoDTO recurso = activoService.crearActivo(new ActivoRequest(
            "FDS-TEST-01", "Kit Arduino Educativo Escolar", "Arduino", "SN-ARD-001",
            "Disponible", new BigDecimal("85.00"), LocalDate.of(2026, 11, 10),
            cat.id(), sede.id(), "Donación educativa"
        ));
        ActivoDTO recursoEdit = activoService.actualizarActivo(recurso.id(), new ActivoRequest(
            "FDS-TEST-01", "Kit Arduino Educativo Escolar", "Arduino", "SN-ARD-001",
            "En Reacondicionamiento", new BigDecimal("90.00"), LocalDate.of(2026, 11, 10),
            cat.id(), sede.id(), "Verificación de sensores"
        ));
        assertThat(recursoEdit.estado()).isEqualTo("En Reacondicionamiento");

        assertThatThrownBy(() -> categoriaService.eliminar(cat.id()))
            .isInstanceOf(BusinessRuleException.class);

        Page<ActivoDTO> pagina = activoService.buscarActivos("En Reacondicionamiento", cat.id(), sede.id(), "kit", 0, 10, "id", "asc");
        assertThat(pagina.getTotalElements()).isEqualTo(1);

        EstadisticasDTO stats = activoService.obtenerEstadisticas();
        assertThat(stats.totalActivos()).isGreaterThanOrEqualTo(1);

        activoService.eliminarActivo(recurso.id());
        categoriaService.eliminar(cat.id());
        areaService.eliminar(sede.id());
    }

    @Test
    void seguridadZeroTrustYCabecerasOwasp() throws Exception {
        // Endpoint privado sin sesión -> 401 Unauthorized
        mockMvc.perform(get("/api/activos"))
            .andExpect(status().isUnauthorized());

        // Endpoint público sin datos personales -> 200 OK + cabeceras OWASP
        mockMvc.perform(get("/api/publico/resumen"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().string("X-Frame-Options", "DENY"))
            .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
            .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
            .andExpect(header().string("Permissions-Policy", containsString("camera=()")));
    }

    @Test
    @WithMockUser(username = "estudiante", roles = {"BENEFICIARIO"})
    void rbacBeneficiarioNoPuedeModificarInventarioNiVerAuditoria() throws Exception {
        mockMvc.perform(get("/api/activos"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/auditoria"))
            .andExpect(status().isForbidden());

        String token = obtenerTokenCsrfReal();
        mockMvc.perform(delete("/api/activos/1")
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "voluntario", roles = {"VOLUNTARIO"})
    void rbacVoluntarioNoPuedeEliminarRecursosNiVerAuditoria() throws Exception {
        String token = obtenerTokenCsrfReal();
        mockMvc.perform(delete("/api/activos/1")
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/auditoria"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void rbacAdminPuedeConsultarAuditoria() throws Exception {
        mockMvc.perform(get("/api/auditoria"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "estudiante", roles = {"BENEFICIARIO"})
    void proteccionAntiIdorEnSolicitudes() throws Exception {
        // Buscamos la solicitud perteneciente a estudiante2 (Camila Huamán)
        Usuario est2 = usuarioRepository.findByUsernameIgnoreCase("estudiante2").orElseThrow();
        SolicitudPrestamo ajena = solicitudRepository.findAll().stream()
            .filter(s -> s.getUsuario().getId().equals(est2.getId()))
            .findFirst()
            .orElseThrow();

        // estudiante intenta ver o cancelar la solicitud de estudiante2 -> 403 Forbidden + registro IDOR_BLOQUEADO
        mockMvc.perform(get("/api/solicitudes/" + ajena.getId()))
            .andExpect(status().isForbidden());

        String token = obtenerTokenCsrfReal();
        mockMvc.perform(delete("/api/solicitudes/" + ajena.getId())
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token))
            .andExpect(status().isForbidden());

        assertThat(auditoriaRepository.countByEvento("IDOR_BLOQUEADO")).isGreaterThanOrEqualTo(1);
    }

    @Test
    void proteccionCsrfYRegistroPublicoSeguro() throws Exception {
        String payload = """
            {
              "username": "alumno.huancayo",
              "password": "ClaveSegura2026",
              "nombreCompleto": "Andrea Quispe Soto",
              "email": "andrea.quispe@colegiohyo.edu.pe",
              "distrito": "El Tambo"
            }
            """;

        // Sin token CSRF -> bloqueado con 403 Forbidden
        mockMvc.perform(post("/api/auth/registro")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isForbidden());

        // Con token CSRF real -> creado con ROLE_BENEFICIARIO y pendiente de aprobación (activo=false)
        String token = obtenerTokenCsrfReal();
        mockMvc.perform(post("/api/auth/registro")
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.rol").value("ROLE_BENEFICIARIO"))
            .andExpect(jsonPath("$.activo").value(false));

        // Intento de login antes de la aprobación del admin -> 401 con mensaje de cuenta pendiente
        mockMvc.perform(post("/api/auth/login")
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "alumno.huancayo")
                .param("password", "ClaveSegura2026"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensaje").value(containsString("pendiente de aprobación")));

        // Voluntario NO puede aprobar ni listar usuarios -> 403 Forbidden
        mockMvc.perform(get("/api/usuarios")
                .with(user("voluntario").roles("VOLUNTARIO")))
            .andExpect(status().isForbidden());

        // Admin aprueba la cuenta -> ahora el beneficiario sí puede iniciar sesión (200 OK)
        Usuario nuevo = usuarioRepository.findByUsernameIgnoreCase("alumno.huancayo").orElseThrow();
        mockMvc.perform(patch("/api/usuarios/" + nuevo.getId() + "/estado")
                .with(user("admin").roles("ADMIN"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"activo\":true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.activo").value(true));

        mockMvc.perform(post("/api/auth/login")
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "alumno.huancayo")
                .param("password", "ClaveSegura2026"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ok").value(true));
    }

    @Test
    void adminPuedeCrearOtroAdminYNoPuedeDesactivarseASiMismo() throws Exception {
        String token = obtenerTokenCsrfReal();
        String nuevoAdminPayload = """
            {
              "username": "coordinador.hyo",
              "password": "AdminNuevo#2026",
              "nombreCompleto": "Sofía Torres Vega",
              "email": "sofia.torres@firstdesksocial.org.pe",
              "distrito": "Huancayo",
              "rol": "ROLE_ADMIN"
            }
            """;

        // Beneficiario NO puede crear administradores -> 403 Forbidden
        mockMvc.perform(post("/api/usuarios")
                .with(user("estudiante").roles("BENEFICIARIO"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nuevoAdminPayload))
            .andExpect(status().isForbidden());

        // Admin SÍ puede crear otro ROLE_ADMIN ya habilitado
        mockMvc.perform(post("/api/usuarios")
                .with(user("admin").roles("ADMIN"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nuevoAdminPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.rol").value("ROLE_ADMIN"))
            .andExpect(jsonPath("$.activo").value(true));

        // Admin NO puede desactivar su propia cuenta -> 409 Conflict
        Usuario adminActual = usuarioRepository.findByUsernameIgnoreCase("admin").orElseThrow();
        mockMvc.perform(patch("/api/usuarios/" + adminActual.getId() + "/estado")
                .with(user("admin").roles("ADMIN"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"activo\":false}"))
            .andExpect(status().isConflict());
    }

    @Test
    void cicloCompletoPrestamoSolidarioConControlDeRoles() throws Exception {
        // Buscamos el recurso disponible sin solicitudes activas (FDS-HYO-003)
        Page<ActivoDTO> disponibles = activoService.buscarActivos("Disponible", null, null, "FDS-HYO-003", 0, 5, "id", "asc");
        Long activoId = disponibles.getContent().get(0).id();

        String solPayload = """
            {
              "activoId": %d,
              "institucionEducativa": "I.E. Túpac Amaru - Chilca",
              "distrito": "Chilca",
              "motivo": "Préstamo de router 4G para sesiones de estudio escolar en zona periurbana",
              "fechaDevolucionEstimada": "%s"
            }
            """.formatted(activoId, LocalDate.now().plusDays(20));

        String token = obtenerTokenCsrfReal();

        // 1. El estudiante crea la solicitud
        mockMvc.perform(post("/api/solicitudes")
                .with(user("estudiante").roles("BENEFICIARIO"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(solPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.estado").value("Pendiente"));

        Long solicitudId = solicitudRepository.findAll().stream()
            .filter(s -> s.getActivo().getId().equals(activoId) && "Pendiente".equals(s.getEstado()))
            .findFirst()
            .orElseThrow()
            .getId();

        // 2. El beneficiario NO puede aprobar su propia solicitud -> 403 Forbidden
        mockMvc.perform(patch("/api/solicitudes/" + solicitudId + "/estado")
                .with(user("estudiante").roles("BENEFICIARIO"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"Aprobada\",\"observacionGestion\":\"Autoaprobacion\"}"))
            .andExpect(status().isForbidden());

        // 3. El voluntario aprueba -> el recurso pasa automáticamente a "En Préstamo"
        mockMvc.perform(patch("/api/solicitudes/" + solicitudId + "/estado")
                .with(user("voluntario").roles("VOLUNTARIO"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"Aprobada\",\"observacionGestion\":\"Entregado con acta solidaria\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("Aprobada"));

        assertThat(activoService.obtenerPorId(activoId).estado()).isEqualTo("En Préstamo");

        // 4. El voluntario registra devolución -> el recurso vuelve automáticamente a "Disponible"
        mockMvc.perform(patch("/api/solicitudes/" + solicitudId + "/estado")
                .with(user("voluntario").roles("VOLUNTARIO"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"Devuelta\",\"observacionGestion\":\"Devuelto en buen estado\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("Devuelta"));

        assertThat(activoService.obtenerPorId(activoId).estado()).isEqualTo("Disponible");
    }

    @Test
    void flujoLoginExitosoYFallidoConRedireccionYAuditoria() throws Exception {
        // Acceso a raíz sin sesión redirige a /login.html
        mockMvc.perform(get("/"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location", "/login.html"));

        // Carga de login.html entrega cookie CSRF XSRF-TOKEN para el cliente JS
        var loginPageResult = mockMvc.perform(get("/login.html"))
            .andExpect(status().isOk())
            .andExpect(cookie().exists("XSRF-TOKEN"))
            .andReturn();

        String xsrfToken = loginPageResult.getResponse().getCookie("XSRF-TOKEN").getValue();

        // Login fallido usando cookie real + cabecera X-XSRF-TOKEN -> 401 + evento LOGIN_FALLIDO
        mockMvc.perform(post("/api/auth/login")
                .cookie(new jakarta.servlet.http.Cookie("XSRF-TOKEN", xsrfToken))
                .header("X-XSRF-TOKEN", xsrfToken)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin")
                .param("password", "ClaveIncorrecta99"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));

        assertThat(auditoriaRepository.countByEvento("LOGIN_FALLIDO")).isGreaterThanOrEqualTo(1);

        // Login exitoso con BCrypt + token CSRF real -> 200 OK + evento LOGIN_EXITOSO
        mockMvc.perform(post("/api/auth/login")
                .cookie(new jakarta.servlet.http.Cookie("XSRF-TOKEN", xsrfToken))
                .header("X-XSRF-TOKEN", xsrfToken)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin")
                .param("password", TestDataInitializer.TEST_ADMIN_PASS))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ok").value(true))
            .andExpect(jsonPath("$.rol").value("ROLE_ADMIN"));

        assertThat(auditoriaRepository.countByEvento("LOGIN_EXITOSO")).isGreaterThanOrEqualTo(1);
    }

    @Test
    void validacionObservacionObligatoriaYSugerenciasAutocompletado() throws Exception {
        String token = obtenerTokenCsrfReal();

        // Endpoints de autocompletado requieren sesión
        mockMvc.perform(get("/api/solicitudes/instituciones"))
            .andExpect(status().isUnauthorized());

        // Con sesión devuelven instituciones y sugerencias del catálogo sin exponer datos personales
        mockMvc.perform(get("/api/solicitudes/instituciones")
                .with(user("estudiante").roles("BENEFICIARIO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("I.E. Santa Isabel")));

        mockMvc.perform(get("/api/activos/sugerencias")
                .with(user("voluntario").roles("VOLUNTARIO")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.siguienteCodigo").value(containsString("FDS-HYO-")))
            .andExpect(jsonPath("$.marcas").isArray())
            .andExpect(jsonPath("$.equiposSimilares").isArray());

        // Intentar devolver una solicitud aprobada sin observación -> 400 Bad Request
        SolicitudPrestamo aprobada = solicitudRepository.findAll().stream()
            .filter(s -> "Aprobada".equals(s.getEstado()))
            .findFirst()
            .orElseThrow();

        mockMvc.perform(patch("/api/solicitudes/" + aprobada.getId() + "/estado")
                .with(user("voluntario").roles("VOLUNTARIO"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"Devuelta\",\"observacionGestion\":\"\"}"))
            .andExpect(status().isBadRequest());

        // Confirma que la solicitud NO cambió de estado
        assertThat(solicitudRepository.findById(aprobada.getId()).orElseThrow().getEstado()).isEqualTo("Aprobada");
    }

    @Test
    void reglasNegocioPorCategoriaRecursosLibresEIntegridadDeEstado() throws Exception {
        String token = obtenerTokenCsrfReal();

        // soloLibres=true excluye FDS-HYO-001 (que tiene solicitud Pendiente de estudiante2) e incluye FDS-HYO-003
        mockMvc.perform(get("/api/activos?soloLibres=true")
                .with(user("estudiante").roles("BENEFICIARIO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("FDS-HYO-003")))
            .andExpect(jsonPath("$.content[?(@.codigoPatrimonial=='FDS-HYO-001')]").isEmpty());

        // Creamos una segunda Tablet libre para probar bloqueo de misma categoría (estudiante ya tiene FDS-HYO-002 en Tablets)
        CategoriaDTO catTablets = categoriaService.listarTodas().stream()
            .filter(c -> c.nombre().contains("Tablets"))
            .findFirst()
            .orElseThrow();
        AreaDTO sede = areaService.listarTodas().get(0);

        ActivoDTO segundaTablet = activoService.crearActivo(new ActivoRequest(
            "FDS-HYO-TAB99", "Tablet Lenovo M10 Prueba", "Lenovo", "SN-TAB-99",
            "Disponible", new BigDecimal("180.00"), LocalDate.now(),
            catTablets.id(), sede.id(), "Prueba regla categoría"
        ));

        String payloadMismaCategoria = """
            {
              "activoId": %d,
              "institucionEducativa": "I.E. Túpac Amaru - Chilca",
              "distrito": "Chilca",
              "motivo": "Intento de pedir una segunda tablet teniendo ya una aprobada",
              "fechaDevolucionEstimada": "%s"
            }
            """.formatted(segundaTablet.id(), LocalDate.now().plusDays(25));

        // Bloqueado con 409 Conflict por repetir categoría 'Tablets de Estudio'
        mockMvc.perform(post("/api/solicitudes")
                .with(user("estudiante").roles("BENEFICIARIO"))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payloadMismaCategoria))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.mensaje").value(containsString("otras categorías")));

        // No se puede cambiar manualmente a 'Disponible' un recurso que tiene préstamo activo (FDS-HYO-002)
        ActivoDTO prestado = activoService.buscarActivos("En Préstamo", null, null, "FDS-HYO-002", 0, 5, "id", "asc")
            .getContent().get(0);
        assertThatThrownBy(() -> activoService.actualizarActivo(prestado.id(), new ActivoRequest(
            prestado.codigoPatrimonial(), prestado.equipo(), prestado.marca(), prestado.numeroSerie(),
            "Disponible", prestado.costoUsd(), prestado.fechaAdquisicion(),
            prestado.categoriaId(), prestado.areaId(), prestado.observaciones()
        ))).isInstanceOf(BusinessRuleException.class);

        activoService.eliminarActivo(segundaTablet.id());
    }
}
