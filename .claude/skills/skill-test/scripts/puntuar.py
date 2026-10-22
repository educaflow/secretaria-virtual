#!/usr/bin/env python3
"""Calcula las notas de una evaluación y las compara con la anterior.

Uso:
    python3 .claude/skills/skill-test/scripts/puntuar.py <carpeta-resultados>

Puntuación (k-skill/evals.md §2):
    ejecución = suma de pesos de los evaluadores puntuables aprobados / suma de pesos de los puntuables
    caso      = media de sus ejecuciones no anuladas, por variante (`con`, `sin`)
    Δ         = nota con skill − nota sin skill
Un evaluador `llm` aprueba con al menos 2 votos PASS de los 3 de `votos.jsonl`.
Los evaluadores con `scored: false` (p. ej. `skill-activado`) no cuentan: se informan como activación.

Escribe `resumen.json` y `resumen.md` en la carpeta y vuelca `resumen.md` por la salida.
La evaluación anterior es la carpeta hermana de nombre inmediatamente menor que tenga `resumen.json`.
Código de salida: 0 bien, 1 si faltan votos del juez (lista los id).
"""

import json
import os
import sys

# Votos PASS necesarios de los 3 del juez (k-skill/evals.md §2, paso 5).
VOTOS_PARA_APROBAR = 2
VOTOS_POR_EVALUADOR = 3
# Nota con skill mínima para aprobar un caso: es una suite de regresión, así que el caso pasa entero o suspende.
NOTA_APROBADO = 1.0


def _leer(ruta, por_defecto=None):
    if not os.path.isfile(ruta):
        return por_defecto
    with open(ruta, encoding="utf-8") as f:
        return json.load(f)


def votos(resultados):
    por_id = {}
    ruta = os.path.join(resultados, "votos.jsonl")
    if os.path.isfile(ruta):
        with open(ruta, encoding="utf-8") as f:
            for linea in f:
                if linea.strip():
                    voto = json.loads(linea)
                    por_id.setdefault(voto["id"], []).append(voto)
    return por_id


def media(valores):
    return round(sum(valores) / len(valores), 3) if valores else None


def puntuar(resultados):
    todos_votos = votos(resultados)
    faltan = []
    casos = {}
    for caso in sorted(os.listdir(resultados)):
        carpeta = os.path.join(resultados, caso)
        if not os.path.isdir(carpeta) or caso == "juez":
            continue
        ejecuciones = []
        for nombre in sorted(os.listdir(carpeta)):
            ruta = os.path.join(carpeta, nombre)
            meta = _leer(os.path.join(ruta, "meta.json"), {})
            notas = _leer(os.path.join(ruta, "grades.json"))
            fila = {"ejecucion": nombre, "variante": meta.get("variante"), "anulada": meta.get("motivo_anulada"), "error": meta.get("error"), "evaluadores": {}}
            if notas is not None and not fila["anulada"] and not fila["error"]:
                for evaluador, nota in notas.items():
                    if nota["type"] == "llm" and "passed" not in nota:
                        lista = todos_votos.get(nota["juez_id"], [])
                        if len(lista) < VOTOS_POR_EVALUADOR:
                            faltan.append(nota["juez_id"])
                            continue
                        pases = sum(1 for v in lista if v["voto"] == "PASS")
                        nota["passed"] = pases >= VOTOS_PARA_APROBAR
                        nota["reason"] = f"{pases}/{len(lista)} PASS: " + " | ".join(v["razon"] for v in lista)
                    fila["evaluadores"][evaluador] = nota
                puntuables = [n for n in fila["evaluadores"].values() if n["scored"]]
                peso = sum(n["weight"] for n in puntuables)
                fila["nota"] = round(sum(n["weight"] for n in puntuables if n["passed"]) / peso, 3) if peso else None
                informativos = [n for n in fila["evaluadores"].values() if not n["scored"]]
                fila["activado"] = all(n["passed"] for n in informativos) if informativos else None
            ejecuciones.append(fila)
        validas = {v: [e for e in ejecuciones if e["variante"] == v and e.get("nota") is not None] for v in ("con", "sin")}
        con, sin = media([e["nota"] for e in validas["con"]]), media([e["nota"] for e in validas["sin"]])
        casos[caso] = {
            "con": con,
            "sin": sin,
            "delta": round(con - sin, 3) if con is not None and sin is not None else None,
            "activacion_con": f"{sum(1 for e in validas['con'] if e['activado'])}/{len(validas['con'])}",
            "activacion_sin": f"{sum(1 for e in validas['sin'] if e['activado'])}/{len(validas['sin'])}",
            "ejecuciones": ejecuciones,
        }
    return casos, sorted(set(faltan))


