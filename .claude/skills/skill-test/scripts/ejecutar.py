#!/usr/bin/env python3
"""Ejecuta los casos de evals/ de un skill con el skill y sin él, cada ejecución en una copia temporal limpia.

Uso:
    python3 .claude/skills/skill-test/scripts/ejecutar.py <skill> --out=<carpeta-resultados> [--casos=<glob>] [--n=3] [--model=claude-sonnet-5-5] [--paralelo=3] [--timeout=1200]

Por cada caso, variante (`con`, `sin`) y repetición escribe en <carpeta-resultados>/<caso>/<variante>-<i>/:
    trace.jsonl   la sesión completa en stream-json
    response.md   el texto final de la sesión
    cambios.txt   ficheros creados o modificados por la sesión, relativos a la raíz de la copia
    files/        copia de esos ficheros y de los que citan los evaluadores
    meta.json     caso, variante, modelo, subtype, turnos, coste, duración, código de salida
    stderr.txt    la salida de error de `claude`

Salida: una línea `HECHA <caso>/<variante>-<i> — <subtype>, <turnos> turnos, <coste> USD` o `FALLO <caso>/<variante>-<i> — <motivo>` por ejecución,
y una última línea `RESUMEN: <n> ejecuciones, <n> fallos`. Código de salida: 0 sin fallos, 1 con alguno.

Nunca modifica .claude/settings*.json: los ajustes de cada sesión van en `--settings`. Las copias se borran siempre, también si se interrumpe.
Necesita `git` y `claude` en el PATH.
"""

import argparse
import concurrent.futures
import hashlib
import json
import os
import shutil
import signal
import subprocess
import sys
import threading
import time

sys.dont_write_bytecode = True  # no dejar __pycache__ dentro del skill
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import preparar  # noqa: E402

# Modelo evaluado por defecto: fijo para no confundir un cambio de modelo con una regresión (k-skill/evals.md §6).
MODELO_POR_DEFECTO = "claude-sonnet-5-5"
# Repeticiones por caso y variante: el modelo no responde siempre igual (k-skill/evals.md §2, paso 4).
N_POR_DEFECTO = 3
# Sesiones simultáneas: más de 3 suele chocar con los límites de tasa de la API.
PARALELO_POR_DEFECTO = 3
# Segundos máximos por sesión antes de matarla; una tarea de skill normal acaba muy por debajo.
TIMEOUT_POR_DEFECTO = 1200
# Turnos por defecto si prompt.md no fija `max_turns`.
MAX_TURNS_POR_DEFECTO = 30
# Herramientas por defecto si prompt.md no fija `allowed_tools`: las de una tarea de edición sin shell.
HERRAMIENTAS_POR_DEFECTO = ["Read", "Grep", "Glob", "Edit", "Write", "Skill"]

_activas = {}  # copia -> proceso de claude (o None), para limpiarlas si se interrumpe
_cerrojo = threading.Lock()


def _limpiar_y_salir(raiz, *_):
    with _cerrojo:
        for copia, proceso in list(_activas.items()):
            if proceso and proceso.poll() is None:
                proceso.kill()
            preparar.borrar_copia(raiz, copia)
    print("INTERRUMPIDA: copias temporales borradas", flush=True)
    os._exit(130)


def _estado_git(copia):
    """Mapa ruta -> huella de los ficheros que git ve distintos de HEAD (incluidos los no seguidos)."""
    salida = subprocess.run(["git", "-C", copia, "status", "--porcelain", "--untracked-files=all", "-z"], capture_output=True, text=True).stdout
    estado = {}
    entradas = salida.split("\0")
    i = 0
    while i < len(entradas):
        entrada = entradas[i]
        i += 1
        if len(entrada) < 4:
            continue
        codigo, ruta = entrada[:2], entrada[3:]
        if "R" in codigo or "C" in codigo:
            i += 1  # en -z, el renombrado trae el origen en la entrada siguiente
        absoluta = os.path.join(copia, ruta)
        if os.path.isfile(absoluta):
            with open(absoluta, "rb") as f:
                estado[ruta] = hashlib.sha1(f.read()).hexdigest()
        else:
            estado[ruta] = None
    return estado


def _rutas_citadas(carpeta_caso):
    rutas = set()
    for _, campos, _ in preparar.graders(carpeta_caso):
        for campo in ("target", "focus"):
            origen = campos.get(campo)
            if isinstance(origen, dict) and origen.get("source") == "file":
                rutas.add(origen["path"])
    return rutas


def _guardar_ficheros(copia, rutas, destino):
    for ruta in rutas:
        origen = os.path.join(copia, ruta)
        if os.path.isfile(origen):
            os.makedirs(os.path.dirname(os.path.join(destino, ruta)), exist_ok=True)
            shutil.copy2(origen, os.path.join(destino, ruta))


def _texto_final(ruta_traza):
    with open(ruta_traza, encoding="utf-8") as f:
        for linea in f:
            try:
                evento = json.loads(linea)
            except json.JSONDecodeError:
                continue
            if evento.get("type") == "result":
                return evento
    return {}


