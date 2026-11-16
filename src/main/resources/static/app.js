const API_URL = '/api/activos';
const formulario = document.getElementById('form-activo');
const listaActivos = document.getElementById('lista-activos');

// Inicializar la tabla al cargar la vista
document.addEventListener('DOMContentLoaded', mostrarActivos);
formulario.addEventListener('submit', agregarActivo);

// GET: Obtener el inventario desde el backend
async function mostrarActivos() {
    listaActivos.innerHTML = '';
    try {
        const respuesta = await fetch(API_URL);
        const inventario = await respuesta.json();

        inventario.forEach(activo => {
            const row = document.createElement('tr');
            let claseBadge = activo.estado === 'Operativo' ? 'badge-operativo' : 
                             activo.estado === 'En Mantenimiento' ? 'badge-mantenimiento' : 'badge-baja';

            row.innerHTML = `
                <td>${activo.id}</td>
                <td class="fw-bold">${activo.equipo}</td>
                <td><span class="${claseBadge}" aria-label="Estado: ${activo.estado}">${activo.estado}</span></td>
                <td><button class="btn btn-danger btn-sm btn-animado" aria-label="Eliminar ${activo.equipo}" onclick="eliminarActivo(${activo.id})">Eliminar</button></td>
            `;
            listaActivos.appendChild(row);
        });
    } catch (error) {
        console.error('Error al cargar datos de la API:', error);
    }
}

// POST: Registrar un nuevo activo
async function agregarActivo(e) {
    e.preventDefault();
    const equipo = document.getElementById('equipo').value.trim();
    const estado = document.getElementById('estado').value;

    if (equipo === '' || estado === '') return;
    const nuevoActivo = { equipo, estado };

    try {
        await fetch(API_URL, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(nuevoActivo)
        });
        mostrarActivos();
        formulario.reset();
    } catch (error) {
        console.error('Error al guardar registro:', error);
    }
}

// DELETE: Eliminar un activo por ID
async function eliminarActivo(id) {
    try {
        await fetch(`${API_URL}/${id}`, { method: 'DELETE' });
        mostrarActivos();
    } catch (error) {
        console.error('Error al eliminar registro:', error);
    }
}