def anterior(resultados):
    padre, actual = os.path.split(resultados.rstrip("/"))
    previas = sorted(n for n in os.listdir(padre) if n < actual and os.path.isfile(os.path.join(padre, n, "resumen.json")))
    return (previas[-1], _leer(os.path.join(padre, previas[-1], "resumen.json"))) if previas else (None, None)


def _pct(valor):
    return "—" if valor is None else f"{round(valor * 100)} %"


def markdown(casos, nombre_anterior, previo):
    lineas = ["| Caso | Con skill | Sin skill | Δ | Activación con / sin | Antes (con) |", "|---|---|---|---|---|---|"]
    suspensos, bajadas = [], []
    for caso, datos in casos.items():
        antes = (previo or {}).get("casos", {}).get(caso, {}).get("con")
        lineas.append(f"| {caso} | {_pct(datos['con'])} | {_pct(datos['sin'])} | {_pct(datos['delta'])} | {datos['activacion_con']} / {datos['activacion_sin']} | {_pct(antes)} |")
        if datos["con"] is not None and datos["con"] < NOTA_APROBADO:
            suspensos.append(caso)
        if antes is not None and datos["con"] is not None and datos["con"] < antes:
            bajadas.append(f"{caso} ({_pct(antes)} → {_pct(datos['con'])})")
    lineas += ["", f"Suspenden (con skill < {_pct(NOTA_APROBADO)}): {', '.join(suspensos) or 'ninguno'}"]
    lineas += [f"Bajan respecto a {nombre_anterior}: {', '.join(bajadas) or 'ninguno'}" if nombre_anterior else "Sin evaluación anterior con la que comparar."]
    lineas += ["", "## Detalle por ejecución", ""]
    for caso, datos in casos.items():
        lineas.append(f"### {caso}")
        for e in datos["ejecuciones"]:
            if e["anulada"] or e["error"]:
                lineas.append(f"- {e['ejecucion']}: {'ANULADA — ' + e['anulada'] if e['anulada'] else 'FALLO — ' + e['error']}")
                continue
            lineas.append(f"- {e['ejecucion']}: {_pct(e.get('nota'))}")
            for evaluador, nota in e["evaluadores"].items():
                marca = "PASS" if nota["passed"] else "FAIL"
                lineas.append(f"  - {marca} {evaluador}{'' if nota['scored'] else ' (no puntúa)'} — {nota['reason']}")
        lineas.append("")
    return "\n".join(lineas)


def main(argv):
    if len(argv) != 1 or not os.path.isdir(argv[0]):
        sys.exit("ERROR: uso: puntuar.py <carpeta-resultados> (la que escribió ejecutar.py --out)")
    resultados = os.path.abspath(argv[0])
    casos, faltan = puntuar(resultados)
    if faltan:
        print(f"ERROR: faltan votos del juez para {', '.join(faltan)}; lanza el juez para esos id de pendientes-juez.jsonl y registra cada voto con `evaluar.py voto`.")
        return 1
    nombre_anterior, previo = anterior(resultados)
    resumen = {"anterior": nombre_anterior, "casos": {c: {k: v for k, v in d.items() if k != "ejecuciones"} for c, d in casos.items()}}
    with open(os.path.join(resultados, "resumen.json"), "w", encoding="utf-8") as f:
        json.dump(resumen, f, ensure_ascii=False, indent=2)
    texto = markdown(casos, nombre_anterior, previo)
    with open(os.path.join(resultados, "resumen.md"), "w", encoding="utf-8") as f:
        f.write(texto + "\n")
    print(texto)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
