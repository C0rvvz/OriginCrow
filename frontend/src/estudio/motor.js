/* Estudio de diseño 3D (prototipo aprobado) conectado al API.
 * Lo monta <Estudio/> y devuelve una función que detiene el dibujo y libera WebGL al salir.
 * Generado por portar_estudio.py desde el prototipo. */
export function iniciarEstudio(opciones) {
let _vivo = true;
const _limpieza = [];
const enVentana = (t, f, o) => { window.addEventListener(t, f, o); _limpieza.push(() => window.removeEventListener(t, f, o)); };
const cadaTanto = (f, ms) => { const id = window.setInterval(f, ms); _limpieza.push(() => window.clearInterval(id)); return id; };
const observar = f => { const ro = new ResizeObserver(f); _limpieza.push(() => ro.disconnect()); return ro; };
const $ = id => document.getElementById(id);
const PI = Math.PI;
const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
const lerp = (a, b, t) => a + (b - a) * t;
const suave = (a, b, x) => { const t = clamp((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };
const uid = () => Math.random().toString(36).slice(2, 9);
const guardarLS = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); return true; } catch (e) { return false; } };
const leerLS = (k, d) => { try { const v = localStorage.getItem(k); return v ? JSON.parse(v) : d; } catch (e) { return d; } };

/* ================= datos fijos ================= */
const PIEZAS = ['delantero', 'espalda', 'mangaIzq', 'mangaDer', 'cuello'];
const NOMBRE = { delantero: 'Delantero', espalda: 'Espalda', mangaIzq: 'Manga izq.', mangaDer: 'Manga der.', cuello: 'Cuello' };
const CM = 52; // centímetros por unidad del modelo (talla M)
const PRENDAS = {
  oversize: { W: 1.22, H: 1.34, D: 0.44, cuello: 0.40, cF: 0.15, cB: 0.05, hombro: 0.07, mL: 0.54, mR1: 0.25, mR2: 0.215, mAng: 40, caida: 0.13 },
  regular: { W: 1.04, H: 1.40, D: 0.40, cuello: 0.37, cF: 0.16, cB: 0.05, hombro: 0.11, mL: 0.42, mR1: 0.215, mR2: 0.175, mAng: 46, caida: 0.04 },
  crop: { W: 1.16, H: 0.96, D: 0.42, cuello: 0.39, cF: 0.15, cB: 0.05, hombro: 0.08, mL: 0.48, mR1: 0.235, mR2: 0.205, mAng: 42, caida: 0.10 }
};
const RES = 820; // px de lienzo por unidad
const TELAS = [
  ['Negro carbón', '#141216'], ['Negro lavado', '#2b2a2e'], ['Vino', '#561322'], ['Oliva', '#3c4030'],
  ['Arena', '#c9b791'], ['Hueso', '#ebe4d6'], ['Blanco', '#f5f4f1'], ['Gris jaspe', '#8e8d91']
];
const TINTES = { original: null, oro: '#d9b86c', plata: 'plata', blanco: '#f3f1ec', negro: '#141216', vino: '#6e1526' };
const ARTE = [
  { k: 'pechera', n: 'Pechera barroca', src: '/estudio/art/pechera.webp', tipo: 'imagen', ancho: .72 },
  { k: 'banda', n: 'Banda barroca', src: '/estudio/art/banda-barroca.webp', tipo: 'banda' },
  { k: 'medallon', n: 'Medallón', src: '/estudio/art/medallon.webp', tipo: 'imagen', ancho: .5 },
  { k: 'damasco', n: 'Damasco (patrón)', src: '/estudio/art/damasco.webp', tipo: 'patron' },
  { k: 'logo', n: 'Logo dorado', src: '/estudio/art/logo-gold.webp', tipo: 'imagen', ancho: .3 },
  { k: 'wordmark', n: 'Wordmark', src: '/estudio/art/logo-wordmark.webp', tipo: 'imagen', ancho: .6 }
];
const FUENTES = [['Cinzel', 'Cinzel', 700], ['UnifrakturMaguntia', 'Gótica', 400], ['Archivo', 'Archivo', 900], ['Playfair Display', 'Playfair', 600]];

/* ================= estado ================= */
let E = nuevoEstado();
const UI = { pieza: 'delantero', sel: null, tab: 'arte', enfoque: null };
const R = {}; // recursos: k -> {img, n}
function nuevoEstado() {
  return { id: uid(), idServidor: null, coleccionId: null, nombre: 'Diseño sin título', prenda: 'oversize', estado: 'BORRADOR',
    tela: { color: '#141216', tejido: 'jersey', arrugas: 1, costuras: true },
    escena: { fondo: 'estudio', luzDir: -35, luzInt: 1, foil: 1 }, capas: [], subidos: {} };
}

/* ================= carga de recursos ================= */
const barra = $('carga');
function cargarImg(src) {
  return new Promise((ok, mal) => {
    const im = new Image(); im.decoding = 'async';
    let intentos = 0;
    im.onload = () => ok(im);
    im.onerror = () => { if (++intentos < 3) setTimeout(() => { im.src = src + (src.startsWith('data:') ? '' : '?r=' + intentos); }, 400 * intentos); else mal(new Error('No cargó ' + src)); };
    im.src = src;
  });
}
async function cargarTodo() {
  let n = 0; const total = ARTE.length;
  await Promise.all(ARTE.map(a => cargarImg(a.src).then(im => { R[a.k] = { img: im, n: a.n }; }).catch(() => {}).finally(() => { n++; barra.style.animation = 'none'; barra.style.width = (28 + 72 * n / total) + '%'; })));
  try { await Promise.race([Promise.all(FUENTES.map(f => document.fonts.load(`${f[2]} 80px "${f[0]}"`))), new Promise(r => setTimeout(r, 2500))]); } catch (e) {}
  barra.classList.add('listo');
  // si una fuente llega tarde, se vuelven a dibujar los textos
  if (document.fonts) document.fonts.addEventListener('loadingdone', () => { for (const k of [...CACHE.keys()]) if (k.startsWith('t|')) CACHE.delete(k); if (LZ.delantero) marcar('*'); });
}

/* ================= geometría de la prenda ================= */
let P = PRENDAS.oversize, DIM = {}, ARCO = null, TOPE = {}, CONTORNO = {};
function tablaArco(a, b) {
  const n = 600, th = [], s = [0];
  for (let i = 0; i <= n; i++) th.push(-PI / 2 + PI * i / n);
  for (let i = 1; i <= n; i++) s.push(s[i - 1] + Math.hypot(a * (Math.sin(th[i]) - Math.sin(th[i - 1])), b * (Math.cos(th[i]) - Math.cos(th[i - 1]))));
  const total = s[n];
  const f = u => { const t = u * total; let lo = 0, hi = n; while (hi - lo > 1) { const m = (lo + hi) >> 1; if (s[m] < t) lo = m; else hi = m; } const k = (t - s[lo]) / ((s[hi] - s[lo]) || 1); return lerp(th[lo], th[hi], k); };
  f.total = total; return f;
}
function yTope(ax, lado) {
  const nh = P.cuello / 2, a = P.W / 2;
  if (ax < nh) return P.H - (lado > 0 ? P.cF : P.cB) * Math.sqrt(1 - (ax / nh) ** 2);
  return P.H - P.hombro * Math.pow(clamp((ax - nh) / (a - nh), 0, 1), 1.3);
}
function zTopeDuro(ax, lado) {
  const nh = P.cuello / 2, b = P.D / 2;
  if (ax >= nh) return 0;
  return lado * (lado > 0 ? b * .8 : b * .55) * Math.sqrt(1 - (ax / nh) ** 2);
}
// promedio alrededor del punto (mismo cálculo que el script de Blender) para suavizar el paso del escote al hombro
function zTope(ax, lado) { const nh = P.cuello / 2; let s = 0; for (let k = 0; k < 9; k++) s += zTopeDuro(Math.abs(ax + nh * .22 * (k / 4 - 1)), lado); return s / 9; }
function calcularDim() {
  P = PRENDAS[E.prenda];
  ARCO = tablaArco(P.W / 2, P.D / 2);
  const rM = (P.mR1 + P.mR2) / 2;
  const perimM = rM * PI * (3 * 1.72 - Math.sqrt((3 + .72) * (1 + 3 * .72)));
  DIM = {
    delantero: { w: ARCO.total, h: P.H, res: RES }, espalda: { w: ARCO.total, h: P.H, res: RES },
    mangaIzq: { w: perimM, h: P.mL, res: RES }, mangaDer: { w: perimM, h: P.mL, res: RES },
    cuello: { w: 0, h: 0.052, res: RES * 2.6 }
  };
  // contorno superior (en coordenadas normalizadas del lienzo) del delantero y la espalda
  for (const [p, lado] of [['delantero', 1], ['espalda', -1]]) {
    const pts = [];
    for (let i = 0; i <= 120; i++) { const u = i / 120; const x = P.W / 2 * Math.sin(ARCO(u)); pts.push([u, 1 - yTope(Math.abs(x), lado) / P.H]); }
    TOPE[p] = pts;
  }
  DIM.cuello.w = bucleCuello().largo;
}
function bucleCuello() {
  const nh = P.cuello / 2, N = 90, pts = [];
  // espalda centro -> izquierda -> delantero -> derecha -> espalda centro
  for (let i = 0; i <= N; i++) { const x = -nh * (i / N); pts.push(pCuello(x, -1)); }
  for (let i = 1; i <= 2 * N; i++) { const x = -nh + 2 * nh * (i / (2 * N)); pts.push(pCuello(x, 1)); }
  for (let i = N - 1; i >= 0; i--) { const x = nh * (i / N); pts.push(pCuello(x, -1)); }
  let largo = 0; const acc = [0];
  for (let i = 1; i < pts.length; i++) { largo += pts[i].distanceTo(pts[i - 1]); acc.push(largo); }
  return { pts, acc, largo };
}
function pCuello(x, lado) {
  const ax = Math.min(Math.abs(x), P.cuello / 2 - 1e-4);
  return new THREE.Vector3(x, yTope(ax, lado), zTope(ax, lado));
}
function geoPanel(lado) {
  const U = 88, V = 120, a = P.W / 2, b = P.D / 2, k = E.tela.arrugas * 1.3;
  const pos = new Float32Array((U + 1) * (V + 1) * 3), uv = new Float32Array((U + 1) * (V + 1) * 2), idx = [];
  let q = 0, w = 0;
  for (let j = 0; j <= V; j++) for (let i = 0; i <= U; i++) {
    const u = i / U, v = j / V, th = ARCO(u), sx = Math.sin(th), cz = Math.cos(th);
    let x = a * sx * lado, zb = b * cz * lado;
    const yt = yTope(Math.abs(x), lado);
    let y = v * P.H, vv = v;
    if (y > yt) { y = yt; vv = yt / P.H; }
    const s = suave(yt - .3 * P.H, yt, y);
    let z = lerp(zb, zTope(Math.abs(x), lado), s);
    // pliegues: verticales abajo, diagonales a los lados, nada en hombros
    const f = (.013 * Math.sin(u * 2 * PI * 5 + Math.sin(v * 5 + lado) * 1.4) * Math.pow(1 - v, 1.5)
      + .007 * Math.sin(u * 2 * PI * 2.3 + v * 6 + lado * 1.7)
      + .006 * Math.sin(u * 11 + v * 15 + lado * 2) * Math.pow(Math.abs(2 * u - 1), 2)
      + .012 * Math.pow(1 - v, 5)) * k * (1 - s);
    const nl = Math.hypot(x / a, z / b) || 1;
    x += f * (x / a) / nl; z += f * (z / b) / nl;
    pos[q++] = x; pos[q++] = y; pos[q++] = z; uv[w++] = u; uv[w++] = vv;
  }
  for (let j = 0; j < V; j++) for (let i = 0; i < U; i++) {
    const A = j * (U + 1) + i, B = A + 1, C = A + U + 1, D = C + 1; idx.push(A, B, D, A, D, C);
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.BufferAttribute(pos, 3)); g.setAttribute('uv', new THREE.BufferAttribute(uv, 2));
  g.setIndex(idx); g.computeVertexNormals(); return g;
}
function geoManga(lado) {
  const g = new THREE.CylinderGeometry(P.mR1, P.mR2, P.mL, 72, 40, true, lado > 0 ? 3 * PI / 2 : PI / 2, 2 * PI);
  const p = g.attributes.position, uv = g.attributes.uv, k = E.tela.arrugas;
  for (let i = 0; i < p.count; i++) {
    const x = p.getX(i), z = p.getZ(i), v = uv.getY(i), th = Math.atan2(x, z);
    const f = k * (.009 * Math.sin(th * 3 + v * 8) * (1 - v) + .006 * Math.sin(th * 5 - v * 11) + .008 * Math.pow(1 - v, 6));
    const r = Math.hypot(x, z) || 1; p.setX(i, x + f * x / r); p.setZ(i, z + f * z / r);
  }
  g.scale(1, 1, .74); g.computeVertexNormals(); return g;
}
function geoCuello() {
  const L = bucleCuello(), N = L.pts.length, h = DIM.cuello.h * .95;
  const pos = [], uv = [], idx = [];
  const zc = (zTope(0, 1) + zTope(0, -1)) / 2;
  for (let i = 0; i < N; i++) {
    const p = L.pts[i], n = new THREE.Vector3(p.x, 0, p.z - zc).normalize();
    const base = p.clone().addScaledVector(n, .006), alto = p.clone().addScaledVector(n, -.004); alto.y += h;
    const u = L.acc[i] / L.largo;
    pos.push(base.x, base.y, base.z, alto.x, alto.y, alto.z); uv.push(u, 0, u, 1);
  }
  for (let i = 0; i < N - 1; i++) { const a = i * 2, b = a + 1, c = a + 2, d = a + 3; idx.push(a, c, d, a, d, b); }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setAttribute('uv', new THREE.Float32BufferAttribute(uv, 2));
  g.setIndex(idx); g.computeVertexNormals();
  // que las caras miren hacia afuera
  const n0 = new THREE.Vector3().fromBufferAttribute(g.attributes.normal, N); // punto del delantero
  if (n0.z < 0) { const ix = g.index.array; for (let i = 0; i < ix.length; i += 3) { const t = ix[i + 1]; ix[i + 1] = ix[i + 2]; ix[i + 2] = t; } g.computeVertexNormals(); }
  return g;
}

/* ================= lienzos por pieza ================= */
const LZ = {}; // pieza -> {color, mr, relieve, tmp, tex:{...}}
function crearLienzos() {
  for (const p of PIEZAS) {
    const d = DIM[p], W = Math.round(d.w * d.res), H = Math.max(32, Math.round(d.h * d.res));
    const prev = LZ[p];
    const mk = () => { const c = document.createElement('canvas'); c.width = W; c.height = H; return c; };
    if (prev && prev.color.width === W && prev.color.height === H) continue;
    const L = { color: mk(), mr: mk(), relieve: mk(), tmp: mk(), W, H };
    if (prev) { for (const t of Object.values(prev.tex)) t.dispose(); }
    L.tex = { color: new THREE.CanvasTexture(L.color), mr: new THREE.CanvasTexture(L.mr), relieve: new THREE.CanvasTexture(L.relieve) };
    L.tex.color.encoding = THREE.sRGBEncoding;
    for (const t of Object.values(L.tex)) { t.anisotropy = 8; }
    LZ[p] = L;
    if (MAT[p]) { MAT[p].map = L.tex.color; MAT[p].roughnessMap = MAT[p].metalnessMap = L.tex.mr; MAT[p].bumpMap = L.tex.relieve; MAT[p].needsUpdate = true; }
  }
}
// texturas del tejido (se generan una vez por tipo)
const TEJIDO = {};
function texturaTejido(tipo) {
  if (TEJIDO[tipo]) return TEJIDO[tipo];
  const N = 128, c = document.createElement('canvas'); c.width = c.height = N; const x = c.getContext('2d');
  const id = x.createImageData(N, N), d = id.data;
  let sem = 7; const rnd = () => (sem = (sem * 16807) % 2147483647) / 2147483647;
  for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) {
    let v;
    if (tipo === 'felpa') v = 128 + 16 * Math.sin(i * PI / 2) * Math.sin(j * PI / 2) + (rnd() - .5) * 26;
    else { const col = i % 4, fil = j % 6; const vee = Math.abs((col < 2 ? col : 3 - col) - (fil / 3)); v = 128 + (1 - vee) * (tipo === 'pesado' ? 16 : 8) + (rnd() - .5) * 14; }
    const o = (j * N + i) * 4; d[o] = d[o + 1] = d[o + 2] = clamp(v, 0, 255); d[o + 3] = 255;
  }
  x.putImageData(id, 0, 0);
  // manchas para el lavado ácido / jaspe
  const m = document.createElement('canvas'); m.width = m.height = 256; const mx = m.getContext('2d');
  for (let k = 0; k < (tipo === 'lavado' ? 70 : 40); k++) {
    const cx = rnd() * 256, cy = rnd() * 256, r = 10 + rnd() * (tipo === 'lavado' ? 46 : 20), a = tipo === 'lavado' ? .22 : .05;
    for (const [ox, oy] of [[0, 0], [256, 0], [0, 256], [256, 256], [-256, 0], [0, -256]]) {
      const gr = mx.createRadialGradient(cx + ox, cy + oy, 0, cx + ox, cy + oy, r);
      gr.addColorStop(0, `rgba(255,255,255,${a})`); gr.addColorStop(1, 'rgba(255,255,255,0)'); mx.fillStyle = gr; mx.fillRect(cx + ox - r, cy + oy - r, 2 * r, 2 * r);
    }
  }
  return (TEJIDO[tipo] = { punto: c, manchas: m });
}
// imágenes teñidas y textos en caché
const CACHE = new Map();
function fuenteImg(L) {
  if (L.tipo === 'texto') return lienzoTexto(L);
  const r = R[L.src]; if (!r) return null;
  const t = TINTES[L.tinte || 'original'];
  if (!t) return r.img;
  const key = L.src + '|' + L.tinte;
  if (CACHE.has(key)) return CACHE.get(key);
  const im = r.img, c = document.createElement('canvas'); c.width = im.naturalWidth || im.width; c.height = im.naturalHeight || im.height;
  const x = c.getContext('2d'); x.drawImage(im, 0, 0);
  if (t === 'plata') {
    const id = x.getImageData(0, 0, c.width, c.height), d = id.data;
    for (let i = 0; i < d.length; i += 4) { const l = Math.min(255, (d[i] * .3 + d[i + 1] * .59 + d[i + 2] * .11) * 1.22 + 10); d[i] = l; d[i + 1] = l; d[i + 2] = Math.min(255, l + 6); }
    x.putImageData(id, 0, 0);
  } else { x.globalCompositeOperation = 'source-in'; x.fillStyle = t; x.fillRect(0, 0, c.width, c.height); }
  CACHE.set(key, c); return c;
}
function rellenoTexto(x, L, alto) {
  if (L.color === 'oro') {
    const g = x.createLinearGradient(0, -alto * .82, 0, alto * .18);
    g.addColorStop(0, '#f3dfa6'); g.addColorStop(.35, '#c8a253'); g.addColorStop(.55, '#f0d995'); g.addColorStop(.8, '#94692b'); g.addColorStop(1, '#d6b46c');
    return g;
  }
  return L.color;
}
function lienzoTexto(L) {
  const key = ['t', L.texto, L.fuente, L.color, L.arco, L.espacio].join('|');
  if (CACHE.has(key)) return CACHE.get(key);
  const F = FUENTES.find(f => f[0] === L.fuente) || FUENTES[0], T = 200;
  const m = document.createElement('canvas').getContext('2d');
  const font = `${F[2]} ${T}px "${F[0]}"`; m.font = font;
  const chars = [...(L.texto || ' ')], esp = (L.espacio || 0) * T / 100;
  const anchos = chars.map(ch => m.measureText(ch).width);
  const total = anchos.reduce((s, w) => s + w, 0) + esp * (chars.length - 1);
  const arco = (L.arco || 0) / 100 * PI; // ángulo total
  const items = []; let acc = 0;
  if (Math.abs(arco) < .02) {
    chars.forEach((ch, i) => { items.push({ ch, x: acc + anchos[i] / 2 - total / 2, y: 0, a: 0 }); acc += anchos[i] + esp; });
  } else {
    const Rr = total / Math.abs(arco), sg = Math.sign(arco);
    chars.forEach((ch, i) => {
      const a = -arco / 2 + (acc + anchos[i] / 2) / Rr * sg;
      items.push({ ch, x: Rr * Math.sin(a), y: sg * (Rr - Rr * Math.cos(a)), a });
      acc += anchos[i] + esp;
    });
  }
  let x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9;
  items.forEach((it, i) => { for (const [cx, cy] of [[-anchos[i] / 2, -T * .82], [anchos[i] / 2, -T * .82], [-anchos[i] / 2, T * .2], [anchos[i] / 2, T * .2]]) {
    const px = it.x + cx * Math.cos(it.a) - cy * Math.sin(it.a), py = it.y + cx * Math.sin(it.a) + cy * Math.cos(it.a);
    x0 = Math.min(x0, px); x1 = Math.max(x1, px); y0 = Math.min(y0, py); y1 = Math.max(y1, py); } });
  const pad = 12, c = document.createElement('canvas'); c.width = Math.ceil(x1 - x0 + pad * 2); c.height = Math.ceil(y1 - y0 + pad * 2);
  const x = c.getContext('2d'); x.font = font; x.textAlign = 'center'; x.textBaseline = 'alphabetic';
  items.forEach(it => {
    x.save(); x.translate(it.x - x0 + pad, it.y - y0 + pad); x.rotate(it.a);
    if (L.color === 'oro') { x.lineWidth = 3; x.strokeStyle = 'rgba(40,26,6,.75)'; x.strokeText(it.ch, 0, 0); }
    x.fillStyle = rellenoTexto(x, L, T); x.fillText(it.ch, 0, 0); x.restore();
  });
  CACHE.set(key, c); if (CACHE.size > 120) CACHE.delete(CACHE.keys().next().value);
  return c;
}
function aspecto(L) { const s = fuenteImg(L); if (!s) return 1; return (s.naturalHeight || s.height) / (s.naturalWidth || s.width); }

