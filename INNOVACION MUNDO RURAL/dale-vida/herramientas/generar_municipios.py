"""
Genera backend/src/main/resources/db/migration/V4__municipios.sql con los municipios de España.

Fuente: Wikidata (licencia CC0, se puede reutilizar sin pedir permiso).
  - Código INE del municipio: propiedad P772 (5 cifras).
  - Coordenadas: P625. Nombre: etiqueta en castellano.
  - Se descartan los municipios disueltos (P576) y los que no tienen coordenadas o nombre.

Uso (desde la carpeta dale-vida):
    python herramientas/generar_municipios.py

Solo hace falta volver a ejecutarlo si se quiere actualizar la lista. En ese caso NO se edita
V4: se genera una migración nueva (V<n>__actualizar_municipios.sql). Explicado en
docs/Municipios.md.
"""
import csv
import io
import re
import sys
import urllib.parse
import urllib.request
from collections import defaultdict
from pathlib import Path

CONSULTA = """
SELECT ?item ?ine ?label ?coord ?fin WHERE {
  ?item wdt:P772 ?ine .
  OPTIONAL { ?item wdt:P625 ?coord }
  OPTIONAL { ?item wdt:P576 ?fin }
  OPTIONAL { ?item rdfs:label ?label FILTER(lang(?label) = "es") }
}
"""

PROVINCIAS = {
    "01": "Álava", "02": "Albacete", "03": "Alicante", "04": "Almería", "05": "Ávila",
    "06": "Badajoz", "07": "Illes Balears", "08": "Barcelona", "09": "Burgos", "10": "Cáceres",
    "11": "Cádiz", "12": "Castellón", "13": "Ciudad Real", "14": "Córdoba", "15": "A Coruña",
    "16": "Cuenca", "17": "Girona", "18": "Granada", "19": "Guadalajara", "20": "Gipuzkoa",
    "21": "Huelva", "22": "Huesca", "23": "Jaén", "24": "León", "25": "Lleida",
    "26": "La Rioja", "27": "Lugo", "28": "Madrid", "29": "Málaga", "30": "Murcia",
    "31": "Navarra", "32": "Ourense", "33": "Asturias", "34": "Palencia", "35": "Las Palmas",
    "36": "Pontevedra", "37": "Salamanca", "38": "Santa Cruz de Tenerife", "39": "Cantabria",
    "40": "Segovia", "41": "Sevilla", "42": "Soria", "43": "Tarragona", "44": "Teruel",
    "45": "Toledo", "46": "Valencia", "47": "Valladolid", "48": "Bizkaia", "49": "Zamora",
    "50": "Zaragoza", "51": "Ceuta", "52": "Melilla",
}

PUNTO = re.compile(r"^Point\((-?\d+(?:\.\d+)?) (-?\d+(?:\.\d+)?)\)$")


def descargar() -> list[dict]:
    url = "https://query.wikidata.org/sparql?" + urllib.parse.urlencode({"query": CONSULTA})
    peticion = urllib.request.Request(url, headers={
        "Accept": "text/csv",
        "User-Agent": "DaleVidaEducativo/1.0 (proyecto de clase)",
    })
    with urllib.request.urlopen(peticion, timeout=180) as respuesta:
        return list(csv.DictReader(io.StringIO(respuesta.read().decode("utf-8"))))


def dentro_de_espana(lat: float, lon: float) -> bool:
    peninsula_baleares = 35.0 <= lat <= 44.0 and -9.5 <= lon <= 4.5
    canarias = 27.5 <= lat <= 29.5 and -18.5 <= lon <= -13.3
    return peninsula_baleares or canarias


def elegir(filas: list[dict]) -> list[tuple]:
    disueltos = {f["item"] for f in filas if f["fin"]}
    por_codigo = defaultdict(list)
    for f in filas:
        if not re.fullmatch(r"\d{5}", f["ine"]) or f["ine"][:2] not in PROVINCIAS:
            continue
        if f["item"] in disueltos or not f["label"] or not PUNTO.match(f["coord"]):
            continue
        por_codigo[f["ine"]].append(f)

    resultado = []
    for codigo in sorted(por_codigo):
        # Si un código tiene varios elementos, el de número Q más bajo (el municipio, no sus pueblos).
        candidatos = sorted(por_codigo[codigo], key=lambda f: (int(f["item"].rsplit("Q", 1)[1]), f["coord"]))
        elegido = candidatos[0]
        lon, lat = (float(x) for x in PUNTO.match(elegido["coord"]).groups())
        if not dentro_de_espana(lat, lon):
            print(f"Descartado {codigo} {elegido['label']}: coordenadas fuera de España", file=sys.stderr)
            continue
        nombre = elegido["label"].strip()[:120]
        resultado.append((codigo, nombre, PROVINCIAS[codigo[:2]], round(lat, 6), round(lon, 6)))
    return resultado


def sql(municipios: list[tuple]) -> str:
    def texto(s: str) -> str:
        return "'" + s.replace("'", "''") + "'"

    lineas = [
        "-- Municipios de España (código INE, nombre, provincia y coordenadas del núcleo principal).",
        "-- Generado con herramientas/generar_municipios.py a partir de Wikidata (licencia CC0).",
        "-- NO editar a mano: para actualizar, generar una migración nueva. Ver docs/Municipios.md.",
        f"-- {len(municipios)} municipios.",
        "",
        "INSERT INTO dalevida.municipio (codigo_ine, nombre, provincia, lat, lon) VALUES",
    ]
    filas = [f"({texto(c)}, {texto(n)}, {texto(p)}, {lat}, {lon})" for c, n, p, lat, lon in municipios]
    lineas.append(",\n".join(filas) + ";")
    return "\n".join(lineas) + "\n"


def main() -> None:
    municipios = elegir(descargar())
    if len(municipios) < 8000:
        sys.exit(f"Solo {len(municipios)} municipios: algo ha ido mal con Wikidata. No se escribe nada.")
    destino = Path(__file__).resolve().parent.parent / "backend/src/main/resources/db/migration/V4__municipios.sql"
    destino.write_text(sql(municipios), encoding="utf-8")
    print(f"{len(municipios)} municipios escritos en {destino}")


if __name__ == "__main__":
    main()
