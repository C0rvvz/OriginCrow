"""Genera las vistas previas diminutas de las fotos de la tienda (frontend/src/lib/previas.json).

Mientras una foto grande carga, la tienda muestra primero su versión diminuta (se ve borrosa)
y encima aparece la foto completa: así la imagen "carga por partes" y nunca se ve un hueco.

Úsalo cada vez que agregues o cambies fotos en frontend/public/img:
    pip install pillow
    python scripts/generar-previas.py
"""
import base64
import io
import json
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent / "frontend" / "public" / "img"
ANCHO = 20  # px: suficiente para ver colores y forma, y pesa menos de medio KB


def previa(ruta: Path) -> str:
    with Image.open(ruta) as im:
        im = im.convert("RGBA")
        alto = max(1, round(im.height * ANCHO / im.width))
        im = im.resize((ANCHO, alto), Image.LANCZOS)
        buf = io.BytesIO()
        im.save(buf, "WEBP", quality=45, method=6)
    return "data:image/webp;base64," + base64.b64encode(buf.getvalue()).decode()


def main() -> None:
    salida = {}
    for ruta in sorted(RAIZ.rglob("*")):
        if ruta.suffix.lower() not in (".webp", ".png", ".jpg", ".jpeg") or ruta.name.startswith("."):
            continue
        clave = "/img/" + ruta.relative_to(RAIZ).as_posix()
        salida[clave] = previa(ruta)
    destino = RAIZ.parent.parent / "src" / "lib" / "previas.json"
    destino.write_text(json.dumps(salida, separators=(",", ":")), encoding="utf-8")
    print(f"{len(salida)} vistas previas -> {destino} ({destino.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
