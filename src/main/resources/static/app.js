const API = {
    activos: '/api/activos',
    categorias: '/api/categorias',
    areas: '/api/areas'
};

const state = {
    page: 0,
    totalPages: 1,
    categorias: [],
    areas: [],
    debounceTimer: null
};

function escapeHtml(text) {
    if (text === null || text === undefined) return '';
    return String(text)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function formatMoney(value) {
    return Number(value || 0).toLocaleString('en-US', { style: 'currency', currency: 'USD' });
}

function mostrarAlerta(mensaje, tipo = 'success') {
    const box = document.getElementById('alerta-global');
    box.className = `alert alert-${tipo} shadow-sm`;
    box.textContent = mensaje;
    box.classList.remove('d-none');
    clearTimeout(box._timeout);
    box._timeout = setTimeout(() => box.classList.add('d-none'), 4000);
}

async function apiFetch(url, options = {}) {
    const res = await fetch(url, {
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
        ...options
    });
    if (res.status === 204) return null;
    const data = await res.json().catch(() => null);
    if (!res.ok) {
        throw new Error((data && (data.mensaje || data.error)) || `Error HTTP ${res.status}`);
    }
    return data;
}

document.addEventListener('DOMContentLoaded', async () => {
    configurarEventos();
    try {
        await Promise.all([cargarCategorias(), cargarAreas()]);
        await Promise.all([cargarEstadisticas(), cargarActivos()]);
    } catch (err) {
        mostrarAlerta(`Error al conectar con la API: ${err.message}`, 'danger');
    }
});

function configurarEventos() {
    document.getElementById('form-activo').addEventListener('submit', guardarActivo);
    document.getElementById('btn-cancelar-activo').addEventListener('click', cancelarEdicionActivo);

    document.getElementById('form-categoria').addEventListener('submit', guardarCategoria);
    document.getElementById('btn-cancelar-categoria').addEventListener('click', cancelarEdicionCategoria);

    document.getElementById('form-area').addEventListener('submit', guardarArea);
    document.getElementById('btn-cancelar-area').addEventListener('click', cancelarEdicionArea);

    document.getElementById('filtro-q').addEventListener('input', () => {
        clearTimeout(state.debounceTimer);
        state.debounceTimer = setTimeout(() => {
            state.page = 0;
            cargarActivos();
        }, 250);
    });

    ['filtro-categoria', 'filtro-area', 'filtro-estado', 'filtro-size', 'filtro-sort'].forEach(id => {
        document.getElementById(id).addEventListener('change', () => {
            state.page = 0;
            cargarActivos();
        });
    });

    document.getElementById('btn-limpiar-filtros').addEventListener('click', () => {
        document.getElementById('filtro-q').value = '';
        document.getElementById('filtro-categoria').value = '';
        document.getElementById('filtro-area').value = '';
        document.getElementById('filtro-estado').value = '';
        document.getElementById('filtro-size').value = '10';
        document.getElementById('filtro-sort').value = 'id,asc';
        state.page = 0;
        cargarActivos();
    });

    document.getElementById('btn-prev-page').addEventListener('click', () => {
        if (state.page > 0) {
            state.page--;
            cargarActivos();
        }
    });

    document.getElementById('btn-next-page').addEventListener('click', () => {
        if (state.page + 1 < state.totalPages) {
            state.page++;
            cargarActivos();
        }
    });
}

async function cargarEstadisticas() {
    const stats = await apiFetch(`${API.activos}/estadisticas`);
    document.getElementById('kpi-total').textContent = stats.totalActivos.toLocaleString('es-PE');
    document.getElementById('kpi-catalogos').textContent = `${stats.totalCategorias} categorías · ${stats.totalAreas} áreas`;
    document.getElementById('kpi-operativos').textContent = stats.operativos.toLocaleString('es-PE');
    document.getElementById('kpi-mantenimiento').textContent = stats.enMantenimiento.toLocaleString('es-PE');
    document.getElementById('kpi-baja').textContent = `De baja: ${stats.deBaja.toLocaleString('es-PE')}`;
    document.getElementById('kpi-inversion').textContent = formatMoney(stats.inversionTotalUsd);
}

// ============================================================================
// CRUD ACTIVOS TI
// ============================================================================
async function cargarActivos() {
    const q = document.getElementById('filtro-q').value.trim();
    const categoriaId = document.getElementById('filtro-categoria').value;
    const areaId = document.getElementById('filtro-area').value;
    const estado = document.getElementById('filtro-estado').value;
    const size = document.getElementById('filtro-size').value;
    const [sortBy, direction] = document.getElementById('filtro-sort').value.split(',');

    const params = new URLSearchParams({ page: state.page, size, sortBy, direction });
    if (q) params.set('q', q);
    if (categoriaId) params.set('categoriaId', categoriaId);
    if (areaId) params.set('areaId', areaId);
    if (estado) params.set('estado', estado);

    const data = await apiFetch(`${API.activos}?${params.toString()}`);
    const tbody = document.getElementById('lista-activos');
    tbody.innerHTML = '';

    const items = data.content || [];
    state.totalPages = Math.max(data.totalPages || 1, 1);

    if (items.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No se encontraron activos.</td></tr>';
    } else {
        items.forEach(a => {
            const tr = document.createElement('tr');
            const badgeClass = a.estado === 'Operativo'
                ? 'badge-operativo'
                : a.estado === 'En Mantenimiento' ? 'badge-mantenimiento' : 'badge-baja';

            tr.innerHTML = `
                <td class="fw-semibold text-primary">${escapeHtml(a.codigoPatrimonial)}</td>
                <td>
                    <div class="fw-semibold">${escapeHtml(a.equipo)}</div>
                    <small class="text-muted">${escapeHtml(a.marca)} ${a.numeroSerie ? '· ' + escapeHtml(a.numeroSerie) : ''}</small>
                </td>
                <td><span class="badge bg-secondary-subtle text-dark">${escapeHtml(a.categoriaNombre)}</span></td>
                <td class="small">${escapeHtml(a.areaNombre)}</td>
                <td><span class="${badgeClass}">${escapeHtml(a.estado)}</span></td>
                <td class="text-end fw-semibold">${formatMoney(a.costoUsd)}</td>
                <td class="text-center text-nowrap">
                    <button class="btn btn-warning btn-sm me-1" onclick="editarActivo(${a.id})">Editar</button>
                    <button class="btn btn-danger btn-sm" onclick="eliminarActivo(${a.id})">Eliminar</button>
                </td>
            `;
            tbody.appendChild(tr);
        });
    }

    const total = data.totalElements ?? items.length;
    const inicio = total === 0 ? 0 : (state.page * Number(size)) + 1;
    const fin = Math.min((state.page + 1) * Number(size), total);
    document.getElementById('resumen-paginacion').textContent = `Mostrando ${inicio}–${fin} de ${total} registros`;
    document.getElementById('texto-pagina').textContent = `Página ${state.page + 1} de ${state.totalPages}`;
    document.getElementById('btn-prev-page').disabled = state.page === 0;
    document.getElementById('btn-next-page').disabled = (state.page + 1) >= state.totalPages;
}

async function guardarActivo(e) {
    e.preventDefault();
    const id = document.getElementById('activo-id').value;
    const payload = {
        codigoPatrimonial: document.getElementById('activo-codigo').value.trim(),
        equipo: document.getElementById('activo-equipo').value.trim(),
        marca: document.getElementById('activo-marca').value.trim(),
        numeroSerie: document.getElementById('activo-serie').value.trim() || null,
        estado: document.getElementById('activo-estado').value,
        costoUsd: Number(document.getElementById('activo-costo').value || 0),
        fechaAdquisicion: document.getElementById('activo-fecha').value || null,
        categoriaId: Number(document.getElementById('activo-categoria').value),
        areaId: Number(document.getElementById('activo-area').value),
        observaciones: document.getElementById('activo-obs').value.trim() || null
    };

    try {
        if (id) {
            await apiFetch(`${API.activos}/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            mostrarAlerta('Activo actualizado correctamente.');
        } else {
            await apiFetch(API.activos, { method: 'POST', body: JSON.stringify(payload) });
            mostrarAlerta('Activo registrado correctamente.');
        }
        cancelarEdicionActivo();
        await Promise.all([cargarActivos(), cargarEstadisticas(), cargarCategorias(), cargarAreas()]);
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

async function editarActivo(id) {
    try {
        const a = await apiFetch(`${API.activos}/${id}`);
        document.getElementById('activo-id').value = a.id;
        document.getElementById('activo-codigo').value = a.codigoPatrimonial || '';
        document.getElementById('activo-equipo').value = a.equipo || '';
        document.getElementById('activo-marca').value = a.marca || '';
        document.getElementById('activo-serie').value = a.numeroSerie || '';
        document.getElementById('activo-estado').value = a.estado || 'Operativo';
        document.getElementById('activo-costo').value = a.costoUsd ?? 0;
        document.getElementById('activo-fecha').value = a.fechaAdquisicion || '';
        document.getElementById('activo-categoria').value = a.categoriaId;
        document.getElementById('activo-area').value = a.areaId;
        document.getElementById('activo-obs').value = a.observaciones || '';

        document.getElementById('titulo-form-activo').textContent = `Editar Activo #${a.id}`;
        document.getElementById('modo-form-activo').textContent = 'Editar';
        document.getElementById('modo-form-activo').className = 'badge bg-warning text-dark';
        document.getElementById('btn-guardar-activo').textContent = 'Actualizar Activo';
        document.getElementById('btn-cancelar-activo').classList.remove('d-none');
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

function cancelarEdicionActivo() {
    document.getElementById('form-activo').reset();
    document.getElementById('activo-id').value = '';
    document.getElementById('titulo-form-activo').textContent = 'Nuevo Activo';
    document.getElementById('modo-form-activo').textContent = 'Registrar';
    document.getElementById('modo-form-activo').className = 'badge bg-primary-subtle text-primary';
    document.getElementById('btn-guardar-activo').textContent = 'Registrar Activo';
    document.getElementById('btn-cancelar-activo').classList.add('d-none');
}

async function eliminarActivo(id) {
    if (!confirm('¿Deseas eliminar este activo?')) return;
    try {
        await apiFetch(`${API.activos}/${id}`, { method: 'DELETE' });
        mostrarAlerta('Activo eliminado correctamente.', 'warning');
        await Promise.all([cargarActivos(), cargarEstadisticas(), cargarCategorias(), cargarAreas()]);
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

// ============================================================================
// CRUD CATEGORÍAS
// ============================================================================
async function cargarCategorias() {
    const categorias = await apiFetch(API.categorias);
    state.categorias = categorias;
    poblarSelect('activo-categoria', categorias, 'Seleccione...');
    poblarSelect('filtro-categoria', categorias, 'Todas las categorías');

    const tbody = document.getElementById('lista-categorias');
    tbody.innerHTML = '';
    categorias.forEach(c => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>${c.id}</td>
            <td class="fw-semibold">${escapeHtml(c.nombre)}</td>
            <td class="small text-muted">${escapeHtml(c.descripcion || '—')}</td>
            <td class="text-center"><span class="badge bg-info-subtle text-dark">${c.totalActivos}</span></td>
            <td class="text-center"><span class="${c.activo ? 'badge-operativo' : 'badge-baja'}">${c.activo ? 'Activa' : 'Inactiva'}</span></td>
            <td class="text-center text-nowrap">
                <button class="btn btn-warning btn-sm me-1" onclick="editarCategoria(${c.id})">Editar</button>
                <button class="btn btn-danger btn-sm" onclick="eliminarCategoria(${c.id})">Eliminar</button>
            </td>
        `;
        tbody.appendChild(tr);
    });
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
            await apiFetch(`${API.categorias}/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            mostrarAlerta('Categoría actualizada correctamente.');
        } else {
            await apiFetch(API.categorias, { method: 'POST', body: JSON.stringify(payload) });
            mostrarAlerta('Categoría registrada correctamente.');
        }
        cancelarEdicionCategoria();
        await Promise.all([cargarCategorias(), cargarEstadisticas(), cargarActivos()]);
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

function editarCategoria(id) {
    const c = state.categorias.find(item => item.id === id);
    if (!c) return;
    document.getElementById('categoria-id').value = c.id;
    document.getElementById('categoria-nombre').value = c.nombre;
    document.getElementById('categoria-desc').value = c.descripcion || '';
    document.getElementById('categoria-activo').checked = Boolean(c.activo);
    document.getElementById('titulo-form-categoria').textContent = `Editar Categoría #${c.id}`;
    document.getElementById('modo-form-categoria').textContent = 'Editar';
    document.getElementById('modo-form-categoria').className = 'badge bg-warning text-dark';
    document.getElementById('btn-guardar-categoria').textContent = 'Actualizar Categoría';
    document.getElementById('btn-cancelar-categoria').classList.remove('d-none');
}

function cancelarEdicionCategoria() {
    document.getElementById('form-categoria').reset();
    document.getElementById('categoria-id').value = '';
    document.getElementById('categoria-activo').checked = true;
    document.getElementById('titulo-form-categoria').textContent = 'Nueva Categoría';
    document.getElementById('modo-form-categoria').textContent = 'Registrar';
    document.getElementById('modo-form-categoria').className = 'badge bg-primary-subtle text-primary';
    document.getElementById('btn-guardar-categoria').textContent = 'Guardar Categoría';
    document.getElementById('btn-cancelar-categoria').classList.add('d-none');
}

async function eliminarCategoria(id) {
    if (!confirm('¿Deseas eliminar esta categoría?')) return;
    try {
        await apiFetch(`${API.categorias}/${id}`, { method: 'DELETE' });
        mostrarAlerta('Categoría eliminada correctamente.', 'warning');
        await Promise.all([cargarCategorias(), cargarEstadisticas()]);
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

// ============================================================================
// CRUD ÁREAS
// ============================================================================
async function cargarAreas() {
    const areas = await apiFetch(API.areas);
    state.areas = areas;
    poblarSelect('activo-area', areas, 'Seleccione...');
    poblarSelect('filtro-area', areas, 'Todas las áreas');

    const tbody = document.getElementById('lista-areas');
    tbody.innerHTML = '';
    areas.forEach(ar => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>${ar.id}</td>
            <td class="fw-semibold">${escapeHtml(ar.nombre)}</td>
            <td class="small">${escapeHtml(ar.ubicacion)}</td>
            <td class="small">${escapeHtml(ar.responsable)}</td>
            <td class="text-center"><span class="badge bg-info-subtle text-dark">${ar.totalActivos}</span></td>
            <td class="text-center text-nowrap">
                <button class="btn btn-warning btn-sm me-1" onclick="editarArea(${ar.id})">Editar</button>
                <button class="btn btn-danger btn-sm" onclick="eliminarArea(${ar.id})">Eliminar</button>
            </td>
        `;
        tbody.appendChild(tr);
    });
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
            await apiFetch(`${API.areas}/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            mostrarAlerta('Área actualizada correctamente.');
        } else {
            await apiFetch(API.areas, { method: 'POST', body: JSON.stringify(payload) });
            mostrarAlerta('Área registrada correctamente.');
        }
        cancelarEdicionArea();
        await Promise.all([cargarAreas(), cargarEstadisticas(), cargarActivos()]);
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

function editarArea(id) {
    const ar = state.areas.find(item => item.id === id);
    if (!ar) return;
    document.getElementById('area-id').value = ar.id;
    document.getElementById('area-nombre').value = ar.nombre;
    document.getElementById('area-ubicacion').value = ar.ubicacion;
    document.getElementById('area-responsable').value = ar.responsable;
    document.getElementById('titulo-form-area').textContent = `Editar Área #${ar.id}`;
    document.getElementById('modo-form-area').textContent = 'Editar';
    document.getElementById('modo-form-area').className = 'badge bg-warning text-dark';
    document.getElementById('btn-guardar-area').textContent = 'Actualizar Área';
    document.getElementById('btn-cancelar-area').classList.remove('d-none');
}

function cancelarEdicionArea() {
    document.getElementById('form-area').reset();
    document.getElementById('area-id').value = '';
    document.getElementById('titulo-form-area').textContent = 'Nueva Área';
    document.getElementById('modo-form-area').textContent = 'Registrar';
    document.getElementById('modo-form-area').className = 'badge bg-primary-subtle text-primary';
    document.getElementById('btn-guardar-area').textContent = 'Guardar Área';
    document.getElementById('btn-cancelar-area').classList.add('d-none');
}

async function eliminarArea(id) {
    if (!confirm('¿Deseas eliminar esta área?')) return;
    try {
        await apiFetch(`${API.areas}/${id}`, { method: 'DELETE' });
        mostrarAlerta('Área eliminada correctamente.', 'warning');
        await Promise.all([cargarAreas(), cargarEstadisticas()]);
    } catch (err) {
        mostrarAlerta(err.message, 'danger');
    }
}

function poblarSelect(selectId, items, placeholder) {
    const select = document.getElementById(selectId);
    const valorActual = select.value;
    select.innerHTML = `<option value="">${escapeHtml(placeholder)}</option>`;
    items.forEach(item => {
        const opt = document.createElement('option');
        opt.value = item.id;
        opt.textContent = item.nombre;
        select.appendChild(opt);
    });
    if (valorActual) select.value = valorActual;
}
