// Crea la empresa ficticia «Empresa Demo» en el backend REAL de Control corriendo en local (MySQL en Docker).
// Usa la API real (las mismas reglas que producción) y solo toca la base directamente para poner contraseñas
// conocidas, porque sin SMTP las temporales no se pueden leer. Todos los datos son ficticios.
// Uso: node scripts/pruebas-locales/sembrar-empresa.js   (backend en :5200 con su .env local)
const path = require('path');
const fs = require('fs');
const crypto = require('crypto');
const BACK = path.resolve(process.env.HOME, 'Projects/Avantcode/Apps/web/avantcode-control/backend');
const req = (m) => require(path.join(BACK, 'node_modules', m));
req('dotenv').config({ path: path.join(BACK, '.env') });
const bcrypt = req('bcryptjs');
const mysql = req('mysql2/promise');

const API = 'http://localhost:5200/api';
const CONTRASENA = 'Prueba2026x';
const TEMPORAL = 'Temporal2026x';
const DOMINIO = 'ejemplo.mx';

const llamar = async (metodo, ruta, cuerpo, token, extra = {}) => {
  const r = await fetch(API + ruta, {
    method: metodo,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}), ...extra },
    body: cuerpo ? JSON.stringify(cuerpo) : undefined,
  });
  const datos = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(`${metodo} ${ruta} → ${r.status} ${JSON.stringify(datos)}`);
  return datos;
};

const entrar = async (correo, contrasena = CONTRASENA) => (await llamar('POST', '/auth/entrar', { correo, contrasena })).token;

// TOTP igual que utils/claves.js (para activar y probar la verificación en dos pasos).
const B32 = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';
const deB32 = (t) => { let bits = 0, v = 0; const out = []; for (const c of t.replace(/=+$/, '').toUpperCase()) { const i = B32.indexOf(c); if (i < 0) continue; v = (v << 5) | i; bits += 5; if (bits >= 8) { out.push((v >>> (bits - 8)) & 255); bits -= 8; } } return Buffer.from(out); };
const totp = (s, t = Date.now()) => { const c = Buffer.alloc(8); c.writeBigUInt64BE(BigInt(Math.floor(t / 30000))); const h = crypto.createHmac('sha1', deB32(s)).update(c).digest(); const o = h[h.length - 1] & 15; return String((h.readUInt32BE(o) & 0x7fffffff) % 1e6).padStart(6, '0'); };

