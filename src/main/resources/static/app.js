/**
 * Cliente frontend de FirstDesk Social - Huancayo.
 * Implementa protección contra XSS (escapeHtml), envío automático del token CSRF (X-XSRF-TOKEN),
 * delegación de eventos sin scripts inline (cumplimiento CSP) y adaptación dinámica por rol RBAC.
 */

const estadoApp = {
    usuario: null,
    page: 0,
    size: 10,
    totalPages: 1,
    sortBy: 'id',
    direction: 'asc',
    categorias: [],
    areas: [],
    activosPagina: [],
    activosDisponibles: [],
    solicitudes: []
};

let debounceTimer = null;

function obtenerCookie(nombre) {
    const partes = document.cookie.split(';').map(c => c.trim());
    for (const parte of partes) {
        if (parte.startsWith(nombre + '=')) {
            return decodeURIComponent(parte.substring(nombre.length + 1));
        }
    }
    return '';
}

function escapeHtml(texto) {
    if (texto === null || texto === undefined) return '';
    return String(texto)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function esAdmin() {
    return estadoApp.usuario && estadoApp.usuario.rol === 'ROLE_ADMIN';
}

function puedeGestionarInventario() {
    return estadoApp.usuario && (
        estadoApp.usuario.rol === 'ROLE_ADMIN' ||
        estadoApp.usuario.rol === 'ROLE_VOLUNTARIO'
    );
}

function mostrarAlerta(mensaje, tipo = 'success') {
    const alerta = document.getElementById('alerta-global');
    alerta.className = `alert alert-${tipo} shadow-sm`;
    alerta.textContent = mensaje;
    alerta.classList.remove('d-none');
    clearTimeout(alerta._timer);
    alerta._timer = setTimeout(() => alerta.classList.add('d-none'), 5000);
}

async function fetchJson(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = Object.assign({ 'Accept': 'application/json' }, options.headers || {});
    if (options.body && !headers['Content-Type']) {
        headers['Content-Type'] = 'application/json';
    }
    if (method !== 'GET' && method !== 'HEAD') {
        headers['X-XSRF-TOKEN'] = obtenerCookie('XSRF-TOKEN');
    }

    const res = await fetch(url, {
        ...options,
        method,
        credentials: 'same-origin',
        headers
    });

    if (res.status === 401) {
        window.location.href = '/login.html';
        throw new Error('Sesión expirada.');
    }
    if (res.status === 204) return null;

    const data = await res.json().catch(() => null);
    if (!res.ok) {
        throw new Error(data?.mensaje || `Error HTTP ${res.status}`);
    }
    return data;
}

function aplicarPreferenciasAccesibilidad() {
    if (localStorage.getItem('fds_texto_grande') === '1') {
        document.body.classList.add('modo-texto-grande');
    }
    if (localStorage.getItem('fds_alto_contraste') === '1') {
        document.body.classList.add('modo-alto-contraste');
    }
}

function configurarPermisosInterfaz() {
    const u = estadoApp.usuario;
    document.getElementById('topbar-usuario').textContent = `${u.nombreCompleto} (${u.username}) · ${u.distrito}`;
    document.getElementById('topbar-rol').textContent = u.rolEtiqueta;

    // Formulario de activos: visible solo para ADMIN y VOLUNTARIO
    if (puedeGestionarInventario()) {
        document.getElementById('col-form-activo').classList.remove('d-none');
        document.getElementById('col-tabla-activos').className = 'col-lg-8';
    } else {
        document.getElementById('col-form-activo').classList.add('d-none');
        document.getElementById('col-tabla-activos').className = 'col-lg-12';
    }

    // Catálogos maestros y Auditoría de Seguridad: solo ADMIN
    if (esAdmin()) {
        document.getElementById('col-form-categoria').classList.remove('d-none');
        document.getElementById('col-tabla-categorias').className = 'col-lg-8';
        document.getElementById('col-form-area').classList.remove('d-none');
        document.getElementById('col-tabla-areas').className = 'col-lg-8';
        document.getElementById('tab-auditoria-item').classList.remove('d-none');
    } else {
        document.querySelectorAll('.col-admin-only').forEach(el => el.classList.add('d-none'));
    }

    if (u.rol === 'ROLE_BENEFICIARIO') {
        document.getElementById('titulo-tabla-solicitudes').textContent = 'Mis Solicitudes de Préstamo';
        document.getElementById('sol-distrito').value = u.distrito || 'Huancayo';
    } else {
        document.getElementById('titulo-tabla-solicitudes').textContent = 'Gestión de Préstamos en Huancayo';
    }

    // Fecha por defecto de devolución (+30 días)
    const fechaSug = new Date();
    fechaSug.setDate(fechaSug.getDate() + 30);
    document.getElementById('sol-devolucion').value = fechaSug.toISOString().split('T')[0];
}

// ============================================================================
// CARGA DE MÉTRICAS E IMPACTO SOCIAL
// ============================================================================
async function cargarEstadisticas() {
    try {
        const stats = await fetchJson('/api/activos/estadisticas');
        document.getElementById('kpi-total').textContent = stats.totalActivos;
        document.getElementById('kpi-catalogos').textContent = `${stats.totalCategorias} categorías · ${stats.totalAreas} sedes`;
        document.getElementById('kpi-disponibles').textContent = stats.disponibles;
        document.getElementById('kpi-reacond').textContent = `En reacond.: ${stats.enReacondicionamiento} · De baja: ${stats.deBaja}`;
        document.getElementById('kpi-prestamo').textContent = stats.enPrestamo;
        document.getElementById('kpi-solicitudes').textContent = `Pendientes: ${stats.solicitudesPendientes} · Devueltos: ${stats.prestamosDevueltos}`;
        const ahorro = Number(stats.ahorroSocialUsd || 0).toLocaleString('en-US', {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
        document.getElementById('kpi-ahorro').textContent = `$${ahorro}`;
        document.getElementById('kpi-beneficiarios').textContent = `${stats.beneficiariosRegistrados} beneficiarios registrados`;
    } catch (err) {
        console.error('Error cargando estadísticas:', err);
    }
}

// ============================================================================
// CATEGORÍAS Y SEDES HUANCAYO
// ============================================================================
async function cargarCategorias() {
    const categorias = await fetchJson('/api/categorias');
    estadoApp.categorias = categorias;

    const selectForm = document.getElementById('activo-categoria');
    const selectFiltro = document.getElementById('filtro-categoria');
    const valForm = selectForm.value;
    const valFiltro = selectFiltro.value;

    const opts = categorias.map(c => `<option value="${c.id}">${escapeHtml(c.nombre)}</option>`).join('');
    selectForm.innerHTML = `<option value="">Seleccione...</option>${opts}`;
    selectFiltro.innerHTML = `<option value="">Todas las categorías</option>${opts}`;
    selectForm.value = valForm;
    selectFiltro.value = valFiltro;

    const tbody = document.getElementById('lista-categorias');
    if (categorias.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-3">Sin categorías registradas</td></tr>`;
        return;
    }

    tbody.innerHTML = categorias.map(c => `
        <tr>
            <td>${c.id}</td>
            <td class="fw-semibold">${escapeHtml(c.nombre)}</td>
            <td class="small text-muted">${escapeHtml(c.descripcion || '-')}</td>
            <td class="text-center"><span class="badge bg-secondary">${c.totalActivos}</span></td>
            <td class="text-center">
                <span class="badge ${c.activo ? 'bg-success' : 'bg-secondary'}">${c.activo ? 'Activa' : 'Inactiva'}</span>
            </td>
            ${esAdmin() ? `
            <td class="text-center">
                <button type="button" class="btn btn-sm btn-outline-primary me-1" data-action="editar-cat" data-id="${c.id}">Editar</button>
                <button type="button" class="btn btn-sm btn-outline-danger" data-action="eliminar-cat" data-id="${c.id}">Eliminar</button>
            </td>` : ''}
        </tr>
    `).join('');
}

async function cargarAreas() {
    const areas = await fetchJson('/api/areas');
    estadoApp.areas = areas;

    const selectForm = document.getElementById('activo-area');
    const selectFiltro = document.getElementById('filtro-area');
    const valForm = selectForm.value;
    const valFiltro = selectFiltro.value;

    const opts = areas.map(a => `<option value="${a.id}">${escapeHtml(a.nombre)}</option>`).join('');
    selectForm.innerHTML = `<option value="">Seleccione...</option>${opts}`;
    selectFiltro.innerHTML = `<option value="">Todas las sedes</option>${opts}`;
    selectForm.value = valForm;
    selectFiltro.value = valFiltro;

    const tbody = document.getElementById('lista-areas');
    if (areas.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-3">Sin sedes registradas</td></tr>`;
        return;
    }

    tbody.innerHTML = areas.map(a => `
        <tr>
            <td>${a.id}</td>
            <td class="fw-semibold">${escapeHtml(a.nombre)}</td>
            <td class="small">${escapeHtml(a.ubicacion)}</td>
            <td class="small text-muted">${escapeHtml(a.responsable)}</td>
            <td class="text-center"><span class="badge bg-secondary">${a.totalActivos}</span></td>
            ${esAdmin() ? `
            <td class="text-center">
                <button type="button" class="btn btn-sm btn-outline-primary me-1" data-action="editar-area" data-id="${a.id}">Editar</button>
                <button type="button" class="btn btn-sm btn-outline-danger" data-action="eliminar-area" data-id="${a.id}">Eliminar</button>
            </td>` : ''}
        </tr>
    `).join('');
}

// ============================================================================
// INVENTARIO SOLIDARIO (ACTIVOS)
// ============================================================================
function claseBadgeEstado(estado) {
    if (estado === 'Disponible') return 'badge-estado badge-disponible';
    if (estado === 'En Préstamo') return 'badge-estado badge-prestamo';
    if (estado === 'En Reacondicionamiento') return 'badge-estado badge-reacondicionamiento';
    return 'badge-estado badge-baja';
}

async function cargarActivos() {
    const params = new URLSearchParams({
        page: estadoApp.page,
        size: estadoApp.size,
        sortBy: estadoApp.sortBy,
        direction: estadoApp.direction
    });

    const q = document.getElementById('filtro-q').value.trim();
    const catId = document.getElementById('filtro-categoria').value;
    const areaId = document.getElementById('filtro-area').value;
    const estado = document.getElementById('filtro-estado').value;

    if (q) params.set('q', q);
    if (catId) params.set('categoriaId', catId);
    if (areaId) params.set('areaId', areaId);
    if (estado) params.set('estado', estado);

    const data = await fetchJson(`/api/activos?${params.toString()}`);
    estadoApp.activosPagina = data.content || [];
    estadoApp.totalPages = Math.max(data.totalPages || 1, 1);

    document.getElementById('resumen-paginacion').textContent =
        `Mostrando ${estadoApp.activosPagina.length} de ${data.totalElements} recursos`;
    document.getElementById('texto-pagina').textContent =
        `Página ${data.number + 1} de ${estadoApp.totalPages}`;
    document.getElementById('btn-prev-page').disabled = data.first;
    document.getElementById('btn-next-page').disabled = data.last;

    const tbody = document.getElementById('lista-activos');
    if (estadoApp.activosPagina.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-muted py-4">No se encontraron recursos con los filtros aplicados.</td></tr>`;
        return;
    }

    tbody.innerHTML = estadoApp.activosPagina.map(a => {
        const botones = [];
        if (a.estado === 'Disponible') {
            botones.push(`<button type="button" class="btn btn-sm btn-success" data-action="prestar-activo" data-id="${a.id}">Solicitar</button>`);
        }
        if (puedeGestionarInventario()) {
            botones.push(`<button type="button" class="btn btn-sm btn-outline-primary" data-action="editar-activo" data-id="${a.id}">Editar</button>`);
        }
        if (esAdmin()) {
            botones.push(`<button type="button" class="btn btn-sm btn-outline-danger" data-action="eliminar-activo" data-id="${a.id}">Eliminar</button>`);
        }
        const accionesHtml = botones.length > 0
            ? `<div class="d-flex justify-content-center gap-1 flex-wrap">${botones.join('')}</div>`
            : '<span class="small text-muted">—</span>';

        return `
            <tr>
                <td class="fw-semibold text-nowrap">${escapeHtml(a.codigoPatrimonial)}</td>
                <td>
                    <div class="fw-semibold">${escapeHtml(a.equipo)}</div>
                    <small class="text-muted">${escapeHtml(a.marca)}${a.observaciones ? ' · ' + escapeHtml(a.observaciones) : ''}</small>
                </td>
                <td class="small">${escapeHtml(a.categoriaNombre)}</td>
                <td class="small">${escapeHtml(a.areaNombre)}</td>
                <td><span class="${claseBadgeEstado(a.estado)}">${escapeHtml(a.estado)}</span></td>
                <td class="text-end text-nowrap">$${Number(a.costoUsd || 0).toFixed(2)}</td>
                <td class="text-center">${accionesHtml}</td>
            </tr>
        `;
    }).join('');
}

async function cargarSelectorDisponibles() {
    const data = await fetchJson('/api/activos?estado=Disponible&size=100&page=0&sortBy=id&direction=asc');
    estadoApp.activosDisponibles = data.content || [];
    const sel = document.getElementById('sol-activo');
    const actual = sel.value;
    sel.innerHTML = `<option value="">Seleccione un recurso disponible...</option>` +
        estadoApp.activosDisponibles.map(a =>
            `<option value="${a.id}">${escapeHtml(a.codigoPatrimonial)} — ${escapeHtml(a.equipo)} (${escapeHtml(a.areaNombre)})</option>`
        ).join('');
    if (actual) sel.value = actual;
}

function editarActivo(id) {
    const a = estadoApp.activosPagina.find(item => item.id === id);
    if (!a) return;
    document.getElementById('activo-id').value = a.id;
    document.getElementById('activo-codigo').value = a.codigoPatrimonial;
    document.getElementById('activo-marca').value = a.marca;
    document.getElementById('activo-equipo').value = a.equipo;
    document.getElementById('activo-categoria').value = a.categoriaId;
    document.getElementById('activo-area').value = a.areaId;
    document.getElementById('activo-estado').value = a.estado;
    document.getElementById('activo-costo').value = a.costoUsd;
    document.getElementById('activo-serie').value = a.numeroSerie || '';
    document.getElementById('activo-fecha').value = a.fechaAdquisicion || '';
    document.getElementById('activo-obs').value = a.observaciones || '';

    document.getElementById('titulo-form-activo').textContent = `Editar ${a.codigoPatrimonial}`;
    document.getElementById('modo-form-activo').textContent = 'Actualizando';
    document.getElementById('btn-guardar-activo').textContent = 'Actualizar Recurso';
    document.getElementById('btn-cancelar-activo').classList.remove('d-none');
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function resetFormActivo() {
    document.getElementById('form-activo').reset();
    document.getElementById('activo-id').value = '';
    document.getElementById('activo-costo').value = '0.00';
    document.getElementById('titulo-form-activo').textContent = 'Nuevo Recurso';
    document.getElementById('modo-form-activo').textContent = 'Registrar';
    document.getElementById('btn-guardar-activo').textContent = 'Registrar Recurso';
    document.getElementById('btn-cancelar-activo').classList.add('d-none');
}

async function guardarActivo(e) {
    e.preventDefault();
    const id = document.getElementById('activo-id').value;
    const payload = {
        codigoPatrimonial: document.getElementById('activo-codigo').value.trim(),
        marca: document.getElementById('activo-marca').value.trim(),
        equipo: document.getElementById('activo-equipo').value.trim(),
        categoriaId: Number(document.getElementById('activo-categoria').value),
        areaId: Number(document.getElementById('activo-area').value),
        estado: document.getElementById('activo-estado').value,
        costoUsd: Number(document.getElementById('activo-costo').value),
        numeroSerie: document.getElementById('activo-serie').value.trim() || null,
        fechaAdquisicion: document.getElementById('activo-fecha').value || null,
        observaciones: document.getElementById('activo-obs').value.trim() || null
    };

    try {
        if (id) {
            await fetchJson(`/api/activos/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            mostrarAlerta('Recurso solidario actualizado correctamente.');
        } else {
            await fetchJson('/api/activos', { method: 'POST', body: JSON.stringify(payload) });
            mostrarAlerta('Nuevo recurso solidario registrado en el catálogo.');
        }
        resetFormActivo();
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

async function eliminarActivo(id) {
    if (!confirm('¿Desea eliminar este recurso solidario del inventario?')) return;
    try {
        await fetchJson(`/api/activos/${id}`, { method: 'DELETE' });
        mostrarAlerta('Recurso eliminado correctamente.', 'warning');
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

// ============================================================================
// SOLICITUDES DE PRÉSTAMO SOLIDARIO
// ============================================================================
function claseBadgeSolicitud(estado) {
    if (estado === 'Pendiente') return 'badge-estado badge-pendiente';
    if (estado === 'Aprobada') return 'badge-estado badge-aprobada';
    if (estado === 'Devuelta') return 'badge-estado badge-devuelta';
    return 'badge-estado badge-rechazada';
}

async function cargarSolicitudes() {
    const estado = document.getElementById('filtro-estado-sol').value;
    const url = estado ? `/api/solicitudes?estado=${encodeURIComponent(estado)}` : '/api/solicitudes';
    const lista = await fetchJson(url);
    estadoApp.solicitudes = lista;

    const tbody = document.getElementById('lista-solicitudes');
    if (lista.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-muted py-4">No hay solicitudes registradas.</td></tr>`;
        return;
    }

    tbody.innerHTML = lista.map(s => {
        const botones = [];
        if (puedeGestionarInventario()) {
            if (s.estado === 'Pendiente') {
                botones.push(`<button type="button" class="btn btn-sm btn-success" data-action="aprobar-sol" data-id="${s.id}">Aprobar</button>`);
                botones.push(`<button type="button" class="btn btn-sm btn-outline-danger" data-action="rechazar-sol" data-id="${s.id}">Rechazar</button>`);
            } else if (s.estado === 'Aprobada') {
                botones.push(`<button type="button" class="btn btn-sm btn-primary" data-action="devolver-sol" data-id="${s.id}">Devolver</button>`);
            }
        }
        if ((estadoApp.usuario.id === s.usuarioId && s.estado === 'Pendiente') || (esAdmin() && s.estado !== 'Aprobada')) {
            botones.push(`<button type="button" class="btn btn-sm btn-outline-secondary" data-action="cancelar-sol" data-id="${s.id}">Cancelar</button>`);
        }

        const accionesHtml = botones.length > 0
            ? `<div class="d-flex justify-content-center gap-1 flex-wrap">${botones.join('')}</div>`
            : '<span class="small text-muted">—</span>';

        return `
            <tr>
                <td class="fw-semibold">#${s.id}</td>
                <td>
                    <div class="fw-semibold">${escapeHtml(s.codigoPatrimonial)}</div>
                    <small class="text-muted">${escapeHtml(s.equipo)}</small>
                </td>
                <td>
                    <div class="fw-semibold">${escapeHtml(s.solicitanteNombre)}</div>
                    <small class="text-muted">${escapeHtml(s.institucionEducativa)}</small>
                    <div class="small fst-italic text-secondary">${escapeHtml(s.motivo)}</div>
                </td>
                <td class="small">${escapeHtml(s.distrito)}</td>
                <td>
                    <span class="${claseBadgeSolicitud(s.estado)}">${escapeHtml(s.estado)}</span>
                    ${s.observacionGestion ? `<div class="small text-muted mt-1">${escapeHtml(s.observacionGestion)}</div>` : ''}
                </td>
                <td class="small text-nowrap">${escapeHtml(s.fechaDevolucionEstimada)}</td>
                <td class="text-center">${accionesHtml}</td>
            </tr>
        `;
    }).join('');
}

async function crearSolicitud(e) {
    e.preventDefault();
    const payload = {
        activoId: Number(document.getElementById('sol-activo').value),
        institucionEducativa: document.getElementById('sol-ie').value.trim(),
        distrito: document.getElementById('sol-distrito').value,
        fechaDevolucionEstimada: document.getElementById('sol-devolucion').value,
        motivo: document.getElementById('sol-motivo').value.trim()
    };

    try {
        await fetchJson('/api/solicitudes', { method: 'POST', body: JSON.stringify(payload) });
        document.getElementById('form-solicitud').reset();
        const fechaSug = new Date();
        fechaSug.setDate(fechaSug.getDate() + 30);
        document.getElementById('sol-devolucion').value = fechaSug.toISOString().split('T')[0];
        mostrarAlerta('Solicitud de préstamo solidario registrada correctamente.');
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

async function cambiarEstadoSolicitud(id, nuevoEstado) {
    const observacion = prompt(`Observación para marcar solicitud #${id} como "${nuevoEstado}" (opcional):`, '') ?? '';
    try {
        await fetchJson(`/api/solicitudes/${id}/estado`, {
            method: 'PATCH',
            body: JSON.stringify({ estado: nuevoEstado, observacionGestion: observacion })
        });
        mostrarAlerta(`Solicitud #${id} actualizada a "${nuevoEstado}".`);
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

async function cancelarSolicitud(id) {
    if (!confirm(`¿Desea cancelar/eliminar la solicitud #${id}?`)) return;
    try {
        await fetchJson(`/api/solicitudes/${id}`, { method: 'DELETE' });
        mostrarAlerta(`Solicitud #${id} cancelada.`, 'warning');
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

// ============================================================================
// CATEGORÍAS Y SEDES (CRUD ADMIN)
// ============================================================================
function editarCategoria(id) {
    const c = estadoApp.categorias.find(item => item.id === id);
    if (!c) return;
    document.getElementById('categoria-id').value = c.id;
    document.getElementById('categoria-nombre').value = c.nombre;
    document.getElementById('categoria-desc').value = c.descripcion || '';
    document.getElementById('categoria-activo').checked = Boolean(c.activo);
    document.getElementById('titulo-form-categoria').textContent = `Editar Categoría #${c.id}`;
    document.getElementById('modo-form-categoria').textContent = 'Actualizando';
    document.getElementById('btn-guardar-categoria').textContent = 'Actualizar Categoría';
    document.getElementById('btn-cancelar-categoria').classList.remove('d-none');
}

function resetFormCategoria() {
    document.getElementById('form-categoria').reset();
    document.getElementById('categoria-id').value = '';
    document.getElementById('categoria-activo').checked = true;
    document.getElementById('titulo-form-categoria').textContent = 'Nueva Categoría';
    document.getElementById('modo-form-categoria').textContent = 'Registrar';
    document.getElementById('btn-guardar-categoria').textContent = 'Guardar Categoría';
    document.getElementById('btn-cancelar-categoria').classList.add('d-none');
}

async function guardarCategoria(e) {
    e.preventDefault();
    const id = document.getElementById('categoria-id').value;
    const payload = {
        nombre: document.getElementById('categoria-nombre').value.trim(),
        descripcion: document.getElementById('categoria-desc').value.trim() || null,
        activo: document.getElementById('categoria-activo').checked
    };
    try {
        if (id) {
            await fetchJson(`/api/categorias/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            mostrarAlerta('Categoría actualizada correctamente.');
        } else {
            await fetchJson('/api/categorias', { method: 'POST', body: JSON.stringify(payload) });
            mostrarAlerta('Categoría registrada correctamente.');
        }
        resetFormCategoria();
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

async function eliminarCategoria(id) {
    if (!confirm('¿Desea eliminar esta categoría?')) return;
    try {
        await fetchJson(`/api/categorias/${id}`, { method: 'DELETE' });
        mostrarAlerta('Categoría eliminada.', 'warning');
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

function editarArea(id) {
    const a = estadoApp.areas.find(item => item.id === id);
    if (!a) return;
    document.getElementById('area-id').value = a.id;
    document.getElementById('area-nombre').value = a.nombre;
    document.getElementById('area-ubicacion').value = a.ubicacion;
    document.getElementById('area-responsable').value = a.responsable;
    document.getElementById('titulo-form-area').textContent = `Editar Sede #${a.id}`;
    document.getElementById('modo-form-area').textContent = 'Actualizando';
    document.getElementById('btn-guardar-area').textContent = 'Actualizar Sede';
    document.getElementById('btn-cancelar-area').classList.remove('d-none');
}

function resetFormArea() {
    document.getElementById('form-area').reset();
    document.getElementById('area-id').value = '';
    document.getElementById('titulo-form-area').textContent = 'Nueva Sede';
    document.getElementById('modo-form-area').textContent = 'Registrar';
    document.getElementById('btn-guardar-area').textContent = 'Guardar Sede';
    document.getElementById('btn-cancelar-area').classList.add('d-none');
}

async function guardarArea(e) {
    e.preventDefault();
    const id = document.getElementById('area-id').value;
    const payload = {
        nombre: document.getElementById('area-nombre').value.trim(),
        ubicacion: document.getElementById('area-ubicacion').value.trim(),
        responsable: document.getElementById('area-responsable').value.trim()
    };
    try {
        if (id) {
            await fetchJson(`/api/areas/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            mostrarAlerta('Sede actualizada correctamente.');
        } else {
            await fetchJson('/api/areas', { method: 'POST', body: JSON.stringify(payload) });
            mostrarAlerta('Sede registrada correctamente.');
        }
        resetFormArea();
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

async function eliminarArea(id) {
    if (!confirm('¿Desea eliminar esta sede?')) return;
    try {
        await fetchJson(`/api/areas/${id}`, { method: 'DELETE' });
        mostrarAlerta('Sede eliminada.', 'warning');
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

// ============================================================================
// BITÁCORA DE AUDITORÍA (SOLO ROLE_ADMIN)
// ============================================================================
function claseEventoAuditoria(evento) {
    if (!evento) return 'badge-audit-ok';
    if (evento.includes('BLOQUEADO') || evento.includes('403') || evento.includes('FALLIDO')) {
        return 'badge-audit-danger';
    }
    if (evento.includes('ELIMINAR') || evento.includes('ELIMINADA')) {
        return 'badge-audit-warn';
    }
    return 'badge-audit-ok';
}

async function cargarAuditoria() {
    if (!esAdmin()) return;
    const registros = await fetchJson('/api/auditoria');
    const tbody = document.getElementById('lista-auditoria');
    if (registros.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-muted py-3">Sin eventos registrados.</td></tr>`;
        return;
    }
    tbody.innerHTML = registros.map(r => {
        const fecha = r.fechaHora ? r.fechaHora.replace('T', ' ').substring(0, 19) : '';
        return `
            <tr>
                <td class="text-nowrap">${escapeHtml(fecha)}</td>
                <td class="fw-semibold">${escapeHtml(r.usuario)}</td>
                <td><span class="badge bg-secondary-subtle text-dark">${escapeHtml(r.rol)}</span></td>
                <td><span class="badge ${claseEventoAuditoria(r.evento)}">${escapeHtml(r.evento)}</span></td>
                <td class="text-nowrap"><code>${escapeHtml(r.recurso || '')}</code></td>
                <td>${escapeHtml(r.detalle || '')}</td>
                <td class="text-nowrap text-muted">${escapeHtml(r.ipOrigen || '')}</td>
            </tr>
        `;
    }).join('');
}

async function refrescarTodo() {
    const tareas = [
        cargarEstadisticas(),
        cargarCategorias(),
        cargarAreas(),
        cargarActivos(),
        cargarSelectorDisponibles(),
        cargarSolicitudes()
    ];
    if (esAdmin()) {
        tareas.push(cargarAuditoria());
    }
    await Promise.all(tareas);
}

async function cerrarSesion() {
    try {
        await fetchJson('/api/auth/logout', { method: 'POST' });
    } catch {
        // Redirigir de todos modos
    }
    window.location.href = '/login.html';
}

// ============================================================================
// INICIALIZACIÓN Y DELEGACIÓN DE EVENTOS (SIN INLINE HANDLERS)
// ============================================================================
document.addEventListener('DOMContentLoaded', async () => {
    aplicarPreferenciasAccesibilidad();

    try {
        estadoApp.usuario = await fetchJson('/api/auth/me');
    } catch {
        window.location.href = '/login.html';
        return;
    }

    configurarPermisosInterfaz();
    await refrescarTodo();

    // Accesibilidad y sesión
    document.getElementById('btn-texto-grande').addEventListener('click', () => {
        const activo = document.body.classList.toggle('modo-texto-grande');
        localStorage.setItem('fds_texto_grande', activo ? '1' : '0');
    });
    document.getElementById('btn-alto-contraste').addEventListener('click', () => {
        const activo = document.body.classList.toggle('modo-alto-contraste');
        localStorage.setItem('fds_alto_contraste', activo ? '1' : '0');
    });
    document.getElementById('btn-cerrar-sesion').addEventListener('click', cerrarSesion);

    // Formularios
    document.getElementById('form-activo').addEventListener('submit', guardarActivo);
    document.getElementById('btn-cancelar-activo').addEventListener('click', resetFormActivo);
    document.getElementById('form-solicitud').addEventListener('submit', crearSolicitud);
    document.getElementById('form-categoria').addEventListener('submit', guardarCategoria);
    document.getElementById('btn-cancelar-categoria').addEventListener('click', resetFormCategoria);
    document.getElementById('form-area').addEventListener('submit', guardarArea);
    document.getElementById('btn-cancelar-area').addEventListener('click', resetFormArea);

    // Filtros y paginación
    document.getElementById('filtro-q').addEventListener('input', () => {
        clearTimeout(debounceTimer);
        debounceTimer = setTimeout(() => { estadoApp.page = 0; cargarActivos(); }, 250);
    });
    ['filtro-categoria', 'filtro-area', 'filtro-estado'].forEach(id => {
        document.getElementById(id).addEventListener('change', () => { estadoApp.page = 0; cargarActivos(); });
    });
    document.getElementById('filtro-size').addEventListener('change', e => {
        estadoApp.size = Number(e.target.value);
        estadoApp.page = 0;
        cargarActivos();
    });
    document.getElementById('filtro-sort').addEventListener('change', e => {
        const [campo, dir] = e.target.value.split(',');
        estadoApp.sortBy = campo;
        estadoApp.direction = dir;
        estadoApp.page = 0;
        cargarActivos();
    });
    document.getElementById('btn-limpiar-filtros').addEventListener('click', () => {
        document.getElementById('filtro-q').value = '';
        document.getElementById('filtro-categoria').value = '';
        document.getElementById('filtro-area').value = '';
        document.getElementById('filtro-estado').value = '';
        estadoApp.page = 0;
        cargarActivos();
    });
    document.getElementById('btn-prev-page').addEventListener('click', () => {
        if (estadoApp.page > 0) { estadoApp.page--; cargarActivos(); }
    });
    document.getElementById('btn-next-page').addEventListener('click', () => {
        if (estadoApp.page + 1 < estadoApp.totalPages) { estadoApp.page++; cargarActivos(); }
    });
    document.getElementById('filtro-estado-sol').addEventListener('change', cargarSolicitudes);
    document.getElementById('btn-refrescar-auditoria').addEventListener('click', cargarAuditoria);

    // Delegación segura de eventos en tablas
    document.getElementById('lista-activos').addEventListener('click', e => {
        const btn = e.target.closest('button[data-action]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        if (btn.dataset.action === 'editar-activo') editarActivo(id);
        if (btn.dataset.action === 'eliminar-activo') eliminarActivo(id);
        if (btn.dataset.action === 'prestar-activo') {
            document.getElementById('sol-activo').value = String(id);
            bootstrap.Tab.getOrCreateInstance(document.getElementById('tab-solicitudes-btn')).show();
            document.getElementById('sol-ie').focus();
        }
    });

    document.getElementById('lista-solicitudes').addEventListener('click', e => {
        const btn = e.target.closest('button[data-action]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        if (btn.dataset.action === 'aprobar-sol') cambiarEstadoSolicitud(id, 'Aprobada');
        if (btn.dataset.action === 'rechazar-sol') cambiarEstadoSolicitud(id, 'Rechazada');
        if (btn.dataset.action === 'devolver-sol') cambiarEstadoSolicitud(id, 'Devuelta');
        if (btn.dataset.action === 'cancelar-sol') cancelarSolicitud(id);
    });

    document.getElementById('lista-categorias').addEventListener('click', e => {
        const btn = e.target.closest('button[data-action]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        if (btn.dataset.action === 'editar-cat') editarCategoria(id);
        if (btn.dataset.action === 'eliminar-cat') eliminarCategoria(id);
    });

    document.getElementById('lista-areas').addEventListener('click', e => {
        const btn = e.target.closest('button[data-action]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        if (btn.dataset.action === 'editar-area') editarArea(id);
        if (btn.dataset.action === 'eliminar-area') eliminarArea(id);
    });
});
