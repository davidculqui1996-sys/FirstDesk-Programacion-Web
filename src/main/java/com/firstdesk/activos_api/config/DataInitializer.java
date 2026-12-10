package com.firstdesk.activos_api.config;

import com.firstdesk.activos_api.model.Activo;
import com.firstdesk.activos_api.model.Area;
import com.firstdesk.activos_api.model.Categoria;
import com.firstdesk.activos_api.model.SolicitudPrestamo;
import com.firstdesk.activos_api.model.Usuario;
import com.firstdesk.activos_api.repository.ActivoRepository;
import com.firstdesk.activos_api.repository.AreaRepository;
import com.firstdesk.activos_api.repository.CategoriaRepository;
import com.firstdesk.activos_api.repository.SolicitudPrestamoRepository;
import com.firstdesk.activos_api.repository.UsuarioRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Inicializador idempotente de datos base para entornos limpios (ej. pruebas H2 o primer arranque).
 * Cuando PostgreSQL ya fue poblado por docker/init.sql, únicamente asegura que las cuentas
 * demostrativas cuenten con sus hashes BCrypt válidos sin duplicar registros.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final AreaRepository areaRepository;
    private final ActivoRepository activoRepository;
    private final SolicitudPrestamoRepository solicitudRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
        UsuarioRepository usuarioRepository,
        CategoriaRepository categoriaRepository,
        AreaRepository areaRepository,
        ActivoRepository activoRepository,
        SolicitudPrestamoRepository solicitudRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.areaRepository = areaRepository;
        this.activoRepository = activoRepository;
        this.solicitudRepository = solicitudRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Usuario admin = asegurarUsuario(
            "admin", "AdminHy0#2026", "David Culqui Flores",
            "admin@firstdesksocial.org.pe", "Huancayo", "ROLE_ADMIN"
        );
        asegurarUsuario(
            "voluntario", "Voluntario#2026", "Lucía Quispe Huamán",
            "voluntario@firstdesksocial.org.pe", "El Tambo", "ROLE_VOLUNTARIO"
        );
        Usuario est1 = asegurarUsuario(
            "estudiante", "Estudiante#2026", "Mateo Rojas Paredes",
            "mateo.rojas@colegiohyo.edu.pe", "Chilca", "ROLE_BENEFICIARIO"
        );
        Usuario est2 = asegurarUsuario(
            "estudiante2", "Estudiante#2026", "Camila Huamán Sedano",
            "camila.huaman@colegiohyo.edu.pe", "Pilcomayo", "ROLE_BENEFICIARIO"
        );

        // Si las tablas de catálogo ya fueron cargadas por docker/init.sql, no duplicamos nada
        if (categoriaRepository.count() > 0 || areaRepository.count() > 0) {
            return;
        }

        Categoria catLaptops = categoriaRepository.save(new Categoria(
            "Laptops Educativas", "Equipos portátiles reacondicionados para estudiantes escolares y universitarios", true
        ));
        Categoria catTablets = categoriaRepository.save(new Categoria(
            "Tablets de Estudio", "Tablets con recursos educativos offline para zonas con baja conectividad", true
        ));
        Categoria catRed = categoriaRepository.save(new Categoria(
            "Conectividad y Routers", "Routers 4G y repetidores Wi-Fi comunitarios para aulas rurales y periurbanas", true
        ));

        Area sedeSantaIsabel = areaRepository.save(new Area(
            "I.E. Santa Isabel", "Av. Alameda de las Flores s/n, Huancayo", "Prof. Elena Camarena"
        ));
        Area sedePolitecnico = areaRepository.save(new Area(
            "I.E. Politécnico Regional del Centro", "Av. Mariscal Castilla 1420, El Tambo", "Prof. Carlos Mendoza"
        ));
        Area sedeChilca = areaRepository.save(new Area(
            "I.E. Túpac Amaru", "Jr. Próceres 480, Chilca - Huancayo", "Prof. Rosaura Vila"
        ));

        Activo a1 = crearRecurso(
            "FDS-HYO-001", "Laptop Lenovo ThinkPad T14 Reacondicionada", "Lenovo", "SN-HYO-T14-01",
            "Disponible", new BigDecimal("420.00"), LocalDate.now().minusDays(20), catLaptops, sedeSantaIsabel,
            "Donada por empresa aliada - SSD 256GB, 8GB RAM, LibreOffice instalado"
        );
        Activo a2 = crearRecurso(
            "FDS-HYO-002", "Tablet Samsung Galaxy Tab A8 10.5\"", "Samsung", "SN-HYO-TAB-02",
            "En Préstamo", new BigDecimal("190.00"), LocalDate.now().minusDays(15), catTablets, sedeChilca,
            "Con biblioteca digital offline Khan Academy y textos MINEDU"
        );
        crearRecurso(
            "FDS-HYO-003", "Router 4G LTE Comunitario TP-Link MR100", "TP-Link", "SN-HYO-NET-03",
            "Disponible", new BigDecimal("95.00"), LocalDate.now().minusDays(10), catRed, sedePolitecnico,
            "Listo para préstamo en jornada de refuerzo escolar"
        );

        SolicitudPrestamo s1 = new SolicitudPrestamo();
        s1.setActivo(a2);
        s1.setUsuario(est1);
        s1.setInstitucionEducativa("I.E. Túpac Amaru - Chilca");
        s1.setDistrito("Chilca");
        s1.setMotivo("Acceso a materiales de matemática y programación escolar para 5.° de secundaria");
        s1.setEstado("Aprobada");
        s1.setFechaSolicitud(LocalDate.now().minusDays(5));
        s1.setFechaDevolucionEstimada(LocalDate.now().plusDays(45));
        s1.setObservacionGestion("Entregado con acta solidaria por " + admin.getNombreCompleto());
        solicitudRepository.save(s1);

        SolicitudPrestamo s2 = new SolicitudPrestamo();
        s2.setActivo(a1);
        s2.setUsuario(est2);
        s2.setInstitucionEducativa("I.E. José Carlos Mariátegui - Pilcomayo");
        s2.setDistrito("Pilcomayo");
        s2.setMotivo("Preparación para beca técnica y prácticas de ofimática educativa");
        s2.setEstado("Pendiente");
        s2.setFechaSolicitud(LocalDate.now().minusDays(1));
        s2.setFechaDevolucionEstimada(LocalDate.now().plusDays(60));
        solicitudRepository.save(s2);
    }

    private Usuario asegurarUsuario(String username, String rawPass, String nombre, String email, String distrito, String rol) {
        return usuarioRepository.findByUsernameIgnoreCase(username).orElseGet(() ->
            usuarioRepository.save(new Usuario(username, passwordEncoder.encode(rawPass), nombre, email, distrito, rol))
        );
    }

    private Activo crearRecurso(
        String codigo, String equipo, String marca, String serie, String estado,
        BigDecimal valor, LocalDate fecha, Categoria cat, Area sede, String obs
    ) {
        Activo a = new Activo();
        a.setCodigoPatrimonial(codigo);
        a.setEquipo(equipo);
        a.setMarca(marca);
        a.setNumeroSerie(serie);
        a.setEstado(estado);
        a.setCostoUsd(valor);
        a.setFechaAdquisicion(fecha);
        a.setCategoria(cat);
        a.setArea(sede);
        a.setObservaciones(obs);
        return activoRepository.save(a);
    }
}
