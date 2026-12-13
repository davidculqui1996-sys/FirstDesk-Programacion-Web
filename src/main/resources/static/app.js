/**
 * Cliente frontend de FirstDesk Social - Huancayo.
 * Maneja autenticación de sesión, token CSRF, escape HTML, modales de validación
 * y autocompletado inteligente para agilizar el registro de equipos y préstamos.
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
    solicitudes: [],
    usuarios: [],
    institucionesSugeridas: [],
    sugerenciasCatalogo: {
        siguienteCodigo: 'FDS-HYO-001',
        marcas: [],
        equiposSimilares: []
    },
    activoPreseleccionado: null
};

let debounceTimer = null;
let modalGestion = null;
let modalConfirmacion = null;
let accionConfirmadaCallback = null;
let sincronizando = false;
let ultimaSincronizacionMs = 0;
const INTERVALO_SYNC_MS = 12000;
const THROTTLE_FOCO_MS = 1500;

const SUGERENCIAS_GESTION = {
    Aprobada: [
        'Entregado con acta solidaria y verificación de identidad',
        'Préstamo aprobado para periodo académico vigente',
        'Equipo entregado completo con cargador y accesorios'
    ],
    Devuelta: [
        'Devuelto en buen estado, completo y operativo',
        'Equipo verificado sin daños, habilitado para nuevo préstamo',
        'Devolución registrada en sede con acta de conformidad'
    ],
    Rechazada: [
        'Recurso priorizado para solicitud anterior en la misma sede',
        'Motivo o institución educativa pendiente de verificación',
        'Equipo reservado temporalmente para mantenimiento preventivo'
    ]
};

const ICONOS_EQUIPO = {
    laptop: {
        etiqueta: 'Laptop / Portátil',
        clase: 'equip-icon-laptop',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="12" rx="2"/><path d="M2 20h20"/></svg>'
    },
    tablet: {
        etiqueta: 'Tablet de Estudio',
        clase: 'equip-icon-tablet',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="2" width="16" height="20" rx="2.5"/><line x1="12" y1="18" x2="12.01" y2="18"/></svg>'
    },
    desktop: {
        etiqueta: 'PC / Monitor',
        clase: 'equip-icon-desktop',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/></svg>'
    },
    network: {
        etiqueta: 'Conectividad / Router',
        clase: 'equip-icon-network',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.55a11 11 0 0 1 14.08 0"/><path d="M1.42 9a16 16 0 0 1 21.16 0"/><path d="M8.53 16.11a6 6 0 0 1 6.95 0"/><line x1="12" y1="20" x2="12.01" y2="20"/></svg>'
    },
    printer: {
        etiqueta: 'Impresora Escolar',
        clase: 'equip-icon-printer',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><polyline points="6 9 6 2 18 2 18 9"/><path d="M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2"/><rect x="6" y="14" width="12" height="8"/></svg>'
    },
    audio: {
        etiqueta: 'Audio / Periféricos',
        clase: 'equip-icon-audio',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M3 18v-6a9 9 0 0 1 18 0v6"/><path d="M21 19a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3zM3 19a2 2 0 0 0 2 2h1a2 2 0 0 0 2-2v-3a2 2 0 0 0-2-2H3z"/></svg>'
    },
    stem: {
        etiqueta: 'Robótica y STEM',
        clase: 'equip-icon-stem',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="4" width="16" height="16" rx="2"/><rect x="9" y="9" width="6" height="6"/><line x1="9" y1="1" x2="9" y2="4"/><line x1="15" y1="1" x2="15" y2="4"/><line x1="9" y1="20" x2="9" y2="23"/><line x1="15" y1="20" x2="15" y2="23"/><line x1="20" y1="9" x2="23" y2="9"/><line x1="20" y1="14" x2="23" y2="14"/><line x1="1" y1="9" x2="4" y2="9"/><line x1="1" y1="14" x2="4" y2="14"/></svg>'
    },
    book: {
        etiqueta: 'Guías / Material Digital',
        clase: 'equip-icon-book',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/></svg>'
    },
    default: {
        etiqueta: 'Equipo Tecnológico',
        clase: 'equip-icon-default',
        svg: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/></svg>'
    }
};

function detectarTipoEquipo(nombreEquipo, categoriaNombre = '') {
    const texto = `${nombreEquipo || ''} ${categoriaNombre || ''}`.toLowerCase();
    if (/laptop|port[aá]til|notebook|thinkpad|latitude|probook|chromebook/.test(texto)) return ICONOS_EQUIPO.laptop;
    if (/tablet|ipad|galaxy tab|tab m/.test(texto)) return ICONOS_EQUIPO.tablet;
    if (/monitor|escritorio|desktop|prodesk|\bpc\b|computadora|all-in-one/.test(texto)) return ICONOS_EQUIPO.desktop;
    if (/router|wi-?fi|4g|lte|conectividad|repetidor|switch|m[oó]dem|red/.test(texto)) return ICONOS_EQUIPO.network;
    if (/impresora|ecotank|multifunci[oó]n|esc[aá]ner|printer/.test(texto)) return ICONOS_EQUIPO.printer;
    if (/aud[ií]fono|audio|webcam|c[aá]mara|perif[eé]rico|teclado|mouse|headset|micr[oó]fono/.test(texto)) return ICONOS_EQUIPO.audio;
    if (/rob[oó]tica|arduino|stem|sensor|microchip|electr[oó]nica|placa/.test(texto)) return ICONOS_EQUIPO.stem;
    if (/gu[ií]a|libro|usb|did[aá]ctico|editorial|manual|biblioteca/.test(texto)) return ICONOS_EQUIPO.book;
    return ICONOS_EQUIPO.default;
}

function renderIconoEquipoHtml(nombreEquipo, categoriaNombre = '', compacto = false) {
    const tipo = detectarTipoEquipo(nombreEquipo, categoriaNombre);
    const extra = compacto ? ' equip-icon-sm' : '';
    return `<span class="equip-icon-badge ${tipo.clase}${extra}" title="${escapeHtml(tipo.etiqueta)}" aria-hidden="true">${tipo.svg}</span>`;
}

function actualizarPreviewIconoActivo() {
    const box = document.getElementById('preview-icono-activo');
    if (!box) return;
    const eq = document.getElementById('activo-equipo').value.trim();
    const selCat = document.getElementById('activo-categoria');
    const catTexto = selCat && selCat.selectedOptions[0] ? selCat.selectedOptions[0].textContent : '';
    if (!eq && !selCat.value) {
        box.classList.add('d-none');
        return;
    }
    const tipo = detectarTipoEquipo(eq, selCat.value ? catTexto : '');
    box.innerHTML = `${renderIconoEquipoHtml(eq, selCat.value ? catTexto : '', true)}<span>Tipo detectado: <strong>${escapeHtml(tipo.etiqueta)}</strong></span>`;
    box.classList.remove('d-none');
}

function actualizarPreviewIconoSolicitud() {
    const box = document.getElementById('preview-icono-solicitud');
    if (!box) return;
    const id = document.getElementById('sol-activo').value;
    const activo = estadoApp.activosDisponibles.find(a => String(a.id) === String(id));
    if (!activo) {
        box.classList.add('d-none');
        return;
    }
    const tipo = detectarTipoEquipo(activo.equipo, activo.categoriaNombre);
    box.innerHTML = `${renderIconoEquipoHtml(activo.equipo, activo.categoriaNombre, true)}<span><strong>${escapeHtml(tipo.etiqueta)}</strong> · ${escapeHtml(activo.marca)} · ${escapeHtml(activo.areaNombre)}</span>`;
    box.classList.remove('d-none');
}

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

function hoyIso() {
    return new Date().toISOString().split('T')[0];
}

function fechaMasDiasIso(dias) {
    const d = new Date();
    d.setDate(d.getDate() + dias);
    return d.toISOString().split('T')[0];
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
        cache: 'no-store',
        credentials: 'same-origin',
        headers
    });

    if (res.status === 401) {
        window.location.href = '/login.html?motivo=sesion';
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
    if (localStorage.getItem('fds_tema_v2') === 'oscuro') {
        document.body.classList.add('modo-oscuro');
    }
    actualizarEtiquetaTema('btn-tema-oscuro');
}

function actualizarEtiquetaTema(btnId) {
    const btn = document.getElementById(btnId);
    if (!btn) return;
    btn.textContent = document.body.classList.contains('modo-oscuro') ? 'Claro' : 'Oscuro';
}

function abrirConfirmacion(titulo, mensaje, textoBoton, callback) {
    document.getElementById('titulo-modal-confirmacion').textContent = titulo;
    document.getElementById('texto-modal-confirmacion').textContent = mensaje;
    document.getElementById('btn-aceptar-confirmacion').textContent = textoBoton || 'Confirmar';
    accionConfirmadaCallback = callback;
    modalConfirmacion.show();
}

function configurarPermisosInterfaz() {
    const u = estadoApp.usuario;
    document.getElementById('topbar-usuario').textContent = `${u.nombreCompleto} (${u.username}) · ${u.distrito}`;
    document.getElementById('topbar-rol').textContent = u.rolEtiqueta;

    if (puedeGestionarInventario()) {
        document.getElementById('col-form-activo').classList.remove('d-none');
        document.getElementById('col-tabla-activos').className = 'col-12 col-xl-8';
    } else {
        document.getElementById('col-form-activo').classList.add('d-none');
        document.getElementById('col-tabla-activos').className = 'col-12';
    }

    if (esAdmin()) {
        document.getElementById('col-form-categoria').classList.remove('d-none');
        document.getElementById('col-tabla-categorias').className = 'col-12 col-xl-8';
        document.getElementById('col-form-area').classList.remove('d-none');
        document.getElementById('col-tabla-areas').className = 'col-12 col-xl-8';
        document.getElementById('tab-usuarios-item').classList.remove('d-none');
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

    // Restringe fecha mínima a hoy, máxima a 180 días y propone +30 días por defecto
    const inputDev = document.getElementById('sol-devolucion');
    inputDev.min = hoyIso();
    inputDev.max = fechaMasDiasIso(180);
    inputDev.value = fechaMasDiasIso(30);
}

// ============================================================================
// SUGERENCIAS Y AUTOCOMPLETADO INTELIGENTE
// ============================================================================
async function cargarSugerenciasAutocompletado() {
    try {
        const [instituciones, catalogo] = await Promise.all([
            fetchJson('/api/solicitudes/instituciones'),
            fetchJson('/api/activos/sugerencias')
        ]);

        estadoApp.institucionesSugeridas = instituciones || [];
        estadoApp.sugerenciasCatalogo = catalogo || {
            siguienteCodigo: 'FDS-HYO-001',
            marcas: [],
            equiposSimilares: []
        };

        // 1. Datalist de instituciones educativas / comunidades en Préstamos Solidarios
        document.getElementById('sugerencias-instituciones').innerHTML =
            estadoApp.institucionesSugeridas
                .map(ie => `<option value="${escapeHtml(ie)}"></option>`)
                .join('');

        // 2. Datalist de marcas existentes en Recursos
        document.getElementById('sugerencias-marcas').innerHTML =
            (estadoApp.sugerenciasCatalogo.marcas || [])
                .map(m => `<option value="${escapeHtml(m)}"></option>`)
                .join('');

        // 3. Datalist y selector rápido de equipos similares para reutilizar características
        const plantillas = estadoApp.sugerenciasCatalogo.equiposSimilares || [];
        document.getElementById('sugerencias-equipos').innerHTML =
            plantillas
                .map(p => `<option value="${escapeHtml(p.equipo)}"></option>`)
                .join('');

        const selPlantilla = document.getElementById('activo-plantilla');
        if (selPlantilla) {
            selPlantilla.innerHTML = `<option value="">Seleccionar equipo existente como base...</option>` +
                plantillas.map((p, idx) =>
                    `<option value="${idx}">${escapeHtml(p.equipo)} (${escapeHtml(p.marca)} · $${Number(p.costoUsd || 0).toFixed(0)})</option>`
                ).join('');
        }

        // Actualiza placeholder del código con el siguiente correlativo sugerido
        const inputCodigo = document.getElementById('activo-codigo');
        if (inputCodigo && estadoApp.sugerenciasCatalogo.siguienteCodigo) {
            inputCodigo.placeholder = `Ej. ${estadoApp.sugerenciasCatalogo.siguienteCodigo}`;
        }
    } catch (err) {
        console.error('Error cargando sugerencias:', err);
    }
}

function aplicarPlantillaEquipo(plantilla, forzarTodos = true) {
    if (!plantilla) return;
    if (!document.getElementById('activo-id').value && !document.getElementById('activo-codigo').value.trim()) {
        document.getElementById('activo-codigo').value = estadoApp.sugerenciasCatalogo.siguienteCodigo || '';
    }
    if (forzarTodos || !document.getElementById('activo-equipo').value.trim()) {
        document.getElementById('activo-equipo').value = plantilla.equipo || '';
    }
    if (forzarTodos || !document.getElementById('activo-marca').value.trim()) {
        document.getElementById('activo-marca').value = plantilla.marca || '';
    }
    if (forzarTodos || !document.getElementById('activo-categoria').value) {
        document.getElementById('activo-categoria').value = String(plantilla.categoriaId || '');
    }
    if (forzarTodos || !document.getElementById('activo-area').value) {
        document.getElementById('activo-area').value = String(plantilla.areaId || '');
    }
    if (forzarTodos || Number(document.getElementById('activo-costo').value) === 0) {
        document.getElementById('activo-costo').value = Number(plantilla.costoUsd || 0).toFixed(2);
    }
    if (forzarTodos || !document.getElementById('activo-obs').value.trim()) {
        document.getElementById('activo-obs').value = plantilla.observaciones || '';
    }
    if (forzarTodos) {
        document.getElementById('activo-estado').value = 'Disponible';
        document.getElementById('activo-serie').value = '';
        document.getElementById('activo-fecha').value = hoyIso();
    }
}

function inferirDistritoPorInstitucion(textoIe) {
    if (!textoIe) return;
    const t = textoIe.toLowerCase();
    const mapa = [
        ['chilca', 'Chilca'],
        ['el tambo', 'El Tambo'],
        ['tambo', 'El Tambo'],
        ['justicia, paz y vida', 'El Tambo'],
        ['politécnico', 'El Tambo'],
        ['politecnico', 'El Tambo'],
        ['mariscal castilla', 'El Tambo'],
        ['pilcomayo', 'Pilcomayo'],
        ['cajas', 'San Agustín de Cajas'],
        ['huancán', 'Huancán'],
        ['huancan', 'Huancán'],
        ['sapallanga', 'Sapallanga'],
        ['santa isabel', 'Huancayo']
    ];
    for (const [clave, distrito] of mapa) {
        if (t.includes(clave)) {
            document.getElementById('sol-distrito').value = distrito;
            return;
        }
    }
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

    const optsTodas = categorias.map(c => `<option value="${c.id}">${escapeHtml(c.nombre)}</option>`).join('');
    const optsActivas = categorias
        .filter(c => c.activo)
        .map(c => `<option value="${c.id}">${escapeHtml(c.nombre)}</option>`)
        .join('');
    if (document.activeElement !== selectForm) {
        selectForm.innerHTML = `<option value="">Seleccione...</option>${optsActivas}`;
        if (valForm && !selectForm.querySelector(`option[value="${CSS.escape(valForm)}"]`)) {
            const catExistente = categorias.find(c => String(c.id) === String(valForm));
            if (catExistente) {
                const opt = document.createElement('option');
                opt.value = String(catExistente.id);
                opt.textContent = `${catExistente.nombre} (Inactiva)`;
                selectForm.appendChild(opt);
            }
        }
        selectForm.value = valForm;
    }
    if (document.activeElement !== selectFiltro) {
        selectFiltro.innerHTML = `<option value="">Todas las categorías</option>${optsTodas}`;
        selectFiltro.value = valFiltro;
    }

    const tbody = document.getElementById('lista-categorias');
    if (categorias.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-3">Sin categorías registradas</td></tr>`;
        return;
    }

    tbody.innerHTML = categorias.map(c => `
        <tr>
            <td data-label="Categoría">
                <div class="equip-row-cell">
                    ${renderIconoEquipoHtml('', c.nombre, true)}
                    <div>
                        <div class="fw-semibold">${escapeHtml(c.nombre)}</div>
                        <small class="text-muted">ID #${c.id}</small>
                    </div>
                </div>
            </td>
            <td data-label="Descripción" class="small text-muted cell-wrap">${escapeHtml(c.descripcion || '-')}</td>
            <td data-label="Recursos" class="text-center"><span class="badge bg-secondary">${c.totalActivos}</span></td>
            <td data-label="Estado" class="text-center">
                <span class="badge-estado ${c.activo ? 'badge-disponible' : 'badge-baja'}">${c.activo ? 'Activa' : 'Inactiva'}</span>
            </td>
            ${esAdmin() ? `
            <td data-label="Acciones" class="text-center td-acciones">
                <div class="acciones-grid">
                    <button type="button" class="btn btn-sm btn-outline-primary" data-action="editar-cat" data-id="${c.id}">Editar</button>
                    <button type="button" class="btn btn-sm btn-outline-danger" data-action="eliminar-cat" data-id="${c.id}">Eliminar</button>
                </div>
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
    if (document.activeElement !== selectForm) {
        selectForm.innerHTML = `<option value="">Seleccione...</option>${opts}`;
        selectForm.value = valForm;
    }
    if (document.activeElement !== selectFiltro) {
        selectFiltro.innerHTML = `<option value="">Todas las sedes</option>${opts}`;
        selectFiltro.value = valFiltro;
    }

    // Autocompletado de ubicaciones y responsables en formulario de sedes
    const ubicaciones = [...new Set(areas.map(a => a.ubicacion).filter(Boolean))];
    const responsables = [...new Set(areas.map(a => a.responsable).filter(Boolean))];
    document.getElementById('sugerencias-ubicaciones').innerHTML =
        ubicaciones.map(u => `<option value="${escapeHtml(u)}"></option>`).join('');
    document.getElementById('sugerencias-responsables').innerHTML =
        responsables.map(r => `<option value="${escapeHtml(r)}"></option>`).join('');

    const tbody = document.getElementById('lista-areas');
    if (areas.length === 0) {
        tbody.innerHTML = `<tr><td colspan="4" class="text-center text-muted py-3">Sin sedes registradas</td></tr>`;
        return;
    }

    tbody.innerHTML = areas.map(a => `
        <tr>
            <td data-label="Sede / Ubicación" class="cell-wrap">
                <div class="fw-semibold">${escapeHtml(a.nombre)} <span class="badge bg-secondary-subtle ms-1">#${a.id}</span></div>
                <small class="text-muted">${escapeHtml(a.ubicacion)}</small>
            </td>
            <td data-label="Responsable" class="small cell-wrap">${escapeHtml(a.responsable)}</td>
            <td data-label="Recursos" class="text-center"><span class="badge bg-secondary">${a.totalActivos}</span></td>
            ${esAdmin() ? `
            <td data-label="Acciones" class="text-center td-acciones">
                <div class="acciones-grid">
                    <button type="button" class="btn btn-sm btn-outline-primary" data-action="editar-area" data-id="${a.id}">Editar</button>
                    <button type="button" class="btn btn-sm btn-outline-danger" data-action="eliminar-area" data-id="${a.id}">Eliminar</button>
                </div>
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
        tbody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-4">No se encontraron recursos con los filtros aplicados.</td></tr>`;
        return;
    }

    tbody.innerHTML = estadoApp.activosPagina.map(a => {
        const botones = [];
        if (a.estado === 'Disponible' && !a.enRevision) {
            botones.push(`<button type="button" class="btn btn-sm btn-success" data-action="prestar-activo" data-id="${a.id}">Solicitar</button>`);
        }
        if (puedeGestionarInventario()) {
            botones.push(`<button type="button" class="btn btn-sm btn-outline-secondary" data-action="clonar-activo" data-id="${a.id}" title="Usar como base para registrar un equipo similar">Similar</button>`);
            botones.push(`<button type="button" class="btn btn-sm btn-outline-primary" data-action="editar-activo" data-id="${a.id}">Editar</button>`);
        }
        if (esAdmin()) {
            botones.push(`<button type="button" class="btn btn-sm btn-outline-danger" data-action="eliminar-activo" data-id="${a.id}">Eliminar</button>`);
        }
        const accionesHtml = botones.length > 0
            ? `<div class="acciones-grid">${botones.join('')}</div>`
            : (a.enRevision ? '<span class="small text-muted">En evaluación</span>' : '<span class="small text-muted">—</span>');

        const estadoCelda = a.enRevision
            ? `<span class="${claseBadgeEstado(a.estado)}">${escapeHtml(a.estado)}</span><div class="small text-warning fw-semibold mt-1">Solicitud en revisión</div>`
            : `<span class="${claseBadgeEstado(a.estado)}">${escapeHtml(a.estado)}</span>`;

        return `
            <tr>
                <td data-label="Recurso / Código" class="cell-wrap">
                    <div class="equip-row-cell">
                        ${renderIconoEquipoHtml(a.equipo, a.categoriaNombre)}
                        <div class="min-w-0">
                            <div class="d-flex flex-wrap align-items-center gap-1 mb-1">
                                <span class="badge bg-primary-subtle">${escapeHtml(a.codigoPatrimonial)}</span>
                                <span class="small text-muted">${escapeHtml(a.marca)}</span>
                            </div>
                            <div class="fw-semibold lh-sm">${escapeHtml(a.equipo)}</div>
                            ${a.observaciones ? `<small class="text-muted text-clamp-2 d-block mt-1" title="${escapeHtml(a.observaciones)}">${escapeHtml(a.observaciones)}</small>` : ''}
                        </div>
                    </div>
                </td>
                <td data-label="Categoría y Sede" class="small cell-wrap">
                    <div class="fw-semibold">${escapeHtml(a.categoriaNombre)}</div>
                    <div class="text-muted">${escapeHtml(a.areaNombre)}</div>
                </td>
                <td data-label="Estado"><div>${estadoCelda}</div></td>
                <td data-label="Valor" class="text-end fw-semibold text-nowrap">$${Number(a.costoUsd || 0).toFixed(2)}</td>
                <td data-label="Acciones" class="text-center td-acciones">${accionesHtml}</td>
            </tr>
        `;
    }).join('');
}

async function cargarSelectorDisponibles() {
    const data = await fetchJson('/api/activos?soloLibres=true&size=100&page=0&sortBy=id&direction=asc');
    estadoApp.activosDisponibles = data.content || [];
    const sel = document.getElementById('sol-activo');
    const preseleccion = estadoApp.activoPreseleccionado;
    estadoApp.activoPreseleccionado = null;

    if (document.activeElement === sel && !preseleccion) {
        return;
    }

    const actual = preseleccion || sel.value;
    if (estadoApp.activosDisponibles.length === 0) {
        sel.innerHTML = `<option value="">No hay recursos libres disponibles en este momento</option>`;
        return;
    }
    sel.innerHTML = `<option value="">Seleccione un recurso libre...</option>` +
        estadoApp.activosDisponibles.map(a =>
            `<option value="${a.id}">${escapeHtml(a.codigoPatrimonial)} — ${escapeHtml(a.equipo)} [${escapeHtml(a.categoriaNombre)}] · ${escapeHtml(a.areaNombre)}</option>`
        ).join('');
    if (actual && estadoApp.activosDisponibles.some(a => String(a.id) === String(actual))) {
        sel.value = String(actual);
    }
    actualizarPreviewIconoSolicitud();
}

function editarActivo(id) {
    const a = estadoApp.activosPagina.find(item => item.id === id);
    if (!a) return;
    document.getElementById('activo-id').value = a.id;
    document.getElementById('activo-codigo').value = a.codigoPatrimonial;
    document.getElementById('activo-marca').value = a.marca;
    document.getElementById('activo-equipo').value = a.equipo;
    const selCat = document.getElementById('activo-categoria');
    if (a.categoriaId && !selCat.querySelector(`option[value="${CSS.escape(String(a.categoriaId))}"]`)) {
        const opt = document.createElement('option');
        opt.value = String(a.categoriaId);
        opt.textContent = `${a.categoriaNombre} (Inactiva)`;
        selCat.appendChild(opt);
    }
    selCat.value = String(a.categoriaId);
    document.getElementById('activo-area').value = a.areaId;
    document.getElementById('activo-estado').value = a.estado;
    document.getElementById('activo-costo').value = a.costoUsd;
    document.getElementById('activo-serie').value = a.numeroSerie || '';
    document.getElementById('activo-fecha').value = a.fechaAdquisicion || '';
    document.getElementById('activo-obs').value = a.observaciones || '';

    document.getElementById('bloque-plantilla-activo').classList.add('d-none');
    document.getElementById('titulo-form-activo').textContent = `Editar ${a.codigoPatrimonial}`;
    document.getElementById('modo-form-activo').textContent = 'Actualizando';
    document.getElementById('btn-guardar-activo').textContent = 'Actualizar Recurso';
    document.getElementById('btn-cancelar-activo').classList.remove('d-none');
    actualizarPreviewIconoActivo();
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function clonarActivoComoPlantilla(id) {
    const a = estadoApp.activosPagina.find(item => item.id === id);
    if (!a) return;
    resetFormActivo();
    document.getElementById('activo-codigo').value = estadoApp.sugerenciasCatalogo.siguienteCodigo || '';
    document.getElementById('activo-marca').value = a.marca;
    document.getElementById('activo-equipo').value = a.equipo;
    document.getElementById('activo-categoria').value = String(a.categoriaId);
    document.getElementById('activo-area').value = String(a.areaId);
    document.getElementById('activo-estado').value = 'Disponible';
    document.getElementById('activo-costo').value = Number(a.costoUsd || 0).toFixed(2);
    document.getElementById('activo-serie').value = '';
    document.getElementById('activo-fecha').value = hoyIso();
    document.getElementById('activo-obs').value = a.observaciones || '';
    document.getElementById('btn-cancelar-activo').classList.remove('d-none');
    actualizarPreviewIconoActivo();
    mostrarAlerta(`Se cargaron las características de ${a.codigoPatrimonial}. Ajuste código/serie y guarde.`, 'info');
    document.getElementById('activo-serie').focus();
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function resetFormActivo() {
    document.getElementById('form-activo').reset();
    document.getElementById('activo-id').value = '';
    document.getElementById('activo-costo').value = '0.00';
    document.getElementById('activo-plantilla').value = '';
    document.getElementById('bloque-plantilla-activo').classList.remove('d-none');
    document.getElementById('titulo-form-activo').textContent = 'Nuevo Recurso';
    document.getElementById('modo-form-activo').textContent = 'Registrar';
    document.getElementById('btn-guardar-activo').textContent = 'Registrar Recurso';
    document.getElementById('btn-cancelar-activo').classList.add('d-none');
    actualizarPreviewIconoActivo();
}

async function guardarActivo(e) {
    e.preventDefault();
    const btn = document.getElementById('btn-guardar-activo');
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

    btn.disabled = true;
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
    } finally {
        btn.disabled = false;
    }
}

function eliminarActivo(id) {
    const a = estadoApp.activosPagina.find(item => item.id === id);
    const etiqueta = a ? `${a.codigoPatrimonial} (${a.equipo})` : `#${id}`;
    abrirConfirmacion(
        'Eliminar recurso',
        `¿Seguro que desea eliminar el recurso ${etiqueta}? Esta acción no se puede deshacer.`,
        'Eliminar',
        async () => {
            try {
                await fetchJson(`/api/activos/${id}`, { method: 'DELETE' });
                mostrarAlerta('Recurso eliminado correctamente.', 'warning');
                await refrescarTodo();
            } catch (err) {
                mostrarAlerta(err.message, 'danger');
            }
        }
    );
}

// ============================================================================
// SOLICITUDES DE PRÉSTAMO SOLIDARIO (CON MODAL DE GESTIÓN VALIDADO)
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
        tbody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-4">No hay solicitudes registradas.</td></tr>`;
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
            ? `<div class="acciones-grid">${botones.join('')}</div>`
            : '<span class="small text-muted">—</span>';

        return `
            <tr>
                <td data-label="Solicitud / Recurso" class="cell-wrap">
                    <div class="equip-row-cell">
                        ${renderIconoEquipoHtml(s.equipo, '')}
                        <div class="min-w-0">
                            <div class="d-flex flex-wrap align-items-center gap-1 mb-1">
                                <span class="badge bg-primary-subtle">#${s.id}</span>
                                <span class="fw-semibold small">${escapeHtml(s.codigoPatrimonial)}</span>
                            </div>
                            <small class="text-muted text-clamp-2 d-block">${escapeHtml(s.equipo)}</small>
                        </div>
                    </div>
                </td>
                <td data-label="Beneficiario / I.E." class="cell-wrap">
                    <div class="fw-semibold">${escapeHtml(s.solicitanteNombre)}</div>
                    <small class="text-muted">${escapeHtml(s.institucionEducativa)} · ${escapeHtml(s.distrito)}</small>
                    <div class="small fst-italic text-secondary text-clamp-2 mt-1" title="${escapeHtml(s.motivo)}">${escapeHtml(s.motivo)}</div>
                </td>
                <td data-label="Estado" class="cell-wrap">
                    <div>
                        <span class="${claseBadgeSolicitud(s.estado)}">${escapeHtml(s.estado)}</span>
                        ${s.observacionGestion ? `<div class="small text-muted text-clamp-2 mt-1" title="${escapeHtml(s.observacionGestion)}">${escapeHtml(s.observacionGestion)}</div>` : ''}
                    </div>
                </td>
                <td data-label="Devolución" class="small text-nowrap">${escapeHtml(s.fechaDevolucionEstimada)}</td>
                <td data-label="Acciones" class="text-center td-acciones">${accionesHtml}</td>
            </tr>
        `;
    }).join('');
}

async function crearSolicitud(e) {
    e.preventDefault();
    const btn = document.getElementById('btn-enviar-solicitud');
    const motivo = document.getElementById('sol-motivo').value.trim();
    const fechaDev = document.getElementById('sol-devolucion').value;

    if (motivo.length < 10) {
        mostrarAlerta('El motivo educativo debe tener al menos 10 caracteres.', 'warning');
        document.getElementById('sol-motivo').focus();
        return;
    }
    if (fechaDev < hoyIso()) {
        mostrarAlerta('La fecha estimada de devolución no puede ser anterior a hoy.', 'warning');
        return;
    }
    if (fechaDev > fechaMasDiasIso(180)) {
        mostrarAlerta('La fecha estimada de devolución no puede superar los 180 días (6 meses).', 'warning');
        return;
    }

    const payload = {
        activoId: Number(document.getElementById('sol-activo').value),
        institucionEducativa: document.getElementById('sol-ie').value.trim(),
        distrito: document.getElementById('sol-distrito').value,
        fechaDevolucionEstimada: fechaDev,
        motivo
    };

    btn.disabled = true;
    try {
        await fetchJson('/api/solicitudes', { method: 'POST', body: JSON.stringify(payload) });
        document.getElementById('form-solicitud').reset();
        if (estadoApp.usuario && estadoApp.usuario.rol === 'ROLE_BENEFICIARIO') {
            document.getElementById('sol-distrito').value = estadoApp.usuario.distrito || 'Huancayo';
        }
        document.getElementById('sol-devolucion').min = hoyIso();
        document.getElementById('sol-devolucion').max = fechaMasDiasIso(180);
        document.getElementById('sol-devolucion').value = fechaMasDiasIso(30);
        document.getElementById('contador-sol-motivo').textContent = '0/300';
        mostrarAlerta('Solicitud de préstamo solidario registrada correctamente.');
        await refrescarTodo(true);
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    } finally {
        btn.disabled = false;
    }
}

function abrirModalGestionSolicitud(id, nuevoEstado) {
    const sol = estadoApp.solicitudes.find(item => item.id === id);
    if (!sol) return;

    const titulos = {
        Aprobada: `Aprobar Préstamo #${id}`,
        Devuelta: `Registrar Devolución #${id}`,
        Rechazada: `Rechazar Solicitud #${id}`
    };
    const clasesBtn = {
        Aprobada: 'btn btn-success fw-bold',
        Devuelta: 'btn btn-primary fw-bold',
        Rechazada: 'btn btn-danger fw-bold'
    };
    const textosBtn = {
        Aprobada: 'Confirmar Aprobación',
        Devuelta: 'Confirmar Devolución',
        Rechazada: 'Confirmar Rechazo'
    };

    document.getElementById('gestion-sol-id').value = String(id);
    document.getElementById('gestion-sol-estado').value = nuevoEstado;
    document.getElementById('titulo-modal-gestion').textContent = titulos[nuevoEstado] || 'Gestionar Préstamo';

    const btnConfirmar = document.getElementById('btn-confirmar-gestion');
    btnConfirmar.className = clasesBtn[nuevoEstado] || 'btn btn-primary fw-bold';
    btnConfirmar.textContent = textosBtn[nuevoEstado] || 'Confirmar';

    document.getElementById('resumen-modal-gestion').innerHTML = `
        <div class="equip-row-cell mb-2">
            ${renderIconoEquipoHtml(sol.equipo, '', true)}
            <div><strong>${escapeHtml(sol.codigoPatrimonial)}</strong> — ${escapeHtml(sol.equipo)}</div>
        </div>
        <div><strong>Beneficiario:</strong> ${escapeHtml(sol.solicitanteNombre)} (${escapeHtml(sol.distrito)})</div>
        <div><strong>Institución:</strong> ${escapeHtml(sol.institucionEducativa)}</div>
    `;

    const textarea = document.getElementById('gestion-observacion');
    textarea.value = '';
    textarea.classList.remove('is-invalid');
    document.getElementById('contador-gestion-obs').textContent = '0/300';

    const sugerencias = SUGERENCIAS_GESTION[nuevoEstado] || [];
    document.getElementById('chips-gestion-obs').innerHTML = sugerencias
        .map(txt => `<button type="button" class="btn btn-outline-secondary chip-sugerencia" data-obs="${escapeHtml(txt)}">${escapeHtml(txt)}</button>`)
        .join('');

    modalGestion.show();
    setTimeout(() => textarea.focus(), 200);
}

async function enviarGestionSolicitud(e) {
    e.preventDefault();
    const id = Number(document.getElementById('gestion-sol-id').value);
    const nuevoEstado = document.getElementById('gestion-sol-estado').value;
    const textarea = document.getElementById('gestion-observacion');
    const observacion = textarea.value.trim();

    if (observacion.length < 5) {
        textarea.classList.add('is-invalid');
        textarea.focus();
        return;
    }
    textarea.classList.remove('is-invalid');

    const btn = document.getElementById('btn-confirmar-gestion');
    btn.disabled = true;
    try {
        await fetchJson(`/api/solicitudes/${id}/estado`, {
            method: 'PATCH',
            body: JSON.stringify({ estado: nuevoEstado, observacionGestion: observacion })
        });
        modalGestion.hide();
        mostrarAlerta(`Solicitud #${id} actualizada correctamente a "${nuevoEstado}".`);
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    } finally {
        btn.disabled = false;
    }
}

function cancelarSolicitud(id) {
    const sol = estadoApp.solicitudes.find(item => item.id === id);
    const detalle = sol ? `#${id} (${sol.codigoPatrimonial} — ${sol.institucionEducativa})` : `#${id}`;
    abrirConfirmacion(
        'Cancelar solicitud',
        `¿Desea cancelar la solicitud ${detalle}?`,
        'Sí, cancelar',
        async () => {
            try {
                await fetchJson(`/api/solicitudes/${id}`, { method: 'DELETE' });
                mostrarAlerta(`Solicitud #${id} cancelada.`, 'warning');
                await refrescarTodo();
            } catch (err) {
                mostrarAlerta(err.message, 'danger');
            }
        }
    );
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
    const btn = document.getElementById('btn-guardar-categoria');
    const id = document.getElementById('categoria-id').value;
    const payload = {
        nombre: document.getElementById('categoria-nombre').value.trim(),
        descripcion: document.getElementById('categoria-desc').value.trim() || null,
        activo: document.getElementById('categoria-activo').checked
    };
    btn.disabled = true;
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
    } finally {
        btn.disabled = false;
    }
}

function eliminarCategoria(id) {
    const c = estadoApp.categorias.find(item => item.id === id);
    abrirConfirmacion(
        'Eliminar categoría',
        `¿Seguro que desea eliminar la categoría "${c ? c.nombre : id}"?`,
        'Eliminar',
        async () => {
            try {
                await fetchJson(`/api/categorias/${id}`, { method: 'DELETE' });
                mostrarAlerta('Categoría eliminada.', 'warning');
                await refrescarTodo();
            } catch (err) {
                mostrarAlerta(err.message, 'danger');
            }
        }
    );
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
    const btn = document.getElementById('btn-guardar-area');
    const id = document.getElementById('area-id').value;
    const payload = {
        nombre: document.getElementById('area-nombre').value.trim(),
        ubicacion: document.getElementById('area-ubicacion').value.trim(),
        responsable: document.getElementById('area-responsable').value.trim()
    };
    btn.disabled = true;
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
    } finally {
        btn.disabled = false;
    }
}

function eliminarArea(id) {
    const a = estadoApp.areas.find(item => item.id === id);
    abrirConfirmacion(
        'Eliminar sede',
        `¿Seguro que desea eliminar la sede "${a ? a.nombre : id}"?`,
        'Eliminar',
        async () => {
            try {
                await fetchJson(`/api/areas/${id}`, { method: 'DELETE' });
                mostrarAlerta('Sede eliminada.', 'warning');
                await refrescarTodo();
            } catch (err) {
                mostrarAlerta(err.message, 'danger');
            }
        }
    );
}

// ============================================================================
// GESTIÓN DE USUARIOS Y APROBACIONES (EXCLUSIVO ROLE_ADMIN)
// ============================================================================
async function cargarUsuarios(soloBadgeSiEditando = false) {
    if (!esAdmin()) return;
    const filtro = document.getElementById('filtro-estado-usr').value;
    const url = filtro !== '' ? `/api/usuarios?activo=${encodeURIComponent(filtro)}` : '/api/usuarios';
    const [lista, todos] = await Promise.all([
        fetchJson(url),
        filtro !== '' ? fetchJson('/api/usuarios') : Promise.resolve(null)
    ]);

    estadoApp.usuarios = lista || [];
    const baseConteo = todos || estadoApp.usuarios;
    const pendientes = baseConteo.filter(u => !u.activo).length;
    const badge = document.getElementById('badge-usuarios-pendientes');
    if (pendientes > 0) {
        badge.textContent = String(pendientes);
        badge.classList.remove('d-none');
    } else {
        badge.classList.add('d-none');
    }

    if (soloBadgeSiEditando && document.activeElement && document.activeElement.closest('#lista-usuarios')) {
        return;
    }

    const tbody = document.getElementById('lista-usuarios');
    if (estadoApp.usuarios.length === 0) {
        tbody.innerHTML = `<tr><td colspan="4" class="text-center text-muted py-4">No hay usuarios para el filtro seleccionado.</td></tr>`;
        return;
    }

    tbody.innerHTML = estadoApp.usuarios.map(u => {
        const esPropio = estadoApp.usuario && u.id === estadoApp.usuario.id;
        const estadoBadge = u.activo
            ? `<span class="badge-estado badge-disponible">Activo</span>`
            : `<span class="badge-estado badge-pendiente">Pendiente</span>`;

        const selectorRol = esPropio
            ? `<span class="badge bg-primary-subtle">${escapeHtml(u.rolEtiqueta)}</span>`
            : `<select class="form-select form-select-sm" data-action="cambiar-rol-usr" data-id="${u.id}" aria-label="Cambiar rol de ${escapeHtml(u.username)}">
                    <option value="ROLE_ADMIN" ${u.rol === 'ROLE_ADMIN' ? 'selected' : ''}>Administrador TIC</option>
                    <option value="ROLE_VOLUNTARIO" ${u.rol === 'ROLE_VOLUNTARIO' ? 'selected' : ''}>Voluntario Social</option>
                    <option value="ROLE_BENEFICIARIO" ${u.rol === 'ROLE_BENEFICIARIO' ? 'selected' : ''}>Beneficiario</option>
               </select>`;

        let accionesHtml = '<span class="small text-muted">Cuenta actual</span>';
        if (!esPropio) {
            accionesHtml = u.activo
                ? `<button type="button" class="btn btn-sm btn-outline-danger" data-action="desactivar-usr" data-id="${u.id}">Desactivar</button>`
                : `<button type="button" class="btn btn-sm btn-success fw-semibold" data-action="aprobar-usr" data-id="${u.id}">Aprobar</button>`;
        }

        return `
            <tr>
                <td data-label="Usuario / Distrito" class="cell-wrap">
                    <div class="fw-semibold">${escapeHtml(u.username)} · ${escapeHtml(u.nombreCompleto)}</div>
                    <small class="text-muted">${escapeHtml(u.email)} · ${escapeHtml(u.distrito)}</small>
                </td>
                <td data-label="Rol">${selectorRol}</td>
                <td data-label="Estado" class="text-center">${estadoBadge}</td>
                <td data-label="Acciones" class="text-center td-acciones"><div class="acciones-grid">${accionesHtml}</div></td>
            </tr>
        `;
    }).join('');
}

async function crearUsuarioAdmin(e) {
    e.preventDefault();
    const btn = document.getElementById('btn-crear-usuario-admin');
    const payload = {
        nombreCompleto: document.getElementById('usr-nombre').value.trim(),
        username: document.getElementById('usr-username').value.trim(),
        rol: document.getElementById('usr-rol').value,
        email: document.getElementById('usr-email').value.trim(),
        distrito: document.getElementById('usr-distrito').value,
        password: document.getElementById('usr-password').value
    };

    if (!/^(?=.*[A-Z])(?=.*[a-z])(?=.*\d).{8,72}$/.test(payload.password)) {
        mostrarAlerta('La contraseña debe tener mínimo 8 caracteres, una mayúscula, una minúscula y un número.', 'warning');
        return;
    }

    btn.disabled = true;
    try {
        const creado = await fetchJson('/api/usuarios', { method: 'POST', body: JSON.stringify(payload) });
        document.getElementById('form-usuario-admin').reset();
        mostrarAlerta(`Cuenta '${creado.username}' (${creado.rolEtiqueta}) creada y habilitada correctamente.`);
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    } finally {
        btn.disabled = false;
    }
}

function confirmarCambioEstadoUsuario(id, aprobar) {
    const u = estadoApp.usuarios.find(item => item.id === id);
    const nombre = u ? `${u.username} (${u.nombreCompleto})` : `#${id}`;
    abrirConfirmacion(
        aprobar ? 'Aprobar y habilitar usuario' : 'Desactivar usuario',
        aprobar
            ? `¿Desea aprobar y habilitar el acceso de la cuenta ${nombre}?`
            : `¿Seguro que desea desactivar el acceso de la cuenta ${nombre}?`,
        aprobar ? 'Aprobar cuenta' : 'Desactivar',
        async () => {
            try {
                await fetchJson(`/api/usuarios/${id}/estado`, {
                    method: 'PATCH',
                    body: JSON.stringify({ activo: aprobar })
                });
                mostrarAlerta(
                    aprobar
                        ? `Cuenta ${nombre} aprobada y habilitada.`
                        : `Cuenta ${nombre} desactivada.`,
                    aprobar ? 'success' : 'warning'
                );
                await refrescarTodo();
            } catch (err) {
                mostrarAlerta(err.message, 'danger');
            }
        }
    );
}

async function actualizarRolUsuario(id, nuevoRol) {
    try {
        const actualizado = await fetchJson(`/api/usuarios/${id}/rol`, {
            method: 'PATCH',
            body: JSON.stringify({ rol: nuevoRol })
        });
        mostrarAlerta(`Rol de '${actualizado.username}' actualizado a ${actualizado.rolEtiqueta}.`);
        await refrescarTodo();
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
        await cargarUsuarios();
    }
}

// ============================================================================
// BITÁCORA DE AUDITORÍA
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
        tbody.innerHTML = `<tr><td colspan="4" class="text-center text-muted py-3">Sin eventos registrados.</td></tr>`;
        return;
    }
    tbody.innerHTML = registros.map(r => {
        const fecha = r.fechaHora ? r.fechaHora.replace('T', ' ').substring(0, 19) : '';
        return `
            <tr>
                <td data-label="Fecha / IP" class="text-nowrap">
                    <div>${escapeHtml(fecha)}</div>
                    <small class="text-muted">${escapeHtml(r.ipOrigen || '')}</small>
                </td>
                <td data-label="Usuario / Rol" class="cell-wrap">
                    <div class="fw-semibold">${escapeHtml(r.usuario)}</div>
                    <span class="badge bg-secondary-subtle">${escapeHtml(r.rol)}</span>
                </td>
                <td data-label="Evento"><span class="badge ${claseEventoAuditoria(r.evento)}">${escapeHtml(r.evento)}</span></td>
                <td data-label="Recurso / Detalle" class="cell-wrap">
                    <div class="mb-1"><code>${escapeHtml(r.recurso || '')}</code></div>
                    <small class="text-muted">${escapeHtml(r.detalle || '')}</small>
                </td>
            </tr>
        `;
    }).join('');
}

function actualizarIndicadorSync(estado) {
    const texto = document.getElementById('topbar-sync-texto');
    const pill = document.getElementById('btn-sync-global');
    if (!texto || !pill) return;
    if (estado === 'syncing') {
        pill.classList.add('is-syncing');
        texto.textContent = 'Actualizando...';
        return;
    }
    pill.classList.remove('is-syncing');
    const hora = new Date().toLocaleTimeString('es-PE', {
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
        hour12: false
    });
    texto.textContent = `En vivo · ${hora}`;
}

function notificarCambioEntrePestanas() {
    try {
        localStorage.setItem('fds_sync_ts', String(Date.now()));
    } catch {
        // Ignora restricciones de almacenamiento privado
    }
}

function obtenerPanelActivoId() {
    const activo = document.querySelector('#tabs-firstdesk-content .tab-pane.active');
    return activo ? activo.id : 'panel-activos';
}

function hayModalAbierto() {
    return Boolean(document.querySelector('.modal.show'));
}

async function verificarSesionActiva() {
    const perfil = await fetchJson('/api/auth/me');
    if (!estadoApp.usuario) {
        estadoApp.usuario = perfil;
        return true;
    }
    if (perfil.username !== estadoApp.usuario.username || perfil.rol !== estadoApp.usuario.rol) {
        mostrarAlerta(
            `La sesión activa cambió a ${perfil.nombreCompleto} (${perfil.rolEtiqueta}). Actualizando vista...`,
            'info'
        );
        setTimeout(() => window.location.reload(), 900);
        return false;
    }
    return true;
}

async function sincronizarVistaActiva({
    forzar = false,
    verificarSesion = false,
    mostrarFeedback = false,
    panelId = null
} = {}) {
    if (sincronizando) return;
    if (!forzar && (document.visibilityState !== 'visible' || hayModalAbierto())) return;
    if (!forzar && (Date.now() - ultimaSincronizacionMs) < THROTTLE_FOCO_MS) return;

    sincronizando = true;
    actualizarIndicadorSync('syncing');
    try {
        if (verificarSesion) {
            const continua = await verificarSesionActiva();
            if (!continua) return;
        }

        const panel = panelId || obtenerPanelActivoId();
        const tareas = [cargarEstadisticas()];

        if (panel === 'panel-activos') {
            tareas.push(cargarActivos(), cargarSelectorDisponibles(), cargarSugerenciasAutocompletado());
        } else if (panel === 'panel-solicitudes') {
            tareas.push(cargarSolicitudes(), cargarSelectorDisponibles(), cargarSugerenciasAutocompletado());
        } else if (panel === 'panel-categorias') {
            tareas.push(cargarCategorias());
        } else if (panel === 'panel-areas') {
            tareas.push(cargarAreas());
        } else if (panel === 'panel-usuarios' && esAdmin()) {
            tareas.push(cargarUsuarios(!forzar));
        } else if (panel === 'panel-auditoria' && esAdmin()) {
            tareas.push(cargarAuditoria());
        }

        if (esAdmin() && panel !== 'panel-usuarios') {
            tareas.push(cargarUsuarios(true));
        }

        await Promise.all(tareas);
        ultimaSincronizacionMs = Date.now();
        actualizarIndicadorSync('ok');
        if (mostrarFeedback) {
            mostrarAlerta('Datos sincronizados correctamente.', 'info');
        }
    } catch (err) {
        console.error('Error sincronizando vista:', err);
        actualizarIndicadorSync('ok');
    } finally {
        sincronizando = false;
    }
}

async function refrescarTodo(propagarCambio = true) {
    sincronizando = true;
    actualizarIndicadorSync('syncing');
    try {
        const tareas = [
            cargarEstadisticas(),
            cargarCategorias(),
            cargarAreas(),
            cargarActivos(),
            cargarSelectorDisponibles(),
            cargarSolicitudes(),
            cargarSugerenciasAutocompletado()
        ];
        if (esAdmin()) {
            tareas.push(cargarUsuarios());
            tareas.push(cargarAuditoria());
        }
        await Promise.all(tareas);
        ultimaSincronizacionMs = Date.now();
        actualizarIndicadorSync('ok');
        if (propagarCambio) {
            notificarCambioEntrePestanas();
        }
    } finally {
        sincronizando = false;
    }
}

async function cerrarSesion() {
    try {
        await fetchJson('/api/auth/logout', { method: 'POST' });
    } catch {
        // Redirige incluso si la sesión ya había expirado
    }
    notificarCambioEntrePestanas();
    window.location.href = '/login.html';
}

// ============================================================================
// INICIALIZACIÓN Y DELEGACIÓN DE EVENTOS
// ============================================================================
document.addEventListener('DOMContentLoaded', async () => {
    aplicarPreferenciasAccesibilidad();

    modalGestion = new bootstrap.Modal(document.getElementById('modal-gestion-solicitud'));
    modalConfirmacion = new bootstrap.Modal(document.getElementById('modal-confirmacion'));

    try {
        estadoApp.usuario = await fetchJson('/api/auth/me');
    } catch {
        window.location.href = '/login.html';
        return;
    }

    configurarPermisosInterfaz();
    await refrescarTodo(false);

    // Sincronización automática al cambiar pestaña, volver a la ventana o recibir cambios
    document.getElementById('tabs-firstdesk').addEventListener('shown.bs.tab', e => {
        const destino = e.target.getAttribute('data-bs-target') || '';
        const panelId = destino.startsWith('#') ? destino.substring(1) : null;
        sincronizarVistaActiva({ forzar: true, verificarSesion: true, panelId });
    });

    window.addEventListener('focus', () => {
        sincronizarVistaActiva({ verificarSesion: true });
    });

    document.addEventListener('visibilitychange', () => {
        if (document.visibilityState === 'visible') {
            sincronizarVistaActiva({ verificarSesion: true });
        }
    });

    window.addEventListener('storage', e => {
        if (e.key === 'fds_sync_ts') {
            sincronizarVistaActiva({ forzar: true, verificarSesion: true });
        }
    });

    setInterval(() => {
        if (document.visibilityState === 'visible') {
            sincronizarVistaActiva({ verificarSesion: true });
        }
    }, INTERVALO_SYNC_MS);

    document.getElementById('btn-sync-global').addEventListener('click', () => {
        sincronizarVistaActiva({ forzar: true, verificarSesion: true, mostrarFeedback: true });
    });
    document.getElementById('btn-refrescar-activos').addEventListener('click', () => {
        sincronizarVistaActiva({ forzar: true, panelId: 'panel-activos', mostrarFeedback: true });
    });
    document.getElementById('btn-refrescar-solicitudes').addEventListener('click', () => {
        sincronizarVistaActiva({ forzar: true, panelId: 'panel-solicitudes', mostrarFeedback: true });
    });
    document.getElementById('btn-refrescar-usuarios').addEventListener('click', () => {
        sincronizarVistaActiva({ forzar: true, panelId: 'panel-usuarios', mostrarFeedback: true });
    });

    // Accesibilidad, tema claro/oscuro y sesión
    document.getElementById('btn-tema-oscuro').addEventListener('click', () => {
        const activo = document.body.classList.toggle('modo-oscuro');
        localStorage.setItem('fds_tema_v2', activo ? 'oscuro' : 'claro');
        actualizarEtiquetaTema('btn-tema-oscuro');
    });
    document.getElementById('btn-texto-grande').addEventListener('click', () => {
        const activo = document.body.classList.toggle('modo-texto-grande');
        localStorage.setItem('fds_texto_grande', activo ? '1' : '0');
    });
    document.getElementById('btn-alto-contraste').addEventListener('click', () => {
        const activo = document.body.classList.toggle('modo-alto-contraste');
        localStorage.setItem('fds_alto_contraste', activo ? '1' : '0');
    });
    document.getElementById('btn-cerrar-sesion').addEventListener('click', cerrarSesion);

    // Mostrar u ocultar contraseña en formularios internos
    document.querySelectorAll('button[data-toggle-pass]').forEach(btn => {
        btn.addEventListener('click', () => {
            const input = document.getElementById(btn.dataset.togglePass);
            if (!input) return;
            const mostrar = input.type === 'password';
            input.type = mostrar ? 'text' : 'password';
            btn.textContent = mostrar ? 'Ocultar' : 'Ver';
        });
    });

    // Formularios principales
    document.getElementById('form-activo').addEventListener('submit', guardarActivo);
    document.getElementById('btn-cancelar-activo').addEventListener('click', resetFormActivo);
    document.getElementById('form-solicitud').addEventListener('submit', crearSolicitud);
    document.getElementById('form-categoria').addEventListener('submit', guardarCategoria);
    document.getElementById('btn-cancelar-categoria').addEventListener('click', resetFormCategoria);
    document.getElementById('form-area').addEventListener('submit', guardarArea);
    document.getElementById('btn-cancelar-area').addEventListener('click', resetFormArea);
    document.getElementById('form-usuario-admin').addEventListener('submit', crearUsuarioAdmin);
    document.getElementById('filtro-estado-usr').addEventListener('change', cargarUsuarios);

    // Autocompletado inteligente en formulario de recursos
    document.getElementById('btn-sugerir-codigo').addEventListener('click', () => {
        document.getElementById('activo-codigo').value = estadoApp.sugerenciasCatalogo.siguienteCodigo || 'FDS-HYO-001';
        document.getElementById('activo-codigo').focus();
    });

    document.getElementById('activo-plantilla').addEventListener('change', e => {
        if (e.target.value === '') return;
        const plantilla = (estadoApp.sugerenciasCatalogo.equiposSimilares || [])[Number(e.target.value)];
        aplicarPlantillaEquipo(plantilla, true);
        actualizarPreviewIconoActivo();
    });

    document.getElementById('activo-equipo').addEventListener('input', actualizarPreviewIconoActivo);
    document.getElementById('activo-categoria').addEventListener('change', actualizarPreviewIconoActivo);
    document.getElementById('sol-activo').addEventListener('change', actualizarPreviewIconoSolicitud);

    document.getElementById('activo-equipo').addEventListener('change', e => {
        const valor = e.target.value.trim().toLowerCase();
        if (!valor || document.getElementById('activo-id').value) return;
        const match = (estadoApp.sugerenciasCatalogo.equiposSimilares || [])
            .find(p => p.equipo && p.equipo.trim().toLowerCase() === valor);
        if (match) {
            aplicarPlantillaEquipo(match, false);
            actualizarPreviewIconoActivo();
        }
    });

    // Autocompletado inteligente en formulario de solicitudes
    document.getElementById('sol-ie').addEventListener('change', e => {
        inferirDistritoPorInstitucion(e.target.value);
    });

    document.getElementById('sol-motivo').addEventListener('input', e => {
        document.getElementById('contador-sol-motivo').textContent = `${e.target.value.length}/300`;
    });

    document.getElementById('chips-motivo-solicitud').addEventListener('click', e => {
        const btn = e.target.closest('button[data-motivo]');
        if (!btn) return;
        const txt = document.getElementById('sol-motivo');
        txt.value = btn.dataset.motivo;
        document.getElementById('contador-sol-motivo').textContent = `${txt.value.length}/300`;
        txt.focus();
    });

    // Modales de gestión y confirmación
    document.getElementById('form-gestion-solicitud').addEventListener('submit', enviarGestionSolicitud);
    document.getElementById('gestion-observacion').addEventListener('input', e => {
        document.getElementById('contador-gestion-obs').textContent = `${e.target.value.length}/300`;
        if (e.target.value.trim().length >= 5) {
            e.target.classList.remove('is-invalid');
        }
    });
    document.getElementById('chips-gestion-obs').addEventListener('click', e => {
        const btn = e.target.closest('button[data-obs]');
        if (!btn) return;
        const txt = document.getElementById('gestion-observacion');
        txt.value = btn.dataset.obs;
        txt.classList.remove('is-invalid');
        document.getElementById('contador-gestion-obs').textContent = `${txt.value.length}/300`;
        txt.focus();
    });
    document.getElementById('btn-aceptar-confirmacion').addEventListener('click', async () => {
        const cb = accionConfirmadaCallback;
        accionConfirmadaCallback = null;
        modalConfirmacion.hide();
        if (typeof cb === 'function') {
            await cb();
        }
    });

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
    document.getElementById('btn-refrescar-auditoria').addEventListener('click', () => {
        sincronizarVistaActiva({ forzar: true, panelId: 'panel-auditoria', mostrarFeedback: true });
    });

    // Delegación segura de eventos en tablas
    document.getElementById('lista-activos').addEventListener('click', e => {
        const btn = e.target.closest('button[data-action]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        if (btn.dataset.action === 'clonar-activo') clonarActivoComoPlantilla(id);
        if (btn.dataset.action === 'editar-activo') editarActivo(id);
        if (btn.dataset.action === 'eliminar-activo') eliminarActivo(id);
        if (btn.dataset.action === 'prestar-activo') {
            estadoApp.activoPreseleccionado = String(id);
            document.getElementById('sol-activo').value = String(id);
            bootstrap.Tab.getOrCreateInstance(document.getElementById('tab-solicitudes-btn')).show();
            document.getElementById('sol-ie').focus();
        }
    });

    document.getElementById('lista-solicitudes').addEventListener('click', e => {
        const btn = e.target.closest('button[data-action]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        if (btn.dataset.action === 'aprobar-sol') abrirModalGestionSolicitud(id, 'Aprobada');
        if (btn.dataset.action === 'rechazar-sol') abrirModalGestionSolicitud(id, 'Rechazada');
        if (btn.dataset.action === 'devolver-sol') abrirModalGestionSolicitud(id, 'Devuelta');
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

    document.getElementById('lista-usuarios').addEventListener('click', e => {
        const btn = e.target.closest('button[data-action]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        if (btn.dataset.action === 'aprobar-usr') confirmarCambioEstadoUsuario(id, true);
        if (btn.dataset.action === 'desactivar-usr') confirmarCambioEstadoUsuario(id, false);
    });

    document.getElementById('lista-usuarios').addEventListener('change', e => {
        const sel = e.target.closest('select[data-action="cambiar-rol-usr"]');
        if (!sel) return;
        actualizarRolUsuario(Number(sel.dataset.id), sel.value);
    });
});
