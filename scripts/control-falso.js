// Servidor falso de Control para probar las apps sin el backend real: `node scripts/control-falso.js` (puerto 5200).
// Cuentas: ana@demo.mx / Secreta123 (normal) · admin@demo.mx / Secreta123 (administrador: ve las preferencias de avisos)
//          dos@demo.mx (pide código 123456) · temporal@demo.mx (primer acceso). Todos los datos son ficticios.
// Imita las respuestas de routes/auth.js, routes/cuenta.js, routes/jornada.js (hoy, marcar, aviso-ubicacion,
// mis-registros, correcciones) y routes/avisos.js.
// Si el backend cambia, actualizar aquí. La jornada vive en memoria: se reinicia al reiniciar el servidor.
// Pruebas de jornada:
//   - Geocerca «Matriz» en 19.4326,-99.1332 (150 m). En el emulador: `adb emu geo fix -99.1332 19.4326`.
//   - QR del kiosco válido: cualquier clave «3.<n>.<16 caracteres>»; otro id → error QR (vencido).
//   - POST /api/falso/config {"metodo":"app|kiosco|ambos","kiosco":true,"acepto":false,"reiniciar":true}
// Pruebas de registros y avisos (SP-04):
//   - Hay ~2 semanas de historial: un día sin salida y uno fuera de zona.
//   - POST /api/falso/resolver {"aprobar":true,"comentario":"…"} resuelve la última corrección pendiente y crea el aviso.
const http = require('http');
const empresa = { id: 1, nombre: 'Empresa Demo', estado: 'activa', plan: 'base', prueba_vence: null, marca_color: '#D4FF3F', marca_logo: null };
const usuario = (extra = {}) => ({ id: 7, nombre: 'Ana Pérez', correo: 'ana@demo.mx', rol: 'empleado', puesto: 'Ventas', registra_jornada: true, numero_empleado: '0007', debe_cambiar_contrasena: false, dos_pasos_activo: false, ...extra });
const sesion = (u = usuario()) => ({ token: u.rol === 'administrador' ? 'ADMIN' : 'SESION', usuario: u, empresa });
const admin = () => usuario({ id: 8, nombre: 'Luis Gómez', correo: 'admin@demo.mx', rol: 'administrador', puesto: 'Gerente', numero_empleado: '0008' });

