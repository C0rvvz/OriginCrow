/* Metadatos para Google por página: descripción, dirección canónica y datos estructurados (JSON-LD).
 * La pestaña siempre dice "Origin Crow"; lo que cambia es lo que Google lee. */

function meta(nombre, valor, prop = false) {
  const sel = prop ? `meta[property="${nombre}"]` : `meta[name="${nombre}"]`;
  let m = document.head.querySelector(sel);
  if (!m) { m = document.createElement("meta"); m.setAttribute(prop ? "property" : "name", nombre); document.head.appendChild(m); }
  m.setAttribute("content", valor);
}

export function ponerSeo({ descripcion, ruta, imagen, jsonLd } = {}) {
  const origen = location.origin;
  if (descripcion) { meta("description", descripcion); meta("og:description", descripcion, true); }
  if (ruta) {
    let c = document.head.querySelector('link[rel="canonical"]');
    if (!c) { c = document.createElement("link"); c.rel = "canonical"; document.head.appendChild(c); }
    c.href = origen + ruta;
    meta("og:url", origen + ruta, true);
  }
  if (imagen) meta("og:image", imagen.startsWith("http") ? imagen : origen + imagen, true);
  let s = document.getElementById("ld-pagina");
  if (jsonLd) {
    if (!s) { s = document.createElement("script"); s.type = "application/ld+json"; s.id = "ld-pagina"; document.head.appendChild(s); }
    s.textContent = JSON.stringify(jsonLd).replace(/</g, "\\u003c");
  } else if (s) s.remove();
}

/** Datos de producto para los resultados enriquecidos de Google (precio y disponibilidad). */
export function productoLd(p, url, imagen) {
  const disponibles = Object.values(p.tallas || {}).reduce((a, n) => a + (Number(n) || 0), 0);
  const texto = (t) => String(t || "").replace(/<[^>]*>/g, "").replace(/&amp;/g, "&").replace(/&quot;/g, '"').replace(/&lt;|&gt;/g, "");
  return {
    "@context": "https://schema.org",
    "@type": "Product",
    name: texto(p.nombre),
    description: texto(p.nota) || `${texto(p.nombre)} de Origin Crow: prenda única, numerada y con QR para verificar que es original.`,
    image: [imagen],
    brand: { "@type": "Brand", name: "Origin Crow" },
    category: p.cat,
    sku: p.id,
    offers: {
      "@type": "Offer",
      url,
      priceCurrency: "COP",
      price: String(p.precio),
      availability: disponibles > 0 ? "https://schema.org/InStock" : "https://schema.org/SoldOut",
      itemCondition: "https://schema.org/NewCondition",
    },
  };
}
