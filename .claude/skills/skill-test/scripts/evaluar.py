#!/usr/bin/env python3
"""Aplica los evaluadores de cada caso a sus ejecuciones y registra los votos del juez.

Uso:
    python3 .claude/skills/skill-test/scripts/evaluar.py <carpeta-resultados>
    python3 .claude/skills/skill-test/scripts/evaluar.py voto <carpeta-resultados> <id> PASS|FAIL "<razón>"

Sin subcomando:
    - aplica `regex`, `tool_used`, `tool_order` y `file_exists` y escribe `grades.json` en cada ejecución no anulada;
    - por cada evaluador `llm` copia su foco a `juez/<id>/` (con un nombre que no dice si la ejecución fue con o sin skill)
      y escribe una línea en `pendientes-juez.jsonl`: {"id", "rubrica", "ruta_foco"};
    - imprime `PENDIENTES-JUEZ: <n>`.
Con `voto`: añade el voto a `votos.jsonl`.

Contrato de los evaluadores en .claude/skills/k-skill/evals.md §5. Solo usa la biblioteca estándar de Python 3.
"""

import fnmatch
import hashlib
import json
import os
import re
import shutil
import sys

sys.dont_write_bytecode = True  # no dejar __pycache__ dentro del skill
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import preparar  # noqa: E402

VOTOS_VALIDOS = ("PASS", "FAIL")


def leer_traza(ruta_traza):
    """Devuelve (texto completo, [(herramienta, entrada JSON)] del agente principal en orden)."""
    with open(ruta_traza, encoding="utf-8") as f:
        texto = f.read()
    llamadas = []
    for linea in texto.splitlines():
        try:
            evento = json.loads(linea)
        except json.JSONDecodeError:
            continue
        # parent_tool_use_id distinto de null = llamada de un subagente, que no cuenta como proceso del agente evaluado.
        if evento.get("type") == "assistant" and evento.get("parent_tool_use_id") is None:
            for bloque in evento.get("message", {}).get("content", []):
                if bloque.get("type") == "tool_use":
                    llamadas.append((bloque.get("name"), json.dumps(bloque.get("input"), ensure_ascii=False)))
    return texto, llamadas


def texto_de(origen, ejecucion, traza):
    if origen["source"] == "response":
        with open(os.path.join(ejecucion, "response.md"), encoding="utf-8") as f:
            return f.read()
    if origen["source"] == "trace":
        return traza
    ruta = os.path.join(ejecucion, "files", origen["path"])
    if not os.path.isfile(ruta):
        return None
    with open(ruta, encoding="utf-8", errors="replace") as f:
        return f.read()


def en_rango(n, campos):
    minimo, maximo = campos.get("min", 1), campos.get("max")
    return n >= minimo and (maximo is None or n <= maximo)


def coincide(llamada, criterio):
    nombre, entrada = llamada
    return nombre == criterio.get("tool") and (not criterio.get("input_match") or re.search(criterio["input_match"], entrada) is not None)


def evaluar_determinista(campos, ejecucion, traza, llamadas, cambios):
    """Devuelve (aprobado, razón)."""
    tipo = campos["type"]
    if tipo == "regex":
        texto = texto_de(campos["target"], ejecucion, traza)
        if texto is None:
            return False, f"no existe {campos['target']['path']}"
        n = len(re.findall(campos["pattern"], texto, re.M))
        return en_rango(n, campos), f"el patrón aparece {n} veces"
    if tipo == "tool_used":
        n = sum(1 for llamada in llamadas if coincide(llamada, campos))
        return en_rango(n, campos), f"{campos['tool']} se llamó {n} veces"
    if tipo == "tool_order":
        antes = next((i for i, ll in enumerate(llamadas) if coincide(ll, campos["before"])), None)
        despues = next((i for i, ll in enumerate(llamadas) if coincide(ll, campos["after"])), None)
        if antes is None or despues is None:
            return False, f"falta la llamada a {campos['before']['tool'] if antes is None else campos['after']['tool']}"
        return antes < despues, f"{campos['before']['tool']} en la posición {antes}, {campos['after']['tool']} en la {despues}"
    if tipo == "file_exists":
        encontrados = [c for c in cambios if fnmatch.fnmatch(c, campos["pattern"])]
        return bool(encontrados), f"creados o modificados: {', '.join(encontrados) or 'ninguno'}"
    raise ValueError(tipo)