// dibuja una capa en un contexto de W x H
function dibujarCapa(x, L, W, H) {
  const s = fuenteImg(L); if (!s) return;
  x.save(); x.globalAlpha = L.opacidad;
  const sw = s.naturalWidth || s.width, sh = s.naturalHeight || s.height;
  if (L.tipo === 'banda') {
    const h = L.alto * H, tw = h * sw / sh, y = L.y * H - h / 2;
    let x0 = ((L.x * W) % tw) - tw;
    for (let px = x0; px < W; px += tw) x.drawImage(s, px, y, tw + .5, h);
  } else if (L.tipo === 'patron') {
    const tw = L.ancho * W, th = tw * sh / sw;
    x.translate(L.x * W, L.y * H); x.rotate(L.rot * PI / 180);
    const lim = Math.hypot(W, H) + tw;
    for (let py = -lim; py < lim; py += th) for (let px = -lim; px < lim; px += tw) x.drawImage(s, px, py, tw + .5, th + .5);
  } else {
    const w = L.ancho * W, h = w * sh / sw;
    x.translate(L.x * W, L.y * H); x.rotate(L.rot * PI / 180); if (L.espejo) x.scale(-1, 1);
    x.drawImage(s, -w / 2, -h / 2, w, h);
  }
  x.restore();
}
function costuras(x, p, W, H, color) {
  if (!E.tela.costuras) return;
  x.save(); x.strokeStyle = color; x.lineWidth = Math.max(1.4, H * .0022); x.setLineDash([H * .006, H * .005]);
  const linea = y => { x.beginPath(); x.moveTo(0, y); x.lineTo(W, y); x.stroke(); };
  if (p === 'delantero' || p === 'espalda') { linea(H * .975); linea(H * .955); }
  if (p === 'mangaIzq' || p === 'mangaDer') { linea(H * .94); linea(H * .91); }
  if (p === 'cuello') { x.lineWidth = Math.max(1.4, H * .03); x.setLineDash([H * .12, H * .09]); linea(H * .12); }
  x.restore();
}
function hex2rgb(h) { const n = parseInt(h.slice(1), 16); return [n >> 16 & 255, n >> 8 & 255, n & 255]; }
function luminancia(h) { const [r, g, b] = hex2rgb(h); return (r * .3 + g * .59 + b * .11) / 255; }
function silueta(L, p, capa, relleno) {
  // dibuja la capa en tmp y la pinta de un color sólido
  const t = L.tmp.getContext('2d'); t.globalCompositeOperation = 'source-over'; t.clearRect(0, 0, L.W, L.H);
  dibujarCapa(t, capa, L.W, L.H); t.globalCompositeOperation = 'source-in'; t.fillStyle = relleno; t.fillRect(0, 0, L.W, L.H);
  return L.tmp;
}
function componer(p, completo) {
  const L = LZ[p], W = L.W, H = L.H, capas = E.capas.filter(c => c.pieza === p && c.visible);
  const tj = texturaTejido(E.tela.tejido), escala = DIM[p].res / RES;
  const x = L.color.getContext('2d');
  x.globalCompositeOperation = 'source-over'; x.globalAlpha = 1;
  x.fillStyle = E.tela.color; x.fillRect(0, 0, W, H);
  const clara = luminancia(E.tela.color) > .5;
  const pm = x.createPattern(tj.manchas, 'repeat'); pm.setTransform && pm.setTransform(new DOMMatrix().scale(1.4 * escala));
  x.globalAlpha = E.tela.tejido === 'lavado' ? (clara ? .5 : .8) : .5;
  x.globalCompositeOperation = clara ? 'multiply' : 'screen';
  if (clara) { x.filter = 'invert(1)'; }
  x.fillStyle = pm; x.fillRect(0, 0, W, H); x.filter = 'none';
  x.globalCompositeOperation = 'source-over'; x.globalAlpha = 1;
  costuras(x, p, W, H, clara ? 'rgba(0,0,0,.28)' : 'rgba(255,255,255,.14)');
  for (const c of capas) dibujarCapa(x, c, W, H);
  L.tex.color.needsUpdate = true;
  if (!completo) return;
  // metal y rugosidad: G = rugosidad, B = metal
  const m = L.mr.getContext('2d'); m.globalCompositeOperation = 'source-over'; m.globalAlpha = 1;
  m.fillStyle = 'rgb(0,255,0)'; m.fillRect(0, 0, W, H);
  for (const c of capas) if (c.acabado === 'foil') m.drawImage(silueta(L, p, c, 'rgb(0,92,255)'), 0, 0);
    else if (c.acabado === 'tinta') m.drawImage(silueta(L, p, c, 'rgb(0,215,0)'), 0, 0);
  L.tex.mr.needsUpdate = true;
  // relieve
  const r = L.relieve.getContext('2d'); r.globalCompositeOperation = 'source-over'; r.globalAlpha = 1;
  // el tejido apenas se nota (de lejos una camiseta se ve lisa); el relieve fuerte queda para estampados y bordados
  r.fillStyle = '#808080'; r.fillRect(0, 0, W, H);
  const pp = r.createPattern(tj.punto, 'repeat'); pp.setTransform && pp.setTransform(new DOMMatrix().scale(escala * .75));
  r.globalAlpha = E.tela.tejido === 'felpa' ? .55 : E.tela.tejido === 'pesado' ? .38 : .22; r.fillStyle = pp; r.fillRect(0, 0, W, H); r.globalAlpha = 1;
  for (const c of capas) {
    if (c.acabado === 'bordado') {
      const s = silueta(L, p, c, '#fff'); r.globalAlpha = .9; r.drawImage(s, 0, 0);
      const t = L.tmp.getContext('2d'); t.globalCompositeOperation = 'source-atop'; t.strokeStyle = 'rgba(0,0,0,.55)'; t.lineWidth = 2 * escala;
      t.beginPath(); for (let k = -H; k < W; k += 6 * escala) { t.moveTo(k, 0); t.lineTo(k + H, H); } t.stroke();
      r.globalAlpha = 1; r.drawImage(L.tmp, 0, 0);
    } else { r.globalAlpha = c.acabado === 'foil' ? 1 : .85; r.drawImage(silueta(L, p, c, c.acabado === 'foil' ? '#9a9a9a' : '#8a8a8a'), 0, 0); }
  }
  r.globalAlpha = 1; L.tex.relieve.needsUpdate = true;
}
const SUCIO = new Map(); let mesaSucia = true;
function marcar(p, completo = true) { if (p === '*') { PIEZAS.forEach(q => marcar(q, completo)); return; } SUCIO.set(p, SUCIO.get(p) || completo); mesaSucia = true; }
let tCompleto = 0;
function procesarSucios() {
  for (const [p, c] of SUCIO) componer(p, c);
  SUCIO.clear();
}

/* ================= escena 3D ================= */
const visor = $('visor');
let renderer, escena, camara, camPersp, camOrto, ctrl, prendaGrupo, luzClave, luzRelleno, luzContra, envMap, MAT_TAPA;
let rejilla, sinfin, matSinfin, sombraSuelo, matSolido, matSolidoM, matSolidoIn;
const MAT = {}, MAT_IN = {}, GLB = {};
let USA_GLB = false, MALLAS = [], SOMBREADO = 'material', SOBREPONER = false, ORTO = false, HERR = 'seleccionar', RENDERIZANDO = false;
const PISO = () => -P.H * .5 - .16;

