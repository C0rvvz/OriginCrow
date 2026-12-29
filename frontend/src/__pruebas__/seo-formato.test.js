import { describe, it, expect, beforeEach } from "vitest";
import { ponerSeo, productoLd } from "../lib/seo.js";
import { pesos, fechaCorta, fechaHora, ESTADOS_PEDIDO } from "../lib/formato.js";

describe("SEO", () => {
  beforeEach(() => { document.head.innerHTML = ""; });

  it("pone descripción, canónica e imagen absolutas", () => {
    ponerSeo({ descripcion: "Ropa única", ruta: "/catalogo", imagen: "/img/a.webp" });
    expect(document.head.querySelector('meta[name="description"]').content).toBe("Ropa única");
    expect(document.head.querySelector('link[rel="canonical"]').href).toBe(location.origin + "/catalogo");
    expect(document.head.querySelector('meta[property="og:image"]').content).toBe(location.origin + "/img/a.webp");
  });

  it("el JSON-LD no permite cerrar la etiqueta script", () => {
    ponerSeo({ jsonLd: { name: "</script><script>alert(1)</script>" } });
    const s = document.getElementById("ld-pagina");
    expect(s.textContent).not.toContain("</script>");
    ponerSeo({});
    expect(document.getElementById("ld-pagina")).toBeNull();
  });

  it("datos de producto: sin HTML y con disponibilidad real", () => {
    const ld = productoLd({ id: "c1", nombre: "<b>Camisa</b> &amp; más", cat: "camisetas", precio: 120000, tallas: { S: 0, M: 1 } }, "https://x/p", "https://x/i.webp");
    expect(ld.name).toBe("Camisa & más");
    expect(ld.offers.availability).toBe("https://schema.org/InStock");
    expect(ld.offers.price).toBe("120000");
    expect(productoLd({ id: "c2", nombre: "X", precio: 1, tallas: {} }, "u", "i").offers.availability).toBe("https://schema.org/SoldOut");
  });
});

describe("formato", () => {
  it("pesos colombianos sin decimales", () => {
    expect(pesos(125000)).toMatch(/^\$125[.\s,]?000$/);
    expect(pesos("no")).toBe("$0");
  });
  it("fechas inválidas quedan vacías", () => {
    expect(fechaCorta(null)).toBe("");
    expect(fechaCorta("nada")).toBe("");
    expect(fechaHora("2026-12-29T10:00:00")).not.toBe("");
  });
  it("todos los estados de pedido tienen texto", () => {
    for (const e of Object.values(ESTADOS_PEDIDO)) expect(e.texto.length).toBeGreaterThan(3);
  });
});
