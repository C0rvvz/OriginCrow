import { describe, expect, it } from "vitest";
import { tokenDesdeQr } from "../lib/tokenQr";

describe("código desde el QR", () => {
  it("lee el código solo", () => expect(tokenDesdeQr("oc-2026-0007-b04d")).toBe("OC-2026-0007-B04D"));
  it("lee la URL de verificación de la tienda", () => expect(tokenDesdeQr("https://origincrow.co/verificar/OC-2026-0068-2253")).toBe("OC-2026-0068-2253"));
  it("lee la URL del API", () => expect(tokenDesdeQr("http://localhost:8080/api/public/qr/OC-2026-0070-A1B9/authenticity")).toBe("OC-2026-0070-A1B9"));
  it("descarta textos que no son un código", () => expect(tokenDesdeQr("Hola, esto es un menú de restaurante")).toBeNull());
});
