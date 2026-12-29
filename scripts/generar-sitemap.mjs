// Genera frontend/public/sitemap.xml con la tienda, cada prenda y las páginas legales.
// El dominio se deja como __DOMINIO__: nginx lo cambia por la dirección real con la que entra cada visita
// (túnel o dominio propio), así no hay que volver a generar el archivo si cambia la dirección.
// Uso: node scripts/generar-sitemap.mjs   (vuelve a correrlo si agregas prendas al catálogo)
import { writeFileSync } from "node:fs";
import { PRODUCTOS } from "../frontend/src/data/catalogo.js";

const hoy = new Date().toISOString().slice(0, 10);
const urls = [
  ["/", "daily", "1.0"],
  ...PRODUCTOS.map((p) => [`/prenda/${encodeURIComponent(p.id)}`, "weekly", "0.8"]),
  ["/privacidad", "yearly", "0.3"],
  ["/terminos", "yearly", "0.3"],
  ["/aviso-legal", "yearly", "0.2"],
  ["/uso-ia", "yearly", "0.2"],
];
const xml = `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
${urls.map(([u, f, p]) => `  <url><loc>__DOMINIO__${u}</loc><lastmod>${hoy}</lastmod><changefreq>${f}</changefreq><priority>${p}</priority></url>`).join("\n")}
</urlset>
`;
writeFileSync(new URL("../frontend/public/sitemap.xml", import.meta.url), xml);
console.log(`sitemap.xml con ${urls.length} direcciones`);
