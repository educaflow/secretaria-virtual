#!/usr/bin/env python3
"""Valida la carpeta evals/ de un skill y prepara las copias temporales donde se ejecutan sus casos.

Uso:
    python3 .claude/skills/skill-test/scripts/preparar.py validar <skill> [--casos=<glob>]

<skill> es el nombre del skill (`k-guice`) o la ruta a su carpeta.

Salida de `validar`, una línea por caso:
    OK <caso> — <n> evaluadores
    ERROR <ruta del caso> — <qué falla>; <cómo arreglarlo>
    SIN-EVALS <ruta> — el skill no tiene carpeta evals/
Código de salida: 0 todo válido, 1 algún ERROR, 3 sin evals/ o sin casos.

El resto de scripts del skill importan de aquí el lector de frontmatter, la lista de casos y la gestión de las copias.
Solo usa la biblioteca estándar de Python 3 y `git`.
"""

import fnmatch
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile

# Tipos de evaluador y campos obligatorios de cada uno (k-skill/evals.md §5).
CAMPOS_POR_TIPO = {
    "regex": ["target", "pattern"],
    "tool_used": ["tool"],
    "tool_order": ["before", "after"],
    "file_exists": ["pattern"],
    "llm": ["focus"],
}
# Orígenes válidos de `target` y `focus` (k-skill/evals.md §5).
ORIGENES = ("response", "trace", "file")
# Prefijo de las copias temporales: permite reconocerlas en `git worktree list` si una prueba muere a medias.
PREFIJO_COPIA = "skill-test-"
# Carpetas que no son casos dentro de evals/.
NO_CASOS = {"results"}


# ---------------------------------------------------------------- frontmatter

def _partir(texto, separador):
    """Parte por `separador` respetando comillas, llaves y corchetes."""
    partes, actual, profundidad, comilla = [], "", 0, None
    for c in texto:
        if comilla:
            actual += c
            if c == comilla:
                comilla = None
        elif c in "'\"":
            comilla = c
            actual += c
        elif c in "{[":
            profundidad += 1
            actual += c
        elif c in "}]":
            profundidad -= 1
            actual += c
        elif c == separador and profundidad == 0:
            partes.append(actual)
            actual = ""
        else:
            actual += c
    partes.append(actual)
    return partes


def valor(texto):
    """Convierte un valor YAML de una línea: escalar, `{a: b}` o `[a, b]`."""
    texto = texto.strip()
    if texto.startswith("{") and texto.endswith("}"):
        resultado = {}
        for parte in _partir(texto[1:-1], ","):
            if parte.strip():
                clave, _, resto = parte.partition(":")
                resultado[clave.strip()] = valor(resto)
        return resultado
    if texto.startswith("[") and texto.endswith("]"):
        return [valor(p) for p in _partir(texto[1:-1], ",") if p.strip()]
    if len(texto) >= 2 and texto[0] == texto[-1] and texto[0] in "'\"":
        return texto[1:-1]
    if texto in ("true", "false"):
        return texto == "true"
    if re.fullmatch(r"-?\d+", texto):
        return int(texto)
    if re.fullmatch(r"-?\d+\.\d+", texto):
        return float(texto)
    return texto


def leer_frontmatter(ruta):
    """Devuelve (campos, cuerpo). Solo admite valores de una línea, que es lo que usan prompt.md y los graders."""
    with open(ruta, encoding="utf-8") as f:
        texto = f.read()
    m = re.match(r"---\n(.*?)\n---\n?(.*)", texto, re.S)
    if not m:
        return {}, texto
    campos = {}
    for linea in m.group(1).splitlines():
        if linea.strip() and not linea.lstrip().startswith("#"):
            clave, _, resto = linea.partition(":")
            campos[clave.strip()] = valor(resto)
    return campos, m.group(2)


# ---------------------------------------------------------------- skill y casos

def raiz_repo():
    salida = subprocess.run(["git", "rev-parse", "--show-toplevel"], capture_output=True, text=True)
    if salida.returncode != 0:
        sys.exit("ERROR: no estás dentro de un repositorio git; ejecuta el script desde la raíz del proyecto.")
    return salida.stdout.strip()


def resolver_skill(argumento):
    """Acepta el nombre del skill o la ruta a su carpeta; devuelve (nombre, carpeta absoluta)."""
    if os.path.isdir(argumento):
        carpeta = os.path.abspath(argumento)
    else:
        carpeta = os.path.join(raiz_repo(), ".claude", "skills", argumento)
    if not os.path.isfile(os.path.join(carpeta, "SKILL.md")):
        sys.exit(f"ERROR: {carpeta} no tiene SKILL.md; pasa el nombre de un skill de .claude/skills/ o la ruta a su carpeta.")
    return os.path.basename(carpeta.rstrip("/")), carpeta


def casos(carpeta_skill, filtro=None):
    evals = os.path.join(carpeta_skill, "evals")
    if not os.path.isdir(evals):
        return None
    nombres = sorted(n for n in os.listdir(evals) if os.path.isdir(os.path.join(evals, n)) and n not in NO_CASOS)
    if filtro:
        nombres = [n for n in nombres if fnmatch.fnmatch(n, filtro)]
    return [os.path.join(evals, n) for n in nombres]


def graders(carpeta_caso):
    """Devuelve [(nombre, campos, cuerpo)] de los evaluadores del caso."""
    carpeta = os.path.join(carpeta_caso, "graders")
    if not os.path.isdir(carpeta):
        return []
    resultado = []
    for fichero in sorted(os.listdir(carpeta)):
        if fichero.endswith(".md"):
            campos, cuerpo = leer_frontmatter(os.path.join(carpeta, fichero))
            resultado.append((fichero[:-3], campos, cuerpo))
    return resultado