def ejecutar_una(raiz, skill, carpeta_caso, variante, i, args):
    caso = os.path.basename(carpeta_caso)
    salida = os.path.join(args.out, caso, f"{variante}-{i}")
    os.makedirs(salida, exist_ok=True)
    campos, prompt = preparar.leer_frontmatter(os.path.join(carpeta_caso, "prompt.md"))
    herramientas = campos.get("allowed_tools") or HERRAMIENTAS_POR_DEFECTO
    meta = {"caso": caso, "variante": variante, "repeticion": i, "modelo": args.model}
    copia = None
    try:
        copia = preparar.crear_copia(raiz)
        with _cerrojo:
            _activas[copia] = None
        fixture = os.path.join(carpeta_caso, "fixture.sh")
        if os.path.isfile(fixture):
            # Se pasa por stdin: así el fichero nunca existe dentro de la copia.
            with open(fixture, encoding="utf-8") as f:
                resultado = subprocess.run(["bash", "-s"], cwd=copia, stdin=f, capture_output=True, text=True)
            if resultado.returncode != 0:
                raise RuntimeError(f"fixture.sh salió con {resultado.returncode}: {resultado.stderr.strip()[-300:]}")
        antes = _estado_git(copia)
        comando = ["claude", "-p", "--model", args.model, "--max-turns", str(campos.get("max_turns", MAX_TURNS_POR_DEFECTO)),
                   "--output-format", "stream-json", "--verbose", "--no-session-persistence",
                   "--settings", preparar.settings(skill, variante), "--allowedTools", ",".join(herramientas)]
        if variante == "sin":
            comando += ["--disallowedTools", f"Skill({skill})"]
        inicio = time.time()
        with open(os.path.join(salida, "trace.jsonl"), "w", encoding="utf-8") as traza, open(os.path.join(salida, "stderr.txt"), "w", encoding="utf-8") as errores:
            proceso = subprocess.Popen(comando, cwd=copia, stdin=subprocess.PIPE, stdout=traza, stderr=errores, text=True)
            with _cerrojo:
                _activas[copia] = proceso
            try:
                proceso.communicate(prompt.strip(), timeout=args.timeout)
                meta["timeout"] = False
            except subprocess.TimeoutExpired:
                proceso.kill()
                proceso.wait()
                meta["timeout"] = True
        meta["duracion_s"] = round(time.time() - inicio, 1)
        meta["exit"] = proceso.returncode
        final = _texto_final(os.path.join(salida, "trace.jsonl"))
        meta.update({"subtype": final.get("subtype", "sin-result"), "turnos": final.get("num_turns"), "coste_usd": final.get("total_cost_usd")})
        with open(os.path.join(salida, "response.md"), "w", encoding="utf-8") as f:
            f.write(final.get("result") or "")
        despues = _estado_git(copia)
        cambios = sorted(r for r, huella in despues.items() if antes.get(r, "nuevo") != huella)
        with open(os.path.join(salida, "cambios.txt"), "w", encoding="utf-8") as f:
            f.write("".join(c + "\n" for c in cambios))
        _guardar_ficheros(copia, set(cambios) | _rutas_citadas(carpeta_caso), os.path.join(salida, "files"))
        return f"HECHA {caso}/{variante}-{i} — {meta['subtype']}, {meta['turnos']} turnos, {meta['coste_usd']} USD", True
    except Exception as e:  # cualquier fallo de una ejecución se registra y no para las demás
        meta["error"] = str(e)
        return f"FALLO {caso}/{variante}-{i} — {e}", False
    finally:
        with open(os.path.join(salida, "meta.json"), "w", encoding="utf-8") as f:
            json.dump(meta, f, ensure_ascii=False, indent=2)
        if copia:
            preparar.borrar_copia(raiz, copia)
            with _cerrojo:
                _activas.pop(copia, None)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("skill")
    parser.add_argument("--out", required=True)
    parser.add_argument("--casos")
    parser.add_argument("--n", type=int, default=N_POR_DEFECTO)
    parser.add_argument("--model", default=MODELO_POR_DEFECTO)
    parser.add_argument("--paralelo", type=int, default=PARALELO_POR_DEFECTO)
    parser.add_argument("--timeout", type=int, default=TIMEOUT_POR_DEFECTO)
    args = parser.parse_args()
    for herramienta in ("git", "claude"):
        if not shutil.which(herramienta):
            sys.exit(f"ERROR: `{herramienta}` no está en el PATH; instálalo o añádelo antes de probar el skill.")
    raiz = preparar.raiz_repo()
    skill, carpeta = preparar.resolver_skill(args.skill)
    lista = preparar.casos(carpeta, args.casos)
    if not lista:
        sys.exit(f"ERROR: {carpeta} no tiene casos en evals/; ejecuta antes `preparar.py validar {skill}`.")
    invalidos = [c for c in lista if preparar.validar_caso(c)]
    if invalidos:
        sys.exit(f"ERROR: casos inválidos: {', '.join(invalidos)}; ejecuta `preparar.py validar {skill}` para ver qué falla.")
    args.out = os.path.abspath(args.out)
    os.makedirs(args.out, exist_ok=True)
    with open(os.path.join(args.out, "ejecucion.json"), "w", encoding="utf-8") as f:
        json.dump({"skill": skill, "modelo": args.model, "n": args.n, "casos": [os.path.basename(c) for c in lista]}, f, ensure_ascii=False, indent=2)
    for senal in (signal.SIGINT, signal.SIGTERM):
        signal.signal(senal, lambda *a: _limpiar_y_salir(raiz))
    trabajos = [(c, v, i) for c in lista for i in range(1, args.n + 1) for v in ("con", "sin")]
    fallos = 0
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.paralelo) as pool:
        futuros = [pool.submit(ejecutar_una, raiz, skill, c, v, i, args) for c, v, i in trabajos]
        for futuro in concurrent.futures.as_completed(futuros):
            linea, ok = futuro.result()
            fallos += 0 if ok else 1
            print(linea, flush=True)
    print(f"RESUMEN: {len(trabajos)} ejecuciones, {fallos} fallos")
    return 1 if fallos else 0


if __name__ == "__main__":
    sys.exit(main())