def preparar_juez(resultados, ejecucion, nombre, campos, cuerpo, traza):
    """Copia el foco a juez/<id>/ y devuelve la línea pendiente, o None si el foco no existe."""
    identificador = hashlib.sha1(f"{ejecucion}|{nombre}".encode()).hexdigest()[:12]
    origen = campos["focus"]
    texto = texto_de(origen, ejecucion, traza)
    if texto is None:
        return identificador, None
    carpeta = os.path.join(resultados, "juez", identificador)
    os.makedirs(carpeta, exist_ok=True)
    destino = os.path.join(carpeta, os.path.basename(origen.get("path") or f"{origen['source']}.txt"))
    with open(destino, "w", encoding="utf-8") as f:
        f.write(texto)
    return identificador, {"id": identificador, "rubrica": cuerpo.strip(), "ruta_foco": destino}


def evaluar(resultados):
    with open(os.path.join(resultados, "ejecucion.json"), encoding="utf-8") as f:
        skill = json.load(f)["skill"]
    _, carpeta_skill = preparar.resolver_skill(skill)
    shutil.rmtree(os.path.join(resultados, "juez"), ignore_errors=True)
    pendientes = []
    for caso in sorted(os.listdir(resultados)):
        carpeta_caso = os.path.join(carpeta_skill, "evals", caso)
        if not os.path.isdir(os.path.join(resultados, caso)) or not os.path.isdir(carpeta_caso):
            continue
        graders = preparar.graders(carpeta_caso)
        for nombre_ejecucion in sorted(os.listdir(os.path.join(resultados, caso))):
            ejecucion = os.path.join(resultados, caso, nombre_ejecucion)
            with open(os.path.join(ejecucion, "meta.json"), encoding="utf-8") as f:
                meta = json.load(f)
            if meta.get("anulada") or meta.get("error"):
                continue
            traza, llamadas = leer_traza(os.path.join(ejecucion, "trace.jsonl"))
            with open(os.path.join(ejecucion, "cambios.txt"), encoding="utf-8") as f:
                cambios = f.read().split()
            notas = {}
            for nombre, campos, cuerpo in graders:
                nota = {"type": campos["type"], "weight": campos.get("weight", 1), "scored": campos.get("scored", True)}
                if campos["type"] == "llm":
                    identificador, pendiente = preparar_juez(resultados, ejecucion, nombre, campos, cuerpo, traza)
                    nota["juez_id"] = identificador
                    if pendiente:
                        pendientes.append(pendiente)
                    else:
                        nota.update(passed=False, reason=f"no existe el foco {campos['focus'].get('path')}")
                else:
                    aprobado, razon = evaluar_determinista(campos, ejecucion, traza, llamadas, cambios)
                    nota.update(passed=aprobado, reason=razon)
                notas[nombre] = nota
            with open(os.path.join(ejecucion, "grades.json"), "w", encoding="utf-8") as f:
                json.dump(notas, f, ensure_ascii=False, indent=2)
    with open(os.path.join(resultados, "pendientes-juez.jsonl"), "w", encoding="utf-8") as f:
        f.write("".join(json.dumps(p, ensure_ascii=False) + "\n" for p in pendientes))
    print(f"PENDIENTES-JUEZ: {len(pendientes)}")


def votar(resultados, identificador, voto, razon):
    if voto not in VOTOS_VALIDOS:
        sys.exit(f"ERROR: el voto debe ser PASS o FAIL, no {voto!r}; pasa la primera línea de la respuesta del juez.")
    with open(os.path.join(resultados, "votos.jsonl"), "a", encoding="utf-8") as f:
        f.write(json.dumps({"id": identificador, "voto": voto, "razon": razon}, ensure_ascii=False) + "\n")
    print(f"VOTO {identificador} {voto}")


def main(argv):
    if len(argv) == 1 and os.path.isdir(argv[0]):
        evaluar(os.path.abspath(argv[0]))
    elif len(argv) == 5 and argv[0] == "voto":
        votar(os.path.abspath(argv[1]), argv[2], argv[3], argv[4])
    else:
        sys.exit("ERROR: uso: evaluar.py <carpeta-resultados> | evaluar.py voto <carpeta-resultados> <id> PASS|FAIL \"<razón>\"")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