function iniciar3D() {
  renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
  renderer.domElement.className = 'gl';
  renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
  renderer.outputEncoding = THREE.sRGBEncoding; renderer.toneMapping = THREE.ACESFilmicToneMapping; renderer.toneMappingExposure = 1.05;
  renderer.shadowMap.enabled = true; renderer.shadowMap.type = THREE.PCFShadowMap;
  visor.prepend(renderer.domElement);
  escena = new THREE.Scene();
  camPersp = new THREE.PerspectiveCamera(30, 1, .05, 60); camOrto = new THREE.OrthographicCamera(-1, 1, 1, -1, .05, 60); camara = camPersp;
  ctrl = new THREE.OrbitControls(camPersp, renderer.domElement);
  ctrl.enableDamping = true; ctrl.dampingFactor = .08; ctrl.enablePan = false; ctrl.minDistance = 1.3; ctrl.maxDistance = 7;
  ctrl.minPolarAngle = .02; ctrl.maxPolarAngle = 2.2; ctrl.rotateSpeed = .8;
  // entorno (reflejos del foil y luz ambiente), como un HDRI de estudio
  const pm = new THREE.PMREMGenerator(renderer), env = new THREE.Scene();
  const gc = document.createElement('canvas'); gc.width = 8; gc.height = 256; const gx = gc.getContext('2d');
  const gr = gx.createLinearGradient(0, 0, 0, 256); gr.addColorStop(0, '#202024'); gr.addColorStop(.42, '#8a7a66'); gr.addColorStop(.5, '#f5ead8'); gr.addColorStop(.58, '#5d544a'); gr.addColorStop(1, '#0c0b0d');
  gx.fillStyle = gr; gx.fillRect(0, 0, 8, 256);
  env.add(new THREE.Mesh(new THREE.SphereGeometry(10, 32, 16), new THREE.MeshBasicMaterial({ map: new THREE.CanvasTexture(gc), side: THREE.BackSide })));
  const panelLuz = (x, y, z, w, h, c) => { const m = new THREE.Mesh(new THREE.PlaneGeometry(w, h), new THREE.MeshBasicMaterial({ color: c, side: THREE.DoubleSide })); m.position.set(x, y, z); m.lookAt(0, 0, 0); env.add(m); };
  panelLuz(-5, 4, 4, 4, 3, 0xffffff); panelLuz(6, 2, -2, 2, 5, 0xffe7c2); panelLuz(0, 6, -5, 6, 1.5, 0xbcc8ff);
  envMap = pm.fromScene(env, .02).texture; escena.environment = envMap;
  escena.add(new THREE.HemisphereLight(0xfff4e6, 0x1a1418, .35));
  luzClave = new THREE.DirectionalLight(0xfff1dc, 1.4); luzClave.name = 'Luz clave';
  luzClave.castShadow = false; luzClave.shadow.mapSize.set(2048, 2048);
  Object.assign(luzClave.shadow.camera, { left: -2.2, right: 2.2, top: 2.2, bottom: -2.2, near: .5, far: 14 });
  luzClave.shadow.bias = -.0005; luzClave.shadow.normalBias = .02;
  escena.add(luzClave);
  luzRelleno = new THREE.DirectionalLight(0xcfd8ff, .35); luzRelleno.position.set(3, 1, 2); luzRelleno.name = 'Luz de relleno'; escena.add(luzRelleno);
  luzContra = new THREE.DirectionalLight(0xffffff, .9); luzContra.position.set(0, 3, -4); luzContra.name = 'Contraluz'; escena.add(luzContra);
  // cuadrícula del visor con los ejes X (rojo) y Y (verde) como en Blender
  rejilla = new THREE.Group();
  const g1 = new THREE.GridHelper(24, 48, 0x5a5a5a, 0x4b4b4b); g1.material.transparent = true; g1.material.opacity = .55; rejilla.add(g1);
  const eje = (a, b, c) => { const g = new THREE.BufferGeometry().setFromPoints([a, b]); const l = new THREE.Line(g, new THREE.LineBasicMaterial({ color: c })); rejilla.add(l); };
  eje(new THREE.Vector3(-12, .001, 0), new THREE.Vector3(12, .001, 0), 0xd8364e); eje(new THREE.Vector3(0, .001, -12), new THREE.Vector3(0, .001, 12), 0x7cb825);
  escena.add(rejilla);
  // sinfín de estudio (piso que sube en curva hasta la pared)
  const perfil = []; const R = 2.4, z0 = -1.6;
  for (let z = 7; z > z0; z -= .5) perfil.push([z, 0]);
  for (let i = 0; i <= 24; i++) { const t = i / 24 * PI / 2; perfil.push([z0 - R * Math.sin(t), R - R * Math.cos(t)]); }
  perfil.push([z0 - R, 9]);
  const pos = [], idx = [];
  perfil.forEach(([z, y]) => { pos.push(-18, y, z, 18, y, z); });
  for (let i = 0; i < perfil.length - 1; i++) { const a = i * 2; idx.push(a, a + 1, a + 3, a, a + 3, a + 2); }
  const gs = new THREE.BufferGeometry(); gs.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); gs.setIndex(idx); gs.computeVertexNormals();
  if (gs.attributes.normal.getY(0) < 0) { const ix = gs.index.array; for (let i = 0; i < ix.length; i += 3) { const t = ix[i + 1]; ix[i + 1] = ix[i + 2]; ix[i + 2] = t; } gs.computeVertexNormals(); }
  matSinfin = new THREE.MeshStandardMaterial({ color: 0x2a2a2e, roughness: .95, metalness: 0, envMapIntensity: .4 });
  sinfin = new THREE.Mesh(gs, matSinfin); sinfin.receiveShadow = true; sinfin.name = 'Sinfín'; escena.add(sinfin);
  // sombra suave de apoyo para las vistas sólido y material
  const sc = document.createElement('canvas'); sc.width = sc.height = 128; const sx = sc.getContext('2d');
  const sg = sx.createRadialGradient(64, 64, 0, 64, 64, 64); sg.addColorStop(0, 'rgba(0,0,0,.5)'); sg.addColorStop(1, 'rgba(0,0,0,0)'); sx.fillStyle = sg; sx.fillRect(0, 0, 128, 128);
  sombraSuelo = new THREE.Mesh(new THREE.PlaneGeometry(1, 1), new THREE.MeshBasicMaterial({ map: new THREE.CanvasTexture(sc), transparent: true, depthWrite: false }));
  sombraSuelo.rotation.x = -PI / 2; escena.add(sombraSuelo);
  prendaGrupo = new THREE.Group(); prendaGrupo.name = 'Camiseta'; escena.add(prendaGrupo);
  MAT_TAPA = new THREE.MeshStandardMaterial({ roughness: 1, metalness: 0, side: THREE.DoubleSide });
  for (const p of PIEZAS) {
    MAT[p] = new THREE.MeshStandardMaterial({ roughness: 1, metalness: 1, bumpScale: .24, envMapIntensity: .8 }); MAT[p].name = p;
    MAT_IN[p] = new THREE.MeshStandardMaterial({ roughness: 1, metalness: 0, side: THREE.BackSide });
  }
  matSolido = new THREE.MeshStandardMaterial({ color: 0x8e8e8e, roughness: .55, metalness: 0, envMapIntensity: .6 });
  matSolidoM = matSolido.clone(); matSolidoM.morphTargets = matSolidoM.morphNormals = true;
  matSolidoIn = new THREE.MeshStandardMaterial({ color: 0x777777, roughness: .8, side: THREE.BackSide });
  observar(redimensionar).observe(visor);
  aplicarLuz();
}
function cargarGLB(tipo) {
  if (GLB[tipo]) return Promise.resolve(GLB[tipo]);
  if (GLB['_' + tipo]) return GLB['_' + tipo];
  const intento = n => new Promise((ok, mal) => new THREE.GLTFLoader().load(`/estudio/prendas/${tipo}.glb`, ok, undefined, mal))
    .catch(e => { if (n < 2) return new Promise(r => setTimeout(r, 600 * (n + 1))).then(() => intento(n + 1)); throw e; });
  return (GLB['_' + tipo] = intento(0).then(g => (GLB[tipo] = g)));
}
function limpiarGrupo() {
  while (prendaGrupo.children.length) { const m = prendaGrupo.children.pop(); if (!m.userData.compartida) m.geometry.dispose(); m.children.forEach(c => c.geometry && c.geometry.dispose()); }
  MALLAS = [];
}
function registrar(mesh, p, morph, interior) {
  mesh.userData.pieza = p; mesh.userData.morph = morph; mesh.userData.interior = !!interior;
  if (!interior) { mesh.castShadow = true; mesh.receiveShadow = p !== 'tapa'; }
  prendaGrupo.add(mesh); MALLAS.push(mesh); return mesh;
}
function montarGLB(g) {
  g.scene.updateMatrixWorld(true);
  const piezaDe = n => PIEZAS.find(p => n.startsWith(p)) || (n.startsWith('tapa') ? 'tapa' : null);
  g.scene.traverse(o => {
    if (!o.isMesh) return;
    const p = piezaDe(o.material.name || ''); if (!p) return;
    const morph = !!(o.geometry.morphAttributes && o.geometry.morphAttributes.position);
    const crea = (mat, interior) => { const m = new THREE.Mesh(o.geometry, mat); m.matrixAutoUpdate = false; m.matrix.copy(o.matrixWorld); m.userData.compartida = true; if (morph) { m.updateMorphTargets(); m.morphTargetInfluences[0] = E.tela.arrugas; } return registrar(m, p, morph, interior); };
    if (p === 'tapa') { crea(MAT_TAPA); return; }
    MAT[p].morphTargets = MAT[p].morphNormals = morph; MAT_IN[p].morphTargets = MAT_IN[p].morphNormals = morph; MAT[p].needsUpdate = MAT_IN[p].needsUpdate = true;
    crea(MAT[p]); crea(MAT_IN[p], true);
  });
}
function montarProcedural() {
  for (const p of PIEZAS) { MAT[p].morphTargets = MAT[p].morphNormals = MAT_IN[p].morphTargets = MAT_IN[p].morphNormals = false; MAT[p].needsUpdate = MAT_IN[p].needsUpdate = true; }
  const add = (geo, p, extra) => { const a = registrar(new THREE.Mesh(geo, MAT[p]), p, false); const b = new THREE.Mesh(geo, MAT_IN[p]); b.userData.compartida = true; registrar(b, p, false, true); if (extra) extra(a, b); };
  add(geoPanel(1), 'delantero'); add(geoPanel(-1), 'espalda'); add(geoCuello(), 'cuello');
  for (const [p, lado] of [['mangaIzq', -1], ['mangaDer', 1]]) {
    add(geoManga(lado), p, (a, b) => {
      const phi = lado * (90 - P.mAng) * PI / 180, dir = new THREE.Vector3(-Math.sin(phi), Math.cos(phi), 0);
      const S = new THREE.Vector3(lado * (P.W / 2 - P.mR1 * .55), yTope(P.W / 2, 1) - P.mR1 * .9 - P.caida, 0);
      const pos = S.clone().addScaledVector(dir, .09 - P.mL / 2);
      for (const m of [a, b]) { m.rotation.z = phi; m.position.copy(pos); }
      const tg = new THREE.CircleGeometry(P.mR1 * .98, 48); tg.rotateX(-PI / 2); tg.scale(1, 1, .74); tg.translate(0, P.mL / 2 - .004, 0);
      a.add(new THREE.Mesh(tg, MAT_TAPA));
    });
  }
}
/** Si la prenda viene de CLO, el lienzo de cada pieza toma la medida y la forma del patrón real. */
function patronReal(g) {
  CONTORNO = {};
  if (!g) return;
  g.scene.traverse(o => {
    const d = o.isMesh && o.userData && o.userData.patron_m;
    const p = o.isMesh && PIEZAS.find(q => (o.material.name || '').startsWith(q));
    if (!d || !p) return;
    DIM[p].w = d[0] * 100 / CM; DIM[p].h = d[1] * 100 / CM; // medida real del patrón, en unidades del modelo
    if (Array.isArray(o.userData.contorno) && o.userData.contorno.length > 2) CONTORNO[p] = o.userData.contorno;
  });
}
function construirPrenda() {
  calcularDim();
  const g = GLB[E.prenda]; USA_GLB = !!g;
  patronReal(g);
  crearLienzos();
  for (const p of PIEZAS) for (const t of Object.values(LZ[p].tex)) if (t.flipY !== !USA_GLB) { t.flipY = !USA_GLB; t.needsUpdate = true; }
  for (const p of PIEZAS) { const L = LZ[p]; MAT[p].map = L.tex.color; MAT[p].roughnessMap = MAT[p].metalnessMap = L.tex.mr; MAT[p].bumpMap = L.tex.relieve; MAT[p].needsUpdate = true; }
  limpiarGrupo();
  if (g) montarGLB(g);
  else { montarProcedural(); cargarGLB(E.prenda).then(() => { if (!USA_GLB) { construirPrenda(); aplicarSombreado(SOMBREADO); } }).catch(() => aviso('No cargó la prenda simulada; se muestra la versión básica')); }
  prendaGrupo.position.y = -P.H * .5;
  sombraSuelo.position.y = -P.H * .5 - .06; sombraSuelo.scale.set(P.W * 1.9, P.D * 3.2, 1);
  sinfin.position.y = rejilla.position.y = PISO();
  pintarTela(); marcar('*'); aplicarSombreado(SOMBREADO); pintarEstadisticas();
}
function aplicarCaida() { for (const m of MALLAS) if (m.userData.morph && m.morphTargetInfluences) m.morphTargetInfluences[0] = E.tela.arrugas; }
function pintarEstadisticas() {
  let v = 0, f = 0; for (const m of MALLAS) if (!m.userData.interior) { const g = m.geometry; v += g.attributes.position.count; f += (g.index ? g.index.count : g.attributes.position.count) / 3; }
  const k = n => n > 999 ? (n / 1000).toFixed(1).replace('.', ',') + ' k' : n;
  $('st-geo').textContent = `Vértices ${k(v)} · Caras ${k(Math.round(f))}`;
  $('estadisticas').textContent = `${USA_GLB ? 'Malla simulada' : 'Malla básica (cargando la simulada…)'} · ${k(v)} vértices · ${k(Math.round(f))} caras · 5 piezas de patrón.`;
  $('nota-sim').hidden = !USA_GLB;
}
const FONDOS = { negro: 0x000000, estudio: 0x2b2b30, ventana: 0x2c2a2b, papel: 0xe6dfd3, concreto: 0x76726c };
let texVentana = null;
function texturaVentana() {
  if (texVentana) return texVentana;
  const c = document.createElement('canvas'); c.width = c.height = 512; const x = c.getContext('2d');
  x.fillStyle = '#fff'; x.fillRect(0, 0, 512, 512); x.filter = 'blur(10px)'; x.translate(256, 256); x.rotate(-28 * PI / 180); x.fillStyle = '#7d7a7b';
  for (let k = -800; k < 800; k += 96) x.fillRect(k, -800, 50, 1600);
  texVentana = new THREE.CanvasTexture(c); texVentana.wrapS = texVentana.wrapT = THREE.RepeatWrapping; texVentana.repeat.set(1.6, 1.6); texVentana.encoding = THREE.sRGBEncoding;
  return texVentana;
}
function aplicarSombreado(m) {
  SOMBREADO = m; visor.dataset.sombreado = m;
  document.querySelectorAll('[data-sombreado]').forEach(b => b.tagName === 'BUTTON' && b.setAttribute('aria-pressed', b.dataset.sombreado === m));
  for (const mesh of MALLAS) {
    const p = mesh.userData.pieza, morph = mesh.userData.morph;
    if (mesh.userData.interior) mesh.material = m === 'solido' ? matSolidoIn : MAT_IN[p];
    else mesh.material = m === 'solido' ? (morph ? matSolidoM : matSolido) : p === 'tapa' ? MAT_TAPA : MAT[p];
    mesh.children.forEach(c => { c.material = m === 'solido' ? matSolido : MAT_TAPA; });
  }
  if (matSolidoIn.morphTargets !== MALLAS.some(x => x.userData.morph && x.userData.interior)) { matSolidoIn.morphTargets = matSolidoIn.morphNormals = !matSolidoIn.morphTargets; matSolidoIn.needsUpdate = true; }
  const render = m === 'render';
  const negro = E.escena.fondo === 'negro';
  sinfin.visible = render && !negro; sombraSuelo.visible = !render || negro; rejilla.visible = SOBREPONER && !render;
  luzClave.castShadow = render;
  matSinfin.color.setHex(FONDOS[E.escena.fondo] || FONDOS.estudio).convertSRGBToLinear();
  matSinfin.map = E.escena.fondo === 'ventana' ? texturaVentana() : null; matSinfin.needsUpdate = true;
  matSinfin.envMapIntensity = E.escena.fondo === 'negro' ? 0 : .4; matSinfin.roughness = E.escena.fondo === 'negro' ? 1 : .95;
  renderer.setClearColor(render ? matSinfin.color.clone().convertLinearToSRGB() : 0x000000, render ? 1 : 0);
  aplicarLuz(); textoInfo();
}
function pintarTela() {
  const [r, g, b] = hex2rgb(E.tela.color), lum = luminancia(E.tela.color);
  for (const p of PIEZAS) MAT[p].bumpScale = .24 * (1 - .55 * lum);
  // el interior y la tapa de la sisa casi del mismo tono que la tela, para que la unión manga-hombro no se vea como una ranura
  for (const p of PIEZAS) MAT_IN[p].color.setRGB(r / 255 * .78, g / 255 * .78, b / 255 * .78).convertSRGBToLinear();
  MAT_TAPA.color.setRGB(r / 255 * .95, g / 255 * .95, b / 255 * .95).convertSRGBToLinear();
  if (luzClave) aplicarLuz();
}
function aplicarLuz() {
  const a = E.escena.luzDir * PI / 180;
  luzClave.position.set(Math.sin(a) * 4, 3.4, Math.cos(a) * 4);
  luzClave.intensity = 1.4 * E.escena.luzInt; luzRelleno.intensity = .35 * E.escena.luzInt;
  luzClave.shadow.radius = 1 + (E.escena.suave ?? .6) * 7;
  for (const p of PIEZAS) MAT[p].envMapIntensity = .55 + .5 * E.escena.foil;
  const lumFondo = SOMBREADO === 'render' && E.escena.fondo === 'papel' ? .04 : 0;
  renderer.toneMappingExposure = SOMBREADO === 'solido' ? .95 : lerp(1.08, .78, suave(.25, .9, luminancia(E.tela.color))) - lumFondo;
}
function ajustarCamara(w, h) {
  camPersp.aspect = w / h; camPersp.updateProjectionMatrix();
  const d = camPersp.position.distanceTo(ctrl.target) || 3, hh = d * Math.tan(camPersp.fov * PI / 360);
  Object.assign(camOrto, { left: -hh * w / h, right: hh * w / h, top: hh, bottom: -hh }); camOrto.updateProjectionMatrix();
}
function redimensionar() {
  const w = visor.clientWidth, h = visor.clientHeight; if (!w || !h || RENDERIZANDO) return;
  renderer.setSize(w, h, false); ajustarCamara(w, h);
  if (!UI.camLista) { UI.camLista = true; encuadre('frente', false); }
}
function alternarOrto(v = !ORTO) {
  ORTO = v; const nueva = ORTO ? camOrto : camPersp, vieja = camara;
  nueva.position.copy(vieja.position); nueva.quaternion.copy(vieja.quaternion); camara = nueva; ctrl.object = nueva;
  if (ORTO) { camOrto.zoom = 1; ajustarCamara(visor.clientWidth, visor.clientHeight); }
  ctrl.update(); $('orto').setAttribute('aria-pressed', ORTO); textoInfo();
}
const CAMS = { frente: [0, .05, 1], espalda: [PI, .05, 1], tres: [-.75, .16, 1.1], manga: [1.15, .16, .7] };
let camAnim = null;
function distanciaCam(f) { const h = P.H * 1.25, w = (P.W + 2 * P.mL * Math.cos(P.mAng * PI / 180) + 2 * P.mR1) * 1.06; const fov = camPersp.fov * PI / 180; const dh = h / 2 / Math.tan(fov / 2), dw = w / 2 / Math.tan(fov / 2) / camPersp.aspect; return Math.max(dh, dw) * f; }
function encuadre(nombre, animar = true) {
  UI.cam = nombre; UI.vistaNombre = { frente: 'Frontal', espalda: 'Trasera', tres: '3/4', manga: 'Manga' }[nombre];
  const [az, el, f] = CAMS[nombre]; const d = distanciaCam(f);
  const objetivo = new THREE.Vector3(Math.sin(az) * Math.cos(el) * d, Math.sin(el) * d, Math.cos(az) * Math.cos(el) * d);
  const tObj = nombre === 'manga' ? new THREE.Vector3(P.W / 2 + P.mL * .25, P.H / 2 - P.hombro - P.caida - P.mL * .35, 0) : new THREE.Vector3();
  if (nombre === 'manga') objetivo.add(tObj);
  document.querySelectorAll('[data-cam]').forEach(b => b.setAttribute('aria-pressed', b.dataset.cam === nombre));
  irA3D(objetivo, tObj, animar); textoInfo();
}
function irA3D(pos, tObj, animar = true) {
  if (!animar) { camara.position.copy(pos); ctrl.target.copy(tObj); ctrl.update(); if (ORTO) ajustarCamara(visor.clientWidth, visor.clientHeight); return; }
  camAnim = { p0: camara.position.clone(), t0: ctrl.target.clone(), p1: pos, t1: tObj, ini: performance.now() };
}
// vistas por eje (gizmo y teclado numérico): ejes de Blender a three (Y de Blender = −Z de three)
const EJES = { x: [1, 0, 0], '-x': [-1, 0, 0], y: [0, 0, -1], '-y': [0, 0, 1], z: [0, 1, 0], '-z': [0, -1, 0] };
const NOMBRE_EJE = { x: 'Derecha', '-x': 'Izquierda', y: 'Trasera', '-y': 'Frontal', z: 'Superior', '-z': 'Inferior' };
function vistaEje(k) {
  const d = camara.position.distanceTo(ctrl.target), v = new THREE.Vector3(...EJES[k]);
  if (k === 'z' || k === '-z') v.z += .0001;
  UI.cam = null; UI.vistaNombre = NOMBRE_EJE[k]; document.querySelectorAll('[data-cam]').forEach(b => b.setAttribute('aria-pressed', false));
  irA3D(v.normalize().multiplyScalar(d).add(ctrl.target), ctrl.target.clone()); textoInfo();
}
// gizmo de orientación
const gz = $('gizmo'), gzx = gz.getContext('2d'); let gzPuntos = [];
function dibujarGizmo() {
  const S = gz.width, C = S / 2, R = S * .34, x = gzx; x.clearRect(0, 0, S, S);
  const q = camara.quaternion.clone().invert();
  const ejes = [['x', '#ff3352', 'X'], ['y', '#8bdc00', 'Y'], ['z', '#2890ff', 'Z']];
  const pts = [];
  for (const [k, col, et] of ejes) for (const s of [1, -1]) {
    const v = new THREE.Vector3(...EJES[k]).multiplyScalar(s).applyQuaternion(q);
    pts.push({ k: s > 0 ? k : '-' + k, col, et: s > 0 ? et : '', x: C + v.x * R, y: C - v.y * R, z: v.z, pos: s > 0 });
  }
  pts.sort((a, b) => a.z - b.z);
  x.lineWidth = 3;
  for (const p of pts) {
    if (p.pos) { x.strokeStyle = p.col; x.beginPath(); x.moveTo(C, C); x.lineTo(p.x, p.y); x.stroke(); }
    x.beginPath(); x.arc(p.x, p.y, p.pos ? S * .085 : S * .065, 0, 2 * PI);
    if (p.pos) { x.fillStyle = p.col; x.fill(); x.fillStyle = '#111'; x.font = `700 ${Math.round(S * .09)}px Archivo, sans-serif`; x.textAlign = 'center'; x.textBaseline = 'middle'; x.fillText(p.et, p.x, p.y + 1); }
    else { x.fillStyle = p.col + '55'; x.fill(); x.strokeStyle = p.col; x.lineWidth = 2; x.stroke(); x.lineWidth = 3; }
  }
  gzPuntos = pts;
}
gz.addEventListener('pointerdown', e => {
  const r = gz.getBoundingClientRect(), px = (e.clientX - r.left) * gz.width / r.width, py = (e.clientY - r.top) * gz.height / r.height;
  const p = gzPuntos.slice().reverse().find(q => Math.hypot(q.x - px, q.y - py) < gz.width * .1);
  if (p) vistaEje(p.k);
});
$('orto').onclick = () => alternarOrto();
function textoInfo() {
  const c = capaSel();
  $('info-visor').innerHTML = `<b>${ORTO ? 'Ortográfica' : 'Perspectiva'} ${UI.vistaNombre ? escapar(UI.vistaNombre.toLowerCase()) : 'de usuario'}</b><br>(${CUADRO}) Camiseta | ${escapar(NOMBRE[UI.pieza])}${c ? ' / ' + escapar(c.nombre) : ''}`;
  $('st-obj').textContent = `${{ oversize: 'Camiseta oversize', regular: 'Camiseta regular', crop: 'Crop top' }[E.prenda]} | ${NOMBRE[UI.pieza]}${c ? ' / ' + c.nombre : ''}`;
  $('st-capas').textContent = `Capas ${E.capas.length}`;
}
// línea de tiempo: giro de 360° de la cámara
let CUADRO = 1, giro = null;
function ponerCuadro(n, mover = true) {
  CUADRO = ((n - 1) % 120 + 120) % 120 + 1; const i = $('lt-cuadro'); i.value = CUADRO; i.style.setProperty('--p', (CUADRO - 1) / 119 * 100 + '%'); $('lt-num').textContent = CUADRO;
  if (mover) {
    if (!giro || !giro.base) giro = Object.assign(giro || {}, { base: new THREE.Spherical().setFromVector3(camara.position.clone().sub(ctrl.target)), c0: CUADRO });
    const s = giro.base.clone(); s.theta += (CUADRO - giro.c0) / 120 * 2 * PI; camara.position.setFromSpherical(s).add(ctrl.target); camara.lookAt(ctrl.target);
  }
  textoInfo();
}
function alternarGiro(v) {
  const jugar = v ?? !(giro && giro.play);
  giro = jugar ? { play: true, t: performance.now(), base: new THREE.Spherical().setFromVector3(camara.position.clone().sub(ctrl.target)), c0: CUADRO } : null;
  camAnim = null; $('lt-play').setAttribute('aria-pressed', jugar); $('lt-play-i').innerHTML = `<use href="#i-${jugar ? 'pausa' : 'play'}"/>`;
}
$('lt-play').onclick = () => alternarGiro();
$('lt-inicio').onclick = () => { alternarGiro(false); giro = null; ponerCuadro(1, false); };
$('lt-fin').onclick = () => { alternarGiro(false); giro = null; ponerCuadro(120, false); };
$('lt-cuadro').oninput = e => { if (giro && giro.play) alternarGiro(false); ponerCuadro(+e.target.value); };
$('lt-cuadro').onchange = () => { giro = null; };
function bucle(t) {
  if (!_vivo) return;
  requestAnimationFrame(bucle);
  if (RENDERIZANDO) return;
  if (SUCIO.size) procesarSucios();
  if (giro && giro.play) { const n = giro.c0 + Math.floor((t - giro.t) / 1000 * 24); if (n !== giro.ultimo) { giro.ultimo = n; ponerCuadro(n); } }
  else if (camAnim) {
    const k = suave(0, 1, (t - camAnim.ini) / 650);
    const s0 = new THREE.Spherical().setFromVector3(camAnim.p0.clone().sub(camAnim.t0)), s1 = new THREE.Spherical().setFromVector3(camAnim.p1.clone().sub(camAnim.t1));
    let dth = s1.theta - s0.theta; if (dth > PI) dth -= 2 * PI; if (dth < -PI) dth += 2 * PI;
    const s = new THREE.Spherical(lerp(s0.radius, s1.radius, k), lerp(s0.phi, s1.phi, k), s0.theta + dth * k);
    ctrl.target.lerpVectors(camAnim.t0, camAnim.t1, k); camara.position.setFromSpherical(s).add(ctrl.target);
    if (k >= 1) camAnim = null;
  }
  if (!(giro && giro.play)) ctrl.update();
  if (SOMBREADO === 'render') sinfin.rotation.y = Math.atan2(camara.position.x - ctrl.target.x, camara.position.z - ctrl.target.z);
  renderer.render(escena, camara); dibujarGizmo();
  if (mesaSucia) dibujarMesa();
}
// herramientas del visor: seleccionar (tocar), mover sobre la prenda, rotar y escalar
function elegirHerramienta(h) {
  HERR = h; document.querySelectorAll('[data-tool]').forEach(b => b.setAttribute('aria-pressed', b.dataset.tool === h));
  if (h !== 'seleccionar' && !capaSel()) aviso('Elige una capa (toca la prenda o la lista) para ' + h + 'la');
}
document.querySelectorAll('[data-tool]').forEach(b => b.onclick = () => elegirHerramienta(b.dataset.tool));
$('tool-texto').onclick = () => agregarTexto();
$('tool-subir').onclick = () => $('archivo').click();
const rayo = new THREE.Raycaster(); let toque = null, arrastre3D = null;
function golpe(e) {
  const r = renderer.domElement.getBoundingClientRect();
  rayo.setFromCamera({ x: (e.clientX - r.left) / r.width * 2 - 1, y: -(e.clientY - r.top) / r.height * 2 + 1 }, camara);
  // con caída de tela, el rayo usa la forma deformada
  const h = rayo.intersectObjects(MALLAS.filter(m => !m.userData.interior && m.userData.pieza !== 'tapa'))[0];
  if (!h || !h.uv) return null;
  return { p: h.object.userData.pieza, u: h.uv.x, v: USA_GLB ? h.uv.y : 1 - h.uv.y };
}
function iniciarToque3D() {
  const el = renderer.domElement;
  el.addEventListener('pointerdown', e => {
    toque = { x: e.clientX, y: e.clientY, t: performance.now() }; camAnim = null; ocultarPista();
    if (giro && giro.play) alternarGiro(false); giro = null;
    const c = capaSel();
    if (HERR !== 'seleccionar' && c && e.button === 0) {
      const g = HERR === 'mover' ? golpe(e) : null;
      if (HERR === 'mover' && (!g || g.p !== c.pieza)) return;
      arrastre3D = { c, x0: e.clientX, y0: e.clientY, rot0: c.rot, a0: c.tipo === 'banda' ? c.alto : c.ancho, movio: false };
      e.stopImmediatePropagation(); el.setPointerCapture(e.pointerId); ctrl.enabled = false;
    }
  }, { capture: true });
  el.addEventListener('touchstart', e => { if (arrastre3D) e.stopImmediatePropagation(); }, { capture: true, passive: true });
  el.addEventListener('pointermove', e => {
    if (!arrastre3D) return; const a = arrastre3D, c = a.c; a.movio = true;
    if (HERR === 'mover') { const g = golpe(e); if (g && g.p === c.pieza) { if (c.tipo !== 'banda') c.x = g.u; c.y = g.v; } }
    else if (HERR === 'rotar') { let r = a.rot0 + (e.clientX - a.x0) * .6; r = ((r + 540) % 360) - 180; c.rot = Math.round(r); }
    else if (HERR === 'escalar') { const k = Math.exp((e.clientX - a.x0 - (e.clientY - a.y0)) * .005); if (c.tipo === 'banda') c.alto = clamp(a.a0 * k, .03, 1.6); else c.ancho = clamp(a.a0 * k, .02, 3); }
    marcar(c.pieza, false); refrescarInspector(true);
  });
  const fin = e => {
    if (arrastre3D) { const a = arrastre3D; arrastre3D = null; ctrl.enabled = true; if (a.movio) { marcar(a.c.pieza, true); historia(); } toque = null; return; }
    if (!toque) return; const mov = Math.hypot(e.clientX - toque.x, e.clientY - toque.y), dt = performance.now() - toque.t; toque = null;
    if (mov > 6 || dt > 400) return;
    const g = golpe(e);
    if (!g) { seleccionar(null); return; }
    elegirPieza(g.p, false);
    const capa = capaEn(g.p, g.u, g.v); seleccionar(capa ? capa.id : null);
    if (capa && UI.tab !== 'capas') cambiarTab('capas');
  };
  el.addEventListener('pointerup', fin); el.addEventListener('pointercancel', e => { arrastre3D = null; ctrl.enabled = true; toque = null; });
}
document.querySelectorAll('button[data-sombreado]').forEach(b => b.onclick = () => { aplicarSombreado(b.dataset.sombreado); E.escena.sombreado = b.dataset.sombreado; });
$('sobreponer').onclick = e => { SOBREPONER = !SOBREPONER; e.currentTarget.setAttribute('aria-pressed', SOBREPONER); aplicarSombreado(SOMBREADO); };

