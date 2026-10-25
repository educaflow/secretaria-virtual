#!/usr/bin/env python3
"""Mantiene el fichero de estado de /developer-repair-e2e-tests.

Cada línea es `- [x] <test>` o `- [ ] <test>`, con una nota opcional detrás de ` ⇒ `.
<test> es `<fichero .spec.ts relativo a src/test/e2e> › <describe> › <título>`.

Uso:
  estado.py [--out=<fichero>] sync <list.json>       añade como `[ ]` los tests que falten (los `@manual`, con la nota `manual: …`) y elimina los que ya no existen
  estado.py [--out=<fichero>] pendientes             ficheros .spec.ts con algún test sin `[x]` que no sea manual
  estado.py [--out=<fichero>] aplicar <report.json>  vuelca el resultado de una ejecución (`VUELVE-A-FALLAR <test>` si un `[x]` ahora falla)
  estado.py [--out=<fichero>] marcar <ok|ko> <test> [nota]
  estado.py [--out=<fichero>] resumen                TOTAL · PASAN · PENDIENTES · MANUALES

<list.json> y <report.json> son la salida del reporter JSON de Playwright.
"""
import json
import re
import sys
from pathlib import Path

SEP_TITULO = " › "  # el mismo separador que usa el runner de Playwright entre fichero, describes y título: así <test> casa con su salida
SEP_NOTA = " ⇒ "  # no ` — `, porque los títulos de los tests ya lo usan y la nota no se podría separar del título
NOTA_MANUAL = "manual: necesita a una persona"  # nota fija de los tests `@manual`: `pendientes` y `resumen` los reconocen por el prefijo `manual:`
LINEA = re.compile(r"^- \[( |x)\] (.*)$")  # solo las líneas de checkbox son estado: la cabecera y cualquier otra línea se ignoran
CABECERA = (  # explica el fichero a quien lo abra a mano; `leer` la ignora porque no son líneas de checkbox
    "# Reparación de los tests E2E\n"
    "\n"
    "Estado que mantiene `/developer-repair-e2e-tests`: `[x]` el test pasa, `[ ]` no pasa o está sin procesar "
    "(`manual:` nunca se ejecuta porque necesita a una persona).\n"
    "Borra este fichero para volver a probar toda la suite.\n"
    "\n"
)


def leer(ruta):
    """Devuelve {test: (pasa, nota)} respetando el orden del fichero."""
    estado = {}
    if not ruta.exists():
        return estado
    for linea in ruta.read_text(encoding="utf-8").splitlines():
        m = LINEA.match(linea)
        if not m:
            continue
        test, _, nota = m.group(2).partition(SEP_NOTA)
        estado[test.strip()] = (m.group(1) == "x", nota.strip())
    return estado


def escribir(ruta, estado):
    lineas = []
    for test, (pasa, nota) in estado.items():
        lineas.append(f"- [{'x' if pasa else ' '}] {test}" + (SEP_NOTA + nota if nota else ""))
    ruta.write_text(CABECERA + "\n".join(lineas) + "\n", encoding="utf-8")


def es_manual(nota):
    return nota.startswith("manual:")


def leer_json(ruta):
    """Lee la salida del reporter JSON de Playwright; si falta o no es JSON, sale con un `ERROR:` que dice cómo regenerarla."""
    try:
        return json.loads(Path(ruta).read_text(encoding="utf-8"))
    except FileNotFoundError:
        sys.exit(f"ERROR: no existe {ruta}\nRegenéralo repitiendo la ejecución de Playwright con `--reporter=json` (con `--list` para `sync`) volcada a ese fichero.")
    except json.JSONDecodeError as e:
        sys.exit(f"ERROR: {ruta} no es JSON válido ({e}); Playwright no llegó a escribir el reporter.\nMira el error de esa ejecución y repítela con `--reporter=json` (con `--list` para `sync`) volcada a ese fichero.")


def tests_del_informe(ruta):
    """Devuelve [(test, status)] con status expected | unexpected | flaky | skipped | manual (tag `@manual`)."""
    informe = leer_json(ruta)
    resultado = []

    def recorrer(suite, titulos):
        for spec in suite.get("specs", []):
            test = SEP_TITULO.join([spec["file"], *titulos, spec["title"]])
            estados = {t.get("status") for t in spec.get("tests", [])}
            if "manual" in spec.get("tags", []):
                status = "manual"
            elif "unexpected" in estados:
                status = "unexpected"
            elif "flaky" in estados:
                status = "flaky"
            elif "expected" in estados:
                status = "expected"
            else:
                status = "skipped"
            resultado.append((test, status))
        for hija in suite.get("suites", []):
            recorrer(hija, [*titulos, hija["title"]])

    for suite_fichero in informe.get("suites", []):
        recorrer(suite_fichero, [])
    return resultado


