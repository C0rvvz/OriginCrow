import { describe, expect, it } from "vitest";
import { partirDireccion, unirDireccion } from "../lib/direccion";

describe("dirección por partes", () => {
  it("une una dirección completa con letra, Bis y cuadrantes", () => {
    const p = { tipo: "Calle", num: "10", letra: "A", bis: true, cuad: "Sur", cruce: "20", letraC: "B", cuadC: "Este", placa: "30", libre: "" };
    expect(unirDireccion(p)).toBe("Calle 10A Bis Sur # 20B Este - 30");
  });
  it("queda vacía mientras falte el número, el cruce o la placa", () => {
    const base = { tipo: "Carrera", num: "43", letra: "", bis: false, cuad: "", cruce: "12", letraC: "", cuadC: "", placa: "", libre: "" };
    expect(unirDireccion(base)).toBe("");
    expect(unirDireccion({ ...base, placa: "5" })).toBe("Carrera 43 # 12 - 5");
  });
  it("vuelve a partir lo que ella misma escribe", () => {
    for (const t of ["Calle 10A Bis Sur # 20B - 30", "Avenida Carrera 68 # 13 - 90", "Diagonal 5 # 3A Este - 12"]) {
      expect(unirDireccion(partirDireccion(t))).toBe(t);
    }
  });
  it("una dirección con otro formato queda como texto libre", () => {
    const p = partirDireccion("Vereda El Rosal, finca La Esperanza");
    expect(p.tipo).toBe("__otra");
    expect(unirDireccion(p)).toBe("Vereda El Rosal, finca La Esperanza");
  });
});