/* ================= render final por muestras (como Cycles) ================= */
let detenerRender = false, lienzoRender = null;
async function renderFinal() {
  if (RENDERIZANDO) return;
  const [W, H] = $('r-res').value.split('x').map(Number), N = +$('r-muestras').value, camSel = $('r-cam').value;
  const vc = $('vr-canvas'); vc.width = W; vc.height = H; const x = vc.getContext('2d'); x.clearRect(0, 0, W, H);
  $('ventana-render').classList.add('abierto'); $('vr-guardar').disabled = true; $('vr-detener').disabled = false; detenerRender = false;
  $('t-vr').textContent = `Render · ${E.nombre} · ${W} × ${H}`;
  procesarSucios(); for (const p of PIEZAS) componer(p, true);
  const prev = { somb: SOMBREADO, pos: camara.position.clone(), tgt: ctrl.target.clone(), luz: luzClave.position.clone(), auto: giro, cam: UI.cam, vn: UI.vistaNombre };
  alternarGiro(false); giro = null;
  RENDERIZANDO = true; aplicarSombreado('render');
  renderer.setPixelRatio(1); renderer.setSize(W, H, false); ajustarCamara(W, H);
  if (camSel !== 'actual') { const ca = camAnim; encuadre(camSel, false); camAnim = ca; }
  camara.updateMatrixWorld();
  const ini = performance.now(), suav = E.escena.suave ?? .6;
  const halton = (i, b) => { let f = 1, r = 0; while (i > 0) { f /= b; r += f * (i % b); i = Math.floor(i / b); } return r; };
  const eje1 = new THREE.Vector3().crossVectors(prev.luz.clone().normalize(), new THREE.Vector3(0, 1, 0)).normalize(), eje2 = new THREE.Vector3().crossVectors(eje1, prev.luz.clone().normalize()).normalize();
  let hechas = 0;
  for (let i = 0; i < N && !detenerRender; i++) {
    const jx = halton(i + 1, 2) - .5, jy = halton(i + 1, 3) - .5;
    camara.setViewOffset(W, H, jx, jy, W, H);
    const ang = 2 * PI * halton(i + 1, 5), rr = Math.sqrt(halton(i + 1, 7)) * suav * 1.3;
    luzClave.position.copy(prev.luz).addScaledVector(eje1, Math.cos(ang) * rr).addScaledVector(eje2, Math.sin(ang) * rr);
    sinfin.rotation.y = Math.atan2(camara.position.x - ctrl.target.x, camara.position.z - ctrl.target.z);
    renderer.render(escena, camara);
    x.globalAlpha = 1 / (i + 1); x.drawImage(renderer.domElement, 0, 0); hechas = i + 1;
    $('vr-txt').textContent = `Muestra ${hechas}/${N} · ${((performance.now() - ini) / 1000).toFixed(1)} s`; $('vr-prog').style.width = hechas / N * 100 + '%';
    await new Promise(r => requestAnimationFrame(r));
  }
  x.globalAlpha = 1; camara.clearViewOffset();
  luzClave.position.copy(prev.luz); RENDERIZANDO = false;
  renderer.setPixelRatio(Math.min(devicePixelRatio, 2)); redimensionarSinEncuadre();
  camara.position.copy(prev.pos); ctrl.target.copy(prev.tgt); ctrl.update(); UI.cam = prev.cam; UI.vistaNombre = prev.vn;
  document.querySelectorAll('[data-cam]').forEach(b => b.setAttribute('aria-pressed', b.dataset.cam === UI.cam));
  aplicarSombreado(prev.somb);
  $('vr-txt').textContent = `Listo · ${hechas} muestras · ${((performance.now() - ini) / 1000).toFixed(1)} s · ${W} × ${H}`;
  $('vr-guardar').disabled = false; $('vr-detener').disabled = true; lienzoRender = vc;
}
$('vr-detener').onclick = () => { detenerRender = true; };
$('vr-cerrar').onclick = () => { detenerRender = true; $('ventana-render').classList.remove('abierto'); };
$('vr-guardar').onclick = () => lienzoRender && lienzoRender.toBlob(b => descargar(b, `${nombreArchivo()}-render.png`), 'image/png');
$('btn-render').onclick = $('btn-render-m').onclick = () => renderFinal();

/* ================= exportar a Blender (.glb dentro de un .zip) ================= */
const TABLA_CRC = (() => { const t = new Uint32Array(256); for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; })();
function crc32(b) { let c = 0xFFFFFFFF; for (let i = 0; i < b.length; i++) c = TABLA_CRC[(c ^ b[i]) & 255] ^ (c >>> 8); return (c ^ 0xFFFFFFFF) >>> 0; }
function crearZip(archivos) { // método "store" (sin compresión), suficiente para un .glb
  const enc = new TextEncoder(), partes = [], central = []; let off = 0;
  const d = new Date(), hora = (d.getHours() << 11) | (d.getMinutes() << 5) | (d.getSeconds() >> 1), dia = ((d.getFullYear() - 1980) << 9) | ((d.getMonth() + 1) << 5) | d.getDate();
  for (const a of archivos) {
    const nom = enc.encode(a.nombre), dat = a.datos, crc = crc32(dat);
    const h = new DataView(new ArrayBuffer(30)); h.setUint32(0, 0x04034b50, true); h.setUint16(4, 20, true); h.setUint16(6, 0x0800, true); h.setUint16(8, 0, true);
    h.setUint16(10, hora, true); h.setUint16(12, dia, true); h.setUint32(14, crc, true); h.setUint32(18, dat.length, true); h.setUint32(22, dat.length, true); h.setUint16(26, nom.length, true); h.setUint16(28, 0, true);
    partes.push(new Uint8Array(h.buffer), nom, dat);
    const c = new DataView(new ArrayBuffer(46)); c.setUint32(0, 0x02014b50, true); c.setUint16(4, 20, true); c.setUint16(6, 20, true); c.setUint16(8, 0x0800, true); c.setUint16(10, 0, true);
    c.setUint16(12, hora, true); c.setUint16(14, dia, true); c.setUint32(16, crc, true); c.setUint32(20, dat.length, true); c.setUint32(24, dat.length, true); c.setUint16(28, nom.length, true);
    c.setUint32(42, off, true); central.push(new Uint8Array(c.buffer), nom);
    off += 30 + nom.length + dat.length;
  }
  const tam = central.reduce((s, x) => s + x.length, 0), fin = new DataView(new ArrayBuffer(22));
  fin.setUint32(0, 0x06054b50, true); fin.setUint16(8, archivos.length, true); fin.setUint16(10, archivos.length, true); fin.setUint32(12, tam, true); fin.setUint32(16, off, true);
  return new Blob([...partes, ...central, new Uint8Array(fin.buffer)], { type: 'application/zip' });
}
function exportarGLB() {
  return new Promise((ok, mal) => {
    procesarSucios(); for (const p of PIEZAS) componer(p, true);
    const grupo = new THREE.Group(); grupo.name = 'OriginCrow_' + E.prenda;
    const mats = {};
    for (const m of MALLAS) {
      if (m.userData.interior) continue;
      const p = m.userData.pieza;
      if (!mats[p]) mats[p] = p === 'tapa' ? new THREE.MeshStandardMaterial({ name: 'tapa', color: MAT_TAPA.color.clone(), roughness: 1, side: THREE.DoubleSide })
        : new THREE.MeshStandardMaterial({ name: p, map: LZ[p].tex.color, metalnessMap: LZ[p].tex.mr, roughnessMap: LZ[p].tex.mr, roughness: 1, metalness: 1, side: THREE.DoubleSide });
      const c = new THREE.Mesh(m.geometry, mats[p]); c.name = NOMBRE[p] || 'Tapa';
      if (m.matrixAutoUpdate === false) { c.matrixAutoUpdate = false; c.matrix.copy(m.matrix); } else { c.position.copy(m.position); c.rotation.copy(m.rotation); }
      if (m.morphTargetInfluences) { c.updateMorphTargets(); c.morphTargetDictionary = { Caida: 0 }; c.morphTargetInfluences[0] = E.tela.arrugas; }
      grupo.add(c);
      m.children.forEach(t => { const tc = new THREE.Mesh(t.geometry, mats.tapa || (mats.tapa = new THREE.MeshStandardMaterial({ name: 'tapa', color: MAT_TAPA.color.clone(), roughness: 1 }))); c.add(tc); });
    }
    try {
      new THREE.GLTFExporter().parse(grupo, res => {
        const txt = `Origin Crow — ${E.nombre}\n\nCómo abrirlo en Blender (3.6 o superior):\n1. Archivo / Importar / glTF 2.0 (.glb/.gltf) y elige ${nombreArchivo()}.glb\n2. La prenda queda de pie sobre el piso, con el estampado ya puesto en cada pieza.\n3. La caída de tela es la llave de forma "Caida" (Propiedades / Datos del objeto / Llaves de forma). En 0 ves el patrón sin simular.\n4. Para un render como el del estudio usa Cycles, una luz de área grande a 45° y un plano curvo de fondo.\n\nPiezas: delantero, espalda, manga izquierda, manga derecha y cuello (un material por pieza).\nTela: ${E.tela.color} · ${E.tela.tejido} · prenda ${E.prenda}.\nGenerado: ${new Date().toLocaleString('es-CO')}\n`;
        ok(crearZip([{ nombre: nombreArchivo() + '.glb', datos: new Uint8Array(res) }, { nombre: 'LEEME.txt', datos: new TextEncoder().encode(txt) }]));
      }, { binary: true, maxTextureSize: 2048 });
    } catch (e) { mal(e); }
  });
}
async function bajarGLB() {
  aviso('Preparando la prenda para Blender…');
  try { const zip = await exportarGLB(); descargar(zip, `${nombreArchivo()}-blender.zip`); }
  catch (e) { aviso('No se pudo exportar el .glb'); }
}
$('btn-glb').onclick = bajarGLB;

