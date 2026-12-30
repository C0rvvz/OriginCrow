/* Motor de la tienda: el prototipo aprobado, ahora con datos y acciones reales.
 * Lo monta el componente React <Tienda/> y devuelve una función que limpia todo al salir.
 * Generado desde el prototipo; los cambios de lógica están marcados en portar.py. */
export function iniciarTienda(opciones) {
const _limpieza = [];
const enDoc = (t, f, o) => { document.addEventListener(t, f, o); _limpieza.push(() => document.removeEventListener(t, f, o)); };
const enVentana = (t, f, o) => { window.addEventListener(t, f, o); _limpieza.push(() => window.removeEventListener(t, f, o)); };
const cadaTanto = (f, ms) => { const id = window.setInterval(f, ms); _limpieza.push(() => window.clearInterval(id)); return id; };
{
/* ---------------- Datos de muestra (en el proyecto vienen del API: /api/products y disponibilidad) ---------------- */
// cuando cambian las fotos se sube esta versión, así el navegador no muestra las viejas guardadas
const V_IMG = '20261229g';
const IMG = n => (n.startsWith('/') || n.startsWith('data:') || /^https?:\/\//.test(n) ? n : `/img/${n}.webp?v=${V_IMG}`);
const F = n => ['n/' + n + '-frente', 'n/' + n + '-espalda'];
const T = { S: 3, M: 5, L: 4, XL: 2 };
const PRODUCTOS = opciones.productos;
function pintarFranja() {
  const pista = $('franjaPista'); if (!pista) return;
  const desc = Math.max(0, ...PRODUCTOS.filter(p => p.antes).map(p => Math.round((1 - p.precio / p.antes) * 100)));
  const msgs = [
    '<a href="#drop"><b>Nuevo drop</b>Racing Division</a>',
    desc ? `<a href="#tienda" data-filtro="Descuentos"><b>Hasta ${desc}% OFF</b>Ref. seleccionadas</a>` : '',
    '<a href="/terminos#envios"><b>Envío gratis</b>En compras desde $250.000</a>',
    '<span><b>Prenda única</b>Cada una numerada con su QR</span>',
    '<a href="/terminos#cambios"><b>Cambios</b>Hasta 30 días</a>'
  ].filter(Boolean).join('');
  const grupo = `<div class="franja-grupo">${msgs}${msgs}</div>`;
  pista.innerHTML = grupo + grupo.replace('class="franja-grupo"', 'class="franja-grupo" aria-hidden="true"').replace(/<a /g, '<a tabindex="-1" ');
  pista.style.setProperty('--dur', Math.round(pista.scrollWidth / 2 / 45) + 's');
}
const NUEVO = soloExistentes(['racing','hoodie-azul','japon','duelo','kawaii','buzo-japon','gorra-gotica','bucket-parche']);
const VENDIDOS = soloExistentes(['kawaii','duelo','racing','gorra-parche','hoodie-azul','japon','luna','buzo-japon','tormenta','bucket-lavado','sport','hoodie-rojo','arte','bucket-parche','camisa','gorra-gotica','camisilla','body','gorra-cuervo','bucket-cuervo','gorra-pana','bucket-cuervito','bucket-pana','bucket-vino','bucket-plumas','bucket-beige','bucket-gamuza','bucket-ripstop','bucket-cuervito-rojo']);
const PERCHERO = soloExistentes(['hoodie-rojo','luna','tormenta','sport','arte','camisa','camisilla','body']);
const CATS = [['Camisetas','n/duelo-espalda'],['Buzos','n/hoodie-azul-espalda'],['Chaquetas','n/racing-frente'],['Headwear','n/gorra-hueso'],['Descuentos','n/luna-frente']];
const $ = id => document.getElementById(id);
pintarFranja();
const porId = id => PRODUCTOS.find(p => p.id === id);
function soloExistentes(ids) { return ids.filter(id => PRODUCTOS.some(p => p.id === id)); }
const pesos = n => '$' + n.toLocaleString('es-CO');
const precioHtml = p => p.antes ? `<s>${pesos(p.antes)}</s><span class="rebaja">${pesos(p.precio)}</span>` : pesos(p.precio);
const edicionTxt = p => p.edicion ? `Edición de ${p.edicion[0]} · quedan ${p.edicion[1]}` : '';
const colorDe = {};                       // color elegido por producto (índice)
const fotoColor = p => p.colores ? p.colores[colorDe[p.id] || 0][3] : p.fotos[0];
const nombreColor = p => p.colores ? p.colores[colorDe[p.id] || 0][2] : '';
const atrasColor = p => p.colores ? p.colores[colorDe[p.id] || 0][4] : p.fotos[1];

/* ---------------- Barra de carga superior ---------------- */
const barra = $('carga'); let tareas = 0, hechas = 0;
const avanzar = () => { const p = tareas ? Math.min(100, Math.round((hechas / tareas) * 100)) : 100; barra.style.width = Math.max(8, p) + '%'; barra.setAttribute('aria-valuenow', p); if (p >= 100) setTimeout(() => barra.classList.add('lista'), 250); };
const tarea = () => { tareas++; barra.classList.remove('lista'); avanzar(); let fin = false; return () => { if (!fin) { fin = true; hechas++; avanzar(); } }; };

/* ---------------- Imágenes con brillo mientras cargan y reintento si fallan ---------------- */
function imagen(src, alt, clase = '') {
  return `<img class="${clase}" src="${IMG(src)}" alt="${alt}" loading="lazy" decoding="async" data-src="${IMG(src)}">`;
}
function vigilarImagenes(raiz) {
  raiz.querySelectorAll('img:not([data-vista])').forEach(img => {
    img.dataset.vista = '1';
    const lista = () => img.classList.add('cargada');
    if (img.complete && img.naturalWidth) return lista();
    const visible = img.getBoundingClientRect().top < innerHeight * 1.1 && !img.closest('[aria-hidden=true]');
    const fin = visible ? tarea() : () => {};
    img.addEventListener('load', () => { lista(); fin(); });
    img.addEventListener('error', () => {
      if (!img.dataset.reintento) { img.dataset.reintento = '1'; setTimeout(() => { img.src = img.dataset.src + '?r=1'; }, 600); }
      else fin();
    });
  });
}

/* ---------------- Tarjetas y esqueletos ---------------- */
const esqueleto = () => `<div class="tarjeta esq" aria-hidden="true"><div class="foto"></div><div class="linea"></div><div class="linea corta"></div></div>`;
function tarjeta(p) {
  const col = p.colores ? `<div class="colores" role="group" aria-label="Colores">${p.colores.map((c, i) => `<button data-color="${p.id}|${i}" aria-pressed="${(colorDe[p.id] || 0) === i}" aria-label="${c[2]}" title="${c[2]}"><i style="background:${c[1]}"></i></button>`).join('')}</div><div class="color-nombre">${nombreColor(p)}</div>` : '';
  const caras = !atrasColor(p) ? '' : `<div class="caras-mini"><button aria-label="Ver frente" aria-pressed="true" data-cara="0"></button><button aria-label="Ver espalda" aria-pressed="false" data-cara="1"></button></div>`;
  return `<article class="tarjeta" data-id="${p.id}">
    <div class="foto${atrasColor(p) ? ' con-atras' : ''}" data-vista-rapida="${p.id}" role="button" tabindex="0" aria-label="Ver ${p.nombre}">
      ${p.sello ? `<span class="sello ${p.selloClase || ''}">${p.sello}</span>` : ''}
      ${imagen(fotoColor(p), p.nombre, 'frente')}${atrasColor(p) ? imagen(atrasColor(p), p.nombre + ', espalda', 'atras') : ''}
      ${caras}
      ${atrasColor(p) ? `<button class="ver-lado izq" data-cara="0" aria-label="Ver el frente"><svg class="chev" viewBox="0 0 24 24" aria-hidden="true"><path d="m15 5-7 7 7 7"/></svg></button><button class="ver-lado der" data-cara="1" aria-label="Ver la espalda"><svg class="chev" viewBox="0 0 24 24" aria-hidden="true"><path d="m9 5 7 7-7 7"/></svg></button>` : ''}
      <div class="rapidas" role="group" aria-label="Elegir talla de ${p.nombre}"><b>Talla</b><div>${Object.entries(p.tallas).map(([t, n]) => `<button data-rapida="${p.id}|${t}" ${n ? '' : 'disabled'} aria-label="Agregar talla ${t}${n ? '' : ', agotada'}">${t}</button>`).join('')}</div></div>
    </div>
    <h3 class="nombre">${p.nombre}</h3>
    <div class="precio-fila"><div class="precio">${precioHtml(p)}${p.antes ? `<em class="pct">-${Math.round((1 - p.precio / p.antes) * 100)}%</em>` : ''}</div><button class="ojo" data-ojo="${p.id}" aria-label="Vista rápida de ${p.nombre}" title="Vista rápida"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z"/><circle cx="12" cy="12" r="3.2"/></svg></button></div>${p.edicion ? `<div class="edicion">${edicionTxt(p)}</div>` : ''}${col}
  </article>`;
}
function cargarProductos(ids, destino, n) {
  const el = $(destino); el.innerHTML = Array.from({ length: n }, esqueleto).join('');
  const fin = tarea();
  return new Promise(r => setTimeout(() => { el.innerHTML = ids.map(id => tarjeta(porId(id))).join(''); vigilarImagenes(el); fin(); r(); }, 600 + Math.random() * 300));
}
// cambiar de color en cualquier tarjeta actualiza su foto y su nombre de color
function elegirColor(id, i) {
  colorDe[id] = i; const p = porId(id);
  document.querySelectorAll(`.tarjeta[data-id="${id}"]`).forEach(t => {
    const img = t.querySelector('img.frente'); img.src = img.dataset.src = IMG(fotoColor(p));
    const at = t.querySelector('img.atras'); if (at && atrasColor(p)) at.src = at.dataset.src = IMG(atrasColor(p));
    t.querySelectorAll('[data-color]').forEach(b => b.setAttribute('aria-pressed', b.dataset.color === `${id}|${i}`));
    t.querySelector('.color-nombre').textContent = nombreColor(p);
  });
}

/* ---------------- Portada: diapositivas ---------------- */
const diapos = $('diapos'), nDiapos = diapos.children.length; let actual = 0, auto;
$('puntitos').innerHTML = Array.from({ length: nDiapos }, (_, i) => `<button aria-label="Ir a la diapositiva ${i + 1}" aria-current="${i === 0}" data-ir="${i}"></button>`).join('');
const irA = i => { actual = (i + nDiapos) % nDiapos; diapos.scrollTo({ left: actual * diapos.clientWidth }); };
diapos.addEventListener('scroll', () => {
  const i = Math.round(diapos.scrollLeft / diapos.clientWidth);
  if (i !== actual) actual = i;
  $('puntitos').querySelectorAll('button').forEach((b, k) => b.setAttribute('aria-current', k === i));
}, { passive: true });
const reiniciarAuto = () => { clearInterval(auto); if (!matchMedia('(prefers-reduced-motion: reduce)').matches) auto = cadaTanto(() => irA(actual + 1), 6500); };
document.querySelector('.portada').addEventListener('click', e => {
  const d = e.target.closest('[data-diapo]'), p = e.target.closest('[data-ir]');
  if (d) { irA(actual + +d.dataset.diapo); reiniciarAuto(); }
  if (p) { irA(+p.dataset.ir); reiniciarAuto(); }
});
document.querySelector('.portada').addEventListener('pointerenter', () => clearInterval(auto));
document.querySelector('.portada').addEventListener('pointerleave', reiniciarAuto);
document.querySelector('.portada').addEventListener('focusin', () => clearInterval(auto));
reiniciarAuto();
/* ---------------- Categorías destacadas ---------------- */
const cuantos = c => PRODUCTOS.filter(p => c === 'Descuentos' ? p.antes : p.cat === c).length;

/* ---------------- La tienda con filtros ---------------- */
/* ---------------- Menú grande de la cabecera ---------------- */
const MEGA_FOTOS = {
  Camisetas: [['n/look-arte', 'Art Department', 'La más vendida', 'arte'], ['n/look-japon', 'Jersey Japón', 'Quedan pocas', 'japon'], ['n/look-body', 'Body manga larga', 'Nuevo', 'body']],
  Buzos: [['n/campana-buzos', 'Hoodie gótico', 'Bordado en la espalda', 'hoodie-azul'], ['n/look-rojo', 'Hoodie Metal', 'Felpa pesada', 'hoodie-rojo'], ['n/look-azul', 'Total looks', 'Arma el look completo', '#looks']],
  Chaquetas: [['n/look-racing', 'Racing Division', 'Edición de 50', 'racing'], ['n/campana-escalas', 'El drop completo', 'Chaquetas, hoodies y jerseys', 'col:Racing Division'], ['n/look-azul', 'Total looks', 'Arma el look completo', '#looks']],
  Headwear: [['n/gorras-grupo', 'Gorras', '4 gorras, cada una única', 'gorra-parche'], ['n/look-japon', 'Buckets', '11 buckets distintos', 'bucket-lavado'], ['n/look-body', 'La vitrina', 'Todo el headwear', '#vitrina']] };
const COLECCIONES = {
  'Racing Division': { foto: 'n/look-racing', ids: ['racing', 'hoodie-rojo', 'japon', 'sport', 'gorra-parche'] },
  'Asia Look': { foto: 'n/look-japon', ids: ['japon', 'buzo-japon', 'duelo', 'bucket-pana'] },
  'Gótica': { foto: 'n/campana-buzos', ids: ['hoodie-azul', 'luna', 'camisilla', 'body', 'gorra-gotica', 'bucket-vino'] },
  'Origen': { foto: 'n/campana-banco', ids: ['arte', 'tormenta', 'kawaii', 'camisa', 'duelo'] }
};
const destinoMega = (d, c) => d.startsWith('#') ? `href="${d}"` : d.startsWith('col:') ? `href="#tienda" data-filtro="${d}"` : PRODUCTOS.some(p => p.id === d) ? `href="#tienda" data-vista-rapida="${d}"` : `href="#tienda" data-filtro="${c}"`;
document.querySelectorAll('.con-menu').forEach(li => {
  const c = li.dataset.mega, ps = PRODUCTOS.filter(p => p.cat === c);
  if (c === 'Colecciones') {
    const ns = Object.keys(COLECCIONES);
    li.querySelector('.mega').innerHTML = `<div class="wrap"><div><p class="etq-mega">Colecciones</p><ul class="grande">${ns.map((n, i) => `<li style="--i:${i}"><a href="#tienda" data-filtro="col:${n}" data-foco="${i}">${n}</a></li>`).join('')}<li class="chico" style="--i:${ns.length}"><a href="#tienda" data-filtro="Todo">Ver toda la tienda</a></li></ul></div>${ns.slice(0, 3).map((n, i) => `<a class="foto-mega" href="#tienda" data-filtro="col:${n}" data-foco="${i}"><img src="${IMG(COLECCIONES[n].foto)}" alt="" loading="lazy"><span><small>${COLECCIONES[n].ids.length} piezas</small>${n}</span></a>`).join('')}</div>`;
  } else li.querySelector('.mega').innerHTML = `<div class="wrap"><div><p class="etq-mega">${c}</p><ul>${ps.map((p, i) => `<li style="--i:${i}"><a href="#tienda" data-vista-rapida="${p.id}">${p.nombre}</a></li>`).join('')}<li class="todo" style="--i:${ps.length}"><a href="#tienda" data-filtro="${c}">Ver todo en ${c}</a></li></ul></div>${MEGA_FOTOS[c].map(([f, t, sub, d]) => `<a class="foto-mega" ${destinoMega(d, c)}><img src="${IMG(f)}" alt=""><span><small>${sub}</small>${t}</span></a>`).join('')}</div>`;
  // al pasar por un nombre de colección, su foto queda al frente y las demás se apagan
  const w = li.querySelector('.mega .wrap');
  w.addEventListener('pointerover', e => { const a = e.target.closest('[data-foco]'); w.classList.toggle('apunta', !!a); w.querySelectorAll('.foto-mega').forEach(f => f.classList.toggle('foco', !!a && f.dataset.foco === a.dataset.foco)); });
  w.addEventListener('pointerleave', () => w.classList.remove('apunta'));
  li.addEventListener('click', e => { if (e.target.closest('.mega a')) { li.classList.add('cerrando'); document.activeElement.blur(); } });
  li.addEventListener('mouseleave', () => li.classList.remove('cerrando'));
});
const FILTROS = ['Todo', 'Camisetas', 'Buzos', 'Chaquetas', 'Headwear', 'Descuentos'];
let filtro = 'Todo';
$('chips').innerHTML = FILTROS.map(f => `<button aria-pressed="${f === 'Todo'}" data-chip="${f}">${f}</button>`).join('');
function pintarTienda() {
  const col = filtro.startsWith('col:') ? COLECCIONES[filtro.slice(4)] : null;
  const base = [...VENDIDOS, ...PRODUCTOS.map(p => p.id).filter(id => !VENDIDOS.includes(id))].map(porId);
  let lista = col ? col.ids.map(porId).filter(Boolean) : base.filter(p => filtro === 'Todo' || (filtro === 'Descuentos' ? p.antes : p.cat === filtro));
  const ord = ordenTienda;
  if (ord === 'menor') lista = [...lista].sort((a, b) => a.precio - b.precio); else if (ord === 'mayor') lista = [...lista].sort((a, b) => b.precio - a.precio); else if (ord === 'nuevo') lista = [...lista].sort((a, b) => NUEVO.includes(b.id) - NUEVO.includes(a.id));
  $('rejilla').innerHTML = lista.length ? lista.map(tarjeta).join('') : '<p class="sin-res">Pronto habrá más prendas en esta categoría.</p>';
  $('t-tienda').textContent = filtro === 'Todo' ? 'Toda la tienda' : col ? 'Colección ' + filtro.slice(4) : filtro;
  const colores = lista.reduce((a, p) => a + (p.colores ? p.colores.length : 1), 0);
  $('tiendaCuenta').textContent = `${lista.length} ${lista.length === 1 ? 'producto' : 'productos'}${colores > lista.length ? ` · ${colores} con todos los colores` : ''}`;
  $('chips').querySelectorAll('button').forEach(b => b.setAttribute('aria-pressed', b.dataset.chip === filtro));
  vigilarImagenes($('rejilla'));
}
function filtrar(f) { filtro = f; pintarTienda(); }
$('chips').addEventListener('click', e => { const b = e.target.closest('[data-chip]'); if (b) filtrar(b.dataset.chip); });
let ordenTienda = 'vendidos';
function moverLuz() { const a = $('orden').querySelector('[aria-checked=true]'), l = $('orden').querySelector('.seg-luz'); l.style.width = a.offsetWidth + 'px'; l.style.transform = `translateX(${a.offsetLeft - 4}px)`; }
$('orden').addEventListener('click', e => { const b = e.target.closest('[data-orden]'); if (!b) return; ordenTienda = b.dataset.orden; $('orden').querySelectorAll('[data-orden]').forEach(x => x.setAttribute('aria-checked', x === b)); moverLuz(); pintarTienda(); b.scrollIntoView({ block: 'nearest', inline: 'center', behavior: 'smooth' }); });
enVentana('resize', moverLuz); requestAnimationFrame(moverLuz); document.fonts && document.fonts.ready.then(moverLuz);

/* ---------------- Capas (menú, buscador, carrito, hoja) ---------------- */
const velo = $('velo'); let capa = null;
function abrir(id) { cerrar(); capa = $(id); capa.classList.add('abierto'); capa.setAttribute('aria-hidden', 'false'); velo.classList.add('abierto'); document.body.style.overflow = 'hidden'; const f = capa.querySelector('input,button'); f && setTimeout(() => f.focus(), 280); }
function cerrar() { if (!capa) return; capa.classList.remove('abierto'); capa.setAttribute('aria-hidden', 'true'); velo.classList.remove('abierto'); document.body.style.overflow = ''; capa = null; }
velo.addEventListener('click', cerrar);
enDoc('keydown', e => {
  if (e.key === 'Escape') { if (!$('escenario').hidden && !capa) cerrarEscenario(); cerrar(); cerrarVideo(); }
  if ((e.key === 'Enter' || e.key === ' ') && e.target.matches('.foto[data-vista-rapida]')) { e.preventDefault(); e.target.click(); }
});
$('abrirMenu').onclick = () => abrir('menu');
(() => {
  const M = [['Camisetas', 'sola/duelo-frente'], ['Buzos', 'sola/hoodie-rojo-frente'], ['Chaquetas', 'sola/racing-frente'], ['Headwear', 'sola/gorra-verde'], ['Descuentos', 'sola/luna-frente']];
  $('mLista').innerHTML = M.map(([c, f], i) => `<li style="--i:${i + 2}"><a href="#tienda" data-filtro="${c}" data-cerrar class="${c === 'Descuentos' ? 'rojo' : ''}"><b>${c}</b><sup>${cuantos(c)}</sup><img src="${IMG(f)}" alt=""></a></li>`).join('');
  const m = $('menu'); let i = 0; m.querySelectorAll('.m-entra').forEach(el => { el.style.setProperty('--i', i < 2 ? i : i + 5); i++; });
  m.addEventListener('click', e => {
    if (e.target.closest('[data-mbuscar]')) { abrir('buscador'); setTimeout(() => $('q').focus(), 300); }
    if (e.target.closest('[data-mchat]')) { e.preventDefault(); cerrar(); setTimeout(() => $('chatBtn').click(), 250); }
  });
  // desliza el menú hacia la izquierda para cerrarlo
  let x0 = null, y0 = 0, dx = 0, hor = null;
  m.addEventListener('touchstart', e => { if (e.target.closest('.m-cols')) return; x0 = e.touches[0].clientX; y0 = e.touches[0].clientY; dx = 0; hor = null; }, { passive: true });
  m.addEventListener('touchmove', e => {
    if (x0 == null) return; const t = e.touches[0]; dx = Math.min(0, t.clientX - x0);
    if (hor == null && (Math.abs(t.clientX - x0) > 8 || Math.abs(t.clientY - y0) > 8)) hor = Math.abs(t.clientX - x0) > Math.abs(t.clientY - y0);
    if (!hor) return; m.classList.add('arrastrando'); m.style.transform = `translateX(${dx}px)`; velo.style.opacity = 1 + dx / m.offsetWidth;
  }, { passive: true });
  m.addEventListener('touchend', () => { if (x0 == null) return; x0 = null; m.classList.remove('arrastrando'); m.style.transform = ''; velo.style.opacity = ''; if (hor && dx < -70) cerrar(); });
})();
$('abrirBuscar').onclick = () => { abrir('buscador'); buscar(''); };
$('abrirCarrito').onclick = () => { pintarCarrito(); abrir('carrito'); };
$('pdpBolsa').onclick = () => { pintarCarrito(); abrir('carrito'); };
const CUENTA = opciones.cuenta;
let googleListo = false;
function abrirCuentaPanel() {
  abrir('cuentaPanel');
  if (!googleListo) {
    googleListo = true;
    CUENTA.google($('cpGoogle'), { alEntrar: bienvenida, alFallar: m => avisar(m, null, null, { titulo: 'No pudimos entrar', tipo: 'error' }) }).catch(() => {});
  }
}
function bienvenida(s) { cerrar(); avisar('Ya puedes pagar y ver tus pedidos.', null, null, { titulo: `Hola, ${(s && s.usuario && s.usuario.nombre || '').split(' ')[0] || 'de nuevo'}`, tipo: 'ok' }); }
$('abrirCuenta').onclick = () => (CUENTA.haySesion() ? CUENTA.ir('/cuenta') : abrirCuentaPanel());
$('cuentaPanel').addEventListener('click', e => {
  const ir = e.target.closest('[data-ir-cuenta]');
  if (ir) { cerrar(); CUENTA.ir(ir.dataset.irCuenta); return; }
  if (e.target.closest('#cpGoogleFalso')) { avisar('Por ahora entra con tu correo.', null, null, { titulo: 'Muy pronto con Google', tipo: 'aviso' }); return; }
  const fb = e.target.closest('#cpFacebook');
  if (fb) {
    fb.setAttribute('aria-busy', 'true');
    CUENTA.facebook().then(bienvenida).catch(err => avisar(err.pronto ? 'Por ahora entra con tu correo.' : err.message, null, null, { titulo: err.pronto ? 'Muy pronto con Facebook' : 'No pudimos entrar', tipo: err.pronto ? 'aviso' : 'error' }))
      .finally(() => fb.removeAttribute('aria-busy'));
  }
});

/* ---------------- Aviso de política actualizada y cookies ---------------- */
const POLITICA_V = '2026-12-28';
const leerLS = (k, d) => { try { const v = localStorage.getItem(k); return v ? JSON.parse(v) : d; } catch (e) { return d; } };
const ponerLS = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch (e) {} };
function pintarConsent(forzar) {
  const vista = leerLS('oc-politica', null) === POLITICA_V, eleccion = leerLS('oc-cookies', null);
  $('avisoPolitica').hidden = vista || !!forzar;
  $('avisoCookies').hidden = !!eleccion && !forzar;
  if (forzar) { $('cookiesOpc').hidden = false; $('cookiesMedicion').checked = !!(eleccion && eleccion.medicion); $('cookiesConfig').textContent = 'Guardar selección'; $('cookiesOk').textContent = 'Aceptar todas'; }
  $('consent').hidden = $('avisoPolitica').hidden && $('avisoCookies').hidden;
}
function elegirCookies(medicion) {
  ponerLS('oc-cookies', { medicion, fecha: new Date().toISOString(), version: POLITICA_V });
  $('avisoCookies').hidden = true; $('consent').hidden = $('avisoPolitica').hidden;
  window.dispatchEvent(new CustomEvent('oc-cookies', { detail: { medicion } }));
}
$('politicaX').onclick = () => { ponerLS('oc-politica', POLITICA_V); $('avisoPolitica').hidden = true; $('consent').hidden = $('avisoCookies').hidden; };
$('politicaVer').addEventListener('click', () => ponerLS('oc-politica', POLITICA_V));
$('cookiesOk').onclick = () => elegirCookies(true);
$('cookiesConfig').onclick = () => {
  if ($('cookiesOpc').hidden) { $('cookiesOpc').hidden = false; $('cookiesConfig').textContent = 'Guardar selección'; $('cookiesOk').textContent = 'Aceptar todas'; return; }
  elegirCookies($('cookiesMedicion').checked);
};
enDoc('click', e => { const c = e.target.closest('[data-cookies]'); if (c) { e.preventDefault(); pintarConsent(true); } });
setTimeout(() => pintarConsent(false), 1800);

/* ---------------- Buscador ---------------- */
function buscar(t) {
  const q = t.trim().toLowerCase();
  const lista = PRODUCTOS.filter(p => !q || (p.nombre + ' ' + p.cat).toLowerCase().includes(q));
  $('resultados').innerHTML = lista.length ? lista.map(p => `<button class="res" data-vista-rapida="${p.id}">${imagen(fotoColor(p), '')}<span>${p.nombre}<br><small style="color:var(--gris)">${p.cat}</small></span><b>${pesos(p.precio)}</b></button>`).join('') : '<div class="vacio vacio-cuervo"><img src="/img/cuervo/cuervo-lupa.webp" alt=""><p>No encontramos productos con esa palabra.</p></div>';
  vigilarImagenes($('resultados'));
}
$('q').addEventListener('input', e => buscar(e.target.value));

/* ---------------- Elegir talla (y color) y vista rápida ---------------- */
// aviso cuando intentan agregar sin elegir talla: mensaje, tallas resaltadas y botón que "pide"
function faltaTalla(grupo, info, boton) {
  avisar('Toca la talla que quieres antes de agregarla al carrito.', null, null, { titulo: 'Elige una talla', tipo: 'aviso' });
  if (info) { info.textContent = 'Primero elige una talla.'; info.classList.add('falta'); }
  if (grupo) { grupo.classList.remove('sin-talla'); void grupo.offsetWidth; grupo.classList.add('sin-talla'); grupo.scrollIntoView({ behavior: 'smooth', block: 'center' }); setTimeout(() => grupo.classList.remove('sin-talla'), 1600); }
  if (boton) { boton.classList.remove('pide'); void boton.offsetWidth; boton.classList.add('pide'); }
}
let vrP = null;
function vistaRapida(p) {
  vrP = p; const tallas = Object.entries(p.tallas), una = tallas.length === 1;
  const fotos = [[fotoColor(p), 'frente'], [atrasColor(p), 'espalda']].filter(f => f[0]);
  if (p.colgada) { fotos[0] = ['n/' + p.colgada, 'frente']; if (p.colgadaAtras) fotos[1] = ['n/' + p.colgadaAtras, 'espalda']; }
  (p.detalles || []).forEach((d, k) => fotos.push(['n/' + d, k ? 'detalle de la espalda' : 'detalle del frente']));
  $('vrFotos').innerHTML = fotos.map(([f, t]) => `<figure>${imagen(f, p.nombre + ', ' + t)}</figure>`).join('');
  $('vrFotos').scrollTo(0, 0);
  const pct = p.antes ? `<em class="pct">-${Math.round((1 - p.precio / p.antes) * 100)}%</em>` : '';
  const agotada = !tallas.some(([, n]) => n > 0);
  $('vrCuerpo').innerHTML = `<h3 class="vr-nombre">${p.nombre}</h3>
    <div class="vr-precio">${precioHtml(p)}${pct}</div>
    ${p.edicion ? `<p class="vr-ed">${edicionTxt(p)} · piezas numeradas</p>` : ''}
    ${p.nota ? `<p class="vr-nota">${p.nota}</p>` : ''}
    <p class="etq" style="margin-top:22px">Talla</p>
    <div class="tallas" role="group" aria-label="Tallas">${una ? tirillaUnica(tallas[0][0], tallas[0][1], 'data-vr-talla') : tallas.map(([t, n]) => `<button data-vr-talla="${t}" ${n ? '' : 'disabled'} aria-pressed="false" aria-label="Talla ${t}${n ? '' : ', agotada'}">${t}</button>`).join('')}</div>
    <p id="vrInfo" style="font-size:14px;color:var(--gris);margin:-4px 0 16px"${una && !agotada ? ' hidden' : ''}>${agotada ? 'Esta prenda se agotó.' : 'Elige tu talla. Las tachadas están agotadas.'}</p>
    <button class="btn negro" id="vrAgregar" ${agotada ? 'disabled' : ''}>Agregar al carrito</button>
    <button class="vr-detalles" id="vrDetalles" aria-label="Ver la ficha completa de ${p.nombre}">
      <span class="vrd-abanico" aria-hidden="true">${fotos.slice(0, 3).map(([f]) => `<img src="${IMG(f)}" alt="">`).join('')}</span>
      <span class="vrd-txt"><b>Ver la ficha completa</b><small>Medidas, tela, cuidados y cómo combinarla</small></span>
      <span class="vrd-cuervo" aria-hidden="true"><img src="/img/cuervo-blanco.webp" alt=""></span>
    </button>
    <p class="nota-ia">Algunas imágenes pueden incluir elementos generados o editados con IA. <a href="/uso-ia">Más información</a></p>`;
  vigilarImagenes($('vrFotos'));
  abrir('vistaR');
}
$('vrCuerpo').addEventListener('click', e => {
  const t = e.target.closest('[data-vr-talla]');
  if (t) {
    $('vrCuerpo').querySelectorAll('[data-vr-talla]').forEach(x => x.setAttribute('aria-pressed', x === t));
    const n = vrP.tallas[t.dataset.vrTalla];
    $('vrInfo').textContent = n <= 2 ? `Solo quedan ${n} en talla ${t.dataset.vrTalla}` : `Talla ${t.dataset.vrTalla} disponible`;
    $('vrInfo').classList.remove('falta'); return;
  }
  if (e.target.closest('#vrAgregar')) { const s = $('vrCuerpo').querySelector('[data-vr-talla][aria-pressed=true]'); if (s) agregar(vrP, s.dataset.vrTalla); else faltaTalla($('vrCuerpo').querySelector('.tallas'), $('vrInfo'), null); return; }
  if (e.target.closest('#vrDetalles')) { const p = vrP; cerrar(); conCarga((p.colores ? [fotoColor(p), atrasColor(p)] : p.fotos).map(IMG), () => abrirProducto(p)); }
});
function hojaTallas(p, conGaleria) {
  const tallas = Object.entries(p.tallas);
  const unaSola = tallas.length === 1;
  $('hojaTitulo').textContent = conGaleria ? p.nombre.toUpperCase() : 'ELEGIR TALLA';
  const fotos = [fotoColor(p), atrasColor(p)].filter(Boolean);
  const galeria = conGaleria ? `<div class="galeria">${fotos.map(f => imagen(f, p.nombre)).join('')}</div>` : '';
  const colores = p.colores ? `<p class="etq">Color: <span id="hojaColor" style="font-weight:600;letter-spacing:0;text-transform:none">${nombreColor(p)}</span></p><div class="colores" role="group" aria-label="Colores">${p.colores.map((c, i) => `<button data-color="${p.id}|${i}" aria-pressed="${(colorDe[p.id] || 0) === i}" aria-label="${c[2]}" title="${c[2]}"><i style="background:${c[1]}"></i></button>`).join('')}</div>` : '';
  $('hojaCuerpo').innerHTML = `<div class="${conGaleria ? 'vr' : ''}">${galeria}<div>
      ${conGaleria ? `<div class="precio" style="margin-top:4px">${precioHtml(p)}</div>` : `<div class="mini-prod"><img class="mini-foto" src="${IMG(fotoColor(p))}" alt="${p.nombre}"><div><b>${p.nombre}</b><div class="precio">${precioHtml(p)}</div><span>${p.cat}</span></div></div>`}${p.edicion ? `<div class="edicion">${edicionTxt(p)} piezas numeradas</div>` : ''}
      ${colores}
      <p class="etq">Talla</p>
      <div class="tallas" role="group" aria-label="Tallas">${unaSola ? tirillaUnica(tallas[0][0], tallas[0][1], 'data-talla') : tallas.map(([t, n]) => `<button data-talla="${t}" ${n ? '' : 'disabled'} aria-pressed="false" aria-label="Talla ${t}${n ? '' : ', agotada'}">${t}</button>`).join('')}</div>
      <p id="tallaInfo" style="font-size:14px;color:var(--gris);margin:-4px 0 16px"${unaSola ? ' hidden' : ''}>Las tallas tachadas están agotadas.</p>
      <button class="btn negro" style="width:100%" id="agregar" data-id="${p.id}" ${unaSola ? '' : 'disabled'}>AGREGAR AL CARRITO</button>
    </div></div>`;
  vigilarImagenes($('hojaCuerpo'));
  abrir('hoja');
}
$('hojaCuerpo').addEventListener('click', e => {
  const t = e.target.closest('[data-talla]');
  if (t) {
    $('hojaCuerpo').querySelectorAll('[data-talla]').forEach(x => x.setAttribute('aria-pressed', x === t));
    const p = porId($('agregar').dataset.id); const n = p.tallas[t.dataset.talla];
    $('tallaInfo').textContent = n <= 2 ? `¡Solo quedan ${n} en talla ${t.dataset.talla}!` : `Talla ${t.dataset.talla} disponible`;
    $('agregar').disabled = false;
  }
  if (e.target.id === 'agregar') {
    const talla = $('hojaCuerpo').querySelector('[data-talla][aria-pressed=true]').dataset.talla;
    agregar(porId(e.target.dataset.id), talla);
  }
});
enDoc('click', e => {
  const color = e.target.closest('[data-color]');
  const v = e.target.closest('[data-vista-rapida]');
  const el = e.target.closest('[data-elegir]');
  const ojo = e.target.closest('[data-ojo]');
  const cara = e.target.closest('[data-cara]');
  const vid = e.target.closest('[data-video]');
  const flecha = e.target.closest('[data-carril]');
  const cuenta = e.target.closest('[data-cuenta]');
  const fil = e.target.closest('[data-filtro]');
  if (e.target.closest('[data-cerrar]')) cerrar();
  if (color) {
    const [id, i] = color.dataset.color.split('|'); elegirColor(id, +i);
    if (color.closest('#hojaCuerpo')) {
      color.parentNode.querySelectorAll('[data-color]').forEach(b => b.setAttribute('aria-pressed', b === color));
      $('hojaColor').textContent = nombreColor(porId(id));
      const g = $('hojaCuerpo').querySelector('.galeria img, .mini-foto'); if (g) g.src = IMG(fotoColor(porId(id)));
    }
    return;
  }
  if (cara) { e.stopPropagation(); const foto = cara.closest('.foto'); foto.classList.add('cara-fija'); foto.classList.toggle('ver-atras', cara.dataset.cara === '1'); foto.querySelectorAll('[data-cara]').forEach(b => b.setAttribute('aria-pressed', b === cara)); return; }
  if (fil) { e.preventDefault(); cerrar(); filtrar(fil.dataset.filtro); setTimeout(() => irSuave($('tienda')), fil.closest('#menu, .mega') ? 220 : 0); return; }
  if (ojo) { cerrarEscenario(true); vistaRapida(porId(ojo.dataset.ojo)); return; }
  if (el) { cerrarEscenario(true); hojaTallas(porId(el.dataset.elegir), false); return; }
  if (v) { cerrarEscenario(true); const pv = porId(v.dataset.vistaRapida); conCarga((pv.colores ? [fotoColor(pv), atrasColor(pv)] : pv.fotos).map(IMG), () => abrirProducto(pv)); return; }
  if (vid) { abrirVideo(vid.dataset.video); return; }
  if (flecha) { const c = $(flecha.dataset.carril); c.scrollBy({ left: c.clientWidth * 0.8 * +flecha.dataset.dir, behavior: 'smooth' }); }
  if (cuenta) { e.preventDefault(); cerrar(); if (CUENTA.haySesion()) CUENTA.ir('/cuenta?ver=pedidos'); else abrirCuentaPanel(); }
});

/* ---------------- Carrito con UI optimista ---------------- */
let carrito = [];
try { carrito = JSON.parse(localStorage.getItem('oc-carrito') || '[]').filter(i => porId(i.id) && (!porId(i.id).unidades || i.unidad)); } catch (e) {}
const guardar = () => { try { localStorage.setItem('oc-carrito', JSON.stringify(carrito.filter(i => !i.pendiente))); } catch (e) {} opciones.alCambiarCarrito && opciones.alCambiarCarrito(); };
function servidorSimulado(item) {
  const p = porId(item.id);
  if (!p.unidades) return new Promise((ok, mal) => setTimeout(() => (p.tallas[item.talla] > 0 ? ok() : mal()), 550));
  // Tienda en vivo: confirma con el stock real cuál prenda numerada queda y la aparta en la bolsa
  return opciones.apartarUnidad(p, item.talla, carrito.filter(i => i !== item).map(i => i.unidad).filter(Boolean))
    .then(u => { if (!u) throw new Error('agotada'); item.unidad = u.id; item.edicion = u.numeroEdicion; item.productId = p.productId; });
}
function nuevoItem(p, talla, color) { return { clave: Date.now() + '' + Math.random(), id: p.id, talla, color: color || nombreColor(p), foto: p.colores ? fotoColor(p) : p.fotos[0], pendiente: true }; }
// sinVuelo: cuando enseguida se abre el carrito, la prenda no vuela a la bolsa de la cabecera (quedaría tapada);
// en cambio entra resaltada dentro del carrito
function agregar(p, talla, { sinVuelo = false } = {}) {
  if (carrito.length >= 5) { avisar('Un pedido puede tener máximo 5 prendas.', null, null, { titulo: 'Carrito lleno', tipo: 'aviso' }); return false; }
  const item = nuevoItem(p, talla);
  const desde = origenVuelo; carrito.push(item); pintarConteo(true); cerrar(); if (!sinVuelo) volarAlCarrito(item.foto, desde);
  avisar(`${p.nombre}${item.color ? ' · ' + item.color : ''} · talla ${talla}`, 'DESHACER', () => quitar(item.clave), { titulo: 'Agregado al carrito', tipo: 'ok', foto: item.foto, carrito: true });
  servidorSimulado(item).then(() => { item.pendiente = false; p.tallas[talla]--; guardar(); pintarCarrito(); })
    .catch(() => { quitar(item.clave); avisar(`Alguien se la llevó hace un momento. Prueba con otra talla.`, null, null, { titulo: `Se agotó la talla ${talla}`, tipo: 'error' }); });
  return true;
}
/* La prenda vuela hasta la bolsa para que se vea a dónde llegó */
let origenVuelo = null;
document.addEventListener('pointerdown', e => { const b = e.target.closest('button'); if (b) origenVuelo = b.getBoundingClientRect(); }, true);
function volarAlCarrito(foto, desde) {
  if (matchMedia('(prefers-reduced-motion: reduce)').matches || !foto) return;
  const visible = el => { if (!el) return null; const r = el.getBoundingClientRect(); return r.width && r.height && r.bottom > 0 && r.top < innerHeight ? r : null; };
  const pdpAbierta = $('pdp') && $('pdp').classList.contains('abierta');
  const destino = (pdpAbierta && $('pdpBolsa')) || $('abrirCarrito');
  const rd = visible(destino); if (!rd) return;
  const ro = desde && desde.width ? desde : { left: innerWidth / 2 - 40, top: innerHeight / 2 - 40, width: 80, height: 80 };
  const v = document.createElement('div'); v.className = 'vuelo-prenda'; v.setAttribute('aria-hidden', 'true');
  v.innerHTML = `<img src="${IMG(foto)}" alt="">`; document.body.appendChild(v);
  const t = 64, x0 = ro.left + ro.width / 2 - t / 2, y0 = ro.top + ro.height / 2 - t / 2;
  const x1 = rd.left + rd.width / 2 - t / 2, y1 = rd.top + rd.height / 2 - t / 2;
  const xm = x0 + (x1 - x0) * .55, ym = Math.max(14, Math.min(y0, y1) - 90);
  const anim = v.animate([
    { transform: `translate(${x0}px,${y0}px) scale(.6) rotate(0)`, opacity: 0 },
    { transform: `translate(${x0}px,${y0 - 20}px) scale(1.05) rotate(-6deg)`, opacity: 1, offset: .12 },
    { transform: `translate(${xm}px,${ym}px) scale(.85) rotate(8deg)`, opacity: 1, offset: .55 },
    { transform: `translate(${x1}px,${y1}px) scale(.22) rotate(0)`, opacity: .9 }
  ], { duration: 820, easing: 'cubic-bezier(.45,.05,.55,.95)' });
  anim.onfinish = () => { v.remove(); destino.classList.remove('salta'); void destino.offsetWidth; destino.classList.add('salta'); };
}
/* El botón confirma con un chulo un momento ("Agregado") y vuelve a su texto */
function marcarAgregado(b) {
  if (!b) return;
  if (b._txt == null) b._txt = b.innerHTML;
  b.classList.add('agregado');
  b.innerHTML = '<svg class="chulo" viewBox="0 0 24 24" aria-hidden="true"><path d="m5 12.5 4.5 4.5L19 7.5"/></svg>AGREGADO';
  clearTimeout(b._t); b._t = setTimeout(() => { b.innerHTML = b._txt; b._txt = null; b.classList.remove('agregado'); }, 1800);
}
function devolver(i) { const p = i && !i.pendiente && porId(i.id); if (p && p.tallas[i.talla] != null) p.tallas[i.talla]++; }
function quitar(clave) { devolver(carrito.find(i => i.clave === clave)); carrito = carrito.filter(i => i.clave !== clave); guardar(); pintarConteo(); pintarCarrito(); }
function pintarConteo(saltar) {
  const c = $('conteo'); c.textContent = carrito.length; c.classList.toggle('hay', carrito.length > 0);
  const c2 = $('pdpConteo'); c2.textContent = carrito.length; c2.classList.toggle('hay', carrito.length > 0);
  if (saltar) { c.classList.remove('salta'); void c.offsetWidth; c.classList.add('salta'); }
}
/* Repinta solo lo que cambió (cantidades, precios, barra de envío): las fotos y el cuervo no se vuelven a cargar
 * ni se reinician sus animaciones, así la bolsa no parece recargarse al sumar o quitar prendas. */
function morfar(viejo, nuevo) {
  const nb = [...nuevo.childNodes];
  nb.forEach((n, i) => {
    const v = viejo.childNodes[i];
    if (!v) { viejo.appendChild(n.cloneNode(true)); return; }
    const distinto = v.nodeType !== n.nodeType || v.nodeName !== n.nodeName || (n.nodeType === 1 && (v.getAttribute('data-k') || '') !== (n.getAttribute('data-k') || ''));
    if (distinto) { viejo.replaceChild(n.cloneNode(true), v); return; }
    if (n.nodeType !== 1) { if (v.nodeValue !== n.nodeValue) v.nodeValue = n.nodeValue; return; }
    if (v.isEqualNode(n)) return;
    [...v.attributes].forEach(a => { if (!n.hasAttribute(a.name)) v.removeAttribute(a.name); });
    const valorAntes = v.getAttribute('value');
    [...n.attributes].forEach(a => { if (v.getAttribute(a.name) !== a.value) v.setAttribute(a.name, a.value); });
    if (v.nodeName === 'INPUT' && valorAntes !== n.getAttribute('value')) v.value = n.getAttribute('value') || '';
    morfar(v, n);
  });
  while (viejo.childNodes.length > nb.length) viejo.lastChild.remove();
}
function pintarEn(el, html) { const t = document.createElement('template'); t.innerHTML = html; morfar(el, t.content); }
function pintarCarrito() {
  // el número de la bolsa es una calcomanía que rebota cada vez que cambia
  const bn = $('bolsaN'), nuevoN = String(carrito.length || '');
  if (bn.textContent !== nuevoN) { bn.textContent = nuevoN; bn.classList.remove('salta'); void bn.offsetWidth; bn.classList.add('salta'); }
  if (!carrito.length) { pintarEn($('carritoItems'), '<div class="bolsa-vacia"><img src="/img/cuervo/cuervo-bolsa-vacia.webp" alt=""><b>Tu bolsa está vacía</b><p>Cada prenda es numerada: cuando la pagas, es solo tuya.</p><a class="btn negro" href="#drop" data-cerrar>VER LO NUEVO</a></div>'); pintarEn($('carritoResumen'), ''); return; }
  const subT = carrito.reduce((s, i) => s + porId(i.id).precio, 0), falta = Math.max(0, 250000 - subT);
  pintarEn($('carritoItems'), `<div class="envio-barra ${falta ? '' : 'listo'}"><p><svg viewBox="0 0 24 24"><path d="M2 6h12v10H2zM14 10h4l3 3v3h-7"/><circle cx="6" cy="17.5" r="1.8"/><circle cx="17" cy="17.5" r="1.8"/></svg>${falta ? `Agrega <b>${pesos(falta)}</b> más para envío gratis` : '<b>¡Tu envío es gratis!</b>'}</p><i style="--v:${Math.min(100, subT / 2500)}%"></i></div>` + grupos().map(([k, g]) => { const p = porId(g[0].id), i = g[0]; return `<div class="item ${g.some(x => x.pendiente) ? 'pendiente' : ''}${marcaRecien(k)}" data-k="${k}"><img src="${IMG(i.foto || p.fotos[0])}" alt="${p.nombre}"><div><b>${p.nombre}</b><small>TALLA: ${i.talla}</small>${i.color ? `<small>COLOR: ${i.color}</small>` : ''}<span class="pr">${p.antes ? `<span class="rebaja">${pesos(p.precio)}</span> <s>${pesos(p.antes)}</s>` : pesos(p.precio)}</span><div class="cant"><button data-grupo="${k}" data-acc="menos" aria-label="Quitar una">−</button><output>${g.length}</output><button data-grupo="${k}" data-acc="mas" aria-label="Agregar una">+</button></div></div><button class="borrar" data-grupo="${k}" data-acc="borrar" aria-label="Quitar ${p.nombre} de la bolsa"><svg viewBox="0 0 24 24"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"/></svg></button></div>`; }).join('')
    + '<div class="bolsa-cuervo"><img src="/img/cuervo/cuervo-con-estilo.webp" alt=""><span>¡Buena elección!</span></div>');
  const sub = subT, desc = cupon ? Math.round(sub * CUPONES[cupon] / 100) : 0, envio = sub >= 250000 ? 0 : 12000;
  pintarEn($('carritoResumen'), `<div class="cupon"><label for="cuponIn">Código de descuento</label><form id="cuponForm"><input id="cuponIn" placeholder="ESCRIBE EL CÓDIGO" autocomplete="off" value="${cupon || ''}" ${cupon ? 'disabled' : ''}><button>${cupon ? 'QUITAR' : 'APLICAR'}</button></form><p id="cuponMsj" class="${cupon ? 'ok' : ''}">${cupon ? `Código ${cupon} aplicado: ${CUPONES[cupon]}% de descuento.` : ''}</p></div>
    <div class="fila"><span>Subtotal</span><span>${pesos(sub)}</span></div>${desc ? `<div class="fila desc"><span>Descuento (${cupon})</span><span>−${pesos(desc)}</span></div>` : ''}<div class="fila chica"><span>Envío</span><span>${envio ? pesos(envio) : 'Gratis'}</span></div>
    <div class="fila total"><span>TOTAL</span>${desc ? `<span class="tot-precio"><s class="tot-viejo" aria-label="Antes ${pesos(sub + envio)}">${pesos(sub + envio)}</s><span class="tot-nuevo">${pesos(sub - desc + envio)}</span></span>` : `<span>${pesos(sub - desc + envio)}</span>`}</div>
    <div class="bolsa-btns"><button class="btn-seguir" data-cerrar>SEGUIR COMPRANDO</button><button class="btn-pagar" id="pagar">IR A PAGAR</button></div><p class="reserva">Al continuar, tus prendas quedan reservadas 30 minutos mientras pagas.</p>`);
}
enDoc('click', e => {
  const r = e.target.closest('[data-rapida]'); if (!r) return; e.stopPropagation(); e.preventDefault();
  const [id, t] = r.dataset.rapida.split('|'); const p = porId(id); if (!p.tallas[t]) return;
  if (!agregar(p, t, { sinVuelo: true })) return;
  const av = $('avisos'); av.lastElementChild && av.lastElementChild.remove();
  setTimeout(() => { abrir('carrito'); resaltarEnCarrito(`${p.id}|${t}|${nombreColor(p) || ''}`); }, 120);
}, true);
enDoc('mouseout', e => { const f = e.target.closest && e.target.closest('.foto.cara-fija'); if (f && !f.contains(e.relatedTarget)) f.classList.remove('cara-fija', 'ver-atras'); });
/* La prenda recién agregada entra deslizándose y con un destello lima dentro del carrito.
   Si el carrito se vuelve a pintar (cuando el servidor confirma la reserva), la animación sigue donde iba. */
let recien = null;
function marcaRecien(k) {
  if (!recien || recien.k !== k) return '';
  const pasado = Date.now() - recien.t;
  return pasado < 1400 ? ` recien" style="animation-delay:-${pasado}ms` : '';
}
function resaltarEnCarrito(k) {
  recien = { k, t: Date.now() };
  pintarCarrito();
  const fila = [...$('carritoItems').querySelectorAll('.item')].find(el => el.dataset.k === k);
  if (fila) fila.scrollIntoView({ block: 'nearest', behavior: sinMovimiento ? 'auto' : 'smooth' });
  const n = $('bolsaN'); if (n) { n.classList.remove('salta'); void n.offsetWidth; n.classList.add('salta'); }
}
const grupos = () => { const g = new Map(); carrito.forEach(i => { const k = `${i.id}|${i.talla}|${i.color || ''}`; if (!g.has(k)) g.set(k, []); g.get(k).push(i); }); return [...g.entries()]; };
$('carritoItems').addEventListener('click', e => {
  const b = e.target.closest('[data-grupo]'); if (!b) return;
  const [k, acc] = [b.dataset.grupo, b.dataset.acc], g = new Map(grupos()).get(k); if (!g) return;
  if (acc === 'menos') quitar(g[g.length - 1].clave);
  else if (acc === 'borrar') { g.forEach(devolver); carrito = carrito.filter(i => !g.includes(i)); guardar(); pintarConteo(); pintarCarrito(); }
  else if (acc === 'mas') {
    const p = porId(g[0].id); if (carrito.length >= 5) { avisar('Un pedido puede tener máximo 5 prendas.', null, null, { titulo: 'Carrito lleno', tipo: 'aviso' }); return; }
    if (g.length >= p.tallas[g[0].talla] + g.filter(x => !x.pendiente).length) { avisar(`No hay más unidades en talla ${g[0].talla}.`, null, null, { titulo: 'Sin más unidades', tipo: 'aviso' }); return; }
    const it = { ...g[0], clave: Date.now() + '' + Math.random(), pendiente: true, unidad: null, edicion: null }; carrito.push(it); pintarConteo(true); pintarCarrito();
    servidorSimulado(it).then(() => { it.pendiente = false; p.tallas[it.talla]--; guardar(); pintarCarrito(); })
      .catch(() => { quitar(it.clave); avisar(`No quedan más prendas en talla ${it.talla}.`, null, null, { titulo: 'Sin más unidades', tipo: 'aviso' }); });
  }
});
const CUPONES = { CROW10: 10 }; let cupon = null; try { cupon = sessionStorage.getItem('oc-cupon'); if (!CUPONES[cupon]) cupon = null; } catch (e) {}
$('carritoResumen').addEventListener('submit', e => {
  e.preventDefault(); if (cupon) { cupon = null; try { sessionStorage.removeItem('oc-cupon'); } catch (er) {} pintarCarrito(); return; }
  const v = $('cuponIn').value.trim().toUpperCase();
  if (CUPONES[v]) { cupon = v; try { sessionStorage.setItem('oc-cupon', v); } catch (er) {} pintarCarrito(); }
  else { const m = $('cuponMsj'); m.className = 'mal'; m.textContent = v ? `El código ${v} no existe o ya venció.` : 'Escribe un código.'; $('cuponIn').classList.remove('tiembla'); void $('cuponIn').offsetWidth; $('cuponIn').classList.add('tiembla'); }
});
$('carritoResumen').addEventListener('click', e => {
  if (e.target.id !== 'pagar') return;
  if (carrito.some(i => i.pendiente)) { avisar('Espera un segundo: estamos confirmando una prenda.', null, null, { titulo: 'Casi listo', tipo: 'info' }); return; }
  if (!opciones.enVivo) { avisar('La tienda está en modo vista previa: el pago se activa cuando el servidor esté encendido.', null, null, { titulo: 'Sin conexión con la tienda', tipo: 'aviso' }); return; }
  cerrar(); opciones.navegar('/pagar');
});
pintarConteo();

/* ---------------- Avisos ---------------- */
function avisar(texto, accion, fn, o = {}) {
  const tipo = o.tipo || 'info', ICO = {
    ok: '<svg viewBox="0 0 24 24"><path d="m5 12.5 4.5 4.5L19 7.5"/></svg>',
    error: '<svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6 6 18"/></svg>',
    aviso: '<svg viewBox="0 0 24 24"><path d="M12 5v9M12 18.5v.5"/></svg>',
    info: '<svg viewBox="0 0 24 24"><path d="M12 11v7M12 6.5v.5"/></svg>' };
  // de fondo, el cuervo según el aviso: con la bolsa, contento, con la pluma caída o sorprendido
  const fondo = o.carrito ? 'agregado' : { ok: 'exito', error: 'error', aviso: 'alerta', info: 'alerta' }[tipo];
  const a = document.createElement('div'); a.className = 'aviso a-' + tipo; a.setAttribute('role', tipo === 'error' ? 'alert' : 'status');
  a.innerHTML = `<img class="a-fondo" src="/img/cuervo/cuervo-${fondo}.webp" alt=""><img class="a-fondo a-acento" src="/img/cuervo/cuervo-${fondo}-acento.webp" alt="">${o.foto ? `<img class="a-foto" src="${IMG(o.foto)}" alt="">` : `<span class="a-ico">${ICO[tipo]}</span>`}<div class="a-txt"><b></b><span></span>${accion || o.carrito ? `<div class="a-acc">${accion ? `<button class="a-btn" data-a="1">${accion}</button>` : ''}${o.carrito ? '<button class="a-btn sec" data-a="2">VER CARRITO</button>' : ''}</div>` : ''}</div><button class="a-x" aria-label="Cerrar"><svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6 6 18"/></svg></button><i class="a-barra"></i>`;
  a.querySelector('b').textContent = o.titulo || texto; a.querySelector('.a-txt span').textContent = o.titulo ? texto : '';
  const fuera = () => { if (!a.isConnected) return; a.classList.add('sale'); setTimeout(() => a.remove(), 260); };
  a.addEventListener('click', e => { const b = e.target.closest('button'); if (!b) return; if (b.dataset.a === '1') fn(); if (b.dataset.a === '2') { pintarCarrito(); abrir('carrito'); } fuera(); });
  let resta = 4600, ini = Date.now(), tm = setTimeout(fuera, resta);
  a.addEventListener('mouseenter', () => { clearTimeout(tm); resta -= Date.now() - ini; a.classList.add('pausa'); });
  a.addEventListener('mouseleave', () => { ini = Date.now(); tm = setTimeout(fuera, resta); a.classList.remove('pausa'); });
  const pila = $('avisos'); while (pila.children.length >= 3) pila.firstElementChild.remove(); pila.appendChild(a);
}

/* ---------------- Video ampliado ---------------- */
function abrirVideo(src) { const v = $('lightVideo'); v.src = src; $('lightbox').classList.add('abierto'); v.play().catch(() => {}); }
function cerrarVideo() { const v = $('lightVideo'); v.pause(); $('lightbox').classList.remove('abierto'); }
$('lightbox').addEventListener('click', e => { if (e.target.id === 'lightbox' || e.target.closest('.cerrar')) cerrarVideo(); });

/* ---------------- Verificar una prenda (simulado; en el proyecto llama a /api/public/qr/{token}/authenticity) ---------------- */
const qrSvg = `<div class="ficha-top"><div class="qr-caja"><svg class="qr" viewBox="-2 -2 41 41" shape-rendering="crispEdges" role="img" aria-label="Código QR de la prenda"><path fill="#0b0a0c" d="M0 0h7v1h-7zM9 0h2v1h-2zM15 0h2v1h-2zM18 0h1v1h-1zM20 0h1v1h-1zM22 0h1v1h-1zM24 0h1v1h-1zM30 0h7v1h-7zM0 1h1v1h-1zM6 1h1v1h-1zM10 1h2v1h-2zM13 1h1v1h-1zM15 1h4v1h-4zM23 1h1v1h-1zM26 1h1v1h-1zM28 1h1v1h-1zM30 1h1v1h-1zM36 1h1v1h-1zM0 2h1v1h-1zM2 2h3v1h-3zM6 2h1v1h-1zM9 2h1v1h-1zM11 2h1v1h-1zM13 2h2v1h-2zM16 2h1v1h-1zM25 2h1v1h-1zM27 2h1v1h-1zM30 2h1v1h-1zM32 2h3v1h-3zM36 2h1v1h-1zM0 3h1v1h-1zM2 3h3v1h-3zM6 3h1v1h-1zM9 3h4v1h-4zM14 3h10v1h-10zM25 3h1v1h-1zM27 3h1v1h-1zM30 3h1v1h-1zM32 3h3v1h-3zM36 3h1v1h-1zM0 4h1v1h-1zM2 4h3v1h-3zM6 4h1v1h-1zM8 4h2v1h-2zM11 4h2v1h-2zM14 4h2v1h-2zM18 4h4v1h-4zM23 4h1v1h-1zM27 4h1v1h-1zM30 4h1v1h-1zM32 4h3v1h-3zM36 4h1v1h-1zM0 5h1v1h-1zM6 5h1v1h-1zM11 5h2v1h-2zM14 5h2v1h-2zM22 5h1v1h-1zM24 5h3v1h-3zM30 5h1v1h-1zM36 5h1v1h-1zM0 6h7v1h-7zM8 6h1v1h-1zM10 6h1v1h-1zM12 6h1v1h-1zM14 6h1v1h-1zM16 6h1v1h-1zM18 6h1v1h-1zM20 6h1v1h-1zM22 6h1v1h-1zM24 6h1v1h-1zM26 6h1v1h-1zM28 6h1v1h-1zM30 6h7v1h-7zM8 7h2v1h-2zM13 7h1v1h-1zM18 7h7v1h-7zM26 7h3v1h-3zM2 8h2v1h-2zM6 8h3v1h-3zM10 8h1v1h-1zM14 8h2v1h-2zM18 8h1v1h-1zM22 8h1v1h-1zM24 8h2v1h-2zM27 8h4v1h-4zM32 8h1v1h-1zM0 9h2v1h-2zM4 9h2v1h-2zM7 9h3v1h-3zM13 9h1v1h-1zM22 9h4v1h-4zM27 9h2v1h-2zM30 9h2v1h-2zM33 9h1v1h-1zM35 9h1v1h-1zM0 10h2v1h-2zM6 10h2v1h-2zM9 10h1v1h-1zM13 10h1v1h-1zM16 10h2v1h-2zM19 10h7v1h-7zM29 10h1v1h-1zM31 10h2v1h-2zM4 11h2v1h-2zM9 11h2v1h-2zM12 11h2v1h-2zM19 11h1v1h-1zM22 11h1v1h-1zM25 11h2v1h-2zM32 11h1v1h-1zM34 11h3v1h-3zM2 12h2v1h-2zM6 12h1v1h-1zM8 12h5v1h-5zM16 12h2v1h-2zM19 12h1v1h-1zM21 12h1v1h-1zM25 12h6v1h-6zM34 12h2v1h-2zM0 13h1v1h-1zM2 13h1v1h-1zM5 13h1v1h-1zM7 13h1v1h-1zM9 13h3v1h-3zM13 13h2v1h-2zM21 13h3v1h-3zM25 13h3v1h-3zM30 13h3v1h-3zM34 13h3v1h-3zM1 14h1v1h-1zM3 14h2v1h-2zM6 14h1v1h-1zM9 14h1v1h-1zM11 14h3v1h-3zM26 14h1v1h-1zM28 14h1v1h-1zM32 14h1v1h-1zM34 14h2v1h-2zM0 15h1v1h-1zM3 15h1v1h-1zM8 15h1v1h-1zM10 15h4v1h-4zM24 15h1v1h-1zM29 15h1v1h-1zM31 15h2v1h-2zM35 15h2v1h-2zM0 16h3v1h-3zM6 16h1v1h-1zM8 16h2v1h-2zM11 16h3v1h-3zM23 16h1v1h-1zM25 16h1v1h-1zM28 16h1v1h-1zM33 16h4v1h-4zM1 17h1v1h-1zM3 17h1v1h-1zM5 17h1v1h-1zM7 17h1v1h-1zM10 17h1v1h-1zM12 17h1v1h-1zM24 17h2v1h-2zM27 17h1v1h-1zM29 17h2v1h-2zM33 17h2v1h-2zM36 17h1v1h-1zM1 18h2v1h-2zM6 18h2v1h-2zM9 18h1v1h-1zM12 18h2v1h-2zM23 18h1v1h-1zM25 18h1v1h-1zM27 18h2v1h-2zM30 18h1v1h-1zM32 18h1v1h-1zM34 18h3v1h-3zM0 19h3v1h-3zM4 19h2v1h-2zM7 19h1v1h-1zM9 19h1v1h-1zM11 19h3v1h-3zM26 19h3v1h-3zM30 19h2v1h-2zM33 19h1v1h-1zM0 20h2v1h-2zM5 20h4v1h-4zM10 20h4v1h-4zM23 20h2v1h-2zM27 20h2v1h-2zM32 20h1v1h-1zM36 20h1v1h-1zM2 21h2v1h-2zM5 21h1v1h-1zM7 21h1v1h-1zM9 21h1v1h-1zM13 21h1v1h-1zM26 21h1v1h-1zM31 21h1v1h-1zM35 21h1v1h-1zM0 22h2v1h-2zM4 22h1v1h-1zM6 22h5v1h-5zM13 22h1v1h-1zM23 22h1v1h-1zM26 22h1v1h-1zM29 22h1v1h-1zM32 22h1v1h-1zM34 22h2v1h-2zM0 23h1v1h-1zM3 23h1v1h-1zM8 23h1v1h-1zM11 23h3v1h-3zM16 23h1v1h-1zM19 23h4v1h-4zM25 23h1v1h-1zM27 23h2v1h-2zM30 23h1v1h-1zM34 23h1v1h-1zM0 24h2v1h-2zM6 24h1v1h-1zM8 24h1v1h-1zM11 24h4v1h-4zM16 24h1v1h-1zM19 24h1v1h-1zM22 24h1v1h-1zM28 24h1v1h-1zM30 24h1v1h-1zM32 24h3v1h-3zM36 24h1v1h-1zM7 25h1v1h-1zM10 25h2v1h-2zM15 25h1v1h-1zM17 25h3v1h-3zM21 25h1v1h-1zM23 25h1v1h-1zM25 25h3v1h-3zM30 25h1v1h-1zM32 25h1v1h-1zM35 25h2v1h-2zM1 26h3v1h-3zM5 26h3v1h-3zM11 26h2v1h-2zM18 26h1v1h-1zM22 26h1v1h-1zM24 26h1v1h-1zM26 26h1v1h-1zM28 26h1v1h-1zM32 26h1v1h-1zM34 26h1v1h-1zM0 27h1v1h-1zM2 27h2v1h-2zM5 27h1v1h-1zM9 27h2v1h-2zM13 27h1v1h-1zM15 27h1v1h-1zM19 27h1v1h-1zM24 27h1v1h-1zM26 27h2v1h-2zM29 27h1v1h-1zM31 27h1v1h-1zM33 27h1v1h-1zM35 27h1v1h-1zM2 28h3v1h-3zM6 28h5v1h-5zM16 28h1v1h-1zM18 28h4v1h-4zM23 28h3v1h-3zM28 28h7v1h-7zM36 28h1v1h-1zM8 29h2v1h-2zM11 29h1v1h-1zM17 29h1v1h-1zM20 29h4v1h-4zM25 29h4v1h-4zM32 29h3v1h-3zM36 29h1v1h-1zM0 30h7v1h-7zM8 30h6v1h-6zM16 30h5v1h-5zM22 30h1v1h-1zM25 30h1v1h-1zM28 30h1v1h-1zM30 30h1v1h-1zM32 30h2v1h-2zM35 30h2v1h-2zM0 31h1v1h-1zM6 31h1v1h-1zM10 31h1v1h-1zM14 31h1v1h-1zM16 31h1v1h-1zM18 31h1v1h-1zM23 31h2v1h-2zM28 31h1v1h-1zM32 31h2v1h-2zM35 31h2v1h-2zM0 32h1v1h-1zM2 32h3v1h-3zM6 32h1v1h-1zM12 32h2v1h-2zM16 32h1v1h-1zM18 32h1v1h-1zM21 32h3v1h-3zM26 32h1v1h-1zM28 32h6v1h-6zM0 33h1v1h-1zM2 33h3v1h-3zM6 33h1v1h-1zM8 33h2v1h-2zM14 33h1v1h-1zM16 33h1v1h-1zM18 33h2v1h-2zM22 33h1v1h-1zM30 33h1v1h-1zM33 33h2v1h-2zM0 34h1v1h-1zM2 34h3v1h-3zM6 34h1v1h-1zM8 34h6v1h-6zM16 34h4v1h-4zM21 34h1v1h-1zM25 34h1v1h-1zM27 34h2v1h-2zM30 34h4v1h-4zM35 34h1v1h-1zM0 35h1v1h-1zM6 35h1v1h-1zM9 35h1v1h-1zM13 35h1v1h-1zM15 35h2v1h-2zM19 35h1v1h-1zM23 35h3v1h-3zM32 35h3v1h-3zM0 36h7v1h-7zM9 36h1v1h-1zM11 36h1v1h-1zM13 36h1v1h-1zM16 36h2v1h-2zM21 36h5v1h-5zM31 36h6v1h-6z"/></svg><img src="/img/cuervo-negro.webp" alt=""></div><img class="ficha-foto" src="/img/n/duelo-espalda.webp" alt="Camiseta Duelo, espalda"></div><p class="codigo">OC-2026-0007-B04D</p>`;
function fichaInicial() { $('ficha').className = 'ficha ejemplo'; $('ficha').innerHTML = `${qrSvg}<div class="estado demo">EJEMPLO DEMOSTRATIVO</div><h3>Camiseta Duelo</h3><dl><dt>Edición</dt><dd>07 de 100</dd><dt>Colección</dt><dd>Origen</dd><dt>Calidad</dt><dd>Aprobada</dd><dt>Escaneos</dt><dd>3</dd></dl><p class="ficha-nota">Estos datos son de muestra. Escribe el código de tu prenda para ver la suya.</p>`; }
fichaInicial();
const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
$('formQr').addEventListener('submit', e => {
  e.preventDefault(); const cod = $('codigoQr').value.trim().toUpperCase(); if (!cod) { $('codigoQr').focus(); return; }
  if (!/^[A-Z0-9-]{4,60}$/.test(cod)) { $('codigoQr').classList.remove('tiembla'); void $('codigoQr').offsetWidth; $('codigoQr').classList.add('tiembla'); return; }
  const f = $('ficha'); f.classList.add('cargando'); const fin = tarea();
  opciones.verificarQr(cod).then(r => {
    fin(); f.classList.remove('cargando');
    if (r.estado === 'AUTENTICA') {
      const d = r.datos;
      f.className = 'ficha';
      const pr = PRODUCTOS.find(x => x.productId === d.productId);
      let cabezaFicha = qrSvg.replace('OC-2026-0007-B04D', esc(d.token)).replace('Camiseta Duelo, espalda', esc(d.productoNombre));
      if (pr) cabezaFicha = cabezaFicha.replace('/img/n/duelo-espalda.webp', IMG(pr.fotos[0]));
      f.innerHTML = `${cabezaFicha}<div class="estado"><i></i> AUTÉNTICA</div><h3>${esc(d.productoNombre)}</h3><dl><dt>Pieza</dt><dd>N.º ${esc(String(d.numeroEdicion).padStart(2, '0'))}${d.productoLimiteUnidades ? ' de ' + esc(d.productoLimiteUnidades) : ''}</dd><dt>Colección</dt><dd>${esc(d.coleccionNombre)}</dd><dt>Talla</dt><dd>${esc(d.talla)}</dd><dt>Escaneos</dt><dd>${esc(d.cantidadEscaneos)}</dd></dl><button class="btn claro vincular" data-ficha="${esc(d.token)}">VER FICHA COMPLETA</button>`;
    } else if (r.estado === 'INACTIVO') {
      f.className = 'ficha mal'; f.innerHTML = `${qrSvg}<div class="estado"><i></i> QR INACTIVO</div><h3>Este código fue desactivado</h3><p style="color:#cbcbc8;margin:0">Si compraste esta prenda, escríbenos con una foto de la etiqueta.</p>`;
    } else if (r.estado === 'NO_ENCONTRADO') {
      f.className = 'ficha mal'; f.innerHTML = `${qrSvg}<div class="estado"><i></i> NO ENCONTRADA</div><h3>No reconocemos este código</h3><p style="color:#cbcbc8;margin:0">Puede ser una copia. Queda registrado para que Origin Crow lo revise. Si compraste esta prenda, escríbenos con una foto de la etiqueta.</p>`;
    } else {
      f.className = 'ficha mal'; f.innerHTML = `${qrSvg}<div class="estado"><i></i> SIN CONEXIÓN</div><h3>No pudimos consultar el código</h3><p style="color:#cbcbc8;margin:0">Revisa tu conexión e inténtalo de nuevo en un momento.</p>`;
    }
  });
});
$('ficha').addEventListener('click', e => {
  const b = e.target.closest('[data-ficha]'); if (b) opciones.navegar('/verificar/' + encodeURIComponent(b.dataset.ficha));
});

/* ---------------- Suscripción ---------------- */
$('formSus').addEventListener('submit', e => {
  e.preventDefault(); const c = $('correoSus').value.trim(), m = $('msjSus');
  if (!/^[^\s@]{1,64}@[^\s@.]{1,63}(\.[^\s@.]{1,63})+$/.test(c)) { m.style.color = '#c8f03c'; m.textContent = 'Escribe un correo válido, por ejemplo tu@correo.com'; $('correoSus').focus(); return; }
  if (!$('aceptoSus').checked) { m.style.color = '#c8f03c'; m.textContent = 'Para enviarte el cupón necesitamos que aceptes la política de datos.'; return; }
  m.style.color = 'var(--lima)'; m.textContent = 'Listo. Tu cupón del 10% es CROW10: úsalo en la bolsa. Guárdalo, te sirve en tu primera compra.'; e.target.reset();
});

/* ---------------- El perchero, los looks, la vitrina y el escenario ---------------- */
// percha vista por dentro del cuello: [borde del cuello en % del alto, ancho en % del ancho]
/* altura de los hombros en cada foto del perchero (px sobre 800, frente y espalda): con esto todas las prendas
   quedan con los hombros a la misma altura bajo el gancho, sin importar si la foto trae capucha o más gancho arriba */
const HOMBRO = { 'hoodie-rojo': [179, 164], luna: [121, 121], tormenta: [125, 120], sport: [143, 149], arte: [126, 117], camisa: [152, 162], camisilla: [118, 120], body: [115, 116] };
// dónde empieza el gancho dentro de cada foto (frente y espalda): el gancho dibujado termina justo ahí y no se ve por detrás de la prenda
const PUNTA = { 'hoodie-rojo': [29, 0], luna: [6, 15], tormenta: [10, 8], sport: [0, 16], arte: [11, 5], camisa: [0, 46], camisilla: [9, 13], body: [14, 0] };
// fotos de espalda donde el gancho negro de la foto asoma por encima de la prenda (capucha): fila (px de la foto) donde empieza;
// en esa vista el gancho dibujado termina ahí y entra en el negro en vez de pasarle por encima
const JOROBA_ATRAS = { 'hoodie-rojo': 45 };
const finGancho = f => { const h = HOMBRO[f] || [121, 121], q = PUNTA[f] || [10, 10]; return Math.max(q[0] - h[0], q[1] - h[1]); };
const INTERIOR = { luna: [4.12, 30], tormenta: [3.88, 30], sport: [4.0, 30], arte: [4.12, 30], camisilla: [2.89, 25] };
const GANCHO = `<svg class="gancho" viewBox="0 0 200 92" aria-hidden="true"><defs><linearGradient id="gMetal" x1="0" x2="1"><stop offset="0" stop-color="#4a4a4a"/><stop offset=".45" stop-color="#cfcfcf"/><stop offset="1" stop-color="#5c5c5c"/></linearGradient><linearGradient id="gMadera" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2b2724"/><stop offset="1" stop-color="#121010"/></linearGradient></defs><path d="M100 92 V36 C100 30 111 29 111 20 A11 11 0 1 0 89 20 Q89 23 91 24" fill="none" stroke="url(#gMetal)" stroke-width="3.4" stroke-linecap="round"/></svg>`;
// parte del gancho que pasa por delante del tubo (la cola queda detrás, tapada por el tubo)
const GANCHO_FRENTE = `<svg class="gancho-frente" viewBox="0 0 200 92" aria-hidden="true"><path d="M100 40 V36 C100 30 111 29 111 20 A11 11 0 0 0 103 9.4" fill="none" stroke="url(#gMetal)" stroke-width="3.4" stroke-linecap="round"/></svg>`;
if (!PERCHERO.length) $('perchero').hidden = true;
$('ganchos').innerHTML = PERCHERO.map(id => { const p = porId(id), f = p.percha || p.id; const etq = p.sello && p.selloClase !== 'oro' ? p.sello : (p.edicion ? `QUEDAN ${p.edicion[1]}` : ''); return `<li><button class="prenda${JOROBA_ATRAS[f] ? ' joroba-atras' : ''}" data-perchero="${id}" style="--hf:${(HOMBRO[f] || [121])[0]};--he:${(HOMBRO[f] || [121, 121])[1]};--dg:${finGancho(f)}${JOROBA_ATRAS[f] ? `;--ja:${JOROBA_ATRAS[f]}` : ''}" aria-label="${p.nombre}, ${pesos(p.precio)}"><i class="tramo" aria-hidden="true"></i>${GANCHO_FRENTE}<span class="colgado">${GANCHO}<span class="cuerpo-prenda"><img class="frente${p.colgada ? ' con-percha' : ''}" src="${IMG('sola/' + (p.colgada || f + '-frente'))}" alt="" loading="lazy" decoding="async"><img class="atras${p.colgadaAtras ? ' con-percha' : ''}" src="${IMG('sola/' + (p.colgadaAtras || f + '-espalda'))}" alt="" loading="lazy" decoding="async">${etq ? `<span class="etiqueta ${p.selloClase === 'rojo' ? 'rojo' : ''}" style="top:calc(${p.colgada ? 13 : INTERIOR[id] ? INTERIOR[id][0] : 4}% + 34px - var(--hf) / 8 * 1% + var(--sube-px))">${etq.toUpperCase()}</span>` : ''}</span></span><span class="nombre-colgado">${p.nombre.replace(/^(Camiseta|Crop top) /, '')}</span><span class="precio-colgado">${pesos(p.precio)}</span></button></li>`; }).join('');
// al deslizar el perchero las prendas se mecen
(() => { const g = $('ganchos'); let t = 0, x0 = g.scrollLeft; g.addEventListener('scroll', () => { const v = g.scrollLeft - x0; x0 = g.scrollLeft; if (Math.abs(v) < 2) return; g.style.setProperty('--empuje', `${Math.max(-5, Math.min(5, -v * .25))}deg`); g.classList.add('meciendo'); clearTimeout(t); t = setTimeout(() => g.classList.remove('meciendo'), 120); }, { passive: true }); })();

const LOOKS = [
  { nombre: 'Look 01 · Racing', foto: 'n/look-racing', desc: 'La chaqueta Racing Division con la gorra verde de parche.', lado: [['n/racing-frente', 'Racing Division'], ['n/gorra-verde', 'Gorra verde']], piezas: [['racing'], ['gorra-parche']] },
  { nombre: 'Look 02 · Asia Look', foto: 'n/look-japon', desc: 'El jersey Japón con el bucket negro lavado.', lado: [['n/japon-frente', 'Jersey Japón'], ['n/bucket-negro-lavado', 'Bucket negro']], piezas: [['japon'], ['bucket-lavado']] },
  { nombre: 'Look 03 · Metal', foto: 'n/look-rojo', desc: 'El hoodie Metal rojo con la gorra hueso del cuervo.', lado: [['n/hoodie-rojo-frente', 'Hoodie Metal'], ['n/gorra-hueso', 'Gorra hueso']], piezas: [['hoodie-rojo'], ['gorra-cuervo']] },
  { nombre: 'Look 04 · Body', foto: 'n/look-body', desc: 'El body de manga larga con el bucket negro lavado.', lado: [['n/body-frente', 'Body'], ['n/bucket-negro-lavado', 'Bucket negro']], piezas: [['body'], ['bucket-lavado']] },
  { nombre: 'Look 05 · Gótico', foto: 'n/look-azul', desc: 'El hoodie gótico azul con la camisilla lavada debajo.', lado: [['n/hoodie-azul-espalda', 'Hoodie azul'], ['n/camisilla-frente', 'Camisilla']], piezas: [['hoodie-azul'], ['camisilla']] },
  { nombre: 'Look 06 · Art Dept.', foto: 'n/look-arte', desc: 'La Art Department con la gorra verde de parche.', lado: [['n/arte-frente', 'Art Department'], ['n/gorra-verde', 'Gorra verde']], piezas: [['arte'], ['gorra-parche']] }
].filter(l => l.piezas.every(([id]) => PRODUCTOS.some(p => p.id === id)));
$('filaLooks').innerHTML = LOOKS.map((l, i) => `<button class="look" data-look="${i}" aria-pressed="false">${imagen(l.foto, '')}<span>${l.nombre}</span></button>`).join('');
vigilarImagenes($('filaLooks'));
function pintarLook(i) {
  const l = LOOKS[i]; $('filaLooks').classList.add('elegido');
  $('filaLooks').querySelectorAll('.look').forEach(b => b.setAttribute('aria-pressed', b.dataset.look == i));
  const total = l.piezas.reduce((s, [id]) => s + porId(id).precio, 0);
  lookActual = i;
  $('detalleLook').innerHTML = `<div class="collage" style="--filas:${l.lado.length}" role="button" tabindex="0" aria-label="Ver el ${l.nombre} completo"><div class="principal"><img src="${IMG(l.foto)}" alt="${l.nombre}"></div>${l.lado.map(([f, n]) => `<div><img src="${IMG(f)}" alt="${n}"><em>${n}</em></div>`).join('')}</div><div>
    <h3>${l.nombre}</h3><p class="desc">${l.desc}</p>
    <div class="piezas-look">${l.piezas.map(([id, c]) => { const p = porId(id); const col = c != null ? p.colores[c] : null; return `<button class="pieza-look" data-ver-pieza="${id}"><img src="${IMG(col ? col[3] : p.fotos[0])}" alt=""><span><b>${p.nombre}</b><small>${col ? col[2] + ' · ' : ''}${pesos(p.precio)}</small></span><span class="ver">VER PRENDA<svg class="chev" viewBox="0 0 24 24" aria-hidden="true"><path d="m9 5 7 7-7 7"/></svg></span></button>`; }).join('')}</div>
    <button class="btn negro" style="width:100%" data-agregar-look="${i}">AGREGAR EL LOOK · ${pesos(total)}</button>
    <p class="nota">Se agregan en talla M o única; puedes cambiarlas desde el carrito.</p></div>`;
}
// Tocar un look solo lo muestra abajo; desde abajo se abre el look completo (fotos) o cada prenda
let lookActual = 0;
$('filaLooks').addEventListener('click', e => {
  const b = e.target.closest('[data-look]'); if (!b) return; pintarLook(+b.dataset.look);
  const d = $('detalleLook').getBoundingClientRect(); if (d.top > innerHeight - 120) $('detalleLook').scrollIntoView({ behavior: sinMovimiento ? 'auto' : 'smooth', block: 'start' });
});
const abrirLookActual = () => { const l = LOOKS[lookActual]; conCarga([l.foto, ...l.lado.map(x => x[0])].map(IMG), () => abrirLook(lookActual)); };
$('detalleLook').addEventListener('click', e => {
  const pieza = e.target.closest('[data-ver-pieza]'); if (pieza) return verProducto(porId(pieza.dataset.verPieza));
  if (e.target.closest('.collage')) abrirLookActual();
});
$('detalleLook').addEventListener('keydown', e => { if ((e.key === 'Enter' || e.key === ' ') && e.target.classList.contains('collage')) { e.preventDefault(); abrirLookActual(); } });
if (LOOKS.length) pintarLook(0); else $('looks').hidden = true;
function agregarLook(i) {
  const claves = [];
  for (const [id, c] of LOOKS[i].piezas) {
    if (carrito.length >= 5) { avisar('Un pedido puede tener máximo 5 prendas.', null, null, { titulo: 'Carrito lleno', tipo: 'aviso' }); break; }
    const p = porId(id), talla = (Object.entries(p.tallas).find(([t, n]) => n > 0 && (t === 'M' || t === 'S/M' || t === 'Única')) || Object.entries(p.tallas).find(([, n]) => n > 0) || [])[0];
    if (!talla) continue;
    const item = nuevoItem(p, talla, c != null ? p.colores[c][2] : ''); if (c != null) item.foto = p.colores[c][3];
    carrito.push(item); claves.push(item.clave);
    servidorSimulado(item).then(() => { item.pendiente = false; p.tallas[talla]--; guardar(); pintarCarrito(); }).catch(() => quitar(item.clave));
  }
  if (!claves.length) return;
  pintarConteo(true);
  avisar(`${LOOKS[i].nombre} · ${claves.length} piezas`, 'DESHACER', () => claves.forEach(quitar), { titulo: 'Look agregado', tipo: 'ok', foto: LOOKS[i].foto, carrito: true });
}
enDoc('click', e => { const l = e.target.closest('[data-agregar-look]'); if (l) agregarLook(+l.dataset.agregarLook); });

const VITRINA = PRODUCTOS.filter(p => p.cat === 'Headwear').map(p => p.id);
const esGorra = p => /^gorra/i.test(p.nombre);
const nichoVitrina = (id, k) => { const p = porId(id), agotada = !Object.values(p.tallas).some(n => n > 0); const etq = agotada ? '' : p.sello && p.selloClase === 'rojo' ? p.sello : NUEVO.includes(id) ? 'Nuevo' : ''; return `<button class="nicho${agotada ? ' agotada' : ''}" data-vitrina="${id}" style="--d:${(k % 8 * .05).toFixed(2)}s" aria-label="${p.nombre}, ${pesos(p.precio)}${agotada ? ', agotada' : ''}">${etq ? `<span class="etq-vit ${p.selloClase === 'rojo' ? 'rojo' : ''}">${etq}</span>` : ''}<i class="foco" aria-hidden="true"><b></b><i class="ampolla"><svg viewBox="0 0 20 20"><path d="M8.3 1v6.4M11.7 1v6.4M8.3 7.4C6.4 9 6.3 13.6 8 14.6c1.1.6 1.1-4.2 2-4.2s.9 4.8 2 4.2c1.7-1 1.6-5.6-.3-7.2"/></svg></i></i><i class="cono" aria-hidden="true"></i><img src="${IMG('sola/' + p.fotos[0].slice(2))}" alt="" loading="lazy" decoding="async"><i class="brillo" aria-hidden="true"></i><i class="repisa" aria-hidden="true"></i><span class="rotulo"><b>${p.nombre}</b><span>${agotada ? 'Agotada' : precioHtml(p)}</span></span></button>`; };
if (!VITRINA.length) $('vitrina').hidden = true;
$('mueble').innerHTML = VITRINA.map(nichoVitrina).join('');
// completa la última repisa con huecos vacíos según cuántas columnas tenga el mueble en esta pantalla
function rellenarRepisa() {
  const m = $('mueble'); if (!m) return;
  m.querySelectorAll('.hueco').forEach(h => h.remove());
  const cols = getComputedStyle(m).gridTemplateColumns.split(' ').filter(Boolean).length || 1;
  const n = m.querySelectorAll('.nicho').length, faltan = (cols - n % cols) % cols;
  m.insertAdjacentHTML('beforeend', '<span class="nicho hueco" aria-hidden="true"><i class="foco"><b></b><i class="ampolla"><svg viewBox="0 0 20 20"><path d="M8.3 1v6.4M11.7 1v6.4M8.3 7.4C6.4 9 6.3 13.6 8 14.6c1.1.6 1.1-4.2 2-4.2s.9 4.8 2 4.2c1.7-1 1.6-5.6-.3-7.2"/></svg></i></i><i class="espacio"></i><i class="repisa"></i><span class="rotulo"><b>&nbsp;</b><span>&nbsp;</span></span></span>'.repeat(faltan));
  // la primera y la última pieza de cada repisa llevan los soportes
  m.querySelectorAll('.nicho').forEach((el, i) => { el.classList.toggle('ini', i % cols === 0); el.classList.toggle('fin', i % cols === cols - 1); });
}
rellenarRepisa(); enVentana('resize', rellenarRepisa);
// filtros de la vitrina: todo, gorras o buckets
(() => {
  const gorras = VITRINA.filter(id => esGorra(porId(id))).length, buckets = VITRINA.length - gorras;
  const caja = $('vitFiltros'); if (!gorras || !buckets) { caja.hidden = true; return; }
  const OPC = [['todo', 'Todo', VITRINA.length], ['gorras', 'Gorras', gorras], ['buckets', 'Buckets', buckets]];
  caja.innerHTML = OPC.map(([v, t, n], i) => `<button type="button" data-vfiltro="${v}" aria-pressed="${i === 0}">${t}<span>${n}</span></button>`).join('');
  caja.addEventListener('click', e => {
    const b = e.target.closest('[data-vfiltro]'); if (!b || b.getAttribute('aria-pressed') === 'true') return;
    caja.querySelectorAll('[data-vfiltro]').forEach(x => x.setAttribute('aria-pressed', x === b));
    const f = b.dataset.vfiltro, lista = VITRINA.filter(id => f === 'todo' || (f === 'gorras') === esGorra(porId(id)));
    const m = $('mueble'); m.classList.add('cambiando');
    setTimeout(() => { m.innerHTML = lista.map(nichoVitrina).join(''); rellenarRepisa(); m.classList.remove('cambiando'); }, 220);
  });
})();

// escenario con transición: la pieza "sale" de su lugar (View Transitions si el navegador la tiene)
let escOrigen = null;
const sinMovimiento = matchMedia('(prefers-reduced-motion: reduce)').matches;
/* desplazamiento suave propio: acelera, viaja y frena (no salta de golpe); se cancela si el usuario mueve la rueda o el dedo */
let viajeId = 0;
function irSuave(destino, extra = 0) {
  const el = typeof destino === 'string' ? document.querySelector(destino) : destino;
  const cab = document.querySelector('header')?.offsetHeight || 72;
  const y0 = scrollY, y1 = el ? Math.max(0, el.getBoundingClientRect().top + scrollY - cab - 8 + extra) : Math.max(0, extra);
  const d = y1 - y0; if (Math.abs(d) < 2) return;
  if (sinMovimiento) { scrollTo(0, y1); return; }
  const dur = Math.min(1500, Math.max(650, 420 + Math.sqrt(Math.abs(d)) * 14)), t0 = performance.now(), id = ++viajeId;
  const ease = t => t < .5 ? 8 * t ** 4 : 1 - (-2 * t + 2) ** 4 / 2;
  const parar = () => { viajeId++; quitar(); };
  const quitar = () => ['wheel', 'touchstart', 'keydown'].forEach(ev => removeEventListener(ev, parar));
  ['wheel', 'touchstart', 'keydown'].forEach(ev => enVentana(ev, parar, { passive: true, once: true }));
  document.documentElement.style.scrollBehavior = 'auto';
  (function paso(t) {
    if (id !== viajeId) return;
    const k = Math.min(1, (t - t0) / dur); scrollTo(0, y0 + d * ease(k));
    if (k < 1) requestAnimationFrame(paso); else quitar();
  })(t0);
}
enDoc('click', e => {
  const a = e.target.closest('a[href^="#"]'); if (!a || e.defaultPrevented || a.hasAttribute('data-filtro') || a.hasAttribute('data-cuenta') || a.hasAttribute('data-cookies') || a.hasAttribute('data-a11y')) return;
  const h = a.getAttribute('href'); if (h.length < 2) return; const el = document.querySelector(h); if (!el) return;
  e.preventDefault(); if (a.hasAttribute('data-cerrar')) cerrar(); if (typeof cerrarProducto === 'function' && pdpAbierta) cerrarProducto();
  setTimeout(() => irSuave(el), a.closest('#menu, .mega, #pdp') ? 220 : 0);
  try { history.replaceState(history.state, '', h); } catch (er) {}
});
function transicion(fn) { if (document.startViewTransition && !sinMovimiento) { try { return document.startViewTransition(fn); } catch (e) {} } fn(); return null; }
function abrirEscenario(origen, cfg) { conCarga(fuentesDe(cfg.visual), () => abrirEscenarioYa(origen, cfg)); }
function abrirEscenarioYa(origen, cfg) {
  escOrigen = { img: origen, foco: document.activeElement };
  const montar = () => {
    if (origen) origen.style.viewTransitionName = '';
    const esc = $('escenario'); esc.classList.toggle('vitrina-modo', !!cfg.vitrina);
    $('escVisual').innerHTML = cfg.visual; $('escSobre').textContent = cfg.sobre; $('escTitulo').textContent = cfg.titulo;
    $('escPrecio').innerHTML = cfg.precio; $('escNota').textContent = cfg.nota; $('escAcciones').innerHTML = cfg.acciones;
    const d = $('escVisual').querySelector('[data-destino]'); if (d) d.style.viewTransitionName = 'pieza';
    esc.hidden = false; document.body.style.overflow = 'hidden';
  };
  if (origen) origen.style.viewTransitionName = 'pieza';
  const vt = transicion(montar);
  const enfocar = () => $('escCerrar').focus({ preventScroll: true });
  vt ? vt.finished.then(enfocar, enfocar) : enfocar();
}
function cerrarEscenario(rapido) {
  const esc = $('escenario'); if (esc.hidden) return;
  const o = escOrigen, d = $('escVisual').querySelector('[data-destino]');
  const desmontar = () => { if (d) d.style.viewTransitionName = ''; esc.hidden = true; document.body.style.overflow = ''; if (o && o.img && !rapido) o.img.style.viewTransitionName = 'pieza'; };
  const vt = rapido ? (desmontar(), null) : transicion(desmontar);
  const fin = () => { if (o && o.img) o.img.style.viewTransitionName = ''; if (!rapido && o && o.foco && o.foco.focus) o.foco.focus({ preventScroll: true }); };
  vt ? vt.finished.then(fin, fin) : fin();
}
// frente / espalda: botón claro y también tocando la prenda
function verCara(espalda) {
  const l = $('escVisual').querySelector('.lienzo'); if (!l) return;
  l.classList.toggle('espalda', espalda);
  $('escVisual').querySelectorAll('[data-ver]').forEach(b => b.setAttribute('aria-pressed', (b.dataset.ver === 'espalda') === espalda));
}
$('escCerrar').onclick = () => cerrarEscenario();
$('escenario').addEventListener('click', e => {
  if (e.target.id === 'escenario') cerrarEscenario();
  const v = e.target.closest('[data-ver]'); if (v) verCara(v.dataset.ver === 'espalda');
  const l = e.target.closest('.lienzo[data-girable]'); if (l) verCara(!l.classList.contains('espalda'));
});
// el perchero y la vitrina abren la misma página de producto que el resto de la tienda
const verProducto = p => conCarga((p.colores ? [fotoColor(p), atrasColor(p)] : p.fotos).filter(Boolean).map(IMG), () => abrirProducto(p));

/* ---------------- El drop: slider 3D infinito con física de resorte ---------------- */
(() => {
  const SL = [ // [id, frente, espalda, palabra, fondo, acento] (fondo gris neutro: la paleta es lima, negro y blanco)
    ['hoodie-azul', 'hoodie-azul-frente', 'hoodie-azul-espalda', 'COBALTO', '#efefed', '#1f4fb0'],
    ['racing', 'racing-frente', 'racing-espalda', 'RACING', '#efefed', '#c0392b'],
    ['buzo-japon', 'buzo-japon-frente', 'buzo-japon-espalda', 'ASIA', '#efefed', '#3a3934'],
    ['japon', 'japon-frente', 'japon-espalda', 'JAPÓN', '#efefed', '#22336e'],
    ['duelo', 'duelo-frente', 'duelo-espalda', 'DUELO', '#efefed', '#26231f'],
    ['kawaii', 'kawaii-frente', 'kawaii-espalda', 'CUERVO', '#efefed', '#5c4c7e']
  ];
  const TELA = { Buzos: 'Felpa perchada pesada<br>380 g · 100% algodón', Camisetas: 'Algodón peinado<br>220 g · fit oversize', Chaquetas: 'Nylon con forro de malla<br>cremallera metálica' };
  for (let k = SL.length - 1; k >= 0; k--) if (!porId(SL[k][0])) SL.splice(k, 1);
  const N = SL.length, sec = $('drop'), pista = $('dropPista');
  if (N < 3) { sec.hidden = true; return; }
  pista.innerHTML = SL.map(([id, f, b], i) => `<button class="drop-carta" data-dcarta="${i}" tabindex="-1" aria-label="${porId(id).nombre}"><span class="caras"><img class="f" src="${IMG('sola/' + f)}" alt="" decoding="async" draggable="false"><img class="b" src="${IMG('sola/' + b)}" alt="" loading="lazy" decoding="async" draggable="false"></span></button>`).join('');
  $('dropPuntos').innerHTML = SL.map(([id, f], i) => `<button data-dpunto="${i}" aria-label="${porId(id).nombre}" aria-pressed="false"><img src="${IMG('sola/' + f)}" alt="" loading="lazy"></button>`).join('');
  $('dropTotal').textContent = String(N).padStart(2, '0');
  const cartas = [...pista.children];
  let pos = 0, vel = 0, meta = 0, actual = -1, talla = null, anim = 0, arr = null, quieto = true;
  const mod = (n, m) => ((n % m) + m) % m;
  const paso = () => pista.clientWidth * (innerWidth <= 600 ? .58 : .27);
  const mezcla = (a, b, t) => { const h = x => [1, 3, 5].map(k => parseInt(x.slice(k, k + 2), 16)); const A = h(a), B = h(b); return `rgb(${A.map((v, k) => Math.round(v + (B[k] - v) * t)).join(',')})`; };
  function pintar() {
    const w = paso();
    cartas.forEach((c, i) => {
      let d = mod(i - pos + N / 2, N) - N / 2; const ad = Math.abs(d);
      const esc = ad < 1 ? 1 - ad * .36 : Math.max(.46, .64 - (ad - 1) * .18);
      c.style.transform = `translate(-50%,-50%) translate3d(${d * w}px,${ad * 14}px,${-ad * 160}px) rotateY(${Math.max(-40, Math.min(40, -d * 24))}deg) scale(${esc})`;
      c.style.opacity = ad > 2.3 ? 0 : ad > 1.6 ? (2.3 - ad) / .7 : 1;
      c.style.zIndex = 100 - Math.round(ad * 10);
      c.style.filter = ad > .5 ? `saturate(${1 - Math.min(ad, 1.5) * .25})` : '';
    });
    const b = Math.floor(pos), t = pos - b;
    sec.style.setProperty('--fondo', mezcla(SL[mod(b, N)][4], SL[mod(b + 1, N)][4], t));
    $('dropPalabra').style.setProperty('--px', `${-(pos - Math.round(pos)) * 160}px`);
    const i = mod(Math.round(pos), N);
    if (i !== actual) elegir(i);
  }
  function elegir(i) {
    if (actual >= 0) cartas[actual].classList.remove('girada'); $('dropGirar').setAttribute('aria-pressed', 'false'); $('dropGirarTxt').textContent = 'VER ESPALDA';
    actual = i; talla = null;
    const [id, , , palabra, , ac] = SL[i], p = porId(id), pal = $('dropPalabra'), color = p.edicion ? `Edición de ${p.edicion[0]} · quedan ${p.edicion[1]}` : 'Pieza única, numerada';
    pal.classList.add('cambia'); setTimeout(() => { pal.textContent = palabra; pal.classList.remove('cambia'); }, 150);
    sec.style.setProperty('--acento', ac);
    $('dropCat').textContent = `${p.cat} · oversize`; $('dropNombre').textContent = p.nombre;
    $('dropPrecio').innerHTML = p.antes ? `<s style="color:#8b8b88;font-weight:500;margin-right:8px">${pesos(p.antes)}</s><span style="color:var(--negro);font-weight:800">${pesos(p.precio)}</span>` : pesos(p.precio);
    $('dropColor').textContent = color; $('dropTela').innerHTML = TELA[p.cat] || '';
    $('dropTallas').innerHTML = Object.entries(p.tallas).map(([t, n]) => `<button data-dtalla="${t}" ${n ? '' : 'disabled'} aria-pressed="false" aria-label="Talla ${t}${n ? '' : ', agotada'}">${t}</button>`).join('');
    $('dropPuntos').querySelectorAll('button').forEach((b, k) => b.setAttribute('aria-pressed', k === i));
    $('dropN').textContent = String(i + 1).padStart(2, '0'); $('dropLinea').style.left = `${i / N * 100}%`; $('dropLinea').style.width = `${100 / N}%`;
    cartas.forEach((c, k) => c.tabIndex = k === i ? 0 : -1);
    $('dropVivo').textContent = `${p.nombre}, ${color}, ${pesos(p.precio)}. ${i + 1} de ${N}.`;
  }
  function bucle() {
    if (!arr) { vel += (meta - pos) * .085; vel *= .74; pos += vel; }
    pintar();
    if (!arr && Math.abs(meta - pos) < .0008 && Math.abs(vel) < .0008) { pos = meta; pintar(); anim = 0; return; }
    anim = requestAnimationFrame(bucle);
  }
  const mover = () => { if (!anim) anim = requestAnimationFrame(bucle); };
  const ir = d => { meta = Math.round(meta) + d; mover(); };
  const irA = i => { const d = mod(i - Math.round(meta) + N / 2, N) - N / 2; meta = Math.round(meta) + d; mover(); };
  pista.addEventListener('pointerdown', e => {
    if (e.button) return;
    arr = { x: e.clientX, y: e.clientY, p0: pos, t: performance.now(), ult: e.clientX, v: 0, movio: false, id: e.pointerId };
  });
  enVentana('pointermove', e => {
    if (!arr || e.pointerId !== arr.id) return;
    const dx = e.clientX - arr.x;
    if (!arr.movio) { if (Math.abs(dx) < 6) return; if (Math.abs(e.clientY - arr.y) > Math.abs(dx)) { arr = null; return; } arr.movio = true; pista.classList.add('arrastra'); try { pista.setPointerCapture(e.pointerId); } catch (er) {} }
    const now = performance.now(), dt = Math.max(1, now - arr.t);
    arr.v = arr.v * .6 + ((e.clientX - arr.ult) / dt) * .4; arr.t = now; arr.ult = e.clientX;
    pos = arr.p0 - dx / paso(); meta = pos; mover();
  });
  const soltar = e => {
    if (!arr || (e.pointerId != null && e.pointerId !== arr.id)) return;
    const a = arr; arr = null; pista.classList.remove('arrastra');
    if (a.movio) { meta = Math.round(pos - Math.max(-1.4, Math.min(1.4, a.v * 220 / paso()))); vel = 0; mover(); sec.dataset.arrastro = Date.now(); }
  };
  enVentana('pointerup', soltar); enVentana('pointercancel', soltar);
  pista.addEventListener('click', e => {
    if (Date.now() - (+sec.dataset.arrastro || 0) < 250) return;
    const c = e.target.closest('[data-dcarta]'); if (!c) return;
    const i = +c.dataset.dcarta; if (i === actual) girar(); else irA(i);
  });
  $('dropAnt').addEventListener('click', () => ir(-1)); $('dropSig').addEventListener('click', () => ir(1));
  $('dropPuntos').addEventListener('click', e => { const b = e.target.closest('[data-dpunto]'); if (b) irA(+b.dataset.dpunto); });
  sec.addEventListener('keydown', e => { if (e.target.closest('input')) return; if (e.key === 'ArrowLeft') { e.preventDefault(); ir(-1); } if (e.key === 'ArrowRight') { e.preventDefault(); ir(1); } });
  $('dropTallas').addEventListener('click', e => { const b = e.target.closest('[data-dtalla]'); if (!b) return; talla = b.dataset.dtalla; $('dropTallas').querySelectorAll('button').forEach(x => x.setAttribute('aria-pressed', x === b)); });
  $('dropAgregar').addEventListener('click', () => {
    const p = porId(SL[actual][0]);
    if (!talla) { const t = $('dropTallas'); t.classList.remove('pide'); void t.offsetWidth; t.classList.add('pide'); avisar('Elige tu talla para agregarla a la bolsa.', null, null, { titulo: 'Falta la talla', tipo: 'aviso' }); return; }
    if (agregar(p, talla)) marcarAgregado($('dropAgregar'));
  });
  $('dropVer').addEventListener('click', () => verProducto(porId(SL[actual][0])));
  function girar() { const g = cartas[actual].classList.toggle('girada'); $('dropGirar').setAttribute('aria-pressed', g); $('dropGirarTxt').textContent = g ? 'VER FRENTE' : 'VER ESPALDA'; }
  $('dropGirar').addEventListener('click', girar);
  $('dropGuia').addEventListener('click', () => { const p = porId(SL[actual][0]); conCarga(p.fotos.map(IMG), () => { abrirProducto(p); setTimeout(() => { const g = $('pdpGuiaDet'); if (g) { g.open = true; g.scrollIntoView({ behavior: 'smooth', block: 'center' }); } }, 350); }); });
  enVentana('resize', () => pintar());
  pintar();
})();
$('ganchos').addEventListener('click', e => {
  const b = e.target.closest('[data-perchero]'); if (!b) return;
  verProducto(porId(b.dataset.perchero));
});
$('mueble').addEventListener('click', e => {
  const b = e.target.closest('[data-vitrina]'); if (!b) return;
  // se enciende el bombillo de la pieza elegida (y se apaga el de la anterior) antes de abrirla
  document.querySelectorAll('#mueble .nicho.encendido').forEach(n => n !== b && n.classList.remove('encendido'));
  b.classList.add('encendido');
  setTimeout(() => verProducto(porId(b.dataset.vitrina)), 380);
});

/* ---------------- Encabezado: al bajar el cuervo se desliza a la derecha de las letras ---------------- */
const cab = $('cabecera'); let compacto = false, tTamb = null;
function medirLogo() {
  const logo = cab.querySelector('.logo'), ave = logo.querySelector('.ave-logo'), pal = logo.querySelector('.palabra-logo');
  const gap = parseFloat(getComputedStyle(logo).columnGap) || 10, w = innerWidth <= 1180 ? 0 : pal.offsetWidth;
  logo.style.setProperty('--dx', (w ? w + gap : 0) + 'px'); logo.style.setProperty('--dw', (w ? ave.offsetWidth + gap : 0) + 'px');
}
function revisarCab() {
  const c = scrollY > 140; if (c === compacto) return; compacto = c;
  medirLogo(); cab.classList.toggle('compacto', c);
  if (!sinMovimiento) { const cls = c ? 'tambalea-der' : 'tambalea-izq'; cab.classList.remove('tambalea-der', 'tambalea-izq'); clearTimeout(tTamb); tTamb = setTimeout(() => { void cab.offsetWidth; cab.classList.add(cls); tTamb = setTimeout(() => cab.classList.remove(cls), 1550); }, 0); }
}
enVentana('resize', medirLogo);
enVentana('scroll', revisarCab, { passive: true }); revisarCab();
// la franja de promoción se recoge mientras bajas y vuelve en cuanto subes un poco (o arriba del todo)
(function () {
  const franja = cab.querySelector('.franja');
  const medir = () => franja && cab.style.setProperty('--alto-franja', franja.offsetHeight + 'px');
  medir(); enVentana('resize', medir);
  let antes = scrollY;
  enVentana('scroll', () => {
    const y = scrollY, d = y - antes;
    if (Math.abs(d) < 8) return;
    cab.classList.toggle('sin-franja', d > 0 && y > 220);
    antes = y;
  }, { passive: true });
})();

/* ---------------- El cuervo escondido: si chocas contra el final, la página sube y lo deja ver ---------------- */
(function () {
  if (sinMovimiento) return;
  const pag = $('pagina'); let extra = 0, t = null;
  const alFinal = () => innerHeight + scrollY >= document.documentElement.scrollHeight - 2;
  const esc = $('escondido');
  // un chiste distinto cada vez que alguien llega hasta el fondo
  const CHISTES = [
    ['Hasta aquí llega la tienda.', 'Más abajo ya no hay nada.'],
    ['Shhh… aquí abajo duermo yo.', 'La ropa quedó allá arriba.'],
    ['¿Se te cayó algo? Aquí no hay nada.', 'Todo lo bueno está arriba.'],
    ['Bajaste tanto que me encontraste.', 'Ya que viniste, te acompaño a subir.'],
    ['Se nos acabó la ropa… por ahora.', 'El próximo drop viene pronto.']
  ];
  let chiste = -1;
  const ponerChiste = () => { let n; do { n = Math.floor(Math.random() * CHISTES.length); } while (n === chiste && CHISTES.length > 1); chiste = n; $('escGlobo').textContent = CHISTES[n][0]; $('escSub').textContent = CHISTES[n][1]; };
  // después de esconderse, no vuelve a salir de inmediato por la inercia de la rueda
  let calma = 0;
  const soltar = () => { clearTimeout(t); if (fijo || esc.classList.contains('visto')) calma = Date.now() + 1500; fijo = false; pag.classList.add('vuelve'); pag.style.transform = ''; extra = 0; setTimeout(() => { if (!extra) esc.classList.remove('visto'); }, 300); };
  // cuando aparece el cuervo se queda 2,3 s: ~1 s para despertarse en la hamaca y el resto para leer el chiste, aunque se siga girando la rueda (no se alarga);
  // si todavía no aparece, la página vuelve enseguida
  let fijo = false;
  const esperar = () => {
    if (fijo) return;
    clearTimeout(t);
    if (esc.classList.contains('visto')) { fijo = true; t = setTimeout(() => { fijo = false; soltar(); }, 2300); }
    else t = setTimeout(soltar, 220);
  };
  const empujar = d => {
    if (Date.now() < calma) return;
    extra = Math.min(230, extra + d * .55); pag.classList.remove('vuelve');
    pag.style.transform = `translateY(${-extra}px)`;
    // al aparecer, la página sube del todo (con rebote) para que se vea la hamaca completa aunque el empujón sea corto
    if (extra > 70 && !esc.classList.contains('visto')) { ponerChiste(); esc.classList.add('visto'); extra = 230; pag.classList.add('vuelve'); pag.style.transform = 'translateY(-230px)'; }
    esperar();
  };
  $('escSubir').addEventListener('click', () => { soltar(); scrollTo({ top: 0, behavior: 'smooth' }); });
  enVentana('wheel', e => { if (e.target.closest && e.target.closest('#chat, #pdp')) return; if (e.deltaY > 0 && alFinal() && !capa && $('escenario').hidden) empujar(Math.min(e.deltaY, 120)); else if (e.deltaY < 0 && extra) soltar(); }, { passive: true });
  let y0 = null;
  enVentana('touchstart', e => { y0 = alFinal() && !e.target.closest('#chat, #pdp') ? e.touches[0].clientY : null; }, { passive: true });
  enVentana('touchmove', e => { if (y0 == null || capa || !$('escenario').hidden) return; const d = y0 - e.touches[0].clientY; if (d > 0 && alFinal() && !esc.classList.contains('visto')) { extra = 0; empujar(d * 1.4); } }, { passive: true });
  enVentana('touchend', () => { if (extra) esperar(); y0 = null; }, { passive: true });
})();

/* ---------------- Arranque ---------------- */
const finInicio = tarea();
setTimeout(() => { pintarTienda(); finInicio(); }, 650);
$('rejilla').innerHTML = Array.from({ length: 8 }, esqueleto).join('');

const intro = $('intro');
if (document.documentElement.classList.contains('con-intro')) {
  const FRASES = ['Planchando las camisetas…', 'Colgando las prendas…', 'Cosiendo las etiquetas QR…', 'Despertando al cuervo…'];
  const imgs = [...document.querySelectorAll('.diapo img, .logo img')].slice(0, 10);
  let listas = 0, mostrado = 0, fin = false; const t0 = performance.now();
  imgs.forEach(im => { const ok = () => listas++; if (im.complete) ok(); else { im.loading = 'eager'; im.addEventListener('load', ok, { once: true }); im.addEventListener('error', ok, { once: true }); } });
  const quitarIntro = () => { if (fin) return; fin = true; try { sessionStorage.setItem('oc-intro', '1'); } catch (e) {} document.documentElement.classList.remove('con-intro'); intro.classList.add('fuera'); document.documentElement.classList.add('con-intro-salida'); setTimeout(() => intro.remove(), 900); };
  const tic = () => {
    if (fin) return; const tt = performance.now() - t0;
    const real = imgs.length ? listas / imgs.length : 1, tiempo = Math.min(1, Math.max(0, tt - 1200) / 1600);
    const meta = Math.min(real, tiempo) * 100 || (tt > 4500 ? 100 : 0);
    mostrado += (Math.max(meta, tt > 4500 ? 100 : 0) - mostrado) * .18; const v = Math.min(100, Math.round(mostrado + .4));
    $('introLleno').style.width = v + '%'; $('introPct').textContent = v + '%';
    $('introFrase').textContent = FRASES[Math.min(FRASES.length - 1, Math.floor(v / 26))];
    if (v >= 100) setTimeout(quitarIntro, 350); else requestAnimationFrame(tic);
  };
  requestAnimationFrame(tic); intro.addEventListener('click', quitarIntro);
} else intro.remove();

/* ---------------- Carga al abrir una prenda: espera sus fotos con el cuervo dibujándose ---------------- */
const FRASES_PRENDA = ['Sacando la prenda del perchero…', 'Desdoblando la prenda…', 'Buscando tu talla…'];
let nCarga = 0;
function conCarga(srcs, fn) {
  if (sinMovimiento) return fn();
  const cp = $('cargaPrenda'), yo = ++nCarga; $('cargaPrendaTxt').textContent = FRASES_PRENDA[yo % FRASES_PRENDA.length];
  cp.classList.add('activa');
  const espera = srcs.filter(Boolean).map(src => new Promise(ok => { const im = new Image(); im.onload = im.onerror = ok; im.src = src; (im.decode ? im.decode().then(ok, ok) : 0); }));
  Promise.race([Promise.all([...espera, new Promise(ok => setTimeout(ok, 750))]), new Promise(ok => setTimeout(ok, 4000))]).then(() => {
    if (yo !== nCarga) return; cp.classList.remove('activa'); fn();
  });
}
const fuentesDe = html => [...html.matchAll(/src="([^"]+)"/g)].map(m => m[1]);

/* ---------------- Página de producto (al tocar una prenda) ---------------- */
const LOOK_DE = { racing: 'n/look-racing', japon: 'n/look-japon', 'hoodie-rojo': 'n/look-rojo', body: 'n/look-body', 'hoodie-azul': 'n/look-azul', arte: 'n/look-arte' };
const FICHA = {
  Camisetas: { tela: 'Jersey de algodón peinado de alto gramaje (250 g)', specs: ['100% algodón', 'Alto gramaje', 'Fit oversize', 'Estampado en plastisol y alta densidad', 'QR único cosido en la etiqueta'], comp: ['100% algodón'] },
  Buzos: { tela: 'Felpa perchada pesada (400 g), suave por dentro', specs: ['Felpa perchada', 'Fit oversize', 'Capota doble', 'Bordado y estampado', 'QR único cosido en la etiqueta'], comp: ['80% algodón', '20% poliéster'] },
  Chaquetas: { tela: 'Tela técnica liviana con forro de malla', specs: ['Cremallera completa', 'Puños y bota en resorte', 'Estampado de alta densidad', 'Edición numerada', 'QR único cosido en la etiqueta'], comp: ['Exterior: 100% poliéster', 'Forro: 100% poliéster'] },
  Headwear: { tela: 'Dril de algodón lavado', specs: ['Bordado en relieve', 'Ajuste trasero', 'Copa estructurada suave', 'QR único cosido en la etiqueta'], comp: ['100% algodón'] }
};
const CUIDADOS = [['30°', 'Lava a máquina en ciclo delicado y agua fría'], ['✕', 'No uses secadora'], ['△', 'No uses blanqueador'], ['•', 'Plancha a temperatura baja, nunca sobre el estampado'], ['≈', 'No la retuerzas'], ['☀', 'Seca a la sombra']];
const ICO_PDP = {
  envio: '<svg viewBox="0 0 24 24"><path d="M3 7l9-4 9 4-9 4zM3 7v10l9 4 9-4V7M12 11v10"/></svg>',
  tiempo: '<svg viewBox="0 0 24 24"><circle cx="14" cy="12" r="7"/><path d="M14 8v4l3 2M2 9h4M3 12h3M2 15h4"/></svg>',
  cambio: '<svg viewBox="0 0 24 24"><path d="m9 6-5 6 5 6M15 6l5 6-5 6"/></svg>',
  pago: '<svg viewBox="0 0 24 24"><rect x="3" y="6" width="18" height="12" rx="1.5"/><path d="M3 10h18"/></svg>'
};
let pdpP = null, pdpTalla = null, pdpAbierta = false, pdpCant = 1, pdpObs = null;
const itemNum = id => 96000 + [...id].reduce((a, c) => (a * 31 + c.charCodeAt(0)) % 997, 7);
function pdpFotosHtml(p) {
  const fs = [[fotoColor(p), 'FRENTE'], [atrasColor(p), 'ESPALDA']].filter(f => f[0]);
  if (p.colgada) { fs[0] = ['n/' + p.colgada, 'FRENTE']; if (p.colgadaAtras) fs[1] = ['n/' + p.colgadaAtras, 'ESPALDA']; }
  if (LOOK_DE[p.id]) fs.splice(1, 0, [LOOK_DE[p.id], 'EN LA CALLE']);
  if (p.detalles) p.detalles.forEach((d, k) => fs.push(['n/' + d, k ? 'DETALLE DE LA ESPALDA' : 'DETALLE DEL FRENTE']));
  else fs.push([atrasColor(p) || fotoColor(p), 'DETALLE DEL ESTAMPADO', 'textura']);
  return fs.map(([f, t, c]) => `<figure class="pdp-foto ${c || ''}"><img src="${IMG(f)}" alt="${p.nombre}, ${t.toLowerCase()}"><figcaption>${t}</figcaption></figure>`).join('');
}
const PROMESAS = ['Tela firme que se siente pesada, no barata', 'Diseños con historia, hechos en Medellín', 'Aguanta uso, lavadas y calle sin deformarse', 'Numerada: nadie más tiene la tuya'];
/* tallas del producto sugerido: si hay una sola, una etiqueta como las del perchero; si hay varias, fichas para elegir */
/* talla única: en vez de un botón, la tirilla colgando que se mece; el botón oculto queda elegido para el carrito */
const tirillaUnica = (t, n, attr) => `<button type="button" hidden ${attr}="${t}" aria-pressed="${n > 0}"></button><span class="otro-etq etq-unica${n > 0 ? '' : ' agotada'}"><i aria-hidden="true"></i>${t === 'Única' ? 'Talla única' : 'Talla ' + t}${n > 0 ? '' : ' · agotada'}</span>`;
function tallasOtro(p) {
  const ts = Object.entries(p.tallas).filter(x => x[1]).map(([t]) => t);
  if (ts.length === 1) return `<input type="hidden" id="pdpOtroTalla" value="${ts[0]}"><span class="otro-etq"><i aria-hidden="true"></i>${ts[0] === 'Única' ? 'Talla única' : 'Talla ' + ts[0]}</span>`;
  return `<input type="hidden" id="pdpOtroTalla" value="${ts[0]}"><span class="otro-tallas" role="radiogroup" aria-label="Talla">${ts.map((t, i) => `<button type="button" role="radio" aria-checked="${i === 0}" data-otrotalla="${t}">${t}</button>`).join('')}</span>`;
}
function abrirProducto(p) {
  pdpLook = null; if ($('pdpCompT')) $('pdpCompT').textContent = 'Completa el look';
  pdpP = p; pdpCant = 1; const tallas = Object.entries(p.tallas), una = tallas.length === 1; pdpTalla = una ? tallas[0][0] : null;
  const f = FICHA[p.cat] || FICHA.Camisetas, look = LOOK_DE[p.id];
  const desc = p.antes ? Math.round((1 - p.precio / p.antes) * 100) : 0, nuevo = NUEVO.includes(p.id);
  // sugerido distinto cada vez: cualquier prenda de otra categoría que tenga tallas disponibles
  const candidatos = PRODUCTOS.filter(x => x.id !== p.id && x.cat !== p.cat && x.tallas && Object.values(x.tallas).some(n => n > 0));
  // primero una categoría al azar (así no salen siempre gorras, que son muchas) y luego una prenda de esa categoría
  const cats = [...new Set(candidatos.map(x => x.cat))], catSug = cats[Math.floor(Math.random() * cats.length)];
  const deCat = candidatos.filter(x => x.cat === catSug);
  const otro = deCat.length ? deCat[Math.floor(Math.random() * deCat.length)] : null;
  const comp = PRODUCTOS.filter(x => x.id !== p.id).sort((a, b) => (a.cat === p.cat) - (b.cat === p.cat)).slice(0, 8);
  const hoy = new Date(); hoy.setDate(hoy.getDate() + (hoy.getHours() >= 14 ? 1 : 0)); if (hoy.getDay() === 0) hoy.setDate(hoy.getDate() + 1);
  const despacho = hoy.toLocaleDateString('es-CO', { weekday: 'long', day: 'numeric', month: 'long' });
  $('pdpMigas').innerHTML = `Tienda / ${p.cat} / <b>${p.nombre}</b>`;
  $('pdpFotos').innerHTML = pdpFotosHtml(p);
  $('pdpInfo').innerHTML = `
    <div class="pdp-franja"><b>TELA PREMIUM |</b> Una vez la tocas, notas la diferencia<img src="/img/cuervo-blanco.webp" alt=""></div>
    <div class="pdp-cab"><div class="pdp-ref"><small>Ref. ${itemNum(p.id)} · ${p.cat}</small><button id="pdpCompartir" type="button"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3"/></svg>Copiar enlace</button></div>${(() => { const con = tallas.filter(([, n]) => n > 0); return tallas.length > 1 && con.length === 1 ? `<p class="pdp-solo">Disponible solo en talla ${con[0][0]}</p>` : ''; })()}<h1 id="pdpNombre">${p.nombre}</h1><div class="precio">${precioHtml(p)}</div>
      ${desc || nuevo ? `<div class="pdp-chips">${desc ? `<span class="rojo">${desc}% OFF</span>` : ''}${nuevo ? '<span>NUEVO</span>' : ''}</div>` : ''}
      ${p.edicion ? `<div class="ed"><i></i>Edición de ${p.edicion[0]} · quedan ${p.edicion[1]}</div>` : ''}</div>
    <div class="pdp-cuerpo">
      ${look ? '<p class="modelo">El modelo mide 1,80 m y tiene talla M.</p>' : ''}
      ${p.colores ? `<p class="pdp-etq">Color: <span id="pdpColor">${nombreColor(p)}</span></p><div class="pdp-colores" role="group" aria-label="Colores">${p.colores.map((c, i) => `<button data-pcolor="${i}" aria-pressed="${(colorDe[p.id] || 0) === i}" aria-label="${c[2]}" title="${c[2]}"><img src="${IMG(c[3])}" alt=""></button>`).join('')}</div>` : ''}
      <div class="pdp-tallas-cab"><p class="pdp-etq">Talla <span id="pdpTallaSel"></span></p>${p.cat !== 'Headwear' ? '<div class="pdp-ayuda-talla"><button id="pdpMiTalla" aria-expanded="false" aria-controls="pdpCalc">Encontrar mi talla</button><button id="pdpGuia">Guía de talla</button></div>' : ''}</div>
      ${p.cat !== 'Headwear' ? `<form class="pdp-calc" id="pdpCalc" hidden><p>Te sugerimos una talla según tu cuerpo y cómo te gusta que te quede.</p><div class="pdp-calc-campos"><label>Estatura (cm)<input name="alto" type="number" inputmode="numeric" min="140" max="210" placeholder="175" required></label><label>Peso (kg)<input name="peso" type="number" inputmode="numeric" min="35" max="160" placeholder="70" required></label><label>Me gusta<select name="ajuste"><option value="0">Como en la foto</option><option value="-1">Más ajustada</option><option value="1">Más holgada</option></select></label></div><button class="pdp-btn negro" type="submit">Ver mi talla</button><output id="pdpCalcRes" aria-live="polite"></output></form>` : ''}
      <div class="pdp-tallas"><div class="grupo" role="group" aria-label="Tallas">${una ? tirillaUnica(tallas[0][0], tallas[0][1], 'data-ptalla') : tallas.map(([t, n]) => `<button data-ptalla="${t}" ${n ? '' : 'disabled'} aria-pressed="false" aria-label="Talla ${t}${n ? '' : ', agotada'}">${t}</button>`).join('')}</div></div>
      <p id="pdpTallaInfo"${una ? ' hidden' : ''}>Elige tu talla. Las tachadas están agotadas.</p>
      <div class="pdp-compra"><div class="pdp-cant"><button data-pcant="-1" aria-label="Quitar una">−</button><output id="pdpCant" aria-live="polite">1</output><button data-pcant="1" aria-label="Agregar una">+</button></div><button class="pdp-btn negro" id="pdpAgregar">AGREGAR AL CARRITO</button></div>
      <button class="pdp-btn" id="pdpYa">COMPRAR AHORA</button>
      <p class="pdp-despacho"><svg viewBox="0 0 24 24"><path d="M2 6h12v10H2zM14 10h4l3 3v3h-7"/><circle cx="6" cy="17.5" r="1.8"/><circle cx="17" cy="17.5" r="1.8"/></svg>Se despacha el ${despacho}</p>
    </div>
    ${otro ? `<p class="pdp-interesa-t">Te puede interesar</p><div class="pdp-interesa"><a class="otro-ir" href="#" data-potro="${otro.id}" aria-label="Ver ${otro.nombre}"><img src="${IMG(fotoColor(otro))}" alt=""></a><div><a class="otro-ir otro-nombre" href="#" data-potro="${otro.id}"><b>${otro.nombre}</b></a>${tallasOtro(otro)}<span class="p">${pesos(otro.precio)}</span></div><button data-potroagr="${otro.id}">+ Agregar</button></div>` : ''}
    <p class="nota-ia pdp-nota-ia">Algunas imágenes pueden incluir elementos generados o editados con IA. <a href="/uso-ia">Más información</a></p>
    <ul class="pdp-promesas">${PROMESAS.map(t => `<li><img src="/img/cuervo-blanco.webp" alt="">${t}</li>`).join('')}</ul>
    <div class="pdp-cajas"><div><svg viewBox="0 0 24 24"><path d="M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6z"/></svg><p style="margin:0"><b>Garantía</b><span>Si llega con un defecto, te la cambiamos o te devolvemos el dinero.</span></p></div><div>${ICO_PDP.envio}<p style="margin:0"><b>Envíos</b><span>Gratis desde $250.000 a toda Colombia.</span></p></div></div>
    <div class="pdp-acor">
      <details open><summary>Sobre el producto</summary><div class="dentro"><p style="margin:0">${p.nota || ''} ${f.tela}.</p><h4>Especificaciones</h4><ul>${f.specs.map(x => `<li>${x}</li>`).join('')}</ul></div></details>
      <details><summary>Composición y cuidados</summary><div class="dentro"><h4 style="margin-top:0">Tela principal</h4><ul>${f.comp.map(x => `<li>${x}</li>`).join('')}</ul><h4>Cuidados</h4><ul class="cuidados">${CUIDADOS.map(([i, t]) => `<li><i>${i}</i>${t}</li>`).join('')}</ul></div></details>
      <details id="pdpGuiaDet"><summary>Guía de medidas</summary><div class="dentro">${p.cat === 'Headwear' ? 'Las gorras son talla única con ajuste trasero. Los buckets vienen en S/M (56–57 cm) y L/XL (58–60 cm).' : `<table class="pdp-guia"><tr><th>TALLA</th><th>PECHO</th><th>LARGO</th><th>MANGA</th></tr><tr><td>S</td><td>56 cm</td><td>70 cm</td><td>22 cm</td></tr><tr><td>M</td><td>59 cm</td><td>72 cm</td><td>23 cm</td></tr><tr><td>L</td><td>62 cm</td><td>74 cm</td><td>24 cm</td></tr><tr><td>XL</td><td>65 cm</td><td>76 cm</td><td>25 cm</td></tr></table><p style="margin:10px 0 0">Es fit oversize: si te gusta más ajustada, pide una talla menos.</p>`}</div></details>
    </div>
    <div class="pdp-iconos"><div><i><svg viewBox="0 0 24 24"><path d="M12 21v-7M7 9a5 5 0 1 1 10 0 4 4 0 0 1-2 7H9a4 4 0 0 1-2-7z"/></svg></i><span>${p.cat === 'Headwear' ? 'Algodón lavado' : 'Algodón premium'}</span></div><div><i><svg viewBox="0 0 24 24"><path d="M8 3 3 6l2 4 2-1v12h10V9l2 1 2-4-5-3a4 4 0 0 1-8 0z"/></svg></i><span>${p.cat === 'Headwear' ? 'Bordado' : 'Fit oversize'}</span></div><div><i>QR</i><span>Prenda verificable</span></div></div>`;
  $('pdpFija').innerHTML = `<img src="${IMG(fotoColor(p))}" alt=""><div><b>${p.nombre}</b><span>${precioHtml(p)} <span id="pdpFijaTalla">${pdpTalla ? '· ' + pdpTalla : ''}</span></span></div><button class="pdp-btn negro" data-pbarra>AGREGAR AL CARRITO</button>`;
  $('pdpBarra').innerHTML = `<span class="precio">${pesos(p.precio)}</span><button class="pdp-btn negro" data-pbarra>AGREGAR AL CARRITO</button>`;
  $('pdpCompleta').innerHTML = comp.map(x => { const ds = x.antes ? Math.round((1 - x.precio / x.antes) * 100) : 0; return `<button data-potro="${x.id}"><div class="f">${ds ? `<span style="background:var(--lima);color:var(--negro)">${ds}% OFF</span>` : NUEVO.includes(x.id) ? '<span>NUEVO</span>' : ''}<img src="${IMG(LOOK_DE[x.id] || fotoColor(x))}" alt="" loading="lazy">${atrasColor(x) ? `<img class="at" src="${IMG(atrasColor(x))}" alt="" loading="lazy">` : ''}</div><b>${x.nombre}</b><small>${precioHtml(x)}</small></button>`; }).join('');
  const d = $('pdp'); d.scrollTop = 0;
  pdpObs && pdpObs.disconnect(); pdpObs = new IntersectionObserver(([e]) => $('pdpFija').classList.toggle('ver', !e.isIntersecting && e.boundingClientRect.top < 0), { root: d, rootMargin: '-60px 0px 0px 0px' }); pdpObs.observe($('pdpAgregar'));
  if (!pdpAbierta) { pdpAbierta = true; d.classList.add('abierta'); d.setAttribute('aria-hidden', 'false'); document.body.classList.add('pdp-abierta'); try { history.pushState({ ...(history.state || {}), pdp: p.id }, '', '#prenda-' + p.id); } catch (e) {} }
  d.tabIndex = -1; setTimeout(() => d.focus({ preventScroll: true }), 60);
}
/* ---------------- Página de un Total look: cada pieza con su talla ---------------- */
let pdpLook = null, lookTallas = {}, lookCant = 1;
function abrirLook(i) {
  const l = LOOKS[i]; pdpLook = i; pdpP = null; lookCant = 1; lookTallas = {};
  const piezas = l.piezas.map(([id, c]) => ({ p: porId(id), c })), total = piezas.reduce((a, x) => a + x.p.precio, 0);
  piezas.forEach((x, k) => { const t = Object.entries(x.p.tallas); if (t.length === 1) lookTallas[k] = t[0][0]; });
  const fotoDe = x => x.c != null ? x.p.colores[x.c][3] : x.p.fotos[0];
  $('pdpMigas').innerHTML = `Tienda / Total looks / <b>${l.nombre}</b>`;
  $('pdpFotos').innerHTML = [[l.foto, 'EL LOOK'], ...piezas.map(x => [fotoDe(x), x.p.nombre.toUpperCase()]), ...piezas.filter(x => x.c == null && x.p.fotos[1]).map(x => [x.p.fotos[1], 'ESPALDA'])].slice(0, 4)
    .map(([f, t]) => `<figure class="pdp-foto"><img src="${IMG(f)}" alt="${t.toLowerCase()}"><figcaption>${t}</figcaption></figure>`).join('');
  $('pdpInfo').innerHTML = `
    <div class="pdp-franja"><b>TOTAL LOOK |</b> Todas las piezas en un solo clic<img src="/img/cuervo-blanco.webp" alt=""></div>
    <div class="pdp-cab"><small>${piezas.length} piezas</small><h1 id="pdpNombre">${l.nombre.replace(/^Look \d+ · /, 'Total look ')}</h1><div class="precio">${pesos(total)}</div><p style="margin:8px 0 0;color:#565654;font-size:14.5px">${l.desc}</p></div>
    <div class="pdp-cuerpo">
      ${piezas.map((x, k) => { const t = Object.entries(x.p.tallas); return `<div class="look-pieza"><img src="${IMG(fotoDe(x))}" alt=""><div><p class="pdp-etq">${x.p.nombre}${x.c != null ? ` <span>· ${x.p.colores[x.c][2]}</span>` : ''} <span>(talla) <b id="lt${k}">${lookTallas[k] || ''}</b></span></p>
        <div class="pdp-tallas"><div class="grupo" role="group" aria-label="Talla de ${x.p.nombre}">${t.map(([tt, n]) => `<button data-ltalla="${k}|${tt}" ${n ? '' : 'disabled'} aria-pressed="${lookTallas[k] === tt}" aria-label="Talla ${tt}${n ? '' : ', agotada'}">${tt}</button>`).join('')}</div></div></div></div>`; }).join('')}
      <p id="pdpTallaInfo">Elige la talla de cada pieza.</p>
      <div class="pdp-compra"><div class="pdp-cant"><button data-lcant="-1" aria-label="Quitar uno">−</button><output id="lCant">1</output><button data-lcant="1" aria-label="Agregar uno">+</button></div><button class="pdp-btn negro" id="pdpAgregar">AGREGAR AL CARRITO</button></div>
      <button class="pdp-btn" id="lYa">COMPRAR AHORA</button>
    </div>
    <p class="nota-ia pdp-nota-ia">Algunas imágenes pueden incluir elementos generados o editados con IA. <a href="/uso-ia">Más información</a></p>
    <ul class="pdp-promesas">${PROMESAS.map(t => `<li><img src="/img/cuervo-blanco.webp" alt="">${t}</li>`).join('')}</ul>
    <div class="pdp-cajas"><div><svg viewBox="0 0 24 24"><path d="M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6z"/></svg><p style="margin:0"><b>Garantía</b><span>Si llega con un defecto, te la cambiamos o te devolvemos el dinero.</span></p></div><div>${ICO_PDP.envio}<p style="margin:0"><b>Envíos</b><span>Este look ya pasa de $250.000: envío gratis.</span></p></div></div>`;
  $('pdpFija').innerHTML = `<img src="${IMG(l.foto)}" alt=""><div><b>${l.nombre}</b><span>${pesos(total)} · ${piezas.length} piezas</span></div><button class="pdp-btn negro" data-pbarra>AGREGAR AL CARRITO</button>`;
  $('pdpBarra').innerHTML = `<span class="precio">${pesos(total)}</span><button class="pdp-btn negro" data-pbarra>AGREGAR AL CARRITO</button>`;
  $('pdpCompleta').innerHTML = LOOKS.map((x, k) => k === i ? '' : `<button data-plook="${k}"><div class="f"><img src="${IMG(x.foto)}" alt="" loading="lazy"></div><b>${x.nombre}</b><small>${pesos(x.piezas.reduce((a, [id]) => a + porId(id).precio, 0))}</small></button>`).join('');
  if ($('pdpCompT')) $('pdpCompT').textContent = 'Más total looks';
  const d = $('pdp'); d.scrollTop = 0;
  pdpObs && pdpObs.disconnect(); pdpObs = new IntersectionObserver(([e]) => $('pdpFija').classList.toggle('ver', !e.isIntersecting && e.boundingClientRect.top < 0), { root: d, rootMargin: '-60px 0px 0px 0px' }); pdpObs.observe($('pdpAgregar'));
  if (!pdpAbierta) { pdpAbierta = true; d.classList.add('abierta'); d.setAttribute('aria-hidden', 'false'); document.body.classList.add('pdp-abierta'); try { history.pushState({ ...(history.state || {}), pdp: 'look' + i }, '', '#look-' + (i + 1)); } catch (e) {} }
  d.tabIndex = -1; setTimeout(() => d.focus({ preventScroll: true }), 60);
}
$('pdp').addEventListener('click', e => {
  if (pdpLook == null || pdpP) return; const l = LOOKS[pdpLook];
  const t = e.target.closest('[data-ltalla]');
  if (t) { const [k, tt] = t.dataset.ltalla.split('|'); lookTallas[k] = tt; t.parentElement.querySelectorAll('button').forEach(b => b.setAttribute('aria-pressed', b === t)); $('lt' + k).textContent = tt; const faltan = l.piezas.length - Object.keys(lookTallas).length; $('pdpTallaInfo').textContent = faltan ? `Falta la talla de ${faltan} ${faltan === 1 ? 'pieza' : 'piezas'}.` : 'Listo: todas las tallas elegidas.'; return; }
  const q = e.target.closest('[data-lcant]'); if (q) { lookCant = Math.max(1, Math.min(Math.floor(5 / l.piezas.length) || 1, lookCant + +q.dataset.lcant)); $('lCant').textContent = lookCant; return; }
  const ot = e.target.closest('[data-plook]'); if (ot) { abrirLook(+ot.dataset.plook); return; }
  const ya = e.target.closest('#lYa');
  if (ya || e.target.closest('#pdpAgregar, [data-pbarra]')) {
    if (Object.keys(lookTallas).length < l.piezas.length) { avisar('Elige la talla de cada prenda del look antes de agregarlo.', null, null, { titulo: 'Faltan tallas', tipo: 'aviso' }); $('pdpTallaInfo').classList.add('falta'); const b = $('pdpAgregar'); b.classList.remove('pide'); void b.offsetWidth; b.classList.add('pide'); $('pdpTallaInfo').textContent = 'Elige la talla de cada pieza para agregar el look.'; $('pdpTallaInfo').scrollIntoView({ behavior: 'smooth', block: 'center' }); return; }
    if (carrito.length + l.piezas.length * lookCant > 5) { avisar('Un pedido puede tener máximo 5 prendas.', null, null, { titulo: 'Carrito lleno', tipo: 'aviso' }); return; }
    const claves = [];
    for (let n = 0; n < lookCant; n++) l.piezas.forEach(([id, c], k) => { const p = porId(id), item = nuevoItem(p, lookTallas[k], c != null ? p.colores[c][2] : ''); if (c != null) item.foto = p.colores[c][3]; item.pendiente = false; carrito.push(item); claves.push(item.clave); });
    guardar(); pintarConteo(true); pintarCarrito();
    avisar(`${l.nombre} · ${claves.length} piezas`, 'DESHACER', () => claves.forEach(quitar), { titulo: 'Look agregado', tipo: 'ok', foto: l.foto, carrito: true });
    if (ya) { cerrarProducto(); setTimeout(() => abrir('carrito'), 350); }
  }
});
function cerrarProducto(desdeHistorial) {
  pdpLook = null; if ($('pdpCompT')) $('pdpCompT').textContent = 'Completa el look';
  if (!pdpAbierta) return; pdpAbierta = false;
  const d = $('pdp'); d.classList.remove('abierta'); d.setAttribute('aria-hidden', 'true'); document.body.classList.remove('pdp-abierta');
  if (!desdeHistorial) { try { if (history.state && history.state.pdp) history.back(); } catch (e) {} }
}
enVentana('popstate', () => { if (pdpAbierta) cerrarProducto(true); });
// zoom: el punto bajo el cursor queda fijo y la foto se recorre moviendo el mouse
function pdpOrigen(foto, e) { const r = foto.getBoundingClientRect(), img = foto.querySelector('img'), ir = img.offsetWidth ? { l: img.offsetLeft, t: img.offsetTop, w: img.offsetWidth, h: img.offsetHeight } : { l: 0, t: 0, w: r.width, h: r.height };
  const x = Math.max(0, Math.min(1, (e.clientX - r.left - ir.l) / ir.w)), y = Math.max(0, Math.min(1, (e.clientY - r.top - ir.t) / ir.h)); img.style.transformOrigin = `${(x * 100).toFixed(1)}% ${(y * 100).toFixed(1)}%`; }
// cada columna se pega arriba si cabe en la pantalla; si es más alta, se pega por abajo, así las dos bajan con la misma rueda
function ajustarPega() {
  const pdp = $('pdp'); if (!pdp || !pdp.isConnected) return; // la tienda ya se desmontó
  const alto = pdp.clientHeight, arriba = 76;
  ['pdpFotos', 'pdpInfo'].forEach(id => { const el = $(id); el.style.setProperty('--pega', Math.min(arriba, alto - el.offsetHeight - 16) + 'px'); });
}
if ('ResizeObserver' in window) { const ro = new ResizeObserver(() => ajustarPega()); ro.observe($('pdpFotos')); ro.observe($('pdpInfo')); ro.observe($('pdp')); }
else enVentana('resize', ajustarPega);
$('pdpFotos').addEventListener('mousemove', e => { const f = e.target.closest('.pdp-foto.zoom'); if (f) pdpOrigen(f, e); });
$('pdpFotos').addEventListener('mouseleave', () => $('pdpFotos').querySelectorAll('.pdp-foto.zoom').forEach(f => f.classList.remove('zoom')));
$('pdpCerrar').onclick = () => cerrarProducto();
$('pdp').addEventListener('keydown', e => { if (e.key === 'Escape') cerrarProducto(); });
// sugerencia de talla: estatura manda, el peso y el gusto la mueven una talla
$('pdp').addEventListener('submit', e => {
  if (e.target.id !== 'pdpCalc') return; e.preventDefault();
  const p = pdpP, f = new FormData(e.target), alto = +f.get('alto'), peso = +f.get('peso'), ajuste = +f.get('ajuste');
  const res = $('pdpCalcRes');
  if (!(alto >= 140 && alto <= 210 && peso >= 35 && peso <= 160)) { res.textContent = 'Revisa la estatura (140 a 210 cm) y el peso (35 a 160 kg).'; return; }
  const orden = ['XS', 'S', 'M', 'L', 'XL', 'XXL'].filter(t => t in p.tallas);
  const imc = peso / ((alto / 100) ** 2);
  let i = alto < 168 ? 0 : alto < 178 ? 1 : alto < 187 ? 2 : 3;
  if (imc >= 27) i++; else if (imc < 19) i--;
  i += ajuste;
  const base = ['S', 'M', 'L', 'XL'];
  let sug = base[Math.max(0, Math.min(base.length - 1, i))];
  if (!orden.includes(sug)) sug = orden.reduce((a, t) => Math.abs(base.indexOf(t) - i) < Math.abs(base.indexOf(a) - i) ? t : a, orden[0]);
  const hay = p.tallas[sug] > 0;
  res.innerHTML = `Tu talla sugerida es <b>${sug}</b>.${hay ? ` <button type="button" data-sugerida="${sug}">Elegir ${sug}</button>` : ' Por ahora está agotada.'}<small>Es una guía: si estás entre dos tallas, mira la tabla de medidas.</small>`;
});
$('pdp').addEventListener('click', e => {
  const foto = e.target.closest('.pdp-foto');
  if (foto) { pdpOrigen(foto, e); foto.classList.toggle('zoom'); return; }
  const p = pdpP; if (!p) return;
  const c = e.target.closest('[data-pcolor]');
  if (c) { elegirColor(p.id, +c.dataset.pcolor); $('pdpFotos').innerHTML = pdpFotosHtml(p); $('pdpColor').textContent = nombreColor(p); $('pdp').querySelectorAll('[data-pcolor]').forEach(b => b.setAttribute('aria-pressed', b === c)); return; }
  const t = e.target.closest('[data-ptalla]');
  if (t) { pdpTalla = t.dataset.ptalla; $('pdpTallaInfo').classList.remove('falta'); $('pdp').querySelectorAll('[data-ptalla]').forEach(b => b.setAttribute('aria-pressed', b === t)); const n = p.tallas[pdpTalla]; $('pdpTallaInfo').textContent = n <= 2 ? `¡Solo quedan ${n} en talla ${pdpTalla}!` : `Talla ${pdpTalla} disponible`; $('pdpTallaSel').textContent = pdpTalla; $('pdpFijaTalla').textContent = '· ' + pdpTalla; return; }
  if (e.target.closest('#pdpMiTalla')) { const f = $('pdpCalc'), b = e.target.closest('#pdpMiTalla'); f.hidden = !f.hidden; b.setAttribute('aria-expanded', !f.hidden); if (!f.hidden) f.querySelector('input').focus(); return; }
  const tallaSug = e.target.closest('[data-sugerida]'); if (tallaSug) { const bt = $('pdp').querySelector(`[data-ptalla="${tallaSug.dataset.sugerida}"]`); if (bt && !bt.disabled) bt.click(); return; }
  if (e.target.closest('#pdpCompartir')) {
    const url = location.origin + '/prenda/' + p.id, b = e.target.closest('#pdpCompartir');
    const listo = () => { b.classList.add('ok'); b.lastChild.textContent = 'Enlace copiado'; setTimeout(() => { b.classList.remove('ok'); b.lastChild.textContent = 'Copiar enlace'; }, 1800); };
    (navigator.clipboard ? navigator.clipboard.writeText(url) : Promise.reject()).then(listo).catch(() => { prompt('Copia este enlace:', url); });
    return;
  }
  if (e.target.closest('#pdpGuia')) { const g = $('pdpGuiaDet'); g.open = true; g.scrollIntoView({ behavior: 'smooth', block: 'center' }); return; }
  const q = e.target.closest('[data-pcant]'); if (q) { pdpCant = Math.max(1, Math.min(5 - carrito.length || 1, pdpCant + +q.dataset.pcant)); $('pdpCant').textContent = pdpCant; return; }
  const ot = e.target.closest('[data-otrotalla]');
  if (ot) { $('pdpOtroTalla').value = ot.dataset.otrotalla; ot.parentElement.querySelectorAll('button').forEach(b => b.setAttribute('aria-checked', b === ot)); return; }
  const oa = e.target.closest('[data-potroagr]'); if (oa) { agregar(porId(oa.dataset.potroagr), $('pdpOtroTalla').value); return; }
  const car = e.target.closest('[data-pcar]'); if (car) { const c = $('pdpCompleta'); c.scrollBy({ left: c.clientWidth * .8 * +car.dataset.pcar, behavior: 'smooth' }); return; }
  const ya = e.target.closest('#pdpYa');
  if (ya || e.target.closest('#pdpAgregar, [data-pbarra]')) {
    if (!pdpTalla) { faltaTalla($('pdp').querySelector('.pdp-tallas'), $('pdpTallaInfo'), $('pdpAgregar')); return; }
    if (!p.tallas[pdpTalla]) return;
    let ok = false; for (let k = 0; k < pdpCant; k++) ok = agregar(p, pdpTalla) || ok;
    if (ok && !ya) document.querySelectorAll('#pdpAgregar, #pdp [data-pbarra]').forEach(marcarAgregado);
    if (pdpCant > 1) { const av = $('avisos'); while (av.children.length > 1) av.firstElementChild.remove(); const sp = av.lastElementChild && av.lastElementChild.querySelector('.a-txt span'); if (sp) sp.textContent += ` · ${pdpCant} unidades`; }
    if (ya) { cerrarProducto(); setTimeout(() => abrir('carrito'), 350); }
    return;
  }
  const o = e.target.closest('[data-potro]'); if (o) { e.preventDefault(); const q = porId(o.dataset.potro); conCarga((q.colores ? [fotoColor(q), atrasColor(q)] : q.fotos).map(IMG), () => abrirProducto(q)); }
});

/* ---------------- Scroll como en El Rincón Dulce: barra de secciones, aparecer, carruseles solos, carrito flotante ---------------- */
(function () {

  // el logo sube al inicio con desplazamiento suave
  document.querySelector('.logo').addEventListener('click', e => { e.preventDefault(); irSuave(null, 0); });

  // las secciones aparecen al entrar en pantalla
  if (!sinMovimiento && 'IntersectionObserver' in window) {
    const io = new IntersectionObserver(es => es.forEach(en => { if (en.isIntersecting) { en.target.classList.add('ver'); io.unobserve(en.target); } }), { rootMargin: '0px 0px -8% 0px' });
    const marcarRevela = (els, paso) => els.forEach((el, k) => { if (el.getBoundingClientRect().top < innerHeight * .9) return; el.classList.add('revela'); el.style.setProperty('--rd', (k * paso).toFixed(2) + 's'); io.observe(el); });
    marcarRevela([...document.querySelectorAll('main .cabeza, .marca-intro .wrap > *, .verificar .wrap > *, .faq .wrap > *, .mueble, .chips')], 0);
    // las prendas del perchero no se animan: tienen que quedar siempre colgadas del tubo
    setTimeout(() => ['#filaLooks > *', '#rejilla > *'].forEach(sel => marcarRevela([...document.querySelectorAll(sel)].slice(0, 8), .07)), 400);
  }

  // carruseles: puntos, y avanzan solos cada 4 s mientras se ven (se pausan al tocarlos o con el mouse encima)
  function carrusel(id, ms) {
    const r = $(id); if (!r) return;
    const d = document.createElement('div'); d.className = 'puntos-car'; d.setAttribute('aria-label', 'Posición del carrusel');
    (r.closest('.colgador') || r).after(d);
    const paso = () => { const it = r.children; return it[1] ? it[1].offsetLeft - it[0].offsetLeft : r.clientWidth; };
    const paradas = () => Math.max(1, Math.ceil((r.scrollWidth - r.clientWidth - 2) / paso()) + 1);
    const cual = () => r.scrollLeft + r.clientWidth >= r.scrollWidth - 4 ? paradas() - 1 : Math.round(r.scrollLeft / paso());
    const ir = i => { const n = paradas(); i = ((i % n) + n) % n; r.scrollTo({ left: i * paso(), behavior: sinMovimiento ? 'auto' : 'smooth' }); };
    const sync = () => { const n = paradas(), c = Math.min(n - 1, cual());
      if (d.children.length !== n) d.innerHTML = Array.from({ length: n }, (_, i) => `<button type="button" data-i="${i}" aria-label="Ir a la posición ${i + 1}"></button>`).join('');
      [...d.children].forEach((b, i) => b.setAttribute('aria-current', i === c)); d.hidden = n < 2; };
    let espera = 0, encima = false, visible = false;
    const pausa = () => { espera = Date.now() + 8000; };
    ['pointerdown', 'touchstart', 'focusin', 'wheel'].forEach(ev => r.addEventListener(ev, pausa, { passive: true }));
    r.addEventListener('pointerenter', e => { if (e.pointerType === 'mouse') encima = true; });
    r.addEventListener('pointerleave', () => { encima = false; });
    d.addEventListener('click', e => { const b = e.target.closest('[data-i]'); if (b) { pausa(); ir(+b.dataset.i); } });
    document.querySelectorAll(`[data-carril="${id}"]`).forEach(b => b.addEventListener('click', pausa));
    r.addEventListener('scroll', () => requestAnimationFrame(sync), { passive: true });
    enVentana('resize', sync); new MutationObserver(sync).observe(r, { childList: true }); sync();
    if ('IntersectionObserver' in window) new IntersectionObserver(([e]) => { visible = e.isIntersecting; }, { threshold: .4 }).observe(r);
    if (!sinMovimiento && ms) cadaTanto(() => { if (!visible || encima || document.hidden || Date.now() < espera || $('pdp').classList.contains('abierta')) return; ir(cual() + 1); }, ms);
  }
  carrusel('ganchos', 4500); carrusel('filaLooks', 0); // los looks avanzan con su propio paso (abajo)

  // Total looks: el look elegido va pasando solo y su detalle de abajo cambia con él.
  // Se pausa un rato al tocar un look o las flechas, y mientras el mouse está sobre el detalle.
  (function () {
    const fila = $('filaLooks'), det = $('detalleLook');
    if (!fila || !det || LOOKS.length < 2 || sinMovimiento) return;
    let espera = 0, leyendo = false, visible = false;
    const pausa = () => { espera = Date.now() + 15000; };
    ['pointerdown', 'touchstart', 'keydown'].forEach(ev => { fila.addEventListener(ev, pausa, { passive: true }); det.addEventListener(ev, pausa, { passive: true }); });
    document.querySelectorAll('[data-carril="filaLooks"]').forEach(b => b.addEventListener('click', pausa));
    det.addEventListener('pointerenter', e => { if (e.pointerType === 'mouse') leyendo = true; });
    det.addEventListener('pointerleave', () => { leyendo = false; });
    if ('IntersectionObserver' in window) new IntersectionObserver(([e]) => { visible = e.isIntersecting; }, { threshold: .35 }).observe(fila);
    cadaTanto(() => {
      if (!visible || leyendo || document.hidden || Date.now() < espera || $('pdp').classList.contains('abierta')) return;
      const i = (lookActual + 1) % LOOKS.length;
      pintarLook(i);
      det.animate?.([{ opacity: .35, transform: 'translateY(6px)' }, { opacity: 1, transform: 'none' }], { duration: 450, easing: 'ease-out' });
      // que el look elegido quede a la vista dentro de la fila
      const b = fila.querySelector(`[data-look="${i}"]`), base = fila.children[0];
      if (!b || !base) return;
      const x = b.offsetLeft - base.offsetLeft;
      if (x < fila.scrollLeft || x + b.offsetWidth > fila.scrollLeft + fila.clientWidth + 2) fila.scrollTo({ left: i === 0 ? 0 : x - (fila.clientWidth - b.offsetWidth), behavior: 'smooth' });
    }, 5000);
  })();

  // botón de volver arriba
  const arriba = $('arriba');
  arriba.onclick = () => irSuave(null, 0);
  enVentana('scroll', () => arriba.classList.toggle('ver', scrollY > innerHeight * 1.5), { passive: true });
})();

/* ---------------- Chat con el cuervo: respuestas automáticas (en el proyecto se conecta al backend o a WhatsApp) ---------------- */
(function () {
  const chat = $('chat'), btn = $('chatBtn'), msjs = $('chMsjs');
  const WHATSAPP = 'https://wa.me/?text=' + encodeURIComponent('Hola Origin Crow, necesito ayuda con ');
  const hora = () => new Date().toLocaleTimeString('es-CO', { hour: '2-digit', minute: '2-digit' });
  let historial = []; try { historial = JSON.parse(sessionStorage.getItem('oc-chat') || '[]'); } catch (e) {}
  const guardar = () => { try { sessionStorage.setItem('oc-chat', JSON.stringify(historial.slice(-40))); } catch (e) {} };
  $('chNuevo').innerHTML = NUEVO.slice(0, 6).map(id => { const p = porId(id); return `<button data-chat-prod="${id}"><img src="${IMG(fotoColor(p))}" alt="" loading="lazy"><span>${p.nombre.replace(/^(Camiseta|Gorra|Bucket) /, '')}</span></button>`; }).join('');
  chat.querySelectorAll('.ch-faq button i').forEach((i, k) => { i.textContent = ['#', '?', 'S', '$', 'QR'][k] || '·'; });

  // En el celular el chat ocupa toda la pantalla: la página de atrás se congela (si no, el dedo la mueve a ella
  // y no al chat) y el chat se ajusta a la parte visible cuando sale el teclado.
  let bloqueoY = null;
  const esMovilChat = () => matchMedia('(max-width: 560px)').matches;
  const bloquearPagina = () => {
    if (!esMovilChat() || bloqueoY != null) return;
    bloqueoY = scrollY;
    Object.assign(document.body.style, { position: 'fixed', top: `-${bloqueoY}px`, left: '0', right: '0', width: '100%' });
  };
  const soltarPagina = () => {
    if (bloqueoY == null) return;
    const y = bloqueoY; bloqueoY = null;
    Object.assign(document.body.style, { position: '', top: '', left: '', right: '', width: '' });
    scrollTo({ top: y, behavior: 'instant' });
  };
  const ajustarChat = () => {
    const vv = window.visualViewport; if (!vv || !chat.isConnected) return;
    chat.style.setProperty('--vvh', vv.height + 'px'); chat.style.setProperty('--vvt', vv.offsetTop + 'px');
  };
  if (window.visualViewport) { visualViewport.addEventListener('resize', ajustarChat); visualViewport.addEventListener('scroll', ajustarChat); }
  function abrirChat() { ajustarChat(); bloquearPagina(); chat.classList.add('abierto'); chat.setAttribute('aria-hidden', 'false'); btn.setAttribute('aria-expanded', 'true'); document.body.classList.add('chat-abierto'); $('chatBurbuja').classList.remove('ver'); if (historial.length) verChat(); }
  function cerrarChat() { soltarPagina(); chat.classList.remove('abierto'); chat.setAttribute('aria-hidden', 'true'); btn.setAttribute('aria-expanded', 'false'); document.body.classList.remove('chat-abierto'); btn.focus({ preventScroll: true }); }
  function verInicio() { chat.classList.remove('en-chat'); $('chInicio').hidden = false; $('chConv').hidden = true; tabs('inicio'); }
  function verChat() {
    chat.classList.add('en-chat'); $('chInicio').hidden = true; $('chConv').hidden = false; tabs('chat');
    if (!msjs.children.length) { msjs.innerHTML = '<div class="ch-dia">Hoy</div>'; if (historial.length) historial.forEach(m => pintar(m, true)); else responder('__inicio'); }
    setTimeout(() => $('chTexto').focus({ preventScroll: true }), 300); bajar();
  }
  const tabs = t => chat.querySelectorAll('[data-tab]').forEach(b => b.setAttribute('aria-selected', b.dataset.tab === t));
  const bajar = () => requestAnimationFrame(() => { const c = $('chConv'); c.scrollTo({ top: c.scrollHeight, behavior: sinMovimiento ? 'auto' : 'smooth' }); });

  function pintar(m, viejo) {
    let el;
    if (m.de === 'yo' || m.de === 'bot') {
      const prev = msjs.lastElementChild; el = document.createElement('div'); el.className = 'ch-m ' + m.de;
      if (m.de === 'bot' && !(prev && prev.classList.contains('bot'))) el.classList.add('primero');
      if (m.de === 'bot') el.innerHTML = m.html; else el.textContent = m.texto;
      const t = document.createElement('time'); t.textContent = m.hora; el.appendChild(t);
      if (m.de === 'bot' && prev && prev.classList.contains('primero') && prev.classList.contains('bot')) { /* el avatar va en el último de la racha */ prev.classList.remove('primero'); el.classList.add('primero'); }
    } else if (m.de === 'chips') { el = document.createElement('div'); el.className = 'ch-chips'; el.innerHTML = m.chips.map((c, i) => `<button style="animation-delay:${i * .05}s" data-chip-chat="${c}">${c}</button>`).join(''); }
    else if (m.de === 'prods') { el = document.createElement('div'); el.className = 'ch-prods'; el.innerHTML = m.ids.filter(id => porId(id)).map((id, i) => { const p = porId(id); return `<article style="animation-delay:${i * .07}s"><img src="${IMG(fotoColor(p))}" alt="" loading="lazy"><div><b>${p.nombre}</b><span>${pesos(p.precio)}</span><button data-chat-prod="${id}">VER Y ELEGIR TALLA</button></div></article>`; }).join(''); }
    if (viejo && m.de === 'chips') return; // las sugerencias viejas no se repiten
    msjs.appendChild(el); bajar();
  }
  function decir(m) { m.hora = hora(); historial.push(m); guardar(); pintar(m); }

  const norm = t => t.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
  const tiene = (t, ...ps) => ps.some(p => t.includes(p));
  const buscarProductos = t => {
    const palabras = norm(t).split(/[^a-z0-9]+/).filter(w => w.length > 2 && !['quiero', 'busco', 'tienen', 'una', 'unas', 'unos', 'para', 'algo', 'que', 'hay', 'con', 'del', 'los', 'las', 'ver', 'mas', 'muestrame', 'ayudame', 'encontrar', 'prenda', 'prendas'].includes(w));
    if (!palabras.length) return [];
    const SIN = { hoodie: 'buzo', hoodies: 'buzo', sudadera: 'buzo', buso: 'buzo', camisa: 'camis', camisas: 'camis', camiseta: 'camis', camisetas: 'camis', gorras: 'gorra', cachucha: 'gorra', sombrero: 'bucket', pescador: 'bucket', chaqueta: 'chaqueta', jersey: 'jersey', negra: 'negr', negro: 'negr', azul: 'azul', roja: 'roj', rojo: 'roj', blanca: 'hueso', blanco: 'hueso' };
    return PRODUCTOS.map(p => { const txt = norm([p.nombre, p.cat, p.nota, (p.colores || []).map(c => c[2]).join(' ')].join(' ')); const pts = palabras.reduce((a, w) => a + (txt.includes(SIN[w] || w) ? 1 : 0), 0); return [p.id, pts]; })
      .filter(x => x[1] > 0).sort((a, b) => b[1] - a[1]).slice(0, 4).map(x => x[0]);
  };
  const CHIPS = ['Ver lo nuevo', '¿Cómo sé mi talla?', '¿Dónde está mi pedido?', 'Hablar con alguien'];

  function respuesta(texto) {
    const t = norm(texto);
    if (texto === '__inicio') return [{ html: '¡Hola! Soy el cuervo de Origin Crow.\n¿Quieres ver lo nuevo de la colección o te ayudo con algo?' }, { chips: CHIPS }];
    if (/#?\d{4,}/.test(t) && tiene(t, 'pedido', '#', 'orden') || /^#?\d{4,6}$/.test(t.trim())) {
      const n = (t.match(/\d{4,}/) || ['1047'])[0];
      return [{ html: `Encontré el pedido <b>#${n}</b> (simulado):\n✓ Pagado · ✓ Empacado · <b>En camino</b> con Servientrega.\nLlega entre mañana y pasado mañana.` }, { chips: ['¿Puedo cambiar la talla?', 'Hablar con alguien'] }];
    }
    if (tiene(t, 'hola', 'quiubo', 'buenas', 'buenos', 'hey', 'que mas', 'q mas')) return [{ html: '¡Hola! ¿En qué te puedo ayudar hoy?' }, { chips: CHIPS }];
    if (tiene(t, 'gracias', 'listo', 'de una', 'perfecto', 'bacano', 'chimba')) return [{ html: '¡Con gusto! Aquí estoy para lo que necesites.' }];
    if (tiene(t, 'pedido', 'orden', 'compra', 'rastre', 'guia', 'donde esta', 'no me ha llegado', 'no ha llegado')) return [{ html: 'Claro. Pásame el número de tu pedido (te llegó al correo, algo como <b>#1047</b>) y te digo en qué va.' }];
    if (tiene(t, 'talla', 'medida', 'me queda', 'tallaje', 'grande', 'pequen', 'oversize')) return [{ html: 'Nuestras camisetas y buzos son <b>oversize</b>: si te gusta más ajustado, pide una talla menos.\n<table class="ch-tabla"><tr><th>TALLA</th><th>PECHO</th><th>LARGO</th></tr><tr><td>S</td><td>56 cm</td><td>70 cm</td></tr><tr><td>M</td><td>59 cm</td><td>72 cm</td></tr><tr><td>L</td><td>62 cm</td><td>74 cm</td></tr><tr><td>XL</td><td>65 cm</td><td>76 cm</td></tr></table>Gorras y buckets son talla única o S/M y L/XL.' }, { chips: ['¿Puedo cambiar la talla?', 'Ver camisetas'] }];
    if (tiene(t, 'cambi', 'devol', 'garantia', 'reembolso')) return [{ html: 'Cambios de talla <b>gratis dentro de 30 días</b>, con la etiqueta puesta y sin uso. Si llega con algún defecto, te la cambiamos o te devolvemos el dinero, sin complicaciones.' }, { chips: ['Hablar con alguien', '¿Cómo son los envíos?'] }];
    if (tiene(t, 'envio', 'domicilio', 'demora', 'llega', 'cuanto cuesta el envio', 'despacho', 'medellin', 'bogota', 'cali')) return [{ html: 'Enviamos a toda Colombia:\n• Medellín y el Valle de Aburrá: 24 horas.\n• Resto del país: 2 a 5 días hábiles.\nEl envío es <b>gratis desde $250.000</b>; si no, cuesta $12.000.' }, { chips: ['¿Puedo cambiar la talla?', 'Ver lo nuevo'] }];
    if (tiene(t, 'qr', 'original', 'verific', 'autentic', 'falsa', 'copia', 'replica')) return [{ html: 'Cada prenda trae un <b>QR único cosido en la etiqueta</b>. Lo escaneas con la cámara y ves su número de edición, colección y control de calidad. Si no aparece, puede ser una copia.' }, { chips: ['Verificar ahora'] }];
    if (tiene(t, 'pago', 'pagar', 'nequi', 'pse', 'tarjeta', 'daviplata', 'contraentrega', 'efectivo')) return [{ html: 'Puedes pagar con <b>Nequi, PSE o tarjeta</b>. Cuando vas a pagar, te guardamos las prendas <b>30 minutos</b> para que nadie más las compre.' }];
    if (tiene(t, 'descuento', 'promo', 'oferta', 'rebaja', 'barato', 'cupon')) { const ids = PRODUCTOS.filter(p => p.antes).map(p => p.id); return [{ html: 'Esto está con descuento ahora. Y si te suscribes abajo en la página, te damos <b>10% en tu primera compra</b>.' }, { ids }]; }
    if (tiene(t, 'alguien', 'asesor', 'humano', 'persona', 'whatsapp', 'llamar', 'hablar')) return [{ html: `Claro, te comunico con alguien del equipo por WhatsApp. Te responden en horario de 9 a. m. a 7 p. m.\n<a class="btn negro" style="display:inline-flex;min-height:40px;padding:0 16px;margin-top:8px;font-size:12px;color:#fff;text-decoration:none" href="${WHATSAPP}" target="_blank" rel="noopener">ABRIR WHATSAPP</a>` }];
    if (tiene(t, 'nuevo', 'coleccion', 'drop', 'novedad')) return [{ html: 'Esto es lo nuevo del Drop 01. Son ediciones numeradas, así que se agotan rápido:' }, { ids: NUEVO.slice(0, 5) }];
    if (tiene(t, 'encontrar', 'busco', 'buscando', 'recomienda', 'regalo')) { const ids = buscarProductos(texto); if (ids.length) return [{ html: 'Mira lo que encontré:' }, { ids }]; return [{ html: '¡Claro! ¿Qué estás buscando? Por ejemplo: <b>camiseta negra</b>, <b>hoodie azul</b>, <b>gorra</b> o <b>bucket</b>.' }]; }
    const ids = buscarProductos(texto);
    if (ids.length) return [{ html: ids.length === 1 ? '¿Es esta la que buscas?' : 'Mira, de eso tenemos:' }, { ids }];
    return [{ html: '<img class="ch-duda" src="/img/cuervo/cuervo-duda.webp" alt="">Todavía no sé responder eso. Te puedo ayudar con pedidos, tallas, envíos, cambios o a buscar una prenda.' }, { chips: CHIPS }];
  }
  let ocupado = false;
  function responder(texto) {
    const partes = respuesta(texto); ocupado = true;
    const esc = document.createElement('div'); esc.className = 'ch-escribe'; esc.innerHTML = '<i></i><i></i><i></i>'; msjs.appendChild(esc); bajar();
    setTimeout(() => {
      esc.remove(); ocupado = false;
      partes.forEach((pt, i) => setTimeout(() => decir(pt.html ? { de: 'bot', html: pt.html } : pt.chips ? { de: 'chips', chips: pt.chips } : { de: 'prods', ids: pt.ids }), i * 260));
    }, sinMovimiento ? 0 : 650 + Math.min(900, partes[0].html ? partes[0].html.length * 6 : 300));
  }
  function enviar(texto) {
    texto = texto.trim(); if (!texto || ocupado) return;
    msjs.querySelectorAll('.ch-chips').forEach(c => c.remove());
    decir({ de: 'yo', texto });
    if (texto === 'Verificar ahora') { decir({ de: 'bot', html: 'Te llevo a verificar tu prenda.' }); setTimeout(() => { cerrarChat(); irSuave($('verificar')); }, 700); return; }
    if (texto === 'Ver camisetas') return responder('busco camiseta');
    if (texto === 'Ver lo nuevo') return responder('nuevo');
    responder(texto);
  }

  enDoc('click', e => { const q = e.target.closest('[data-abrir-chat]'); if (q) { e.preventDefault(); abrirChat(); } });
  btn.onclick = abrirChat; $('chCerrar').onclick = cerrarChat; $('chAtras').onclick = verInicio; $('chIrChat').onclick = verChat;
  $('chGrande').onclick = () => chat.classList.toggle('grande');
  chat.querySelectorAll('[data-tab]').forEach(b => b.onclick = () => b.dataset.tab === 'chat' ? verChat() : verInicio());
  chat.querySelectorAll('[data-preg]').forEach(b => b.onclick = () => { verChat(); setTimeout(() => enviar(b.dataset.preg), 350); });
  $('chForm').addEventListener('submit', e => { e.preventDefault(); enviar($('chTexto').value); $('chTexto').value = ''; });
  chat.addEventListener('click', e => {
    const c = e.target.closest('[data-chip-chat]'); if (c) return enviar(c.dataset.chipChat);
    const p = e.target.closest('[data-chat-prod]'); if (p) { const pv = porId(p.dataset.chatProd); cerrarChat(); conCarga((pv.colores ? [fotoColor(pv), atrasColor(pv)] : pv.fotos).map(IMG), () => abrirProducto(pv)); }
  });
  chat.addEventListener('keydown', e => { if (e.key === 'Escape') cerrarChat(); });
  // burbuja de diálogo: una sola vez por visita; aparece a los 4 s y se va sola a los 7 s para no estorbar.
  const burb = $('chatBurbuja');
  let cerrada = false; try { cerrada = sessionStorage.getItem('oc-burbuja') === '1'; } catch (e) {}
  const recordar = () => { cerrada = true; try { sessionStorage.setItem('oc-burbuja', '1'); } catch (er) {} };
  const ocultarBurbuja = () => burb.classList.remove('ver');
  const mostrarBurbuja = () => {
    if (cerrada || chat.classList.contains('abierto')) return;
    recordar();
    const p = burb.querySelector('p'), es = burb.querySelector('.escribe'); p.hidden = true; es.hidden = false; burb.classList.add('ver');
    setTimeout(() => { es.hidden = true; p.textContent = '¿Buscas talla, envíos o qué combina con qué? Escríbeme.'; p.hidden = false; }, sinMovimiento ? 0 : 1300);
    setTimeout(ocultarBurbuja, 7000);
  };
  burb.addEventListener('click', e => { ocultarBurbuja(); recordar(); if (e.target.closest('.x')) { e.stopPropagation(); return; } abrirChat(); });
  setTimeout(mostrarBurbuja, 4000);
})();

// avisos que manda React (bolsa revisada, vista previa)
enVentana('oc-aviso', e => avisar(e.detail.texto, null, null, { titulo: e.detail.titulo, tipo: 'info' }));
// llegar desde otra página con un ancla (ej. /#verificar)
try {
  const h = location.hash; const el0 = h.length > 1 && !h.startsWith('#prenda-') && document.querySelector(h);
  if (el0) {
    let tocado = false; const marcar = () => { tocado = true; };
    ['wheel', 'touchstart', 'keydown'].forEach(ev => enVentana(ev, marcar, { passive: true, once: true }));
    // las fotos de arriba cargan y empujan la sección: se corrige el destino cuando ya cargaron
    [450, 1400, 2600].forEach(ms => setTimeout(() => { if (!tocado && Math.abs(el0.getBoundingClientRect().top - 90) > 40) irSuave(el0); }, ms));
  }
} catch (e) { /* ancla no válida */ }
if (opciones.abrirPrenda) { const p0 = porId(opciones.abrirPrenda); if (p0) setTimeout(() => verProducto(p0), 60); }
}

return () => {
  _limpieza.forEach(f => { try { f(); } catch (e) { /* nada */ } });
  document.body.style.overflow = '';
  document.body.classList.remove('pdp-abierta', 'chat-abierto');
  document.documentElement.classList.remove('con-intro', 'con-intro-salida');
};
}
