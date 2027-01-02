#!/usr/bin/env python3
"""Carga en un sistema en marcha los expedientes sintéticos de scripts/datos/expedientes.json.

Uso, desde la raíz: python3 scripts/poblar.py [URL de la API]

Va por el proxy del frontend, que pone la clave, así que pasa por las mismas reglas y la misma
auditoría que la interfaz. Cada paso lleva una Idempotency-Key que sale de sus datos: repetir la
carga no duplica nada. Para añadir casos basta con editar el fichero.
"""

import json
import sys
import uuid
from itertools import pairwise
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

API = "http://localhost:4200/api"
FICHERO = Path(__file__).parent / "datos" / "expedientes.json"
FASES = ["SOLICITUD", "VALORACION", "RESOLUCION", "CIERRE"]
# El documento que hace falta para salir de cada fase
DOCUMENTO = {
    "SOLICITUD": "SOLICITUD_FIRMADA",
    "VALORACION": "INFORME_VALORACION",
    "RESOLUCION": "RESOLUCION",
}


def pdf(texto: str) -> bytes:
    """Un PDF de una página, pequeño pero válido: se puede abrir al descargarlo."""
    escrito = texto.encode("cp1252", "replace")
    for especial in (b"\\", b"(", b")"):
        escrito = escrito.replace(especial, b"\\" + especial)
    contenido = b"BT /F1 14 Tf 72 760 Td (" + escrito + b") Tj ET"
    objetos = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        (
            b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R "
            b"/Resources << /Font << /F1 5 0 R >> >> >>"
        ),
        b"<< /Length %d >>\nstream\n%s\nendstream" % (len(contenido), contenido),
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>",
    ]
    salida = bytearray(b"%PDF-1.4\n")
    posiciones = []
    for numero, objeto in enumerate(objetos, 1):
        posiciones.append(len(salida))
        salida += b"%d 0 obj\n%s\nendobj\n" % (numero, objeto)
    indice = len(salida)
    salida += b"xref\n0 %d\n0000000000 65535 f \n" % (len(objetos) + 1)
    salida += b"".join(b"%010d 00000 n \n" % posicion for posicion in posiciones)
    salida += b"trailer\n<< /Size %d /Root 1 0 R >>\n" % (len(objetos) + 1)
    salida += b"startxref\n%d\n%%%%EOF\n" % indice
    return bytes(salida)


def multipart(
    partes: list[tuple[str, str | None, str | None, bytes]],
) -> tuple[bytes, str]:
    """Cada parte es (nombre, fichero, tipo, contenido)."""
    limite = "tramia-limite-de-parte"
    cuerpo = bytearray()
    for nombre, fichero, tipo, contenido in partes:
        cuerpo += (
            f'--{limite}\r\nContent-Disposition: form-data; name="{nombre}"'.encode()
        )
        if fichero:
            cuerpo += f'; filename="{fichero}"'.encode()
        if tipo:
            cuerpo += f"\r\nContent-Type: {tipo}".encode()
        cuerpo += b"\r\n\r\n" + contenido + b"\r\n"
    cuerpo += f"--{limite}--\r\n".encode()
    return bytes(cuerpo), f"multipart/form-data; boundary={limite}"


def llamar(
    api: str,
    metodo: str,
    ruta: str,
    cuerpo: bytes | None = None,
    tipo: str = "application/json",
    clave: str | None = None,
):
    cabeceras = {"Content-Type": tipo} if cuerpo else {}
    if clave:
        cabeceras["Idempotency-Key"] = clave
    peticion = Request(api + ruta, data=cuerpo, headers=cabeceras, method=metodo)
    try:
        with urlopen(peticion, timeout=30) as respuesta:
            return json.load(respuesta)
    except HTTPError as error:
        detalle = error.read().decode(errors="replace")
        sys.exit(f"{metodo} {ruta} ha respondido {error.code}: {detalle}")
    except URLError as error:
        sys.exit(f"No se puede contactar con {api} ({error.reason}). ¿Está en marcha?")


def cargar(api: str, caso: dict, provincias: dict[str, str]) -> dict:
    """Da de alta un caso y lo lleva hasta su fase."""
    datos_del_caso = json.dumps(caso, sort_keys=True, ensure_ascii=False)

    def clave(paso: str) -> str:
        return str(uuid.uuid5(uuid.NAMESPACE_URL, f"tramia:{paso}:{datos_del_caso}"))

    def documento(fase: str) -> tuple[str, bytes]:
        tipo = DOCUMENTO[fase]
        interesado = caso["interesado"]
        texto = f"Documento sintético · {tipo} · {interesado['nombre']} {interesado['apellidos']}"
        return tipo, pdf(texto)

    interesado = dict(caso["interesado"])
    # La provincia sale del código postal, y así no pueden contradecirse
    interesado["provinciaId"] = provincias[interesado["codigoPostal"][:2]]
    tipo, contenido = documento("SOLICITUD")
    alta = {
        "procedimiento": "SUB",
        "interesado": interesado,
        "datos": caso["solicitud"],
        "documentos": [{"tipo": tipo}],
    }
    cuerpo, cabecera = multipart(
        [
            ("alta", None, "application/json", json.dumps(alta).encode()),
            ("ficheros", f"{tipo.lower()}.pdf", "application/pdf", contenido),
        ]
    )
    estado = llamar(api, "POST", "/expedientes", cuerpo, cabecera, clave("alta"))
    ruta = f"/expedientes/{estado['expedienteId']}"

    for anterior, siguiente in pairwise(FASES[: FASES.index(caso["fase"]) + 1]):
        if anterior != "SOLICITUD":
            peticion = {"datos": caso[anterior.lower()], "version": estado["version"]}
            estado = llamar(
                api,
                "PUT",
                f"{ruta}/fases/{anterior}/formulario",
                json.dumps(peticion).encode(),
                clave=clave(f"formulario-{anterior}"),
            )
            tipo, contenido = documento(anterior)
            cuerpo, cabecera = multipart(
                [
                    ("tipo", None, None, tipo.encode()),
                    ("version", None, None, str(estado["version"]).encode()),
                    ("fichero", f"{tipo.lower()}.pdf", "application/pdf", contenido),
                ]
            )
            estado = llamar(
                api,
                "POST",
                f"{ruta}/documentos",
                cuerpo,
                cabecera,
                clave(f"documento-{anterior}"),
            )
        peticion = {"faseDestino": siguiente, "version": estado["version"]}
        estado = llamar(
            api,
            "POST",
            f"{ruta}/transiciones",
            json.dumps(peticion).encode(),
            clave=clave(f"transicion-{siguiente}"),
        )
    return estado


def main() -> None:
    api = sys.argv[1].rstrip("/") if len(sys.argv) > 1 else API
    casos = json.loads(FICHERO.read_text(encoding="utf-8"))
    provincias = {p["codigo"]: p["id"] for p in llamar(api, "GET", "/provincias")}
    for caso in casos:
        estado = cargar(api, caso, provincias)
        interesado = caso["interesado"]
        nombre = f"{interesado['apellidos']}, {interesado['nombre']}"
        print(f"{estado['numero']}  {estado['fase']:<11} {nombre}")
    print(f"{len(casos)} expedientes cargados")


if __name__ == "__main__":
    main()