/* ================= mesa de patrones (2D) ================= */
const mesa = $('mesa'), lm = $('lienzo-mesa'), mx = lm.getContext('2d');
let vistaMesa = { s: 100, ox: 0, oy: 0 }, vistaObj = null, rects = {};
function disposicion() {
  const g = .14, lab = .11, d = DIM;
  const filaM = d.mangaIzq.w * 2 + g, filaT = d.delantero.w + d.espalda.w + g;
  const ancho = Math.max(filaM, filaT, d.cuello.w);
  const out = {}; let y = lab;
  out.cuello = { x: (ancho - d.cuello.w) / 2, y, w: d.cuello.w, h: d.cuello.h };
  y += d.cuello.h + g + lab;
  const xm = (ancho - filaM) / 2;
  out.mangaIzq = { x: xm, y, w: d.mangaIzq.w, h: d.mangaIzq.h }; out.mangaDer = { x: xm + d.mangaIzq.w + g, y, w: d.mangaDer.w, h: d.mangaDer.h };
  y += d.mangaIzq.h + g + lab;
  const xt = (ancho - filaT) / 2;
  out.delantero = { x: xt, y, w: d.delantero.w, h: d.delantero.h }; out.espalda = { x: xt + d.delantero.w + g, y, w: d.espalda.w, h: d.espalda.h };
  out._ancho = ancho; out._alto = y + d.delantero.h + .04;
  return out;
}
let DISP = null;
function ajustarMesa(pieza, animar = true) {
  if (!DIM.delantero || !LZ.delantero) return;
  DISP = disposicion();
  const W = lm.clientWidth, H = lm.clientHeight, top = 14, mrg = 14;
  if (W < 80 || H < 80) return;
  let bx, by, bw, bh;
  if (pieza) { const r = DISP[pieza]; bx = r.x - .05; by = r.y - .13; bw = r.w + .1; bh = r.h + .18; if (pieza === 'cuello') { const extra = r.w * .12; by -= extra / 2; bh += extra; } }
  else { bx = 0; by = 0; bw = DISP._ancho; bh = DISP._alto; }
  const s = Math.min((W - mrg * 2) / bw, (H - top - mrg) / bh);
  const v = { s, ox: (W - bw * s) / 2 - bx * s, oy: top + (H - top - mrg - bh * s) / 2 - by * s };
  UI.enfoque = pieza;
  if (animar) vistaObj = { v0: { ...vistaMesa }, v1: v, ini: performance.now() }; else vistaMesa = v;
  mesaSucia = true; pintarChips();
}
function rectPantalla(p) { const r = DISP[p]; return { x: vistaMesa.ox + r.x * vistaMesa.s, y: vistaMesa.oy + r.y * vistaMesa.s, w: r.w * vistaMesa.s, h: r.h * vistaMesa.s }; }
function rutaPieza(x, p, R) {
  x.beginPath();
  if (CONTORNO[p]) {
    // patrón real exportado de CLO (contorno normalizado 0..1 del lienzo)
    const c = CONTORNO[p]; x.moveTo(R.x + c[0][0] * R.w, R.y + c[0][1] * R.h);
    for (let i = 1; i < c.length; i++) x.lineTo(R.x + c[i][0] * R.w, R.y + c[i][1] * R.h);
    x.closePath();
  } else if (TOPE[p]) {
    const t = TOPE[p]; x.moveTo(R.x, R.y + t[0][1] * R.h);
    for (const [u, v] of t) x.lineTo(R.x + u * R.w, R.y + v * R.h);
    x.lineTo(R.x + R.w, R.y + R.h); x.lineTo(R.x, R.y + R.h); x.closePath();
  } else if (p === 'cuello') x.rect(R.x, R.y, R.w, R.h);
  else { const rr = Math.max(0, Math.min(R.h * .08, 10)); x.roundRect ? x.roundRect(R.x, R.y, R.w, R.h, rr) : x.rect(R.x, R.y, R.w, R.h); }
}
let guia = null;
function dibujarMesa() {
  mesaSucia = false; if (!DISP) return;
  const dpr = Math.min(devicePixelRatio, 2), W = lm.clientWidth, H = lm.clientHeight;
  if (lm.width !== Math.round(W * dpr) || lm.height !== Math.round(H * dpr)) { lm.width = Math.round(W * dpr); lm.height = Math.round(H * dpr); }
  if (vistaObj) {
    const k = suave(0, 1, (performance.now() - vistaObj.ini) / 320);
    vistaMesa = { s: lerp(vistaObj.v0.s, vistaObj.v1.s, k), ox: lerp(vistaObj.v0.ox, vistaObj.v1.ox, k), oy: lerp(vistaObj.v0.oy, vistaObj.v1.oy, k) };
    if (k >= 1) vistaObj = null; mesaSucia = true;
  }
  const x = mx; x.setTransform(dpr, 0, 0, dpr, 0, 0); x.clearRect(0, 0, W, H);
  x.imageSmoothingQuality = 'high';
  for (const p of PIEZAS) {
    const Rr = rectPantalla(p); rects[p] = Rr;
    const act = UI.pieza === p;
    x.save(); x.shadowColor = 'rgba(0,0,0,.5)'; x.shadowBlur = 14; x.shadowOffsetY = 4; rutaPieza(x, p, Rr); x.fillStyle = '#000'; x.fill(); x.restore();
    x.save(); rutaPieza(x, p, Rr); x.clip(); x.drawImage(LZ[p].color, Rr.x, Rr.y, Rr.w, Rr.h); x.restore();
    x.save(); rutaPieza(x, p, Rr); x.lineWidth = act ? 1.6 : 1; x.setLineDash(act ? [] : [4, 4]); x.strokeStyle = act ? '#561322' : 'rgba(29,26,28,.28)'; x.stroke(); x.restore();
    const d = DIM[p];
    x.font = '600 10px Archivo, sans-serif'; x.fillStyle = act ? '#561322' : 'rgba(29,26,28,.5)'; x.textBaseline = 'bottom';
    const etq = Rr.w > 190 ? `${NOMBRE[p].toUpperCase()}  ·  ${Math.round(d.w * CM)} × ${Math.round(d.h * CM)} cm` : Rr.w > 70 ? NOMBRE[p].toUpperCase() : '';
    if (Rr.w <= 190) x.font = '600 9px Archivo, sans-serif';
    x.fillText(etq, Rr.x, Rr.y - 5 + (CONTORNO[p] ? 0 : TOPE[p] ? TOPE[p][0][1] * Rr.h : 0));
  }
  if (guia) {
    const Rr = rects[guia.p]; x.save(); x.strokeStyle = 'rgba(111,191,255,.8)'; x.lineWidth = 1; x.setLineDash([5, 4]);
    if (guia.x) { x.beginPath(); x.moveTo(Rr.x + Rr.w / 2, Rr.y - 6); x.lineTo(Rr.x + Rr.w / 2, Rr.y + Rr.h + 6); x.stroke(); }
    if (guia.y) { x.beginPath(); x.moveTo(Rr.x - 6, Rr.y + Rr.h / 2); x.lineTo(Rr.x + Rr.w + 6, Rr.y + Rr.h / 2); x.stroke(); }
    x.restore();
  }
  const c = capaSel(); if (c) dibujarManijas(x, c);
}
function cajaCapa(c) { // en px de pantalla
  const Rr = rects[c.pieza] || rectPantalla(c.pieza);
  const cx = Rr.x + c.x * Rr.w, cy = Rr.y + c.y * Rr.h;
  if (c.tipo === 'banda') return { cx: Rr.x + Rr.w / 2, cy, w: Rr.w, h: c.alto * Rr.h, rot: 0 };
  const w = c.ancho * Rr.w; return { cx, cy, w, h: w * aspecto(c), rot: c.tipo === 'patron' ? c.rot : c.rot };
}
function manijas(c) {
  const b = cajaCapa(c), a = b.rot * PI / 180, co = Math.cos(a), si = Math.sin(a);
  const pt = (lx, ly) => ({ x: b.cx + lx * co - ly * si, y: b.cy + lx * si + ly * co });
  const esq = [pt(-b.w / 2, -b.h / 2), pt(b.w / 2, -b.h / 2), pt(b.w / 2, b.h / 2), pt(-b.w / 2, b.h / 2)];
  const giro = c.tipo === 'banda' ? null : pt(0, -b.h / 2 - 26);
  const tope = pt(0, -b.h / 2);
  return { b, esq, giro, tope };
}
function dibujarManijas(x, c) {
  const m = manijas(c);
  x.save(); x.strokeStyle = '#1d1a1c'; x.lineWidth = 1.2;
  x.beginPath(); m.esq.forEach((p, i) => i ? x.lineTo(p.x, p.y) : x.moveTo(p.x, p.y)); x.closePath(); x.stroke();
  if (m.giro) { x.beginPath(); x.moveTo(m.tope.x, m.tope.y); x.lineTo(m.giro.x, m.giro.y); x.stroke(); x.beginPath(); x.arc(m.giro.x, m.giro.y, 7, 0, 2 * PI); x.fillStyle = '#fff'; x.fill(); x.stroke(); }
  x.fillStyle = '#1d1a1c';
  for (const p of (c.tipo === 'banda' ? [m.esq[1], m.esq[2]] : m.esq)) { x.fillRect(p.x - 5, p.y - 5, 10, 10); }
  x.font = '600 10px Archivo, sans-serif'; const txt = c.tipo === 'banda' ? `${Math.round(c.alto * DIM[c.pieza].h * CM * 10) / 10} cm de alto` : `${Math.round(c.ancho * DIM[c.pieza].w * CM)} cm`;
  const bb = m.esq.reduce((a, p) => ({ x: Math.max(a.x, p.x), y: Math.max(a.y, p.y) }), { x: -1e9, y: -1e9 });
  x.fillStyle = 'rgba(29,26,28,.85)'; const tw = x.measureText(txt).width + 10; x.fillRect(bb.x - tw, bb.y + 8, tw, 17); x.fillStyle = '#fff'; x.textBaseline = 'middle'; x.fillText(txt, bb.x - tw + 5, bb.y + 16.5);
  x.restore();
}
function enPieza(px, py) {
  for (const p of PIEZAS) { const Rr = rects[p]; if (!Rr) continue; if (px >= Rr.x - 4 && px <= Rr.x + Rr.w + 4 && py >= Rr.y - 4 && py <= Rr.y + Rr.h + 4) return p; }
  return null;
}
function capaEn(p, u, v) { // u,v normalizados de la pieza
  const L = LZ[p], X = u * L.W, Y = v * L.H;
  const lista = E.capas.filter(c => c.pieza === p && c.visible && !c.bloqueado).reverse();
  for (const c of lista) {
    if (c.tipo === 'patron') continue;
    if (c.tipo === 'banda') { if (Math.abs(Y - c.y * L.H) <= c.alto * L.H / 2) return c; continue; }
    const w = c.ancho * L.W, h = w * aspecto(c), a = -c.rot * PI / 180, dx = X - c.x * L.W, dy = Y - c.y * L.H;
    const lx = dx * Math.cos(a) - dy * Math.sin(a), ly = dx * Math.sin(a) + dy * Math.cos(a);
    if (Math.abs(lx) <= w / 2 && Math.abs(ly) <= h / 2) return c;
  }
  return lista.find(c => c.tipo === 'patron') || null;
}
// gestos en la mesa
const punteros = new Map(); let gesto = null, ultimoToque = 0;
function posMesa(e) { const r = lm.getBoundingClientRect(); return { x: e.clientX - r.left, y: e.clientY - r.top }; }
lm.addEventListener('pointerdown', e => {
  lm.setPointerCapture(e.pointerId); const p = posMesa(e); punteros.set(e.pointerId, p);
  if (punteros.size === 2) { iniciarPinza(); return; }
  const c = capaSel();
  if (c) {
    const m = manijas(c);
    if (m.giro && Math.hypot(p.x - m.giro.x, p.y - m.giro.y) < 16) { gesto = { modo: 'rotar', c, r0: c.rot, a0: Math.atan2(p.y - m.b.cy, p.x - m.b.cx) }; return; }
    const esq = c.tipo === 'banda' ? [m.esq[1], m.esq[2]] : m.esq;
    if (esq.some(q => Math.hypot(p.x - q.x, p.y - q.y) < 16)) { gesto = { modo: 'escalar', c, v0: c.tipo === 'banda' ? c.alto : c.ancho, d0: Math.hypot(p.x - m.b.cx, p.y - m.b.cy) || 1, cy: m.b.cy, cx: m.b.cx }; return; }
  }
  const pz = enPieza(p.x, p.y);
  const ahora = performance.now();
  if (pz && ahora - ultimoToque < 320 && UI.enfoque !== pz) { ajustarMesa(pz); ultimoToque = 0; }
  else ultimoToque = ahora;
  if (!pz) { gesto = null; return; }
  elegirPieza(pz, false);
  const Rr = rects[pz]; const capa = capaEn(pz, (p.x - Rr.x) / Rr.w, (p.y - Rr.y) / Rr.h);
  seleccionar(capa ? capa.id : null);
  if (capa) gesto = { modo: 'mover', c: capa, x0: capa.x, y0: capa.y, px: p.x, py: p.y, movio: false };
});
lm.addEventListener('pointermove', e => {
  if (!punteros.has(e.pointerId)) return; const p = posMesa(e); punteros.set(e.pointerId, p);
  if (!gesto) return;
  const c = gesto.c, Rr = rects[c.pieza];
  if (gesto.modo === 'pinza') { moverPinza(); return; }
  if (gesto.modo === 'mover') {
    let nx = gesto.x0 + (p.x - gesto.px) / Rr.w, ny = gesto.y0 + (p.y - gesto.py) / Rr.h;
    guia = { p: c.pieza };
    if (c.tipo !== 'banda' && Math.abs(nx - .5) * Rr.w < 7) { nx = .5; guia.x = 1; }
    if (Math.abs(ny - .5) * Rr.h < 7) { ny = .5; guia.y = 1; }
    c.x = c.tipo === 'patron' || c.tipo === 'banda' ? nx : clamp(nx, -.2, 1.2); c.y = clamp(ny, -.2, 1.2); gesto.movio = true;
  } else if (gesto.modo === 'escalar') {
    const d = Math.hypot(p.x - gesto.cx, p.y - gesto.cy);
    if (c.tipo === 'banda') c.alto = clamp(gesto.v0 * d / gesto.d0, .03, 1.6); else c.ancho = clamp(gesto.v0 * d / gesto.d0, .02, 3);
    gesto.movio = true;
  } else if (gesto.modo === 'rotar') {
    const b = cajaCapa(c); let r = gesto.r0 + (Math.atan2(p.y - b.cy, p.x - b.cx) - gesto.a0) * 180 / PI;
    r = ((r + 540) % 360) - 180; for (const s of [-180, -90, 0, 90, 180]) if (Math.abs(r - s) < 4) r = s;
    c.rot = Math.round(r); gesto.movio = true;
  }
  marcar(c.pieza, false); refrescarInspector(true);
});
const soltar = e => {
  punteros.delete(e.pointerId);
  if (gesto && gesto.movio) { marcar(gesto.c.pieza, true); historia(); }
  if (punteros.size < 2 && gesto && gesto.modo === 'pinza') gesto = null;
  if (!punteros.size) { gesto = null; guia = null; mesaSucia = true; }
};
lm.addEventListener('pointerup', soltar); lm.addEventListener('pointercancel', soltar);
function iniciarPinza() {
  const c = capaSel(); if (!c) { gesto = null; return; }
  const [a, b] = [...punteros.values()];
  gesto = { modo: 'pinza', c, d0: Math.hypot(a.x - b.x, a.y - b.y) || 1, a0: Math.atan2(b.y - a.y, b.x - a.x), v0: c.tipo === 'banda' ? c.alto : c.ancho, r0: c.rot, movio: false };
}
function moverPinza() {
  const [a, b] = [...punteros.values()], g = gesto, c = g.c;
  const k = Math.hypot(a.x - b.x, a.y - b.y) / g.d0;
  if (c.tipo === 'banda') c.alto = clamp(g.v0 * k, .03, 1.6); else { c.ancho = clamp(g.v0 * k, .02, 3); c.rot = Math.round(g.r0 + (Math.atan2(b.y - a.y, b.x - a.x) - g.a0) * 180 / PI); }
  g.movio = true; marcar(c.pieza, false); refrescarInspector(true);
}
lm.addEventListener('wheel', e => {
  const c = capaSel(); if (!c) return; e.preventDefault();
  const k = Math.exp(-e.deltaY * .0015);
  if (c.tipo === 'banda') c.alto = clamp(c.alto * k, .03, 1.6); else c.ancho = clamp(c.ancho * k, .02, 3);
  marcar(c.pieza, false); refrescarInspector(true); clearTimeout(lm._t); lm._t = setTimeout(() => { marcar(c.pieza, true); historia(); }, 250);
}, { passive: false });
observar(() => ajustarMesa(UI.enfoque, false)).observe(mesa);
$('mesa-todas').onclick = () => ajustarMesa(null);

