import { describe, it, expect } from "vitest";
import { DEPARTAMENTOS, direccionEnLinea } from "../lib/colombia.js";

describe("direcciones de Colombia", () => {
  it("tiene los 32 departamentos y Bogotá", () => {
    expect(DEPARTAMENTOS).toHaveLength(33);
    expect(new Set(DEPARTAMENTOS).size).toBe(33);
  });
  it("arma la dirección en una línea sin partes vacías", () => {
    expect(direccionEnLinea({ direccion: "Calle 10 # 20-30", detalle: "Apto 301", barrio: "Laureles" })).toBe("Calle 10 # 20-30, Apto 301, Barrio Laureles");
    expect(direccionEnLinea({ direccion: "Cra 7 # 1-2", detalle: null, barrio: "" })).toBe("Cra 7 # 1-2");
  });
});