(async () => {
  const db = await mysql.createConnection({ host: process.env.DB_HOST, port: process.env.DB_PORT, user: process.env.DB_USER, password: process.env.DB_PASSWORD, database: process.env.DB_NAME });
  const [ya] = await db.query('SELECT id_empresa FROM empresas WHERE nombre = ?', ['Empresa Demo']);
  if (ya.length) { console.log('«Empresa Demo» ya existe. Para empezar de cero: ./scripts/pruebas-locales/entorno.sh borrar'); process.exit(0); }
  const hash = (c) => bcrypt.hash(c, 10);

  // 1. Activación, como lo hace sistema.avantcode.mx
  const empresa = await llamar('POST', '/sistema/empresas', {
    folio: 'DEMO-001', empresa: { nombre: 'Empresa Demo' }, dueno: { nombre: 'Dueño Demo', correo: `dueno@${DOMINIO}` },
    plan: 'empresarial', modulos: ['jornada'], geocercas: true,
  }, null, { 'X-Sistema-Key': process.env.SISTEMA_KEY });
  await db.query('UPDATE usuarios SET contrasena_hash = ?, debe_cambiar_contrasena = 0, contrasena_vence_en = NULL WHERE correo = ?', [await hash(CONTRASENA), `dueno@${DOMINIO}`]);
  const dueno = await entrar(`dueno@${DOMINIO}`);

  // 2. Sucursales con geocerca y turno
  const matriz = (await llamar('POST', '/sucursales', { nombre: 'Matriz', direccion: 'Centro, CDMX (ficticia)', latitud: 19.4326, longitud: -99.1332, radio_metros: 150, zona_horaria: 'America/Mexico_City' }, dueno)).sucursal;
  const norte = (await llamar('POST', '/sucursales', { nombre: 'Sucursal Norte', direccion: 'Ficticia', latitud: 19.5, longitud: -99.13, radio_metros: 200, zona_horaria: 'America/Mexico_City' }, dueno)).sucursal;
  const turno = (await llamar('POST', '/turnos', { nombre: 'Matutino', dias: [1, 2, 3, 4, 5], hora_entrada: '09:00', hora_salida: '18:00', tolerancia_minutos: 10 }, dueno)).turno;
  const idDe = (x) => x.id ?? x.id_sucursal ?? x.id_turno;

  // Kiosco de Matriz, ya activado (su llave sirve para pedir el QR: GET /kiosco/estado)
  const { codigo } = await llamar('POST', '/dispositivos', { nombre: 'Kiosco Matriz', id_sucursal: idDe(matriz) }, dueno);
  const { llave } = await llamar('POST', '/kiosco/activar', { codigo });

  // 3. Personas (alta real; la contraseña temporal se reemplaza por una conocida)
  const personas = [
    { n: 1, nombre: 'Empleado Uno', rol: 'empleado', puesto: 'Ventas', metodo: 'ambos', suc: matriz },
    { n: 2, nombre: 'Empleado Dos', rol: 'empleado', puesto: 'Almacén', metodo: 'ambos', suc: matriz, dosPasos: true },
    { n: 3, nombre: 'Empleado Tres', rol: 'empleado', puesto: 'Ventas', metodo: 'app', suc: norte, temporal: true },
    { n: 4, nombre: 'Empleado Cuatro', rol: 'empleado', puesto: 'Mostrador', metodo: 'kiosco', suc: matriz },
    { n: 5, nombre: 'Administrador Demo', rol: 'administrador', puesto: 'Gerente', metodo: 'ambos', suc: matriz },
  ];
  const secretos = {};
  for (const p of personas) {
    const correo = p.rol === 'administrador' ? `admin@${DOMINIO}` : `empleado${p.n}@${DOMINIO}`;
    const alta = await llamar('POST', '/personas', { nombre: p.nombre, correo, puesto: p.puesto, rol: p.rol }, dueno);
    const id = alta.persona?.id ?? alta.persona?.id_usuario ?? alta.id;
    await llamar('PATCH', `/personas/${id}/jornada`, { registra_jornada: true, modalidad: 'sucursal', metodo_marcaje: p.metodo, id_sucursal: idDe(p.suc), id_turno: idDe(turno), numero_empleado: String(100 + p.n) }, dueno);
    if (p.temporal) {
      await db.query('UPDATE usuarios SET contrasena_hash = ?, debe_cambiar_contrasena = 1, contrasena_vence_en = DATE_ADD(UTC_TIMESTAMP(), INTERVAL 7 DAY) WHERE correo = ?', [await hash(TEMPORAL), correo]);
    } else {
      await db.query('UPDATE usuarios SET contrasena_hash = ?, debe_cambiar_contrasena = 0, contrasena_vence_en = NULL WHERE correo = ?', [await hash(CONTRASENA), correo]);
    }
    if (p.dosPasos) {
      const t = await entrar(correo);
      const { secreto } = await llamar('POST', '/cuenta/dos-pasos/iniciar', {}, t);
      await llamar('POST', '/cuenta/dos-pasos/confirmar', { codigo: totp(secreto) }, t);
      secretos[correo] = secreto;
    }
    console.log(`✓ ${p.nombre.padEnd(20)} ${correo.padEnd(24)} ${p.rol.padEnd(13)} marca: ${p.metodo}${p.temporal ? ' · contraseña temporal' : ''}${p.dosPasos ? ' · dos pasos' : ''}`);
  }
  // 4. Historial de Empleado Uno, relativo a hoy (las pruebas de iOS y el demo lo usan). Hoy queda libre para marcar.
  //    Antier: jornada sin conexión (entrada validada, descanso rechazado, salida «en revisión»).
  //    Ayer: no marcó y pidió dos correcciones, aprobadas. El orden importa: un marcaje sin conexión no se
  //    acepta si ya hay otro posterior.
  const fechaLocal = (dias) => new Date(Date.now() - 6 * 3600000 - dias * 86400000).toISOString().slice(0, 10); // CDMX, UTC-6
  const instante = (dias, hora) => `${fechaLocal(dias)}T${hora}:00-06:00`;
  const uno = await entrar(`empleado1@${DOMINIO}`);
  const admin = await entrar(`admin@${DOMINIO}`);
  await llamar('POST', '/jornada/aviso-ubicacion', {}, uno);
  const sinConexion = {};
  for (const [tipo, hora] of [['entrada', '09:02'], ['inicio_descanso', '14:00'], ['fin_descanso', '15:00'], ['salida', '18:05']]) {
    const r = await llamar('POST', '/jornada/marcar', {
      tipo, latitud: 19.4327, longitud: -99.1331, precision: 15, equipo: 'app',
      id_cliente: crypto.randomUUID(), origen: 'sin_conexion', hora_dispositivo: instante(2, hora),
    }, uno, { 'User-Agent': 'AvantCodeControl/siembra' });
    sinConexion[tipo] = r.marcaje?.id ?? r.marcaje?.id_marcaje;
  }
  await llamar('POST', `/jornada/marcajes/${sinConexion.entrada}/revisar`, { decision: 'validar' }, admin);
  for (const tipo of ['inicio_descanso', 'fin_descanso']) {
    await llamar('POST', `/jornada/marcajes/${sinConexion[tipo]}/revisar`, { decision: 'rechazar', motivo: 'No coincide con la cámara de la sucursal.' }, admin);
  }
  for (const [tipo, hora] of [['entrada', '09:00'], ['salida', '18:00']]) {
    const { correccion } = await llamar('POST', '/jornada/correcciones', { tipo, fecha: fechaLocal(1), hora, motivo: 'Olvidé marcar desde la app.' }, uno);
    await llamar('POST', `/jornada/correcciones/${correccion.id_correccion ?? correccion.id}/resolver`, { decision: 'aprobar' }, admin);
  }
  // PIN del kiosco (los que usan el demo y testModoKiosco): 101 → 1357, 104 → 2468, 105 → 2580.
  for (const [correo, pin] of [[`empleado1@${DOMINIO}`, '1357'], [`empleado4@${DOMINIO}`, '2468'], [`admin@${DOMINIO}`, '2580']]) {
    await llamar('POST', '/cuenta/pin', { pin, contrasena: CONTRASENA }, correo === `empleado1@${DOMINIO}` ? uno : correo === `admin@${DOMINIO}` ? admin : await entrar(correo));
  }
  console.log(`✓ Historial de Empleado Uno: ${fechaLocal(2)} sin conexión (1 validado, 2 rechazados, 1 en revisión) y ${fechaLocal(1)} con 2 correcciones aprobadas`);
  // 5. Actividades de Empleado Uno (C5 de SP-06B): una por estado que la persona puede avanzar, una vencida y una en revisión.
  const { personas } = await llamar('GET', '/actividades', null, admin);
  const idUno = personas.find((p) => p.nombre === 'Empleado Uno')?.id;
  const fechaFutura = (dias) => fechaLocal(-dias);
  const actividades = [
    { titulo: 'Contar el inventario de la vitrina', descripcion: 'Anota las piezas de cada repisa y súbelo en la hoja del equipo.', prioridad: 'alta', fecha_limite: fechaFutura(2) },
    { titulo: 'Revisar precios de la promoción', prioridad: 'media', fecha_limite: fechaLocal(1) },
    { titulo: 'Ordenar el almacén', descripcion: 'Cajas nuevas al fondo, devoluciones a la entrada.', prioridad: 'baja' },
  ];
  const creadas = [];
  for (const a of actividades) creadas.push((await llamar('POST', '/actividades', { ...a, id_asignado: idUno }, admin)).actividad);
  await llamar('PATCH', `/actividades/${creadas[2].id}`, { estado: 'en_progreso' }, uno);
  await llamar('PATCH', `/actividades/${creadas[2].id}`, { estado: 'en_revision' }, uno);
  console.log('✓ Actividades de Empleado Uno: 2 pendientes (una vencida) y 1 en revisión');

  fs.writeFileSync(path.join(__dirname, '.secretos-2fa.json'), JSON.stringify(secretos, null, 2), { mode: 0o600 });
  fs.writeFileSync(path.join(__dirname, '.llave-kiosco'), llave, { mode: 0o600 });
  await db.end();
  console.log(`\nEmpresa ${empresa.id_empresa} lista. Contraseña de todos: ${CONTRASENA} (Empleado Tres: temporal ${TEMPORAL}).`);
  console.log('Código de dos pasos de empleado2: node scripts/pruebas-locales/codigo-2fa.js');
})().catch((e) => { console.error('✗', e.message); process.exit(1); });
