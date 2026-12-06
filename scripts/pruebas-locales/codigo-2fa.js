// Código actual de la verificación en dos pasos de las cuentas ficticias (como una app autenticadora).
const crypto = require('crypto');
const s = require('./.secretos-2fa.json');
const B32 = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';
const deB32 = (t) => { let bits = 0, v = 0; const out = []; for (const c of t.toUpperCase()) { const i = B32.indexOf(c); if (i < 0) continue; v = (v << 5) | i; bits += 5; if (bits >= 8) { out.push((v >>> (bits - 8)) & 255); bits -= 8; } } return Buffer.from(out); };
const totp = (sec) => { const c = Buffer.alloc(8); c.writeBigUInt64BE(BigInt(Math.floor(Date.now() / 30000))); const h = crypto.createHmac('sha1', deB32(sec)).update(c).digest(); const o = h[h.length - 1] & 15; return String((h.readUInt32BE(o) & 0x7fffffff) % 1e6).padStart(6, '0'); };
for (const [correo, sec] of Object.entries(s)) console.log(`${correo}: ${totp(sec)} (cambia en ${30 - Math.floor(Date.now() / 1000) % 30} s)`);
