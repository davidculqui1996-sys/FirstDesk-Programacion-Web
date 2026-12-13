/**
 * Lógica de autenticación y auto-registro seguro para FirstDesk Social - Huancayo.
 * Sin scripts inline para cumplir estrictamente la política Content-Security-Policy (CSP).
 */

function obtenerCookie(nombre) {
    const partes = document.cookie.split(';').map(c => c.trim());
    for (const parte of partes) {
        if (parte.startsWith(nombre + '=')) {
            return decodeURIComponent(parte.substring(nombre.length + 1));
        }
    }
    return '';
}

function mostrarAlertaAuth(mensaje, tipo = 'danger') {
    const el = document.getElementById('alerta-auth');
    el.className = `alert alert-${tipo}`;
    el.textContent = mensaje;
    el.classList.remove('d-none');
}

function limpiarAlertaAuth() {
    document.getElementById('alerta-auth').classList.add('d-none');
}

function aplicarPreferenciasAccesibilidad() {
    if (localStorage.getItem('fds_texto_grande') === '1') {
        document.body.classList.add('modo-texto-grande');
    }
    if (localStorage.getItem('fds_alto_contraste') === '1') {
        document.body.classList.add('modo-alto-contraste');
    }
}

async function cargarResumenPublico() {
    try {
        const res = await fetch('/api/publico/resumen', { credentials: 'same-origin' });
        if (!res.ok) return;
        const data = await res.json();
        document.getElementById('pub-total').textContent = data.totalRecursos ?? 0;
        document.getElementById('pub-disponibles').textContent = data.disponibles ?? 0;
        document.getElementById('pub-sedes').textContent = data.sedesHuancayo ?? 0;
        const ahorro = Number(data.ahorroSocialUsd || 0).toLocaleString('en-US', {
            minimumFractionDigits: 0,
            maximumFractionDigits: 0
        });
        document.getElementById('pub-ahorro').textContent = `$${ahorro}`;
    } catch {
        // Silencioso en portada si aún no responde el backend
    }
}

async function iniciarSesion(e) {
    e.preventDefault();
    limpiarAlertaAuth();

    const btn = document.getElementById('btn-ingresar');
    const username = document.getElementById('login-username').value.trim();
    const password = document.getElementById('login-password').value;

    if (!username || !password) {
        mostrarAlertaAuth('Ingrese su usuario y contraseña.', 'warning');
        return;
    }

    const csrfToken = obtenerCookie('XSRF-TOKEN');
    const body = new URLSearchParams({ username, password });

    btn.disabled = true;
    try {
        const res = await fetch('/api/auth/login', {
            method: 'POST',
            credentials: 'same-origin',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
                'X-XSRF-TOKEN': csrfToken
            },
            body: body.toString()
        });

        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            mostrarAlertaAuth(data.mensaje || 'Usuario o contraseña incorrectos.', 'danger');
            return;
        }
        window.location.href = '/index.html';
    } catch {
        mostrarAlertaAuth('No se pudo conectar con el servidor.', 'danger');
    } finally {
        btn.disabled = false;
    }
}

async function registrarBeneficiario(e) {
    e.preventDefault();
    limpiarAlertaAuth();

    const btn = document.getElementById('btn-registrar');
    const payload = {
        nombreCompleto: document.getElementById('reg-nombre').value.trim(),
        username: document.getElementById('reg-username').value.trim(),
        distrito: document.getElementById('reg-distrito').value,
        email: document.getElementById('reg-email').value.trim(),
        password: document.getElementById('reg-password').value
    };

    if (payload.nombreCompleto.length < 4) {
        mostrarAlertaAuth('Ingrese su nombre completo (mínimo 4 caracteres).', 'warning');
        return;
    }
    if (!/^[a-zA-Z0-9._-]{4,50}$/.test(payload.username)) {
        mostrarAlertaAuth('El usuario debe tener entre 4 y 50 caracteres (letras, números, punto o guion).', 'warning');
        return;
    }
    if (!/^(?=.*[A-Z])(?=.*[a-z])(?=.*\d).{8,72}$/.test(payload.password)) {
        mostrarAlertaAuth('La contraseña debe tener al menos 8 caracteres, una mayúscula, una minúscula y un número.', 'warning');
        return;
    }

    const csrfToken = obtenerCookie('XSRF-TOKEN');

    btn.disabled = true;
    try {
        const res = await fetch('/api/auth/registro', {
            method: 'POST',
            credentials: 'same-origin',
            headers: {
                'Content-Type': 'application/json',
                'X-XSRF-TOKEN': csrfToken
            },
            body: JSON.stringify(payload)
        });

        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            mostrarAlertaAuth(data.mensaje || 'Verifique los datos del formulario.', 'danger');
            return;
        }

        document.getElementById('form-registro').reset();
        document.getElementById('login-username').value = data.username || payload.username;
        bootstrap.Tab.getOrCreateInstance(document.getElementById('tab-login-btn')).show();
        mostrarAlertaAuth(
            `Registro enviado para ${data.nombreCompleto}. Tu cuenta quedará habilitada en cuanto un administrador apruebe tu acceso.`,
            'info'
        );
    } catch {
        mostrarAlertaAuth('Error al registrar la cuenta.', 'danger');
    } finally {
        btn.disabled = false;
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    aplicarPreferenciasAccesibilidad();
    await cargarResumenPublico();

    document.getElementById('form-login').addEventListener('submit', iniciarSesion);
    document.getElementById('form-registro').addEventListener('submit', registrarBeneficiario);

    document.getElementById('btn-login-texto').addEventListener('click', () => {
        const activo = document.body.classList.toggle('modo-texto-grande');
        localStorage.setItem('fds_texto_grande', activo ? '1' : '0');
    });

    document.getElementById('btn-login-contraste').addEventListener('click', () => {
        const activo = document.body.classList.toggle('modo-alto-contraste');
        localStorage.setItem('fds_alto_contraste', activo ? '1' : '0');
    });
});