// ---------- Jornada (en memoria) ----------
const ZONA = 'America/Mexico_City';
const MATRIZ = { nombre: 'Matriz', latitud: 19.4326, longitud: -99.1332, radio: 150 };
const SIGUIENTES = { null: ['entrada'], entrada: ['inicio_descanso', 'salida'], inicio_descanso: ['fin_descanso'], fin_descanso: ['inicio_descanso', 'salida'], salida: ['entrada'] };
const TEXTO = { entrada: 'Entrada', inicio_descanso: 'Inicio de descanso', fin_descanso: 'Fin de descanso', salida: 'Salida' };
const j = { metodo: 'ambos', kiosco: true, acepto: false, marcajes: [] };
const partes = (d) => {
  const p = Object.fromEntries(new Intl.DateTimeFormat('en-CA', { timeZone: ZONA, year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).formatToParts(d).map((x) => [x.type, x.value]));
  return { fecha: `${p.year}-${p.month}-${p.day}`, hora: `${p.hour}:${p.minute}` };
};
const distancia = (a, b, c, d) => {
  const R = 6371000, r = (x) => (x * Math.PI) / 180;
  const h = Math.sin(r(c - a) / 2) ** 2 + Math.cos(r(a)) * Math.cos(r(c)) * Math.sin(r(d - b) / 2) ** 2;
  return Math.round(2 * R * Math.asin(Math.sqrt(h)));
};
const fmt = (m) => ({ id: m.id, tipo: m.tipo, hora: m.hora.toISOString(), hora_local: partes(m.hora).hora, fecha_local: partes(m.hora).fecha, estado: m.estado, metodo: m.metodo, latitud: m.latitud, longitud: m.longitud, precision: m.precision, distancia: m.distancia, lugar: m.lugar, aproximada: m.aproximada, geocerca: null });
const resumen = (ms, ahora) => {
  let ini = null, desc = null, trab = 0, dsc = 0, entrada = null, salida = null;
  for (const m of ms) {
    const t = m.hora.getTime();
    if (m.tipo === 'entrada') { entrada = entrada || m.hora; ini = t; salida = null; }
    else if (m.tipo === 'inicio_descanso' && ini) { trab += t - ini; ini = null; desc = t; }
    else if (m.tipo === 'fin_descanso') { if (desc) dsc += t - desc; desc = null; ini = t; }
    else if (m.tipo === 'salida') { if (ini) trab += t - ini; ini = null; salida = m.hora; }
  }
  const abierto = ini !== null || desc !== null;
  if (ini) trab += ahora - ini;
  return { entrada, salida, minutosTrabajados: Math.round(trab / 60000), minutosDescanso: Math.round(dsc / 60000), abierto, enDescanso: desc !== null, fueraDeZona: ms.some((m) => m.estado === 'fuera_de_zona'), abierta: abierto };
};
const hoyJornada = () => {
  const ahora = new Date();
  const { fecha } = partes(ahora);
  const hoy = j.marcajes.filter((m) => partes(m.hora).fecha === fecha);
  const ultimo = j.marcajes.at(-1) || null;
  const terminada = hoy.length && hoy[0].tipo === 'entrada' && ultimo?.tipo === 'salida'
    ? { entrada: partes(hoy[0].hora).hora, salida: partes(ultimo.hora).hora, minutos: resumen(hoy, ahora).minutosTrabajados } : null;
  return {
    ahora: ahora.toISOString(), fecha, zona: ZONA, registra_jornada: true, metodo_marcaje: j.metodo, hay_kiosco: j.kiosco, acepto_ubicacion: j.acepto,
    terminada, modalidad: 'sucursal', lugar: { nombre: MATRIZ.nombre, radio: MATRIZ.radio, con_geocerca: true, latitud: MATRIZ.latitud, longitud: MATRIZ.longitud },
    turno: { nombre: 'Matutino', entrada: '09:00', salida: '18:00', tolerancia: 10, hoy: true },
    siguientes: terminada ? [] : SIGUIENTES[ultimo?.tipo ?? null], marcajes: hoy.map(fmt), hoy: hoy.map(fmt), resumen: hoy.length ? resumen(hoy, ahora) : null,
  };
};
const marcar = (b, ua) => {
  if (!j.acepto) return [403, { error: 'Antes de tu primer registro, lee y acepta cómo se usa tu ubicación.', codigo: 'AVISO_UBICACION' }];
  if (typeof b.latitud !== 'number' || typeof b.longitud !== 'number') return [400, { error: 'Activa tu ubicación para marcar: cada registro guarda dónde se hizo.', codigo: 'DATOS_INVALIDOS' }];
  if (j.metodo === 'kiosco' && !b.qr) return [403, { error: 'Tu empresa te pide marcar en el kiosco de tu sucursal: usa «Marcar con QR del kiosco».', codigo: 'SOLO_KIOSCO' }];
  if (j.metodo === 'app' && b.qr) return [403, { error: 'Tu empresa te pide marcar desde la app con tu ubicación, no en el kiosco.', codigo: 'SOLO_APP' }];
  const h = hoyJornada();
  if (b.tipo === 'entrada' && h.terminada) return [409, { error: 'Tu jornada de hoy ya terminó: mañana puedes registrar tu entrada. Si marcaste tu salida por error, pide una corrección.', codigo: 'JORNADA_TERMINADA', siguientes: [] }];
  const ultimo = j.marcajes.at(-1)?.tipo ?? null;
  if (!SIGUIENTES[ultimo].includes(b.tipo)) {
    const motivo = { entrada: 'Ya registraste tu entrada.', inicio_descanso: 'Primero registra tu entrada.', fin_descanso: 'No tienes un descanso abierto.', salida: ultimo === 'inicio_descanso' ? 'Primero termina tu descanso.' : 'Primero registra tu entrada.' }[b.tipo];
    return [409, { error: motivo, codigo: 'ORDEN', siguientes: SIGUIENTES[ultimo] }];
  }
  let ubicacion;
  const dist = distancia(b.latitud, b.longitud, MATRIZ.latitud, MATRIZ.longitud);
  if (b.qr) {
    if (!/^3\.\d+\.[\w-]{16}$/.test(b.qr)) return [400, { error: 'El código QR ya cambió: vuelve a escanearlo en el kiosco.', codigo: 'QR' }];
    ubicacion = { estado: 'validado', distancia: dist, zona: 'QR · Kiosco Matriz' };
  } else {
    const holgura = Math.min(b.precision || 0, 100);
    ubicacion = { estado: dist - holgura <= MATRIZ.radio ? 'validado' : 'fuera_de_zona', distancia: dist, zona: MATRIZ.nombre };
  }
  const aproximada = !b.qr && (b.equipo === 'computadora' || (b.precision ?? 0) > 1000);
  if (aproximada) ubicacion = { estado: 'registrado', distancia: null, zona: ubicacion.zona, aproximada: true };
  const m = { id: j.marcajes.length + 1, tipo: b.tipo, hora: new Date(), estado: ubicacion.estado, metodo: b.qr ? 'qr' : 'web', latitud: b.latitud, longitud: b.longitud, precision: b.precision != null ? Math.round(b.precision) : null, distancia: ubicacion.distancia, lugar: ubicacion.zona, aproximada };
  j.marcajes.push(m);
  console.log('   marcaje:', JSON.stringify({ tipo: b.tipo, equipo: b.equipo, precision: b.precision, qr: b.qr || null, ua }));
  const hora = partes(m.hora).hora;
  const mensaje = aproximada
    ? `${TEXTO[b.tipo]} registrada a las ${hora} con ubicación aproximada. Para la ubicación exacta, marca desde tu celular.`
    : ubicacion.estado === 'fuera_de_zona'
      ? `${TEXTO[b.tipo]} registrada a las ${hora}, fuera de tu zona (a ${ubicacion.distancia} m de ${ubicacion.zona}). Tu administrador lo verá.`
      : `${TEXTO[b.tipo]} registrada a las ${hora} · ${ubicacion.zona}.`;
  return [201, { marcaje: fmt(m), ubicacion, mensaje, siguientes: SIGUIENTES[b.tipo] }];
};

// ---------- Registros, correcciones y avisos (SP-04) ----------
const enZona = (fecha, hora) => new Date(`${fecha}T${hora}:00-06:00`); // CDMX sin horario de verano
const sumarDias = (fecha, n) => { const d = new Date(`${fecha}T12:00:00Z`); d.setUTCDate(d.getUTCDate() + n); return d.toISOString().slice(0, 10); };
const historial = [];
{
  const hoy = partes(new Date()).fecha;
  let id = 1000;
  const marca = (fecha, tipo, hora, estado = 'validado', dist = 20) =>
    historial.push({ id: id++, tipo, hora: enZona(fecha, hora), estado, metodo: 'app', latitud: MATRIZ.latitud, longitud: MATRIZ.longitud, precision: 12, distancia: dist, lugar: MATRIZ.nombre, aproximada: false });
  for (let d = 20; d >= 1; d--) {
    const fecha = sumarDias(hoy, -d);
    const dia = new Date(`${fecha}T12:00:00Z`).getUTCDay();
    if (dia === 0 || dia === 6) continue;
    const min = String((d * 7) % 12).padStart(2, '0');
    marca(fecha, 'entrada', `09:${min}`, d === 5 ? 'fuera_de_zona' : 'validado', d === 5 ? 640 : 20);
    marca(fecha, 'inicio_descanso', '14:00');
    marca(fecha, 'fin_descanso', '14:30');
    if (d !== 3) marca(fecha, 'salida', `18:${min}`);
  }
}
const agrupar = (ms, ahora = new Date()) => {
  const js = []; let actual = null;
  for (const m of ms) {
    if (m.tipo === 'entrada' || !actual) { actual = { fecha: partes(m.hora).fecha, marcajes: [] }; js.push(actual); }
    actual.marcajes.push(m);
    if (m.tipo === 'salida') actual = null;
  }
  return js.map((x) => {
    const ultima = x.marcajes.at(-1);
    const sinCerrar = ultima.tipo !== 'salida';
    const abierta = sinCerrar && ahora - ultima.hora < 20 * 3600000;
    return { fecha: x.fecha, abierta, sin_salida: sinCerrar && !abierta, resumen: resumen(x.marcajes, abierta ? ahora : ultima.hora), marcajes: x.marcajes.map(fmt) };
  });
};
const misRegistros = (q) => {
  const hoy = partes(new Date()).fecha;
  const hasta = /^\d{4}-\d{2}-\d{2}$/.test(q.get('hasta') || '') ? q.get('hasta') : hoy;
  const desde = /^\d{4}-\d{2}-\d{2}$/.test(q.get('desde') || '') ? q.get('desde') : sumarDias(hasta, -13);
  const todos = [...historial, ...j.marcajes].filter((m) => m.estado !== 'corregido').sort((a, b) => a.hora - b.hora);
  const jornadas = agrupar(todos).filter((x) => x.fecha >= desde && x.fecha <= hasta).reverse();
  return { desde, hasta, jornadas };
};
const correcciones = [];
const pedirCorreccion = (b) => {
  if (!TEXTO[b.tipo] || !/^\d{4}-\d{2}-\d{2}$/.test(b.fecha || '') || !/^([01]\d|2[0-3]):[0-5]\d$/.test(b.hora || '')) return [400, { error: 'Revisa los datos.', codigo: 'DATOS_INVALIDOS' }];
  if (!b.motivo || b.motivo.trim().length < 5) return [400, { error: 'Explica en pocas palabras qué pasó.', codigo: 'DATOS_INVALIDOS' }];
  const hora = enZona(b.fecha, b.hora);
  if (hora > new Date()) return [400, { error: 'La hora que propones todavía no pasa.', codigo: 'FUTURO' }];
  if (Date.now() - hora > 31 * 86400000) return [400, { error: 'Solo se corrigen registros del último mes.', codigo: 'MUY_ANTIGUO' }];
  const original = b.id_marcaje_original ? [...historial, ...j.marcajes].find((m) => m.id === b.id_marcaje_original) : null;
  if (b.id_marcaje_original && !original) return [404, { error: 'Ese registro no existe.', codigo: 'NO_EXISTE' }];
  const c = { id: correcciones.length + 1, tipo: b.tipo, hora, motivo: b.motivo.trim(), estado: 'pendiente', comentario: null, resuelta_en: null, creada_en: new Date(), original };
  correcciones.unshift(c);
  return [201, { correccion: { id_correccion: c.id } }];
};
const fmtCorreccion = (c) => ({ id: c.id, tipo: c.tipo, hora_propuesta: c.hora.toISOString(), hora_local: partes(c.hora).hora, fecha_local: partes(c.hora).fecha, motivo: c.motivo, estado: c.estado, comentario: c.comentario, resuelta_en: c.resuelta_en, creada_en: c.creada_en.toISOString(), original: c.original ? fmt(c.original) : null });
const avisos = [];
const avisar = (titulo, texto, tipo, enlace = null, horasAtras = 0) =>
  avisos.unshift({ id: avisos.length + 1, tipo, titulo, texto, enlace, por_correo: false, leido_en: null, created_at: new Date(Date.now() - horasAtras * 3600000) });
avisar('Salida pendiente', 'No has registrado tu salida del turno Matutino.', 'salida_pendiente', '/panel/marcar', 50);
avisar('Horas extra aprobadas', 'Tus 45 min extra del lunes quedaron aprobados.', 'extra_resuelta', '/panel/mis-registros', 26);
avisar('Próximo descanso obligatorio', 'El 25 de diciembre es descanso obligatorio.', 'descanso_obligatorio', '/panel/calendario', 2);
const TIPOS_AVISO = {
  entrada_no_registrada: { titulo: 'Entrada no registrada', cuando: '15 min después del inicio del turno, a la persona y a quien la supervisa', defecto: true },
  salida_pendiente: { titulo: 'Salida pendiente', cuando: '30 min después del fin del turno', defecto: true },
  cerca_del_limite: { titulo: 'Jornada cerca del límite', cuando: 'Al llegar a 11 h en el día (el máximo es 12 h)', defecto: true },
  horas_extra: { titulo: 'Horas extra por aprobar', cuando: 'En cuanto alguien registra su salida con tiempo extra', defecto: true },
  fuera_de_zona: { titulo: 'Marcaje fuera de zona', cuando: 'Cuando alguien marca fuera de su geocerca', defecto: true },
  descanso_obligatorio: { titulo: 'Próximo descanso obligatorio', cuando: '7 días antes, con quién tiene turno ese día', defecto: false },
};
const prefs = {};
const preferencias = () => ({
  canales: { sistema: true, correo: empresa.plan !== 'esencial', whatsapp: false },
  tipos: Object.entries(TIPOS_AVISO).map(([id, t]) => ({ id, titulo: t.titulo, cuando: t.cuando, activo: prefs[id] ?? t.defecto })),
});
const listaAvisos = () => ({
  no_leidos: avisos.filter((a) => !a.leido_en).length,
  avisos: avisos.slice(0, 40).map((a) => ({ id: a.id, tipo: a.tipo, titulo: a.titulo, texto: a.texto, enlace: a.enlace, por_correo: a.por_correo, leido: Boolean(a.leido_en), creado_en: a.created_at.toISOString() })),
});

http.createServer((req, res) => {
  let cuerpo = '';
  req.on('data', (c) => (cuerpo += c));
  req.on('end', () => {
    const b = cuerpo ? JSON.parse(cuerpo) : {};
    const tok = (req.headers.authorization || '').replace('Bearer ', '');
    const r = (estado, datos) => { res.writeHead(estado, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(datos)); console.log(req.method, req.url, estado); };
    const url = new URL(req.url, 'http://x');
    const ruta = `${req.method} ${url.pathname}`;
    const conSesion = tok === 'SESION' || tok === 'ADMIN';
    if (ruta === 'GET /api/salud') return r(200, { ok: true, servicio: 'AvantCode Control (falso)', fecha: new Date().toISOString() });
    if (ruta === 'POST /api/auth/entrar') {
      if (b.correo === 'dos@demo.mx') return r(200, { dos_pasos: true, desafio: 'DESAFIO' });
      if (b.correo === 'temporal@demo.mx') return r(200, { ...sesion(usuario({ debe_cambiar_contrasena: true, correo: 'temporal@demo.mx' })), token: 'CAMBIO' });
      if (b.correo === 'ana@demo.mx' && b.contrasena === 'Secreta123') return r(200, sesion());
      if (b.correo === 'admin@demo.mx' && b.contrasena === 'Secreta123') return r(200, sesion(admin()));
      return r(401, { error: 'Los datos de acceso no son correctos.', codigo: 'DATOS_INCORRECTOS' });
    }
    if (ruta === 'POST /api/auth/dos-pasos') {
      if (b.desafio === 'DESAFIO' && b.codigo === '123456') return r(200, sesion(usuario({ dos_pasos_activo: true })));
      return r(401, { error: 'El código no es correcto. Revisa tu app e intenta de nuevo.', codigo: 'CODIGO_INCORRECTO' });
    }
    if (ruta === 'GET /api/auth/yo') {
      if (tok === 'SESION') return r(200, { usuario: { ...usuario(), con_contrasena: true }, empresa });
      if (tok === 'ADMIN') return r(200, { usuario: { ...admin(), con_contrasena: true }, empresa });
      if (tok === 'CAMBIO') return r(200, { usuario: usuario({ debe_cambiar_contrasena: true }), empresa });
      return r(401, { error: 'Tu sesión terminó. Inicia sesión de nuevo.', codigo: 'SESION_VENCIDA' });
    }
    if (ruta === 'POST /api/cuenta/primer-acceso') return tok === 'CAMBIO' ? r(200, sesion()) : r(401, { error: 'Inicia sesión.', codigo: 'SESION_VENCIDA' });
    if (ruta === 'POST /api/cuenta/contrasena') {
      if (b.actual !== 'Secreta123') return r(400, { error: 'Tu contraseña actual no es correcta.', codigo: 'ACTUAL_INCORRECTA' });
      return r(200, { ...sesion(), usuario: { ...usuario(), con_contrasena: true } });
    }
    if (ruta === 'POST /api/cuenta/pin') {
      if (!/^\d{4,6}$/.test(String(b.pin || ''))) return r(400, { error: 'El PIN son 4 a 6 números.', codigo: 'DATOS_INVALIDOS' });
      if (/^(\d)\1+$/.test(b.pin) || '0123456789'.includes(b.pin) || '9876543210'.includes(b.pin)) return r(400, { error: 'Elige un PIN menos obvio (no repetido ni seguido).', codigo: 'PIN_DEBIL' });
      if (b.contrasena !== 'Secreta123') return r(400, { error: 'Tu contraseña no es correcta.', codigo: 'CONTRASENA' });
      return r(200, { ok: true, numero_empleado: tok === 'ADMIN' ? '0008' : '0007' });
    }
    if ((url.pathname.startsWith('/api/jornada/') || url.pathname.startsWith('/api/avisos')) && !conSesion) return r(401, { error: 'Tu sesión terminó. Inicia sesión de nuevo.', codigo: 'SESION_VENCIDA' });
    if (ruta === 'GET /api/jornada/hoy') return r(200, hoyJornada());
    if (ruta === 'POST /api/jornada/aviso-ubicacion') { j.acepto = true; return r(200, { ok: true }); }
    if (ruta === 'POST /api/jornada/marcar') return r(...marcar(b, req.headers['user-agent']));
    if (ruta === 'GET /api/jornada/mis-registros') return r(200, misRegistros(url.searchParams));
    if (ruta === 'POST /api/jornada/correcciones') return r(...pedirCorreccion(b));
    if (ruta === 'GET /api/jornada/correcciones/mias') return r(200, { correcciones: correcciones.slice(0, 50).map(fmtCorreccion) });
    if (ruta === 'GET /api/avisos') return r(200, listaAvisos());
    if (ruta === 'POST /api/avisos/leidos') {
      const ids = Array.isArray(b.ids) ? b.ids.map(Number) : [];
      for (const a of avisos) if (!a.leido_en && (b.todos || ids.includes(a.id))) a.leido_en = new Date();
      return r(200, { ok: true });
    }
    if (url.pathname === '/api/avisos/preferencias' && tok !== 'ADMIN') return r(403, { error: 'Esta sección es para quien administra la empresa.', codigo: 'SIN_PERMISO' });
    if (ruta === 'GET /api/avisos/preferencias') return r(200, { plan: empresa.plan, ...preferencias() });
    if (ruta === 'PUT /api/avisos/preferencias') {
      for (const [id, v] of Object.entries(b)) if (TIPOS_AVISO[id] && typeof v === 'boolean') prefs[id] = v;
      return r(200, preferencias());
    }
    if (ruta === 'POST /api/falso/resolver') {
      const c = correcciones.find((x) => x.estado === 'pendiente');
      if (!c) return r(404, { error: 'No hay correcciones pendientes.' });
      c.estado = b.aprobar === false ? 'rechazada' : 'aprobada';
      c.comentario = b.comentario || null;
      c.resuelta_en = new Date();
      const texto = `Tu ${TEXTO[c.tipo].toLowerCase()} del ${partes(c.hora).fecha} a las ${partes(c.hora).hora}${c.estado === 'aprobada' ? ' quedó registrada.' : ' no se aprobó.'}${c.comentario ? ` «${c.comentario}»` : ''}`;
      avisar(c.estado === 'aprobada' ? 'Corrección aprobada' : 'Corrección rechazada', texto, 'correccion_resuelta', '/panel/mis-registros');
      if (c.estado === 'aprobada') {
        if (c.original) c.original.estado = 'corregido';
        historial.push({ id: 5000 + c.id, tipo: c.tipo, hora: c.hora, estado: 'registrado', metodo: 'correccion', latitud: null, longitud: null, precision: null, distancia: null, lugar: null, aproximada: false });
      }
      return r(200, fmtCorreccion(c));
    }
    if (ruta === 'POST /api/falso/config') {
      if (b.reiniciar) j.marcajes = [];
      for (const k of ['metodo', 'kiosco', 'acepto']) if (b[k] !== undefined) j[k] = b[k];
      return r(200, { ...j, marcajes: j.marcajes.length });
    }
    r(404, { error: 'No existe', codigo: 'NO_EXISTE' });
  });
}).listen(5200, () => console.log('Control falso en :5200'));