def _validar_origen(origen, campo):
    if not isinstance(origen, dict) or origen.get("source") not in ORIGENES:
        return f"`{campo}` debe ser {{ source: response|trace|file, path: <fichero> }}"
    if origen["source"] == "file" and not origen.get("path"):
        return f"`{campo}` con source: file necesita `path`"
    return None


def validar_caso(carpeta_caso):
    """Devuelve la lista de errores del caso (vacía si es válido)."""
    errores = []
    if not os.path.isfile(os.path.join(carpeta_caso, "prompt.md")):
        errores.append("falta prompt.md; crea uno con lo que escribiría el usuario (plantilla en .claude/skills/skill-test/templates/caso/)")
    else:
        _, cuerpo = leer_frontmatter(os.path.join(carpeta_caso, "prompt.md"))
        if not cuerpo.strip():
            errores.append("prompt.md no tiene texto tras el frontmatter; escribe el prompt del usuario")
    lista = graders(carpeta_caso)
    if not lista:
        errores.append("no hay ningún evaluador en graders/; añade al menos un graders/<criterio>.md")
    for nombre, campos, cuerpo in lista:
        tipo = campos.get("type")
        if tipo not in CAMPOS_POR_TIPO:
            errores.append(f"graders/{nombre}.md: `type` debe ser uno de {', '.join(CAMPOS_POR_TIPO)}")
            continue
        for campo in CAMPOS_POR_TIPO[tipo]:
            if campo not in campos:
                errores.append(f"graders/{nombre}.md: el tipo {tipo} necesita `{campo}` en el frontmatter")
        for campo in ("target", "focus"):
            if campo in campos:
                problema = _validar_origen(campos[campo], campo)
                if problema:
                    errores.append(f"graders/{nombre}.md: {problema}")
        if tipo == "tool_order":
            for campo in ("before", "after"):
                if campo in campos and not (isinstance(campos[campo], dict) and campos[campo].get("tool")):
                    errores.append(f"graders/{nombre}.md: `{campo}` debe ser {{ tool: <herramienta>, input_match: <regex opcional> }}")
        if tipo == "llm" and not ("PASS" in cuerpo and "FAIL" in cuerpo):
            errores.append(f"graders/{nombre}.md: la rúbrica llm necesita una condición PASS y otra FAIL concretas")
        for campo in ("pattern", "input_match"):
            if isinstance(campos.get(campo), str) and tipo != "file_exists":
                try:
                    re.compile(campos[campo])
                except re.error as e:
                    errores.append(f"graders/{nombre}.md: `{campo}` no es una regex válida ({e})")
    return errores


# ---------------------------------------------------------------- copias temporales

def crear_copia(raiz):
    """Crea un worktree temporal con el .claude/skills/ actual y sin ninguna carpeta evals/. Devuelve su ruta."""
    destino = tempfile.mkdtemp(prefix=PREFIJO_COPIA)
    os.rmdir(destino)
    salida = subprocess.run(["git", "-C", raiz, "worktree", "add", "--detach", "--quiet", destino, "HEAD"], capture_output=True, text=True)
    if salida.returncode != 0:
        raise RuntimeError(f"no se pudo crear el worktree en {destino}: {salida.stderr.strip()}")
    # El worktree trae los skills commiteados: se sustituyen por los del árbol de trabajo, que son los que se prueban.
    skills_destino = os.path.join(destino, ".claude", "skills")
    shutil.rmtree(skills_destino, ignore_errors=True)
    shutil.copytree(os.path.join(raiz, ".claude", "skills"), skills_destino, symlinks=True)
    for actual, carpetas, _ in os.walk(destino):
        if ".git" in carpetas:
            carpetas.remove(".git")
        if "evals" in carpetas:
            shutil.rmtree(os.path.join(actual, "evals"))
            carpetas.remove("evals")
    return destino


def borrar_copia(raiz, destino):
    subprocess.run(["git", "-C", raiz, "worktree", "remove", "--force", destino], capture_output=True)
    shutil.rmtree(destino, ignore_errors=True)
    subprocess.run(["git", "-C", raiz, "worktree", "prune"], capture_output=True)


def settings(skill, variante):
    """Settings de una sola sesión: nunca se escriben en .claude/settings*.json."""
    datos = {"permissions": {"deny": ["Read(**/evals/**)", "Edit(**/evals/**)", "Write(**/evals/**)"]}}
    if variante == "sin":
        datos["skillOverrides"] = {skill: "off"}
    return json.dumps(datos)


# ---------------------------------------------------------------- CLI

def main(argv):
    if len(argv) < 2 or argv[0] != "validar":
        sys.exit("ERROR: uso: preparar.py validar <skill> [--casos=<glob>]")
    filtro = next((a.split("=", 1)[1] for a in argv[2:] if a.startswith("--casos=")), None)
    _, carpeta = resolver_skill(argv[1])
    lista = casos(carpeta, filtro)
    if lista is None:
        print(f"SIN-EVALS {os.path.join(carpeta, 'evals')} — el skill no tiene carpeta evals/")
        return 3
    if not lista:
        print(f"SIN-EVALS {os.path.join(carpeta, 'evals')} — no hay casos{' que cumplan ' + filtro if filtro else ''}")
        return 3
    hay_error = False
    for caso in lista:
        errores = validar_caso(caso)
        if errores:
            hay_error = True
            for error in errores:
                print(f"ERROR {caso} — {error}")
        else:
            print(f"OK {os.path.basename(caso)} — {len(graders(caso))} evaluadores")
    return 1 if hay_error else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