def resumen(estado):
    pasan = sum(1 for pasa, _ in estado.values() if pasa)
    manuales = sum(1 for pasa, nota in estado.values() if not pasa and es_manual(nota))
    return f"TOTAL {len(estado)} · PASAN {pasan} · PENDIENTES {len(estado) - pasan - manuales} · MANUALES {manuales}"


MINIMO_ARGUMENTOS = {"sync": 1, "aplicar": 1, "marcar": 2}  # argumentos obligatorios tras cada orden, según el uso del docstring


def main(argv):
    ruta = Path("repair-e2e-test.md")
    args = []
    for a in argv:
        if a.startswith("--out="):
            ruta = Path(a[len("--out="):])
        else:
            args.append(a)
    if not args:
        sys.exit(__doc__)
    orden, resto = args[0], args[1:]
    if len(resto) < MINIMO_ARGUMENTOS.get(orden, 0):
        sys.exit(f"ERROR: faltan argumentos para `{orden}`; revisa el uso:\n{__doc__}")
    estado = leer(ruta)

    if orden == "sync":
        informe = tests_del_informe(resto[0])
        listado = [test for test, _ in informe]
        nuevos = 0
        for test, status in informe:
            if test not in estado:
                estado[test] = (False, NOTA_MANUAL if status == "manual" else "")
                nuevos += 1
                print(f"AÑADIDO {test}")
        # El listado puede ser parcial: un test que no está en él solo se elimina
        # si su fichero sí está o si ese fichero ya no existe.
        raiz = leer_json(resto[0]).get("config", {}).get("rootDir")
        ficheros = {test.split(SEP_TITULO)[0] for test in listado}
        eliminados = 0
        for test in [t for t in estado if t not in listado]:
            fichero = test.split(SEP_TITULO)[0]
            if fichero in ficheros or (raiz and not (Path(raiz) / fichero).exists()):
                del estado[test]
                eliminados += 1
                print(f"ELIMINADO {test}")
        escribir(ruta, estado)
        print(f"AÑADIDOS {nuevos}")
        print(f"ELIMINADOS {eliminados}")
        print(resumen(estado))
    elif orden == "pendientes":
        ficheros = []
        for test, (pasa, nota) in estado.items():
            fichero = test.split(SEP_TITULO)[0]
            if not pasa and not es_manual(nota) and fichero not in ficheros:
                ficheros.append(fichero)
        print("\n".join(ficheros))
    elif orden == "aplicar":
        for test, status in tests_del_informe(resto[0]):
            pasa, nota = estado.get(test, (False, ""))
            if status == "manual":
                continue  # nunca se ejecuta: necesita a una persona
            if pasa:
                if status == "unexpected":
                    print(f"VUELVE-A-FALLAR {test}")
                continue  # un `[x]` no se vuelve a tocar
            if status == "expected":
                estado[test] = (True, "")  # la nota de un fallo anterior ya no aplica
                print(f"PASA {test}")
            elif status == "flaky":
                estado[test] = (True, nota or "pasa al reintentar")
                print(f"PASA {test}")
            elif status == "skipped":
                estado[test] = (False, nota or "omitido por el propio test (skip)")
                print(f"OMITIDO {test}")
            else:
                estado[test] = (False, nota)
                print(f"FALLA {test}")
        escribir(ruta, estado)
        print(resumen(estado))
    elif orden == "marcar":
        marca, test = resto[0], resto[1]
        if marca not in ("ok", "ko"):
            sys.exit(f"ERROR: la marca es `ok` o `ko`, no `{marca}`; uso: estado.py marcar <ok|ko> <test> [nota]")
        if test not in estado:
            sys.exit(f"ERROR: el test no está en {ruta}: {test}\nCópialo tal cual de la salida de `aplicar`/`sync` (sin número de línea); si se renombró o es nuevo, lanza antes `sync` con un `--list` actual y usa el nombre de su línea `AÑADIDO`.")
        nota = resto[2] if len(resto) > 2 else estado[test][1]
        estado[test] = (marca == "ok", " ".join(nota.split()))
        escribir(ruta, estado)
        print(resumen(estado))
    elif orden == "resumen":
        print(resumen(estado))
    else:
        sys.exit(f"ERROR: orden desconocida `{orden}`; revisa el uso:\n{__doc__}")


if __name__ == "__main__":
    main(sys.argv[1:])