/* ================= capas ================= */
function capaSel() { return E.capas.find(c => c.id === UI.sel) || null; }
function crearCapa(datos) {
  const base = { id: uid(), pieza: UI.pieza, x: .5, y: .4, ancho: .4, alto: .3, rot: 0, opacidad: 1, acabado: 'foil', tinte: 'original', visible: true, bloqueado: false, espejo: false };
  const c = Object.assign(base, datos);
  if (!c.nombre) c.nombre = c.tipo === 'texto' ? c.texto : (R[c.src] ? R[c.src].n : 'Arte');
  return c;
}
function agregarArte(a) {
  const p = UI.pieza, manga = p.startsWith('manga'), d = {};
  if (a.tipo === 'banda') Object.assign(d, { alto: p === 'cuello' ? 1 : manga ? .26 : .1, y: p === 'cuello' ? .5 : manga ? .84 : .93, x: 0 });
  else if (a.tipo === 'patron') Object.assign(d, { ancho: .22, x: .5, y: .5, opacidad: .45 });
  else Object.assign(d, { ancho: manga ? Math.min(.24, a.ancho) : p === 'cuello' ? .08 : a.ancho, y: manga ? .5 : p === 'cuello' ? .5 : .34 });
  const c = crearCapa(Object.assign({ tipo: a.tipo, src: a.k }, d));
  E.capas.push(c); seleccionar(c.id); marcar(p); historia(); cambiarTab('capas');
  aviso(`${c.nombre} agregado a ${NOMBRE[p]}`);
}
function agregarTexto() {
  const p = UI.pieza;
  const c = crearCapa({ tipo: 'texto', texto: 'ORIGIN CROW', fuente: 'Cinzel', color: 'oro', arco: 0, espacio: 6, ancho: p.startsWith('manga') ? .3 : .55, y: p.startsWith('manga') ? .5 : .55 });
  c.nombre = 'Texto'; E.capas.push(c); seleccionar(c.id); marcar(p); historia(); cambiarTab('capas');
  setTimeout(() => { const i = document.querySelector('#inspector #i-texto'); if (i && i.select && matchMedia('(min-width:861px)').matches) { i.focus(); i.select(); } }, 60);
}
function seleccionar(id) { UI.sel = id; const c = capaSel(); if (c && c.pieza !== UI.pieza) elegirPieza(c.pieza, false); mesaSucia = true; pintarCapas(); }
function elegirPieza(p, enfocar = true) {
  UI.pieza = p; $('destino').textContent = NOMBRE[p];
  if (enfocar) ajustarMesa(p); pintarChips(); pintarCapas(); mesaSucia = true;
}
function pintarChips() {
  const el = $('chips-piezas');
  el.innerHTML = PIEZAS.map(p => `<button class="pildora" data-p="${p}" aria-pressed="${UI.pieza === p}">${NOMBRE[p]}</button>`).join('');
  el.querySelectorAll('button').forEach(b => b.onclick = () => { if (UI.enfoque === b.dataset.p) ajustarMesa(null); else elegirPieza(b.dataset.p, true); });
}
const ICO_OJO = '<svg viewBox="0 0 24 24"><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></svg>';
const ICO_OJO_NO = '<svg viewBox="0 0 24 24"><path d="M3 3l18 18M10.6 5.1A10 10 0 0112 5c6 0 10 7 10 7a17 17 0 01-3.2 3.9M6.6 6.6C3.8 8.4 2 12 2 12s4 7 10 7c1.6 0 3-.4 4.3-1"/></svg>';
const ICO_CANDADO = '<svg viewBox="0 0 24 24"><rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 018 0v4"/></svg>';
const ICO_ABIERTO = '<svg viewBox="0 0 24 24"><rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 017.5-2"/></svg>';
function pintarCapas() {
  $('titulo-capas').textContent = 'Capas · ' + NOMBRE[UI.pieza];
  const lista = E.capas.filter(c => c.pieza === UI.pieza).slice().reverse();
  const el = $('lista-capas');
  if (!lista.length) el.innerHTML = `<div class="vacio">Esta pieza no tiene capas.<br>Agrega arte desde la pestaña <b>Arte</b>.</div>`;
  else el.innerHTML = lista.map(c => {
    const min = c.tipo === 'texto' ? `<span class="min">Aa</span>` : `<span class="min" style="background-image:url('${R[c.src] ? R[c.src].img.src : ''}')"></span>`;
    const tipo = { imagen: 'Imagen', texto: 'Texto', banda: 'Banda', patron: 'Patrón' }[c.tipo];
    return `<div class="capa ${c.visible ? '' : 'oculta'}" role="button" tabindex="0" data-id="${c.id}" aria-selected="${c.id === UI.sel}">${min}<span><b>${escapar(c.nombre)}</b><small>${tipo} · ${c.acabado}</small></span>
      <button class="ojo" data-acc="bloq" aria-label="${c.bloqueado ? 'Desbloquear' : 'Bloquear'}">${c.bloqueado ? ICO_CANDADO : ICO_ABIERTO}</button>
      <button class="ojo" data-acc="ver" aria-label="${c.visible ? 'Ocultar' : 'Mostrar'}">${c.visible ? ICO_OJO : ICO_OJO_NO}</button></div>`;
  }).join('');
  el.querySelectorAll('.capa').forEach(d => {
    const c = E.capas.find(k => k.id === d.dataset.id);
    d.onclick = ev => {
      const acc = ev.target.closest('[data-acc]');
      if (acc) { ev.stopPropagation(); if (acc.dataset.acc === 'ver') c.visible = !c.visible; else c.bloqueado = !c.bloqueado; marcar(c.pieza); historia(); pintarCapas(); return; }
      seleccionar(c.id === UI.sel ? null : c.id);
    };
    d.onkeydown = ev => { if (ev.key === 'Enter' || ev.key === ' ') { ev.preventDefault(); d.click(); } };
  });
  refrescarInspector(false); pintarOutliner(); if (renderer) textoInfo();
}
const abiertos = new Set(['delantero']);
function pintarOutliner() {
  const ojo = v => `<svg class="i" style="opacity:${v ? 1 : .35}"><use href="#i-ojo"/></svg>`;
  const luces = { luzClave, luzRelleno, luzContra };
  let h = `<div class="fila-ol" data-ol="escena"><span class="flecha">▾</span><span class="ti"><svg class="i"><use href="#i-mundo"/></svg></span><span class="nom">Escena</span></div>`;
  h += `<div class="fila-ol" data-ol="cam" style="padding-left:16px"><span class="flecha"></span><span class="ti luz"><svg class="i"><use href="#i-camara"/></svg></span><span class="nom">Cámara</span></div>`;
  for (const [k, n] of [['luzClave', 'Luz clave'], ['luzRelleno', 'Luz de relleno'], ['luzContra', 'Contraluz']]) {
    const l = luces[k], v = !l || l.visible;
    h += `<div class="fila-ol ${v ? '' : 'oculta'}" data-luz="${k}" style="padding-left:16px"><span class="flecha"></span><span class="ti luz"><svg class="i"><use href="#i-luz"/></svg></span><span class="nom">${n}</span><button class="ojo" aria-label="${v ? 'Apagar' : 'Encender'} ${n}">${ojo(v)}</button></div>`;
  }
  h += `<div class="fila-ol" data-ol="prenda" style="padding-left:16px"><span class="flecha">▾</span><span class="ti"><svg class="i"><use href="#i-prenda"/></svg></span><span class="nom">Camiseta · ${E.prenda}</span></div>`;
  for (const p of PIEZAS) {
    const capas = E.capas.filter(c => c.pieza === p), ab = abiertos.has(p);
    h += `<div class="fila-ol ${UI.pieza === p ? 'pieza-act' : ''}" data-pz="${p}" role="treeitem" aria-expanded="${ab}" style="padding-left:30px"><span class="flecha">${capas.length ? (ab ? '▾' : '▸') : ''}</span><span class="ti"><svg class="i"><use href="#i-material"/></svg></span><span class="nom">${NOMBRE[p]} <small style="color:var(--gris)">${capas.length || ''}</small></span></div>`;
    if (ab) for (const c of capas.slice().reverse()) h += `<div class="fila-ol ${c.visible ? '' : 'oculta'}" data-capa="${c.id}" role="treeitem" aria-selected="${c.id === UI.sel}" style="padding-left:46px"><span class="flecha"></span><span class="ti capa"><svg class="i"><use href="#i-${c.tipo === 'texto' ? 'texto' : 'arte'}"/></svg></span><span class="nom">${escapar(c.nombre)}</span><button class="ojo" aria-label="${c.visible ? 'Ocultar' : 'Mostrar'} ${escapar(c.nombre)}">${ojo(c.visible)}</button></div>`;
  }
  for (const el of [$('outliner'), $('outliner-m')]) {
    el.innerHTML = h;
    el.onclick = ev => {
      const f = ev.target.closest('.fila-ol'); if (!f) return; const esOjo = ev.target.closest('.ojo');
      if (f.dataset.luz) { const l = luces[f.dataset.luz]; if (esOjo && l) { l.visible = !l.visible; pintarOutliner(); } else cambiarTab('escena'); return; }
      if (f.dataset.ol === 'cam') { cambiarTab('render'); return; }
      if (f.dataset.ol === 'prenda') { cambiarTab('prenda'); return; }
      if (f.dataset.pz) { const p = f.dataset.pz; if (UI.pieza === p) { abiertos.has(p) ? abiertos.delete(p) : abiertos.add(p); } else abiertos.add(p); elegirPieza(p, true); pintarOutliner(); return; }
      if (f.dataset.capa) { const c = E.capas.find(k => k.id === f.dataset.capa); if (!c) return; if (esOjo) { c.visible = !c.visible; marcar(c.pieza); historia(); pintarCapas(); return; } seleccionar(c.id); }
    };
  }
}
function escapar(s) { return String(s).replace(/[&<>"']/g, m => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m])); }
function rango(id, etq, min, max, val, suf = '', paso = 1) {
  const p = (val - min) / (max - min) * 100;
  return `<label class="campo"><span>${etq}</span><input type="range" id="${id}" min="${min}" max="${max}" step="${paso}" value="${val}" style="--p:${p}%"><output>${val}${suf}</output></label>`;
}
function refrescarInspector(soloValores) {
  const c = capaSel(), el = $('inspector');
  if (!c) { el.innerHTML = E.capas.some(k => k.pieza === UI.pieza) ? '<p class="nota">Selecciona una capa en la lista, en la mesa o tocando la prenda.</p>' : ''; return; }
  const vals = valoresCapa(c);
  if (soloValores && el.dataset.id === c.id) {
    for (const [id, v, suf] of vals) { const i = $(id); if (i && document.activeElement !== i) { i.value = v; i.style.setProperty('--p', (v - i.min) / (i.max - i.min) * 100 + '%'); i.nextElementSibling.textContent = v + suf; } }
    return;
  }
  el.dataset.id = c.id;
  const manga = c.pieza.startsWith('manga');
  let h = `<h3>Ajustes · ${escapar(c.nombre)}</h3>`;
  if (c.tipo === 'texto') {
    h += `<label class="campo ancho"><span>Texto</span><input class="texto-in" id="i-texto" value="${escapar(c.texto)}" maxlength="40"></label>
      <label class="campo ancho"><span>Fuente</span><select class="sel" id="i-fuente">${FUENTES.map(f => `<option value="${f[0]}" ${f[0] === c.fuente ? 'selected' : ''}>${f[1]}</option>`).join('')}</select></label>
      <label class="campo ancho"><span>Color</span><span class="tintes" id="i-color">${[['oro', 'linear-gradient(135deg,#f3dfa6,#94692b)'], ['#f3f1ec', '#f3f1ec'], ['#141216', '#141216'], ['#6e1526', '#6e1526'], ['#c0c0c4', 'linear-gradient(135deg,#f4f4f6,#8d8d93)']].map(([v, bg]) => `<button class="tinte" data-v="${v}" style="background:${bg}" aria-pressed="${c.color === v}" aria-label="Color ${v}"></button>`).join('')}</span></label>`;
  }
  for (const [id, v, suf, etq, min, max] of vals) h += rango(id, etq, min, max, v, suf, id === 'i-alto' ? .5 : 1);
  if (c.tipo !== 'texto') h += `<label class="campo ancho"><span>Tinte</span><span class="tintes" id="i-tinte">${Object.entries({ original: 'linear-gradient(135deg,#f3dfa6,#94692b)', plata: 'linear-gradient(135deg,#f4f4f6,#8d8d93)', blanco: '#f3f1ec', negro: '#141216', vino: '#6e1526' }).map(([k, bg]) => `<button class="tinte" data-v="${k}" style="background:${bg}" aria-pressed="${(c.tinte || 'original') === k}" aria-label="Tinte ${k}"></button>`).join('')}</span></label>`;
  h += `<label class="campo ancho"><span>Acabado</span><span class="segmento" id="i-acabado">${[['tinta', 'Tinta'], ['foil', 'Foil'], ['bordado', 'Bordado']].map(([k, n]) => `<button data-v="${k}" aria-pressed="${c.acabado === k}">${n}</button>`).join('')}</span></label>`;
  h += `<div class="fila-btn">
    ${c.tipo === 'imagen' || c.tipo === 'texto' ? '<button class="btn" data-a="centrar">Centrar</button>' : ''}
    ${c.tipo === 'imagen' ? '<button class="btn" data-a="espejo">Espejo</button>' : ''}
    <button class="btn" data-a="duplicar">Duplicar</button>
    ${manga ? '<button class="btn" data-a="otra">Copiar a la otra manga</button>' : ''}
    <button class="btn" data-a="subir">Subir</button><button class="btn" data-a="bajar">Bajar</button>
    <button class="btn peligro" data-a="borrar">Eliminar</button></div>`;
  el.innerHTML = h;
  for (const [id, , , , , , campo, f] of vals) {
    const i = $(id); i.oninput = () => { c[campo] = f ? f(+i.value) : +i.value; i.style.setProperty('--p', (i.value - i.min) / (i.max - i.min) * 100 + '%'); i.nextElementSibling.textContent = i.value + (vals.find(v => v[0] === id)[2]); marcar(c.pieza, false); mesaSucia = true; };
    i.onchange = () => { marcar(c.pieza, true); historia(); };
  }
  const seg = (id, campo) => { const s = $(id); if (!s) return; s.querySelectorAll('button').forEach(b => b.onclick = () => { c[campo] = b.dataset.v; s.querySelectorAll('button').forEach(x => x.setAttribute('aria-pressed', x === b)); marcar(c.pieza); historia(); pintarCapasLigero(); }); };
  seg('i-acabado', 'acabado'); seg('i-tinte', 'tinte'); seg('i-color', 'color');
  if (c.tipo === 'texto') {
    $('i-texto').oninput = e => { c.texto = e.target.value || ' '; c.nombre = c.texto.trim() || 'Texto'; marcar(c.pieza, false); };
    $('i-texto').onchange = () => { marcar(c.pieza); historia(); pintarCapasLigero(); };
    $('i-fuente').onchange = async e => { c.fuente = e.target.value; try { await document.fonts.load(`80px "${c.fuente}"`); } catch (er) {} marcar(c.pieza); historia(); };
  }
  el.querySelectorAll('[data-a]').forEach(b => b.onclick = () => accionCapa(c, b.dataset.a));
}
function pintarCapasLigero() { const id = UI.sel; pintarCapas(); UI.sel = id; }
function valoresCapa(c) {
  const d = DIM[c.pieza], out = [];
  if (c.tipo === 'banda') out.push(['i-alto', Math.round(c.alto * d.h * CM * 10) / 10, ' cm', 'Alto', .5, Math.round(d.h * CM * 1.5), 'alto', v => v / (d.h * CM)]);
  else out.push(['i-ancho', Math.round(c.ancho * d.w * CM), ' cm', c.tipo === 'patron' ? 'Motivo' : 'Ancho', 1, Math.round(d.w * CM * (c.tipo === 'patron' ? .6 : 1.2)), 'ancho', v => v / (d.w * CM)]);
  if (c.tipo !== 'banda') out.push(['i-rot', c.rot, '°', 'Rotación', -180, 180, 'rot']);
  out.push(['i-x', Math.round(c.x * 100), '%', c.tipo === 'banda' ? 'Desplazar' : 'Horizontal', c.tipo === 'banda' ? -100 : 0, 100, 'x', v => v / 100]);
  out.push(['i-y', Math.round(c.y * 100), '%', 'Vertical', 0, 100, 'y', v => v / 100]);
  if (c.tipo === 'texto') { out.push(['i-arco', c.arco, '', 'Curva', -100, 100, 'arco']); out.push(['i-esp', c.espacio, '', 'Espaciado', -10, 60, 'espacio']); }
  out.push(['i-op', Math.round(c.opacidad * 100), '%', 'Opacidad', 5, 100, 'opacidad', v => v / 100]);
  return out;
}
function accionCapa(c, a) {
  const i = E.capas.indexOf(c);
  if (a === 'centrar') c.x = .5;
  if (a === 'espejo') c.espejo = !c.espejo;
  if (a === 'duplicar' || a === 'otra') {
    const n = JSON.parse(JSON.stringify(c)); n.id = uid();
    if (a === 'otra') { n.pieza = c.pieza === 'mangaIzq' ? 'mangaDer' : 'mangaIzq'; n.x = c.tipo === 'banda' ? c.x : 1 - c.x; n.rot = -c.rot; }
    else { n.x += .04; n.y += .04; }
    E.capas.splice(i + 1, 0, n); marcar(n.pieza); seleccionar(n.id);
    if (a === 'otra') aviso('Copiado a ' + NOMBRE[n.pieza]);
  }
  if (a === 'subir' || a === 'bajar') {
    const misma = E.capas.filter(k => k.pieza === c.pieza), j = misma.indexOf(c), otra = misma[j + (a === 'subir' ? 1 : -1)];
    if (otra) { const io = E.capas.indexOf(otra); E.capas[i] = otra; E.capas[io] = c; }
  }
  if (a === 'borrar') { E.capas.splice(i, 1); UI.sel = null; aviso(`Capa eliminada`, 'DESHACER', deshacer); }
  marcar(c.pieza); historia(); pintarCapas();
}

/* ================= historial y autoguardado ================= */
let pila = [], idxPila = -1, tAuto = 0;
function foto() { return JSON.stringify({ capas: E.capas, tela: E.tela, prenda: E.prenda }); }
function historia() {
  const f = foto(); if (pila[idxPila] === f) return;
  pila = pila.slice(0, idxPila + 1); pila.push(f); if (pila.length > 80) pila.shift(); idxPila = pila.length - 1;
  botonesHistoria(); clearTimeout(tAuto); tAuto = setTimeout(autoguardar, 600);
}
function restaurar(f) {
  const o = limpiarDiseno(JSON.parse(f)), cambiaPrenda = o.prenda !== E.prenda, cambiaArrugas = o.tela.arrugas !== E.tela.arrugas;
  E.capas = o.capas; E.tela = o.tela; E.prenda = o.prenda;
  if (!E.capas.some(c => c.id === UI.sel)) UI.sel = null;
  sincronizarControles();
  if (cambiaPrenda || cambiaArrugas) { construirPrenda(); ajustarMesa(UI.enfoque, false); } else { pintarTela(); marcar('*'); }
  pintarCapas(); botonesHistoria(); clearTimeout(tAuto); tAuto = setTimeout(autoguardar, 600);
}
function deshacer() { if (idxPila > 0) restaurar(pila[--idxPila]); }
function rehacer() { if (idxPila < pila.length - 1) restaurar(pila[++idxPila]); }
function botonesHistoria() { $('deshacer').disabled = idxPila <= 0; $('rehacer').disabled = idxPila >= pila.length - 1; }
function serializar() {
  const usados = new Set(E.capas.map(c => c.src)); const subidos = {};
  for (const k of Object.keys(E.subidos)) if (usados.has(k)) subidos[k] = E.subidos[k];
  return Object.assign({}, E, { subidos });
}
function autoguardar() { guardarLS('oc-admin-actual', serializar()); }
$('deshacer').onclick = deshacer; $('rehacer').onclick = rehacer;
enVentana('keydown', e => {
  if (e.target.matches('input,select,textarea')) return;
  const m = e.ctrlKey || e.metaKey, c = capaSel();
  if (m && e.key.toLowerCase() === 'z') { e.preventDefault(); e.shiftKey ? rehacer() : deshacer(); }
  else if (m && e.key.toLowerCase() === 'y') { e.preventDefault(); rehacer(); }
  else if (m && e.key.toLowerCase() === 'd' && c) { e.preventDefault(); accionCapa(c, 'duplicar'); }
  else if ((e.key === 'Delete' || e.key === 'Backspace') && c) { e.preventDefault(); accionCapa(c, 'borrar'); }
  else if (c && e.key.startsWith('Arrow')) {
    e.preventDefault(); const k = e.shiftKey ? .02 : .004;
    if (e.key === 'ArrowLeft') c.x -= k; if (e.key === 'ArrowRight') c.x += k; if (e.key === 'ArrowUp') c.y -= k; if (e.key === 'ArrowDown') c.y += k;
    marcar(c.pieza); refrescarInspector(true); clearTimeout(tAuto); tAuto = setTimeout(historia, 400);
  } else if (e.key === 'Escape') { if (arrastre3D) return; if (HERR !== 'seleccionar') elegirHerramienta('seleccionar'); else seleccionar(null); }
  // atajos de Blender
  else if (m && e.key.toLowerCase() === 's') { e.preventDefault(); guardarDiseno(); }
  else if (e.key === 'F12') { e.preventDefault(); renderFinal(); }
  else if (m) return;
  else if (e.key === 'g' || e.key === 'G') elegirHerramienta('mover');
  else if (e.key === 'r' || e.key === 'R') elegirHerramienta('rotar');
  else if (e.key === 's' || e.key === 'S') elegirHerramienta('escalar');
  else if (e.key === 'w' || e.key === 'W') elegirHerramienta('seleccionar');
  else if (e.key === 't' || e.key === 'T') agregarTexto();
  else if (e.key === 'z' || e.key === 'Z') aplicarSombreado({ solido: 'material', material: 'render', render: 'solido' }[SOMBREADO]);
  else if (e.key === ' ') { e.preventDefault(); alternarGiro(); }
  else if (e.key === 'Home') { ajustarMesa(null); encuadre(UI.cam || 'frente'); }
  else if (e.code === 'Numpad1' || e.key === '1') vistaEje(e.ctrlKey ? 'y' : '-y');
  else if (e.code === 'Numpad3' || e.key === '3') vistaEje(e.ctrlKey ? '-x' : 'x');
  else if (e.code === 'Numpad7' || e.key === '7') vistaEje(e.ctrlKey ? '-z' : 'z');
  else if (e.code === 'Numpad5' || e.key === '5') alternarOrto();
});

/* ================= subir arte ================= */
$('archivo').onchange = async e => {
  const f = e.target.files[0]; e.target.value = ''; if (!f) return;
  if (f.size > 15e6) { aviso('La imagen pesa más de 15 MB'); return; }
  const url = await new Promise(ok => { const r = new FileReader(); r.onload = () => ok(r.result); r.readAsDataURL(f); });
  try {
    const im = await cargarImg(url), max = 1800, k = Math.min(1, max / Math.max(im.naturalWidth || 1000, im.naturalHeight || 1000));
    const c = document.createElement('canvas'); c.width = Math.round((im.naturalWidth || 1000) * k); c.height = Math.round((im.naturalHeight || 1000) * k);
    c.getContext('2d').drawImage(im, 0, 0, c.width, c.height);
    let du = c.toDataURL('image/webp', .9); if (!du.startsWith('data:image/webp')) du = c.toDataURL('image/png');
    const key = 'up-' + uid(), img = await cargarImg(du);
    R[key] = { img, n: f.name.replace(/\.[^.]+$/, '').slice(0, 30) || 'Mi arte' }; E.subidos[key] = du;
    agregarArte({ k: key, tipo: 'imagen', ancho: .5 }); pintarArte();
  } catch (er) { aviso('No se pudo leer esa imagen'); }
};

/* ================= plantillas ================= */
const T = (o) => Object.assign({ visible: true, bloqueado: false, opacidad: 1, rot: 0, tinte: 'original', acabado: 'foil', espejo: false }, o);
const PLANTILLAS = {
  barroco: { n: 'Arquitectura del Origen', d: 'Barroco dorado en foil sobre negro', tela: '#141216', capas: () => [
    T({ pieza: 'cuello', tipo: 'banda', src: 'banda', x: 0, y: .5, alto: 1 }),
    T({ pieza: 'mangaIzq', tipo: 'banda', src: 'banda', x: 0, y: .84, alto: .27 }), T({ pieza: 'mangaDer', tipo: 'banda', src: 'banda', x: 0, y: .84, alto: .27 }),
    T({ pieza: 'mangaIzq', tipo: 'imagen', src: 'medallon', x: .5, y: .42, ancho: .16 }), T({ pieza: 'mangaDer', tipo: 'imagen', src: 'medallon', x: .5, y: .42, ancho: .16 }),
    T({ pieza: 'delantero', tipo: 'imagen', src: 'pechera', x: .5, y: .3, ancho: .8 }),
    T({ pieza: 'delantero', tipo: 'texto', texto: 'ORIGIN CROW', fuente: 'Cinzel', color: 'oro', arco: 0, espacio: 10, x: .5, y: .52, ancho: .56 }),
    T({ pieza: 'delantero', tipo: 'texto', texto: 'MEDELLÍN · MCMXLVII', fuente: 'Cinzel', color: 'oro', arco: 0, espacio: 18, x: .5, y: .575, ancho: .4 }),
    T({ pieza: 'delantero', tipo: 'banda', src: 'banda', x: .3, y: .9, alto: .07, opacidad: .9 }),
    T({ pieza: 'espalda', tipo: 'texto', texto: 'ARQUITECTURA DEL ORIGEN', fuente: 'Cinzel', color: 'oro', arco: 34, espacio: 8, x: .5, y: .15, ancho: .74 }),
    T({ pieza: 'espalda', tipo: 'imagen', src: 'medallon', x: .5, y: .4, ancho: .6 }),
    T({ pieza: 'espalda', tipo: 'texto', texto: 'MDE 1947', fuente: 'Cinzel', color: 'oro', arco: 0, espacio: 30, x: .5, y: .66, ancho: .32 }),
    T({ pieza: 'espalda', tipo: 'banda', src: 'banda', x: .3, y: .9, alto: .07, opacidad: .9 })
  ] },
  gotico: { n: 'Cuervo Imperial', d: 'Gótica negra sobre hueso, logo en foil', tela: '#ebe4d6', capas: () => [
    T({ pieza: 'delantero', tipo: 'imagen', src: 'logo', x: .7, y: .27, ancho: .16 }),
    T({ pieza: 'espalda', tipo: 'texto', texto: 'Origin Crow', fuente: 'UnifrakturMaguntia', color: '#141216', arco: 22, espacio: 2, x: .5, y: .2, ancho: .8, acabado: 'tinta' }),
    T({ pieza: 'espalda', tipo: 'imagen', src: 'logo', x: .5, y: .5, ancho: .5, tinte: 'negro', acabado: 'tinta' }),
    T({ pieza: 'espalda', tipo: 'texto', texto: 'EST. MEDELLÍN', fuente: 'Archivo', color: '#141216', arco: 0, espacio: 24, x: .5, y: .78, ancho: .4, acabado: 'tinta' }),
    T({ pieza: 'mangaDer', tipo: 'texto', texto: '1947', fuente: 'UnifrakturMaguntia', color: '#141216', arco: 0, espacio: 4, x: .5, y: .5, ancho: .16, acabado: 'bordado' })
  ] },
  damasco: { n: 'Damasco Real', d: 'Patrón total en foil y banda al cuello', tela: '#2b2a2e', capas: () => [
    ...['delantero', 'espalda', 'mangaIzq', 'mangaDer'].map(p => T({ pieza: p, tipo: 'patron', src: 'damasco', x: .5, y: .5, ancho: p.startsWith('manga') ? .16 : .18, opacidad: .42 })),
    T({ pieza: 'cuello', tipo: 'banda', src: 'banda', x: 0, y: .5, alto: 1 }),
    T({ pieza: 'delantero', tipo: 'imagen', src: 'logo', x: .5, y: .34, ancho: .34 }),
    T({ pieza: 'espalda', tipo: 'imagen', src: 'wordmark', x: .5, y: .2, ancho: .66 })
  ] }
};
function aplicarPlantilla(k, silencioso) {
  const t = PLANTILLAS[k];
  E.capas = t.capas().map(c => Object.assign(c, { id: uid(), nombre: c.tipo === 'texto' ? c.texto : R[c.src] ? R[c.src].n : 'Arte' }));
  E.tela.color = t.tela; if (E.nombre === 'Diseño sin título' || silencioso) E.nombre = t.n;
  UI.sel = null; sincronizarControles(); pintarTela(); marcar('*'); pintarCapas(); historia();
  if (!silencioso) aviso('Plantilla aplicada', 'DESHACER', deshacer);
}
function pintarArte() {
  const g = $('rejilla-arte');
  const subidos = Object.keys(R).filter(k => k.startsWith('up-')).map(k => ({ k, n: R[k].n, tipo: 'imagen', ancho: .5 }));
  g.innerHTML = [...ARTE, ...subidos].map(a => `<button class="arte" data-k="${a.k}" title="${escapar(a.n)}"><img src="${R[a.k] ? R[a.k].img.src : ''}" alt=""><span>${escapar(a.n)}</span></button>`).join('') +
    `<button class="arte subir" id="subir"><svg class="i" style="width:22px;height:22px"><use href="#i-subir"/></svg><span>Subir arte</span></button>`;
  g.querySelectorAll('[data-k]').forEach(b => b.onclick = () => agregarArte([...ARTE, ...subidos].find(a => a.k === b.dataset.k)));
  $('subir').onclick = () => $('archivo').click();
  $('plantillas').innerHTML = Object.entries(PLANTILLAS).map(([k, t]) => `<button class="plantilla" data-t="${k}"><i style="background:${t.tela} url('${(R[k === 'gotico' ? 'logo' : k === 'damasco' ? 'damasco' : 'pechera'] || { img: { src: '' } }).img.src}') center/80% no-repeat"></i><span><b>${t.n}</b><small>${t.d}</small></span></button>`).join('');
  $('plantillas').querySelectorAll('button').forEach(b => b.onclick = () => {
    if (!E.capas.length) { aplicarPlantilla(b.dataset.t); return; }
    confirmar('Aplicar plantilla', 'Se reemplazan las capas actuales. Puedes deshacerlo.', () => aplicarPlantilla(b.dataset.t));
  });
}

/* ================= controles de tela y escena ================= */
function sincronizarControles() {
  $('nombre').value = E.nombre; $('prenda').value = $('prenda2').value = E.prenda; $('tejido').value = E.tela.tejido;
  if (E.tela.arrugas < .8) E.tela.arrugas = 1; // las mangas van cosidas: por debajo de 80 % se abriría la costura
  const a = Math.round(E.tela.arrugas * 100); $('arrugas').value = a; $('o-arrugas').textContent = a + '%'; $('arrugas').style.setProperty('--p', (a - 80) / .4 + '%');
  $('costuras').querySelectorAll('button').forEach(b => b.setAttribute('aria-pressed', (b.dataset.v === '1') === E.tela.costuras));
  pintarMuestras(); pintarEstado();
  const sc = E.escena;
  $('fondo').querySelectorAll('button').forEach(b => b.setAttribute('aria-pressed', b.dataset.v === sc.fondo));
  for (const [id, v, suf] of [['luz-dir', sc.luzDir, '°'], ['luz-int', Math.round(sc.luzInt * 100), '%'], ['luz-suave', Math.round((sc.suave ?? .6) * 100), '%'], ['foil', Math.round(sc.foil * 100), '%']]) {
    const i = $(id); i.value = v; $('o-' + id).textContent = v + suf; i.style.setProperty('--p', (v - i.min) / (i.max - i.min) * 100 + '%');
  }
  if (luzClave) aplicarSombreado(SOMBREADO);
}
function pintarMuestras() {
  const el = $('muestras');
  el.innerHTML = TELAS.map(([n, c]) => `<button class="muestra" style="background:${c}" data-c="${c}" title="${n}" aria-label="${n}" aria-pressed="${E.tela.color.toLowerCase() === c}"></button>`).join('') +
    `<label class="muestra libre" title="Otro color" aria-pressed="${!TELAS.some(t => t[1] === E.tela.color.toLowerCase())}"><input type="color" id="color-libre" value="${E.tela.color}" aria-label="Otro color"></label>`;
  el.querySelectorAll('[data-c]').forEach(b => b.onclick = () => { E.tela.color = b.dataset.c; pintarMuestras(); pintarTela(); marcar('*'); historia(); });
  $('color-libre').oninput = e => { E.tela.color = e.target.value; pintarTela(); marcar('*', false); };
  $('color-libre').onchange = () => { pintarMuestras(); marcar('*'); historia(); };
}
function pintarEstado() {
  const c = $('chip-estado'), txt = E.estado === 'EN_REVISION' ? 'EN REVISIÓN' : E.estado; c.textContent = txt; c.dataset.e = txt;
  const sc = $('coleccion');
  if (sc) { if (!E.coleccionId && opciones.colecciones.length) E.coleccionId = opciones.colecciones[0].id; sc.value = E.coleccionId || ''; }
}
$('nombre').oninput = e => { E.nombre = e.target.value.trim() || 'Diseño sin título'; clearTimeout(tAuto); tAuto = setTimeout(autoguardar, 600); };
function cambiarPrenda(v) { E.prenda = v; $('prenda').value = $('prenda2').value = v; construirPrenda(); ajustarMesa(UI.enfoque, false); encuadre(UI.cam || 'frente'); historia(); }
$('prenda').onchange = e => cambiarPrenda(e.target.value); $('prenda2').onchange = e => cambiarPrenda(e.target.value);
$('tejido').onchange = e => { E.tela.tejido = e.target.value; marcar('*'); historia(); };
let tArr = 0;
$('arrugas').oninput = e => { E.tela.arrugas = e.target.value / 100; $('o-arrugas').textContent = e.target.value + '%'; e.target.style.setProperty('--p', (e.target.value - 80) / .4 + '%'); if (USA_GLB) aplicarCaida(); else { clearTimeout(tArr); tArr = setTimeout(() => { construirPrenda(); }, 60); } };
$('arrugas').onchange = () => historia();
$('costuras').querySelectorAll('button').forEach(b => b.onclick = () => { E.tela.costuras = b.dataset.v === '1'; sincronizarControles(); marcar('*'); historia(); });
$('fondo').querySelectorAll('button').forEach(b => b.onclick = () => { E.escena.fondo = b.dataset.v; sincronizarControles(); aplicarSombreado(SOMBREADO); autoguardar(); });
for (const [id, campo, f, suf] of [['luz-dir', 'luzDir', v => v, '°'], ['luz-int', 'luzInt', v => v / 100, '%'], ['luz-suave', 'suave', v => v / 100, '%'], ['foil', 'foil', v => v / 100, '%']]) {
  $(id).oninput = e => { E.escena[campo] = f(+e.target.value); $('o-' + id).textContent = e.target.value + suf; e.target.style.setProperty('--p', (e.target.value - e.target.min) / (e.target.max - e.target.min) * 100 + '%'); aplicarLuz(); };
  $(id).onchange = autoguardar;
}
document.querySelectorAll('[data-cam]').forEach(b => b.onclick = () => encuadre(b.dataset.cam));
$('add-texto').onclick = agregarTexto;
function cambiarTab(t) {
  UI.tab = t; $('v-estudio').classList.remove('panel-cerrado'); document.querySelectorAll('[data-tab]').forEach(b => b.setAttribute('aria-selected', b.dataset.tab === t));
  document.querySelectorAll('[data-sec]').forEach(s => s.classList.toggle('activa', s.dataset.sec === t));
}
// el panel flotante se abre con el paso elegido; tocar el mismo paso otra vez lo cierra
const vistaEst = $('v-estudio');
function panelAbierto(si) { vistaEst.classList.toggle('panel-cerrado', !si); if (si) requestAnimationFrame(() => ajustarMesa(UI.enfoque, false)); }
document.querySelectorAll('[data-tab]').forEach(b => b.onclick = () => {
  const mismo = UI.tab === b.dataset.tab && !vistaEst.classList.contains('panel-cerrado');
  cambiarTab(b.dataset.tab); panelAbierto(!mismo);
});
$('cerrar-panel').onclick = () => panelAbierto(false);
$('acc-subir').onclick = () => $('archivo').click();
$('acc-texto').onclick = () => agregarTexto();
let pistaFuera = false; function ocultarPista() { if (pistaFuera) return; pistaFuera = true; $('pista').style.opacity = 0; }

/* ================= avisos y diálogos ================= */
let tAviso = 0;
function aviso(txt, btn, fn) {
  const a = $('aviso'), b = $('aviso-btn'); $('aviso-txt').textContent = txt;
  b.hidden = !btn; if (btn) { b.textContent = btn; b.onclick = () => { a.classList.remove('ver'); fn(); }; }
  a.classList.add('ver'); clearTimeout(tAviso); tAviso = setTimeout(() => a.classList.remove('ver'), btn ? 5000 : 2600);
}
function abrir(id) { const v = $(id); v.classList.add('abierto'); v._foco = document.activeElement; setTimeout(() => (v.querySelector('.oro,button') || v).focus(), 50); }
function cerrar(id) { const v = $(id); v.classList.remove('abierto'); if (v._foco) v._foco.focus(); }
document.querySelectorAll('.velo').forEach(v => { v.addEventListener('click', e => { if (e.target === v || e.target.closest('[data-cerrar]')) cerrar(v.id); }); v.addEventListener('keydown', e => { if (e.key === 'Escape') cerrar(v.id); }); });
function confirmar(titulo, txt, ok, etiqueta = 'Continuar') { $('t-conf').textContent = titulo; $('conf-txt').textContent = txt; $('conf-ok').textContent = etiqueta; $('conf-ok').onclick = () => { cerrar('velo-confirmar'); ok(); }; abrir('velo-confirmar'); }

/* ================= exportar ================= */
function dibujarFondo(x, W, H, fondo) {
  const rad = (stops, cy = .35) => { const g = x.createRadialGradient(W / 2, H * cy, 0, W / 2, H * cy, Math.max(W, H) * .9); stops.forEach(([s, c]) => g.addColorStop(s, c)); x.fillStyle = g; x.fillRect(0, 0, W, H); };
  if (fondo === 'negro') rad([[0, '#121212'], [.6, '#050505'], [1, '#000000']], .45);
  else if (fondo === 'papel') rad([[0, '#f4efe7'], [.6, '#ddd5c8'], [1, '#bfb5a6']]);
  else if (fondo === 'concreto') rad([[0, '#6c6a66'], [.6, '#3d3b39'], [1, '#232220']], .3);
  else if (fondo === 'ventana') {
    x.fillStyle = '#1b191a'; x.fillRect(0, 0, W, H); x.save(); x.filter = `blur(${Math.round(W / 90)}px)`; x.translate(W / 2, H / 2); x.rotate(-28 * PI / 180);
    x.fillStyle = '#2e2b2c'; const st = W / 14; for (let k = -W * 2; k < W * 2; k += st * 2.05) x.fillRect(k, -H * 2, st, H * 4); x.restore();
    const g = x.createRadialGradient(W * .55, H * .4, W * .2, W * .55, H * .4, W * .9); g.addColorStop(0, 'rgba(0,0,0,0)'); g.addColorStop(1, 'rgba(0,0,0,.55)'); x.fillStyle = g; x.fillRect(0, 0, W, H);
  } else rad([[0, '#2b2530'], [.55, '#141117'], [1, '#09080a']]);
}
function capturar(W, H, nombreCam) {
  const camPrev = camara.position.clone(), tPrev = ctrl.target.clone(), camNombre = UI.cam, vn = UI.vistaNombre, somb = SOMBREADO;
  procesarSucios(); aplicarSombreado('render');
  renderer.setPixelRatio(1); renderer.setSize(W, H, false); ajustarCamara(W, H);
  if (nombreCam) { const cam = camAnim; encuadre(nombreCam, false); camAnim = cam; }
  sinfin.rotation.y = Math.atan2(camara.position.x - ctrl.target.x, camara.position.z - ctrl.target.z);
  renderer.render(escena, camara);
  const c = document.createElement('canvas'); c.width = W; c.height = H; const x = c.getContext('2d');
  x.drawImage(renderer.domElement, 0, 0);
  renderer.setPixelRatio(Math.min(devicePixelRatio, 2)); redimensionarSinEncuadre();
  camara.position.copy(camPrev); ctrl.target.copy(tPrev); ctrl.update();
  UI.cam = camNombre; UI.vistaNombre = vn; document.querySelectorAll('[data-cam]').forEach(b => b.setAttribute('aria-pressed', b.dataset.cam === camNombre));
  aplicarSombreado(somb);
  return c;
}
function redimensionarSinEncuadre() { const w = visor.clientWidth, h = visor.clientHeight; if (!w || !h) return; renderer.setSize(w, h, false); ajustarCamara(w, h); }
function nombreArchivo(s) { return (E.nombre || 'diseno').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-zA-Z0-9 _-]/g, '').trim().replace(/\s+/g, '-').toLowerCase() || 'diseno'; }
let DESCARGAS = null;
(async () => { try { DESCARGAS = window.claude && window.claude.use ? await window.claude.use('downloads') : null; } catch (e) { DESCARGAS = null; } })();
async function descargar(blobOUrl, nombre) {
  if (DESCARGAS && typeof blobOUrl !== 'string') {
    try { await DESCARGAS.save({ filename: nombre, data: blobOUrl }); aviso('Archivo guardado: ' + nombre); return; }
    catch (e) {
      if (e && e.code === 'declined') return;
      if (e && e.code === 'rate_limited') { aviso('Ya hay una descarga esperando confirmación'); return; }
      if (e && e.code === 'host_unavailable') { aviso('Esta app no puede guardar archivos; ábrelo en el navegador o mantén presionada la imagen'); return; }
    }
  }
  const url = typeof blobOUrl === 'string' ? blobOUrl : URL.createObjectURL(blobOUrl);
  const a = document.createElement('a'); a.href = url; a.download = nombre; document.body.appendChild(a); a.click(); a.remove();
  if (typeof blobOUrl !== 'string') setTimeout(() => URL.revokeObjectURL(url), 4000);
}
function mostrarPrevia(canvas, nombre, nota) {
  $('previa').classList.add('si'); $('previa-img').src = canvas.toDataURL('image/png'); $('previa-txt').textContent = nota;
  $('previa-btns').innerHTML = '<button class="btn oro" id="bajar-previa">Descargar</button>';
  $('bajar-previa').onclick = () => canvas.toBlob(b => descargar(b, nombre), 'image/png');
}
function abrirExportar() { $('previa').classList.remove('si'); abrir('velo-exportar'); }
document.querySelectorAll('[data-abrir-exp]').forEach(b => b.onclick = abrirExportar);
document.querySelectorAll('[data-exp]').forEach(b => b.onclick = () => exportar(b.dataset.exp));
function exportar(tipo) {
  const base = nombreArchivo();
  if (tipo === 'glb') { cerrar('velo-exportar'); bajarGLB(); return; }
  if (tipo === 'mockup') {
    const w = Math.min(2400, visor.clientWidth * 2), h = Math.round(w * visor.clientHeight / visor.clientWidth);
    mostrarPrevia(capturar(w, h), `${base}-mockup.png`, `${w} × ${h} px`);
  }
  if (tipo === 'lamina') {
    const cw = 820, ch = 1000, pad = 40, cab = 120, c = document.createElement('canvas'); c.width = cw * 2 + pad * 3; c.height = ch * 2 + pad * 3 + cab;
    const x = c.getContext('2d'); x.fillStyle = '#0b0a0c'; x.fillRect(0, 0, c.width, c.height);
    const logo = R.wordmark && R.wordmark.img; if (logo) x.drawImage(logo, pad, 34, 300, 300 * logo.naturalHeight / logo.naturalWidth);
    x.fillStyle = '#f3eee7'; x.font = '600 34px Cinzel'; x.textAlign = 'right'; x.fillText(E.nombre, c.width - pad, 62);
    x.fillStyle = '#a69b8c'; x.font = '500 18px Archivo, sans-serif';
    x.fillText(`${$('prenda').selectedOptions[0].text} · tela ${(TELAS.find(t => t[1] === E.tela.color.toLowerCase()) || ['personalizada'])[0]} · ${$('tejido').selectedOptions[0].text} · ${new Date().toLocaleDateString('es-CO')}`, c.width - pad, 94);
    [['frente', 'FRENTE'], ['espalda', 'ESPALDA'], ['tres', '3/4'], ['manga', 'MANGA']].forEach(([cam, et], i) => {
      const im = capturar(cw, ch, cam), px = pad + (i % 2) * (cw + pad), py = cab + pad + Math.floor(i / 2) * (ch + pad);
      x.save(); x.beginPath(); x.roundRect ? x.roundRect(px, py, cw, ch, 18) : x.rect(px, py, cw, ch); x.clip(); x.drawImage(im, px, py); x.restore();
      x.fillStyle = 'rgba(11,10,12,.7)'; x.fillRect(px + 18, py + 18, 110, 34); x.fillStyle = '#e4cb93'; x.font = '700 15px Archivo, sans-serif'; x.textAlign = 'left'; x.fillText(et, px + 32, py + 41);
    });
    mostrarPrevia(c, `${base}-lamina.png`, `Lámina ${c.width} × ${c.height} px`);
  }
  if (tipo === 'piezas') {
    const ppcm = 150 / 2.54;
    const hojas = PIEZAS.filter(p => E.capas.some(c => c.pieza === p && c.visible)).map(p => {
      const d = DIM[p], W = Math.round(d.w * CM * ppcm), H = Math.round(d.h * CM * ppcm), c = document.createElement('canvas'); c.width = W; c.height = H;
      const x = c.getContext('2d'); for (const k of E.capas) if (k.pieza === p && k.visible) dibujarCapa(x, k, W, H);
      return { p, c, W, H };
    });
    if (!hojas.length) { aviso('No hay arte para exportar'); return; }
    const prev = document.createElement('canvas'); prev.width = 1200; prev.height = 220 + 260 * Math.ceil(hojas.length / 3);
    const x = prev.getContext('2d'); x.fillStyle = '#1a171c'; x.fillRect(0, 0, prev.width, prev.height);
    hojas.forEach((h, i) => { const bw = 360, bh = 230, px = 30 + (i % 3) * 390, py = 30 + Math.floor(i / 3) * 260; const k = Math.min(bw / h.W, (bh - 30) / h.H);
      x.fillStyle = '#2a252d'; x.fillRect(px, py, bw, bh); x.drawImage(h.c, px + (bw - h.W * k) / 2, py + 4, h.W * k, h.H * k);
      x.fillStyle = '#e4cb93'; x.font = '600 14px Archivo, sans-serif'; x.fillText(`${NOMBRE[h.p]} · ${Math.round(DIM[h.p].w * CM)}×${Math.round(DIM[h.p].h * CM)} cm`, px + 8, py + bh - 10); });
    $('previa').classList.add('si'); $('previa-img').src = prev.toDataURL('image/png'); $('previa-txt').textContent = `${hojas.length} archivos PNG a 150 ppp`;
    $('previa-btns').innerHTML = hojas.map(h => `<button class="btn" data-pz="${h.p}">${NOMBRE[h.p]}</button>`).join('');
    $('previa-btns').querySelectorAll('[data-pz]').forEach(b => b.onclick = () => { const h = hojas.find(k => k.p === b.dataset.pz); h.c.toBlob(bl => descargar(bl, `${base}-${h.p}-${Math.round(DIM[h.p].w * CM)}x${Math.round(DIM[h.p].h * CM)}cm-150ppp.png`), 'image/png'); });
  }
  if (tipo === 'ficha') {
    const ficha = { version: 1, generado: new Date().toISOString(), diseno: { id: E.id, nombre: E.nombre, estado: E.estado, prenda: E.prenda },
      tela: E.tela, piezas: PIEZAS.map(p => ({ pieza: p, ancho_cm: Math.round(DIM[p].w * CM), alto_cm: Math.round(DIM[p].h * CM),
        capas: E.capas.filter(c => c.pieza === p).map(c => ({ nombre: c.nombre, tipo: c.tipo, recurso: c.src || null, texto: c.texto || null, fuente: c.fuente || null,
          centro_cm: { x: +(c.x * DIM[p].w * CM).toFixed(1), y: +(c.y * DIM[p].h * CM).toFixed(1) }, ancho_cm: c.tipo === 'banda' ? null : +(c.ancho * DIM[p].w * CM).toFixed(1),
          alto_cm: c.tipo === 'banda' ? +(c.alto * DIM[p].h * CM).toFixed(1) : null, rotacion: c.rot, acabado: c.acabado, tinte: c.tinte || null, color: c.color || null, opacidad: c.opacidad, visible: c.visible })) })) };
    const txt = JSON.stringify(ficha, null, 2);
    descargar(new Blob([txt], { type: 'application/json' }), `${base}-ficha.json`);
    $('previa').classList.add('si'); $('previa-img').removeAttribute('src'); $('previa-img').style.display = 'none';
    $('previa-txt').textContent = `Ficha descargada · ${E.capas.length} capas en ${new Set(E.capas.map(c => c.pieza)).size} piezas`; $('previa-btns').innerHTML = '';
    setTimeout(() => { $('previa-img').style.display = ''; }, 0);
    return;
  }
}

/* ================= guardar en el servidor (Parte 5) ================= */
function miniatura() { return capturar(360, 450, 'tres').toDataURL('image/jpeg', .82); }
let guardando = false;
async function guardarDiseno(silencioso) {
  if (guardando) return false;
  guardando = true; const btn = $('btn-guardar'); btn.disabled = true; aviso('Guardando…');
  try {
    // el arte subido viaja al servidor; en el diseño queda solo su dirección
    for (const [k, src] of Object.entries(E.subidos || {})) {
      if (typeof src === 'string' && src.startsWith('data:')) E.subidos[k] = await opciones.subirImagen(src);
    }
    const mini = await opciones.subirImagen(miniatura());
    const r = await opciones.guardar(serializar(), mini);
    E.idServidor = r.id; E.estado = r.estado; pintarEstado(); autoguardar();
    if (!silencioso) aviso('Diseño guardado');
    return true;
  } catch (er) {
    aviso(er && er.message ? er.message : 'No se pudo guardar el diseño');
    return false;
  } finally { guardando = false; btn.disabled = false; }
}
$('btn-guardar').onclick = () => guardarDiseno();
$('coleccion').innerHTML = opciones.colecciones.map(c => `<option value="${c.id}">${escapar(c.nombre)}</option>`).join('');
$('coleccion').onchange = e => { E.coleccionId = +e.target.value; autoguardar(); };
/* Un diseño guardado viene del servidor: antes de pintarlo en el HTML del estudio se dejan solo
   valores con forma conocida (defensa en profundidad contra XSS almacenado, MITRE T1059.007). */
function limpiarDiseno(e) {
  const base = nuevoEstado();
  const id = v => String(v ?? '').replace(/[^\w-]/g, '').slice(0, 60);
  if (!PRENDAS[e.prenda]) e.prenda = base.prenda;
  if (!e.tela || typeof e.tela !== 'object') e.tela = base.tela;
  if (!/^#[0-9a-f]{6}$/i.test(String(e.tela.color || ''))) e.tela.color = base.tela.color;
  e.capas = (Array.isArray(e.capas) ? e.capas : []).map(c => ({ ...c, id: id(c.id), src: c.src == null ? c.src : id(c.src), pieza: id(c.pieza) }));
  e.subidos = Object.fromEntries(Object.entries(e.subidos || {}).filter(([, du]) => typeof du === 'string' && (/^data:image\/(png|jpeg|webp|gif);base64,[\w+/=]+$/.test(du) || /^\/api\/files\/[\w./-]+$/.test(du))).map(([k, du]) => [id(k), du]));
  return e;
}
function cargarDiseno(d) {
  E = Object.assign(nuevoEstado(), JSON.parse(JSON.stringify(d))); delete E.miniatura; delete E.actualizado;
  limpiarDiseno(E);
  return Promise.all(Object.entries(E.subidos || {}).filter(([k]) => !R[k]).map(([k, du]) => cargarImg(du).then(img => { R[k] = { img, n: 'Mi arte' }; }).catch(() => {}))).then(() => {
    E.capas = E.capas.filter(c => c.tipo === 'texto' || R[c.src]);
    UI.sel = null; sincronizarControles(); construirPrenda(); ajustarMesa(null, false); pintarCapas(); pintarArte();
    pila = []; idxPila = -1; historia();
  });
}
const FECHA = new Intl.DateTimeFormat('es-CO', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });

/* ================= navegación ================= */
function irA(v) {
  if (v !== 'estudio') { opciones.navegar(v === 'biblioteca' ? '/admin/disenos' : '/admin/produccion'); return; }
  document.querySelectorAll('.vista').forEach(s => s.classList.toggle('activa', s.id === 'v-' + v));
  document.querySelectorAll('.nav-movil [data-vista]').forEach(b => b.dataset.vista === v ? b.setAttribute('aria-current', 'page') : b.removeAttribute('aria-current'));
  document.querySelectorAll('.espacio').forEach(b => (v === 'estudio' ? b.dataset.ws === $('v-estudio').dataset.ws : b.dataset.vista === v) ? b.setAttribute('aria-current', 'page') : b.removeAttribute('aria-current'));
  if (v === 'estudio') { redimensionar(); ajustarMesa(UI.enfoque, false); }
}
document.querySelectorAll('.nav-movil [data-vista], .espacio[data-vista]').forEach(b => b.onclick = () => irA(b.dataset.vista));
function espacio(ws) {
  $('v-estudio').dataset.ws = ws; irA('estudio');
  if (ws === 'render') { aplicarSombreado('render'); } else if (SOMBREADO === 'render' && E.escena.sombreado !== 'render') aplicarSombreado('material');
  requestAnimationFrame(() => { redimensionarSinEncuadre(); ajustarMesa(UI.enfoque, false); });
}
document.querySelectorAll('.espacio[data-ws]').forEach(b => b.onclick = () => espacio(b.dataset.ws));
function ajustarBotonesTope() {}
// menús tipo Blender
let menuAbierto = null;
function cerrarMenu() { if (!menuAbierto) return; menuAbierto.m.classList.remove('abierto'); menuAbierto.b.setAttribute('aria-expanded', false); menuAbierto = null; }
document.querySelectorAll('[data-menu]').forEach(b => {
  const abrirM = () => { const m = $(b.dataset.menu), r = b.getBoundingClientRect(); cerrarMenu(); m.style.left = Math.min(r.left, innerWidth - 240) + 'px'; m.style.top = r.bottom + 2 + 'px'; m.classList.add('abierto'); b.setAttribute('aria-expanded', true); menuAbierto = { m, b }; const f = m.querySelector('button'); f && f.focus({ preventScroll: true }); };
  b.onclick = e => { e.stopPropagation(); if (menuAbierto && menuAbierto.b === b) cerrarMenu(); else abrirM(); };
  b.onmouseenter = () => { if (menuAbierto && menuAbierto.b !== b && b.classList.contains('menu-btn')) abrirM(); };
});
enVentana('pointerdown', e => { if (menuAbierto && !e.target.closest('.menu') && !e.target.closest('[data-menu]')) cerrarMenu(); });
document.querySelectorAll('.menu').forEach(m => m.addEventListener('keydown', e => {
  const bs = [...m.querySelectorAll('button')], i = bs.indexOf(document.activeElement);
  if (e.key === 'ArrowDown') { e.preventDefault(); bs[(i + 1) % bs.length].focus(); } else if (e.key === 'ArrowUp') { e.preventDefault(); bs[(i - 1 + bs.length) % bs.length].focus(); } else if (e.key === 'Escape') { const b = menuAbierto && menuAbierto.b; cerrarMenu(); b && b.focus(); }
}));
document.querySelectorAll('.menu [data-acc]').forEach(b => b.onclick = () => { cerrarMenu(); accionMenu(b.dataset.acc); });
function accionMenu(a) {
  const c = capaSel();
  if (a === 'nuevo') confirmar('Nuevo diseño', 'Se abre un diseño vacío. El actual queda en Diseños si lo guardaste.', () => cargarDiseno(nuevoEstado()).then(() => { irA('estudio'); aplicarPlantilla('barroco', true); opciones.alNuevo && opciones.alNuevo(); }), 'Crear');
  else if (a === 'panel') opciones.navegar('/admin');
  else if (a === 'guardar') guardarDiseno();
  else if (a === 'subir') $('archivo').click();
  else if (a === 'glb') bajarGLB();
  else if (a === 'exportar') abrirExportar();
  else if (a === 'biblioteca') irA('biblioteca');
  else if (a === 'produccion') irA('produccion');
  else if (a === 'deshacer') deshacer();
  else if (a === 'rehacer') rehacer();
  else if (['duplicar', 'borrar', 'centrar'].includes(a)) { if (c) accionCapa(c, a); else aviso('Primero selecciona una capa'); }
  else if (a === 'texto') agregarTexto();
  else if (a.startsWith('add:')) agregarArte(ARTE.find(x => x.k === a.slice(4)));
  else if (a === 'render') renderFinal();
  else if (a === 'lamina') { abrirExportar(); exportar('lamina'); }
  else if (a === 'vista-render') aplicarSombreado(SOMBREADO === 'render' ? 'material' : 'render');
  else if (a === 'giro') alternarGiro();
  else if (a.startsWith('ws:')) espacio(a.slice(3));
}

/* ================= arranque ================= */
(async function () {
  const guardado = opciones.diseno || (opciones.nuevo ? null : leerLS('oc-admin-actual', null));
  const prendaIni = guardado && PRENDAS[guardado.prenda] ? guardado.prenda : 'oversize';
  const glbIni = new Promise(r => { const espera = () => (window.THREE && THREE.GLTFLoader ? cargarGLB(prendaIni).then(r, r) : setTimeout(espera, 50)); espera(); });
  await cargarTodo();
  iniciar3D(); iniciarToque3D();
  if (guardado && guardado.capas) {
    E = Object.assign(nuevoEstado(), guardado);
    await Promise.all(Object.entries(E.subidos || {}).map(([k, du]) => cargarImg(du).then(img => { R[k] = { img, n: 'Mi arte' }; }).catch(() => {})));
    E.capas = E.capas.filter(c => c.tipo === 'texto' || R[c.src]);
  }
  // la prenda simulada se espera hasta 8 s; si tarda más se muestra la básica y cambia sola al llegar
  await Promise.race([glbIni, new Promise(r => setTimeout(r, 8000))]);
  sincronizarControles(); construirPrenda(); redimensionar(); encuadre('frente', false);
  if (E.escena.sombreado) aplicarSombreado(E.escena.sombreado);
  if (!guardado) aplicarPlantilla('barroco', true);
  pintarArte(); pintarChips(); pintarCapas(); ajustarMesa(null, false); historia();
  requestAnimationFrame(bucle);
  setTimeout(() => visor.classList.add('listo'), 150);
  setTimeout(() => Object.keys(PRENDAS).forEach(k => cargarGLB(k).catch(() => {})), 4000);
})();

document.querySelectorAll('[data-panel]').forEach(a => a.addEventListener('click', e => { e.preventDefault(); opciones.navegar('/admin'); }));

return () => {
  _vivo = false;
  _limpieza.forEach(f => { try { f(); } catch (e) { /* nada */ } });
  try { if (typeof renderer !== 'undefined' && renderer) { renderer.dispose(); renderer.forceContextLoss(); } } catch (e) { /* nada */ }
};
}
