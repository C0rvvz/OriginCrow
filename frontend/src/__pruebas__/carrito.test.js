import { describe, it, expect, beforeEach } from "vitest";
import { leerCarrito, guardarCarrito, vaciarCarrito, leerCupon, calcularTotales, ENVIO, ENVIO_GRATIS_DESDE } from "../lib/carrito.js";

describe("carrito", () => {
  beforeEach(() => { localStorage.clear(); sessionStorage.clear(); });

  it("empieza vacío y tolera datos dañados", () => {
    expect(leerCarrito()).toEqual([]);
    localStorage.setItem("oc-carrito", "{no es json");
    expect(leerCarrito()).toEqual([]);
    localStorage.setItem("oc-carrito", JSON.stringify({ id: "x" }));
    expect(leerCarrito()).toEqual([]);
  });

  it("guarda y lee, ignorando ítems pendientes o sin id", () => {
    guardarCarrito([{ id: "camisa", talla: "M" }, { id: "otra", pendiente: true }, { talla: "S" }, null]);
    expect(leerCarrito()).toEqual([{ id: "camisa", talla: "M" }]);
  });

  it("vaciar borra la bolsa y el cupón", () => {
    guardarCarrito([{ id: "a" }]);
    sessionStorage.setItem("oc-cupon", "CROW10");
    vaciarCarrito();
    expect(leerCarrito()).toEqual([]);
    expect(leerCupon()).toBeNull();
  });

  it("solo acepta cupones conocidos", () => {
    sessionStorage.setItem("oc-cupon", "INVENTADO");
    expect(leerCupon()).toBeNull();
    sessionStorage.setItem("oc-cupon", "CROW10");
    expect(leerCupon()).toBe("CROW10");
  });

  it("calcula totales igual que sales-service", () => {
    expect(calcularTotales(100000, null)).toEqual({ subtotal: 100000, descuento: 0, envio: ENVIO, total: 100000 + ENVIO });
    expect(calcularTotales(100000, "CROW10")).toEqual({ subtotal: 100000, descuento: 10000, envio: ENVIO, total: 90000 + ENVIO });
    expect(calcularTotales(ENVIO_GRATIS_DESDE, null).envio).toBe(0);
    expect(calcularTotales(0, null)).toEqual({ subtotal: 0, descuento: 0, envio: 0, total: 0 });
    expect(calcularTotales(100000, "FALSO").descuento).toBe(0);
  });
});
