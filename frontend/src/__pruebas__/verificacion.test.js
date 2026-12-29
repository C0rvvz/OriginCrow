import { describe, it, expect, beforeEach } from "vitest";
import { guardarPendiente, leerPendiente, borrarPendiente, esSinVerificar, esCaptcha } from "../lib/verificacion.js";

describe("verificación de correo", () => {
  beforeEach(() => sessionStorage.clear());

  it("recuerda el correo pendiente solo en la pestaña", () => {
    expect(leerPendiente()).toBe("");
    guardarPendiente("cliente@correo.co");
    expect(leerPendiente()).toBe("cliente@correo.co");
    expect(localStorage.getItem("oc-verificar-correo")).toBeNull();
    borrarPendiente();
    expect(leerPendiente()).toBe("");
  });

  it("reconoce los errores del servidor", () => {
    expect(esSinVerificar({ response: { status: 403, data: { codigo: "CORREO_SIN_VERIFICAR" } } })).toBe(true);
    expect(esSinVerificar({ response: { status: 403, data: { codigo: "OTRO" } } })).toBe(false);
    expect(esSinVerificar({ response: { status: 401, data: { codigo: "CORREO_SIN_VERIFICAR" } } })).toBe(false);
    expect(esSinVerificar(undefined)).toBe(false);
    expect(esCaptcha({ response: { status: 400, data: { codigo: "CAPTCHA" } } })).toBe(true);
    expect(esCaptcha(new Error("red"))).toBe(false);
  });
});
