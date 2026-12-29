/* El 404 interactivo del kit de errores: los números 4-0-4 se cayeron del perchero.
 * Portado del prototipo aprobado. montar404 devuelve una función que lo detiene. */
export function montar404(escena, opciones = {}) {
const sinMov = matchMedia('(prefers-reduced-motion: reduce)').matches;
const cv = escena.querySelector('canvas'), x = cv.getContext('2d'), estado = escena.querySelector('.estado404');
const AVE = new Image(); AVE.src = '/img/cuervo-blanco.webp';
let W = 0, H = 0, DPR = 1, barraY = 0, pisoY = 0;
const N = [{ ch: '4' }, { ch: '0' }, { ch: '4' }];
const G = 1500; // gravedad px/s²
const BARRA_PERCHA = 30; // la barrita de la percha queda 30 px debajo del tubo
let ave = { x: 0, y: 0, estado: 'posado', t: 0 };
const plumas = [];
let energia = 0, listo = false;
function bitmapDigito(ch, alto) {
  const c = document.createElement('canvas'), f = `italic 900 ${alto}px Archivo, system-ui, sans-serif`;
  const m = c.getContext('2d'); m.font = f; const w = Math.ceil(m.measureText(ch).width) + 24, h = Math.ceil(alto * 1.02) + 24;
  c.width = w * 2; c.height = h * 2; const g = c.getContext('2d'); g.scale(2, 2); g.font = f; g.textAlign = 'center'; g.textBaseline = 'alphabetic';
  const gr = g.createLinearGradient(0, 12, 0, h - 12); gr.addColorStop(0, '#ffffff'); gr.addColorStop(1, '#d6d0c8');
  g.shadowColor = 'rgba(0,0,0,.5)'; g.shadowBlur = 22; g.shadowOffsetY = 12;
  g.fillStyle = gr; g.fillText(ch, w / 2, h - 12 - alto * .02);
  // misma letra sin sombra para medir su borde real
  const mc = document.createElement('canvas'); mc.width = w; mc.height = h; const mg = mc.getContext('2d'); mg.font = f; mg.textAlign = 'center'; mg.fillStyle = '#000'; mg.fillText(ch, w / 2, h - 12 - alto * .02);
  const px = mg.getImageData(0, 0, w, h).data, topCol = new Array(w).fill(Infinity); let top = Infinity;
  for (let xx = 0; xx < w; xx++) for (let yy = 0; yy < h; yy++) if (px[(yy * w + xx) * 4 + 3] > 140) { topCol[xx] = yy; top = Math.min(top, yy); break; }
  let l = w, r = 0; topCol.forEach((t, xx) => { if (t <= top + 16) { l = Math.min(l, xx); r = Math.max(r, xx); } });
  const anchoArriba = r - l, pinzas = anchoArriba >= 64 ? [l + anchoArriba * .2, r - anchoArriba * .2] : [(l + r) / 2];
  const pz = pinzas.map(xx => ({ x: xx - w / 2, top: Math.min(...topCol.slice(Math.max(0, Math.round(xx) - 4), Math.round(xx) + 5)) - h / 2 }));
  const ox = pz.reduce((a, q) => a + q.x, 0) / pz.length; // el número cuelga centrado bajo su gancho
  return { c, w, h, arriba: top - h / 2, pz: pz.map(q => ({ x: q.x - ox, top: q.top })), ox };
}
function medir() {
  const r = escena.getBoundingClientRect(); DPR = Math.min(devicePixelRatio || 1, 2);
  W = r.width; H = r.height; cv.width = Math.round(W * DPR); cv.height = Math.round(H * DPR);
  barraY = 46; pisoY = H - 54;
  const alto = Math.min(H * .34, W * .2, 200), sep = Math.min(W * .27, 300);
  N.forEach((d, i) => {
    const bm = bitmapDigito(d.ch, alto); d.bm = bm; d.r = Math.max(bm.w, bm.h) * .36;
    d.ax = W / 2 + (i - 1) * sep; d.ay = barraY;   // gancho en la barra
    d.L = BARRA_PERCHA + 13 - Math.min(...bm.pz.map(p => p.top)); // las pinzas muerden 6 px del borde de arriba
    if (!d.modo) { d.modo = 'suelo'; d.x = d.ax + (i - 1) * 30 + (Math.random() - .5) * 40; d.y = pisoY - bm.h * .32; d.vx = 0; d.vy = 0; d.a = [-.5, .25, 1.35][i]; d.va = 0; d.th = 0; d.w = 0; d.hth = 0; d.hw = 0; }
    if (d.modo === 'suelo') d.y = Math.min(d.y, pisoY - bm.h * .3);
  });
  ave.x = Math.min(W - 70, N[2].ax + sep * .55); if (ave.estado === 'posado') ave.y = barraY;
}
const ro = new ResizeObserver(medir); ro.observe(escena);
function centroColgado(d) { return { x: d.ax + Math.sin(d.th) * d.L, y: d.ay + Math.cos(d.th) * d.L }; }
function colgar(d) { d.modo = 'yendo'; d.t0 = performance.now(); d.desde = { x: d.x, y: d.y, a: d.a }; }
function revisarListo() {
  if (!listo && N.every(n => n.modo === 'colgado')) {
    listo = true; estado.textContent = '¡Volvió al perchero! Ya puedes seguir'; estado.classList.add('listo');
    ave.estado = 'volviendo'; opciones.alListo && opciones.alListo();
  }
}
function sacudir(fuerza = 1) {
  energia += fuerza;
  if (ave.estado === 'posado') { ave.estado = 'volando'; ave.t = 0; }
  for (let i = 0; i < 10 * fuerza; i++) plumas.push({ x: ave.x + (Math.random() - .5) * 60, y: barraY + Math.random() * 30, vx: (Math.random() - .5) * 120, vy: -40 - Math.random() * 80, r: Math.random() * 6, vr: (Math.random() - .5) * 6, vida: 1 });
  N.forEach(d => {
    if (d.modo === 'suelo') { d.vy = -(420 + Math.random() * 380) * Math.min(1.4, fuerza); d.vx += (Math.random() - .5) * 320; d.va += (Math.random() - .5) * 9; }
    else if (d.modo === 'colgado') d.w += (Math.random() - .5) * 5 * fuerza;
    d.hw += (Math.random() - .5) * 4;
  });
  if (energia >= 3 && !listo) N.forEach((d, i) => { if (d.modo === 'suelo') setTimeout(() => colgar(d), 260 + i * 160); });
  else if (!listo) estado.textContent = `Sacude ${Math.max(1, Math.ceil(3 - energia))} ${Math.ceil(3 - energia) === 1 ? 'vez' : 'veces'} más · o cuélgalos a mano`;
  if (navigator.vibrate) try { navigator.vibrate(30); } catch (e) {}
}
if (opciones.botonSacudir) opciones.botonSacudir.onclick = () => sacudir(1);
// arrastrar números y detectar sacudidas (cambios rápidos de dirección)
let agarre = null, hist = [], giros = 0, ultSigno = 0, ultGiro = 0;
function punto(e) { const r = cv.getBoundingClientRect(); return { x: e.clientX - r.left, y: e.clientY - r.top, t: performance.now() }; }
function digitoEn(p) {
  for (let i = N.length - 1; i >= 0; i--) { const d = N[i]; const c = d.modo === 'colgado' ? centroColgado(d) : d; if (Math.hypot(p.x - c.x, p.y - c.y) < d.r * 1.25) return d; }
  return null;
}
escena.addEventListener('pointerdown', e => {
  const p = punto(e); const d = digitoEn(p); escena.setPointerCapture(e.pointerId); hist = [p];
  if (d && d.modo !== 'yendo') { agarre = { d, ox: d.modo === 'suelo' ? d.x - p.x : 0, oy: d.modo === 'suelo' ? d.y - p.y : 0 }; escena.classList.add('agarrando'); }
});
escena.addEventListener('pointermove', e => {
  const p = punto(e); hist.push(p); if (hist.length > 8) hist.shift();
  if (hist.length > 2) {
    const a = hist[hist.length - 3], v = (p.x - a.x) / Math.max(1, p.t - a.t); const s = Math.sign(v);
    if (Math.abs(v) > 1.3 && s && s !== ultSigno) { if (p.t - ultGiro < 450) giros++; else giros = 1; ultGiro = p.t; ultSigno = s; if (giros >= 3) { giros = 0; sacudir(1); } }
  }
  if (!agarre) return; const d = agarre.d;
  if (d.modo === 'suelo') { d.x = p.x + agarre.ox; d.y = Math.min(p.y + agarre.oy, pisoY - d.bm.h * .3); d.vx = d.vy = 0; d.a *= .9; }
  else if (d.modo === 'colgado') { const th = Math.atan2(p.x - d.ax, p.y - d.ay); const nuevo = Math.max(-1.3, Math.min(1.3, th)); d.w = (nuevo - d.th) * 60; d.th = nuevo; }
});
const soltar = e => {
  escena.classList.remove('agarrando'); if (!agarre) return; const d = agarre.d; agarre = null;
  const a = hist[0], b = hist[hist.length - 1]; const dt = Math.max(16, b.t - a.t) / 1000;
  if (d.modo === 'suelo') {
    // si lo sueltas cerca de su gancho, queda colgado
    const c = { x: d.ax, y: d.ay + d.L };
    if (Math.hypot(d.x - c.x, d.y - c.y) < d.r * 1.6) { colgar(d); estado.textContent = 'Así se hace · cuelga los demás'; }
    else { d.vx = (b.x - a.x) / dt * .8; d.vy = (b.y - a.y) / dt * .8; d.va = d.vx / 300; }
  }
};
escena.addEventListener('pointerup', soltar); escena.addEventListener('pointercancel', soltar);
escena.tabIndex = 0;
escena.addEventListener('keydown', e => { if (e.key === ' ' || e.key === 'Enter' || e.key.toLowerCase() === 's') { e.preventDefault(); sacudir(1); } });

function paso(dt) {
  N.forEach(d => {
    // la percha de cada gancho siempre se mece
    d.hw += (-(G / 70) * Math.sin(d.hth) - 1.6 * d.hw) * dt; d.hth += d.hw * dt;
    if (d.modo === 'suelo') {
      if (agarre && agarre.d === d) return;
      d.vy += G * dt; d.x += d.vx * dt; d.y += d.vy * dt; d.a += d.va * dt;
      const piso = pisoY - d.bm.h * .3;
      if (d.y > piso) { d.y = piso; d.vy *= -.32; d.vx *= .78; d.va = d.va * .6 + (d.vx / 600); if (Math.abs(d.vy) < 40) d.vy = 0; d.a += (Math.round(d.a / (Math.PI / 2)) * (Math.PI / 2) - d.a) * Math.min(1, dt * 3) * (Math.abs(d.vx) < 20 ? 1 : 0); }
      if (d.x < d.r) { d.x = d.r; d.vx = Math.abs(d.vx) * .5; } if (d.x > W - d.r) { d.x = W - d.r; d.vx = -Math.abs(d.vx) * .5; }
      if (d.y < d.r) { d.y = d.r; d.vy = Math.abs(d.vy) * .3; }
      d.va *= Math.pow(.4, dt);
    } else if (d.modo === 'yendo') {
      const k = Math.min(1, (performance.now() - d.t0) / 650), e = 1 - Math.pow(1 - k, 3);
      const c = { x: d.ax, y: d.ay + d.L };
      d.x = d.desde.x + (c.x - d.desde.x) * e; d.y = d.desde.y + (c.y - d.desde.y) * e - Math.sin(e * Math.PI) * 80; d.a = d.desde.a * (1 - e);
      if (k >= 1) { d.modo = 'colgado'; d.th = (Math.random() - .5) * .5; d.w = (Math.random() - .5) * 2; d.hth = d.th; revisarListo(); }
    } else if (d.modo === 'colgado') {
      if (!(agarre && agarre.d === d)) { d.w += (-(G / d.L) * Math.sin(d.th) - .9 * d.w) * dt; d.th += d.w * dt; }
      d.hth = d.th; d.hw = d.w;
    }
  });
  // choques entre números colgados vecinos
  for (let i = 0; i < N.length - 1; i++) {
    const a = N[i], b = N[i + 1]; if (a.modo !== 'colgado' || b.modo !== 'colgado') continue;
    const ca = centroColgado(a), cb = centroColgado(b), dd = Math.hypot(ca.x - cb.x, ca.y - cb.y), min = (a.bm.w + b.bm.w) * .42;
    if (dd < min) { const k = (min - dd) / min * 3; a.w -= k; b.w += k; }
  }
  // el cuervo
  ave.t += dt;
  if (ave.estado === 'volando') { ave.x += 260 * dt; ave.y -= 180 * dt; if (ave.y < -80) ave.estado = 'fuera'; }
  if (ave.estado === 'volviendo') { const objX = Math.min(W - 70, N[2].ax + Math.min(W * .27, 300) * .55); ave.x += (objX - ave.x) * Math.min(1, dt * 2.5); ave.y += (barraY - ave.y) * Math.min(1, dt * 2.5); if (ave.estado === 'fuera') ave.x = W + 60; if (Math.abs(ave.y - barraY) < 1) ave.estado = 'posado'; }
  if (ave.estado === 'fuera' && listo) { ave.estado = 'volviendo'; ave.x = W + 60; ave.y = -60; }
  for (let i = plumas.length - 1; i >= 0; i--) { const p = plumas[i]; p.vy += 220 * dt; p.vx *= .98; p.x += p.vx * dt + Math.sin(p.r * 3) * 20 * dt; p.y += p.vy * dt * .5; p.r += p.vr * dt; p.vida -= dt * .35; if (p.vida <= 0 || p.y > H) plumas.splice(i, 1); }
}
function metal(a, b, vertical) { const m = vertical ? x.createLinearGradient(0, a, 0, b) : x.createLinearGradient(a, 0, b, 0); m.addColorStop(0, '#7d7d7d'); m.addColorStop(.45, '#f4f4f4'); m.addColorStop(1, '#8a8a8a'); return m; }
function dibujarPercha(px, py, th, ancho) {
  x.save(); x.translate(px, py); x.rotate(-th);
  x.shadowColor = 'rgba(0,0,0,.45)'; x.shadowBlur = 4; x.shadowOffsetY = 3;
  // gancho: el mismo de la tienda, abraza el tubo
  x.strokeStyle = metal(-11, 11); x.lineWidth = 3.2; x.lineCap = 'round';
  x.beginPath(); x.moveTo(0, BARRA_PERCHA); x.lineTo(0, 15); x.bezierCurveTo(0, 9, 11, 8, 11, -1); x.arc(0, -1, 11, 0, Math.PI, true); x.quadraticCurveTo(-11, 2, -9, 3); x.stroke();
  // barrita recta de pinzas
  x.lineWidth = 4.2; x.strokeStyle = metal(-ancho / 2, ancho / 2);
  x.beginPath(); x.moveTo(-ancho / 2, BARRA_PERCHA); x.lineTo(ancho / 2, BARRA_PERCHA); x.stroke();
  x.fillStyle = '#c9c9c9'; x.beginPath(); x.arc(0, BARRA_PERCHA, 3.4, 0, Math.PI * 2); x.fill();
  x.restore();
}
function dibujarPinzas(d) {
  // pinzas de metal oscuro que bajan de la barrita y muerden el número donde de verdad está su borde
  const yb = -d.L + BARRA_PERCHA;
  d.bm.pz.forEach(p => {
    const hasta = p.top + 6, alto = hasta - yb;
    x.fillStyle = metal(p.x - 3, p.x + 3); x.fillRect(p.x - 2.5, yb - 1, 5, 6);          // argolla en la barrita
    const g = x.createLinearGradient(p.x - 8, 0, p.x + 8, 0); g.addColorStop(0, '#0d0c0e'); g.addColorStop(.5, '#3a373b'); g.addColorStop(1, '#0d0c0e');
    x.fillStyle = g; x.beginPath(); x.moveTo(p.x - 6, yb + 4); x.lineTo(p.x + 6, yb + 4); x.lineTo(p.x + 8, yb + alto); x.lineTo(p.x - 8, yb + alto); x.closePath(); x.fill();
    x.fillStyle = 'rgba(255,255,255,.18)'; x.fillRect(p.x - 6, yb + 4 + alto * .45, 12, 1.5);  // resorte
  });
}

function dibujarTubo() {
  x.fillStyle = 'rgba(0,0,0,.35)'; x.fillRect(0, barraY + 6, W, 8);
  const gb = x.createLinearGradient(0, barraY - 5, 0, barraY + 5); gb.addColorStop(0, '#5d5d5d'); gb.addColorStop(.32, '#f1f1f1'); gb.addColorStop(.55, '#bdbdbd'); gb.addColorStop(1, '#474747');
  x.fillStyle = gb; x.beginPath(); x.roundRect ? x.roundRect(0, barraY - 5, W, 10, 5) : x.rect(0, barraY - 5, W, 10); x.fill();
  // soportes a la pared, como en la tienda
  [Math.max(14, W * .04), W - Math.max(14, W * .04) - 8].forEach(sx => { const gs = x.createLinearGradient(sx, 0, sx + 8, 0); gs.addColorStop(0, '#4b4b4b'); gs.addColorStop(.45, '#e2e2e2'); gs.addColorStop(1, '#6a6a6a'); x.fillStyle = gs; x.fillRect(sx, barraY - 46, 8, 46); x.fillStyle = '#7a7a7a'; x.fillRect(sx - 9, barraY - 50, 26, 8); });
}
// la parte del gancho que sube por delante del tubo y pasa por encima; la cola queda atrás, tapada por el tubo
function dibujarGanchoFrente(px, py, th) {
  x.save(); x.translate(px, py); x.rotate(-th);
  x.strokeStyle = metal(-11, 11); x.lineWidth = 3.2; x.lineCap = 'round';
  x.beginPath(); x.moveTo(0, BARRA_PERCHA); x.lineTo(0, 15); x.bezierCurveTo(0, 9, 11, 8, 11, -1); x.arc(0, -1, 11, 0, -Math.PI * .62, true); x.stroke();
  x.restore();
}
function dibujar() {
  x.setTransform(DPR, 0, 0, DPR, 0, 0); x.clearRect(0, 0, W, H);
  // piso con sombra
  const gp = x.createLinearGradient(0, pisoY - 10, 0, H); gp.addColorStop(0, 'rgba(0,0,0,0)'); gp.addColorStop(.25, 'rgba(0,0,0,.35)'); gp.addColorStop(1, 'rgba(0,0,0,.55)');
  x.fillStyle = gp; x.fillRect(0, pisoY - 10, W, H - pisoY + 10);
  x.strokeStyle = 'rgba(243,238,231,.08)'; x.beginPath(); x.moveTo(0, pisoY + 8); x.lineTo(W, pisoY + 8); x.stroke();
  dibujarTubo();
  // sombras de los números en el piso
  N.forEach(d => { const c = d.modo === 'colgado' ? centroColgado(d) : d; const alto = Math.max(0, 1 - (pisoY - c.y) / H); x.fillStyle = `rgba(0,0,0,${.35 * alto})`; x.beginPath(); x.ellipse(c.x, pisoY + 6, d.bm.w * .35 * (0.6 + alto * .4), 7, 0, 0, Math.PI * 2); x.fill(); });
  N.forEach(d => {
    const xs = d.bm.pz.map(p => p.x), anchoPercha = Math.max(54, Math.max(...xs) - Math.min(...xs) + 40);
    dibujarPercha(d.ax, d.ay, d.hth, anchoPercha);
    let cx, cy, ang;
    if (d.modo === 'colgado') { const c = centroColgado(d); cx = c.x; cy = c.y; ang = -d.th; }
    else { cx = d.x; cy = d.y; ang = d.a; }
    x.save(); x.translate(cx, cy); x.rotate(ang);
    const ox = d.modo === 'colgado' ? d.bm.ox : 0;
    x.drawImage(d.bm.c, -d.bm.w / 2 - ox, -d.bm.h / 2, d.bm.w, d.bm.h);
    if (d.modo === 'colgado') dibujarPinzas(d);
    x.restore();
  });
  // el tubo va por encima de la cola del gancho, y la parte de adelante del gancho por encima del tubo
  dibujarTubo();
  N.forEach(d => dibujarGanchoFrente(d.ax, d.ay, d.hth));
  // cuervo
  if (AVE.complete && AVE.naturalWidth && ave.estado !== 'fuera') {
    const w = 64, h = w * AVE.naturalHeight / AVE.naturalWidth, aleteo = ave.estado === 'volando' || ave.estado === 'volviendo' ? 1 + Math.sin(ave.t * 30) * .18 : 1;
    x.save(); x.translate(ave.x, ave.y); x.scale(-1, aleteo); x.drawImage(AVE, -w / 2, -h + 4, w, h); x.restore();
  }
  // plumas
  plumas.forEach(p => { x.save(); x.globalAlpha = Math.max(0, p.vida); x.translate(p.x, p.y); x.rotate(p.r); x.fillStyle = '#1a1618'; x.strokeStyle = 'rgba(255,255,255,.45)'; x.beginPath(); x.ellipse(0, 0, 3, 11, 0, 0, Math.PI * 2); x.fill(); x.stroke(); x.restore(); });
}
let tAnt = performance.now();
let vivo = true;
(function bucle(t) {
  if (!vivo) return;
  const dt = Math.min(.033, (t - tAnt) / 1000); tAnt = t;
  if (W) { if (!sinMov) { paso(dt / 2); paso(dt / 2); } dibujar(); }
  requestAnimationFrame(bucle);
})(tAnt);
if (sinMov) estado.textContent = 'Usa el botón Sacudir para colgar los números';
document.fonts && document.fonts.ready.then(() => { N.forEach(d => { d.bm = null; }); medir(); });
return () => { vivo = false; ro.disconnect(); };
}
