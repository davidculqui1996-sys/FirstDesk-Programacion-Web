package com.firstdesk.activos_api;

import com.firstdesk.activos_api.dto.*;
import com.firstdesk.activos_api.exception.BusinessRuleException;
import com.firstdesk.activos_api.service.ActivoService;
import com.firstdesk.activos_api.service.AreaService;
import com.firstdesk.activos_api.service.CategoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ActivosApiApplicationTests {

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private AreaService areaService;

    @Autowired
    private ActivoService activoService;

    @Test
    void crudCompletoTresTablas() {
        CategoriaDTO cat = categoriaService.crear(new CategoriaRequest("Servidores Test", "Infraestructura", true));
        CategoriaDTO catEdit = categoriaService.actualizar(cat.id(), new CategoriaRequest("Servidores Core", "Actualizado", true));
        assertThat(catEdit.nombre()).isEqualTo("Servidores Core");

        AreaDTO area = areaService.crear(new AreaRequest("TI Test", "Piso 2", "David Culqui"));
        AreaDTO areaEdit = areaService.actualizar(area.id(), new AreaRequest("TI Infraestructura", "Data Center", "David Culqui"));
        assertThat(areaEdit.nombre()).isEqualTo("TI Infraestructura");

        ActivoDTO activo = activoService.crearActivo(new ActivoRequest(
            "FD-TEST-01", "Servidor Dell PowerEdge R750", "Dell", "SN-001",
            "Operativo", new BigDecimal("5200.00"), LocalDate.of(2025, 6, 15),
            cat.id(), area.id(), "Prueba CRUD"
        ));
        ActivoDTO activoEdit = activoService.actualizarActivo(activo.id(), new ActivoRequest(
            "FD-TEST-01", "Servidor Dell PowerEdge R750", "Dell", "SN-001",
            "En Mantenimiento", new BigDecimal("5400.00"), LocalDate.of(2025, 6, 15),
            cat.id(), area.id(), "En revisión"
        ));
        assertThat(activoEdit.estado()).isEqualTo("En Mantenimiento");

        assertThatThrownBy(() -> categoriaService.eliminar(cat.id()))
            .isInstanceOf(BusinessRuleException.class);

        Page<ActivoDTO> pagina = activoService.buscarActivos("En Mantenimiento", cat.id(), area.id(), "servidor", 0, 10, "id", "asc");
        assertThat(pagina.getTotalElements()).isEqualTo(1);

        EstadisticasDTO stats = activoService.obtenerEstadisticas();
        assertThat(stats.totalActivos()).isGreaterThanOrEqualTo(1);

        activoService.eliminarActivo(activo.id());
        categoriaService.eliminar(cat.id());
        areaService.eliminar(area.id());
    }
}
