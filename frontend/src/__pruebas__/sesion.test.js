import { describe, it, expect, beforeEach, vi } from "vitest";
import { leerSesion, guardarSesion, cerrarSesionLocal, alCambiarSesion } from "../lib/sesion.js";

describe("sesión", () => {
  beforeEach(() => localStorage.clear());

  it("sin token no hay sesión", () => {
    expect(leerSesion()).toBeNull();
    localStorage.setItem("oc-sesion", JSON.stringify({ usuario: {} }));
    expect(leerSesion()).toBeNull();
    localStorage.setItem("oc-sesion", "roto");
    expect(leerSesion()).toBeNull();
  });

  it("guarda solo los datos necesarios y avisa a los oyentes", () => {
    const oyente = vi.fn();
    const quitar = alCambiarSesion(oyente);
    const s = guardarSesion({ token: "t", userId: 7, nombre: "Ana", correo: "a@b.co", rol: "CLIENTE", password: "nunca" });
    expect(s).toEqual({ token: "t", usuario: { id: 7, nombre: "Ana", correo: "a@b.co", rol: "CLIENTE" } });
    expect(localStorage.getItem("oc-sesion")).not.toContain("nunca");
    expect(leerSesion().usuario.nombre).toBe("Ana");
    cerrarSesionLocal();
    expect(leerSesion()).toBeNull();
    expect(oyente).toHaveBeenCalledTimes(2);
    expect(oyente).toHaveBeenLastCalledWith(null);
    quitar();
    guardarSesion({ token: "x" });
    expect(oyente).toHaveBeenCalledTimes(2);
  });
});
