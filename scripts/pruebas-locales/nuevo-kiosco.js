// Da de alta un kiosco en la sucursal Matriz de «Empresa Demo» e imprime su código de activación
// (8 caracteres, vale 24 h y una sola vez). Para probar el modo kiosco de la app.
// Uso: node scripts/pruebas-locales/nuevo-kiosco.js ["Nombre del kiosco"]
const API = 'http://localhost:5200/api';
const llamar = async (metodo, ruta, cuerpo, token) => {
  const r = await fetch(API + ruta, {
    method: metodo,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: cuerpo ? JSON.stringify(cuerpo) : undefined,
  });
  const datos = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(`${metodo} ${ruta} → ${r.status} ${JSON.stringify(datos)}`);
  return datos;
};

(async () => {
  const { token } = await llamar('POST', '/auth/entrar', { correo: 'dueno@ejemplo.mx', contrasena: 'Prueba2026x' });
  const { sucursales } = await llamar('GET', '/sucursales', null, token);
  const matriz = sucursales.find((s) => s.nombre === 'Matriz') || sucursales[0];
  const nombre = process.argv[2] || `Tableta ${new Date().toISOString().slice(11, 16)}`;
  const { codigo } = await llamar('POST', '/dispositivos', { nombre, id_sucursal: matriz.id ?? matriz.id_sucursal }, token);
  console.log(`Kiosco «${nombre}» (${matriz.nombre}) · código de activación: ${codigo}`);
})().catch((e) => { console.error(e.message); process.exit(1); });
