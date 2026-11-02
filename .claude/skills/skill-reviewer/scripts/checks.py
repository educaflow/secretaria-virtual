#!/usr/bin/env python3
"""Comprueba los checks de tipo `script` de `.claude/skills/k-skill/checks.md` sobre un skill.

Uso:
    python3 .claude/skills/skill-reviewer/scripts/checks.py <carpeta-skill>

Salida, una línea por resultado:
    PASS CHK-<ID>
    FAIL CHK-<ID> <fichero> — <qué falla>; <cómo arreglarlo>
    N/A  CHK-<ID> — <motivo>
y una última línea `RESUMEN: <n> PASS, <n> FAIL, <n> N/A`.

Código de salida: 0 sin FAIL, 1 con algún FAIL, 2 si la carpeta no es un skill.
Solo usa la biblioteca estándar de Python 3.
"""

import os
import re
import subprocess
import sys

# CHK-FM.2 — k-skill/frontmatter.md §2: LIMIT de la description.
MAX_DESCRIPTION_CHARS = 1024
# CHK-EST.11 — k-skill/estructura.md §3.5: LIMIT de palabras por fichero .md.
MAX_WORDS = 2500
# CHK-EST.10 — k-skill/estructura.md §3.4: a partir de estas líneas el .md necesita índice...
INDEX_REQUIRED_FROM_LINES = 100
# ...y el `## Índice` tiene que estar en estas primeras líneas tras el frontmatter.
INDEX_WITHIN_LINES = 40
# CHK-EST.15 — k-skill/SKILL.md §3.2: LIMIT de bullets de Quick Guidelines.
MAX_QUICK_GUIDELINES_BULLETS = 10
# CHK-EV.1 / CHK-EV.2 — k-skill/evals.md §6.
MIN_GRADERS_PER_CASE = 2
MIN_EVAL_CASES = 3

# CHK-EST.7 — k-skill/estructura.md §1: carpetas permitidas en la raíz, con su singular para CHK-EST.9.
ALLOWED_DIRS = {
    "agents": "agent",
    "templates": "template",
    "examples": "example",
    "recetas": "receta",
    "references": "reference",
    "scripts": "script",
    "assets": "asset",
    "evals": "eval",
}
# CHK-EST.4 — k-skill/estructura.md §3.1: carpetas que pueden ir en la tabla índice como una sola fila.
FOLDER_ROWS_ALLOWED = ("evals/", "assets/")
# CHK-EST.8 — k-skill/estructura.md §3.3: nombres exentos de kebab-case.
KEBAB_EXEMPT = {"SKILL.md", "README.md", ".gitignore"}
# CHK-SC.1 — k-skill/scripts.md: extensiones que cuentan como script y carpetas donde pueden estar.
SCRIPT_EXTENSIONS = (".py", ".sh", ".js", ".ts", ".rb", ".pl")
SCRIPT_DIRS_ALLOWED = ("scripts/", "evals/", "templates/")
# CHK-SC.2: intérpretes o prefijos con los que empieza un comando exacto.
COMMAND_PREFIX = r"(?:python3?|bash|sh|node|npx|\./|\.claude/)"
# CHK-EV.3 — k-skill/evals.md §5: tipos de evaluador válidos.
GRADER_TYPES = {"regex", "tool_used", "tool_order", "file_exists", "llm"}
# Ficheros y carpetas que no forman parte del skill.
IGNORED_NAMES = {".git", "__pycache__", ".DS_Store"}

KEBAB_RE = re.compile(r"^[a-z0-9]+(?:-[a-z0-9]+)*(?:\.[a-z0-9]+)*$")
INDEX_HEADING_RE = re.compile(r"^##\s+(?:\d+\.\s*)?Índice\s*$")
TABLE_HEADER_RE = re.compile(r"^\|\s*Fichero\s*\|\s*Qué contiene\s*\|\s*Cuándo cargarlo\s*\|")
INTERNAL_PATH_RE = re.compile(r"`((?:" + "|".join(ALLOWED_DIRS) + r")/[^`\s<>{}*]+\.[A-Za-z0-9]+)`")
MD_LINK_RE = re.compile(r"\]\(([^)\s]+)\)")
AGENT_SECTIONS = ["Rol", "Entradas", "Proceso", "Criterios", "Salida", "Pautas"]

results = []


def report(status, check_id, detail=""):
    results.append((status, check_id, detail))


def fail(check_id, fichero, problema, arreglo):
    report("FAIL", check_id, f"{fichero} — {problema}; {arreglo}")


def read(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read()


def split_frontmatter(text):
    """Devuelve (dict del frontmatter, líneas del cuerpo). Solo entiende claves de primer nivel."""
    lines = text.split("\n")
    if not lines or lines[0].strip() != "---":
        return {}, lines
    try:
        end = lines.index("---", 1)
    except ValueError:
        return {}, lines
    fm, key = {}, None
    for line in lines[1:end]:
        match = re.match(r"^([A-Za-z_][\w-]*):\s*(.*)$", line)
        if match:
            key = match.group(1)
            value = match.group(2).strip()
            fm[key] = "" if value in (">", "|", ">-", "|-") else value
        elif key and line.startswith((" ", "\t")):
            fm[key] = (fm[key] + " " + line.strip()).strip()
    return fm, lines[end + 1:]


def outside_code(lines):
    """Itera (índice, línea) saltando los bloques de código cercados."""
    fence = None
    for i, line in enumerate(lines):
        stripped = line.lstrip()
        marker = re.match(r"^(`{3,}|~{3,})", stripped)
        if marker:
            if fence is None:
                fence = marker.group(1)
            elif stripped.startswith(fence):
                fence = None
            continue
        if fence is None:
            yield i, line


def section(lines, title_re):
    """Líneas de la primera sección `##`/`###` cuyo título encaja, hasta el siguiente encabezado del mismo nivel o superior."""
    start, level = None, None
    for i, line in outside_code(lines):
        match = re.match(r"^(#{1,6})\s+(.*)$", line)
        if not match:
            continue
        if start is None and re.match(title_re, match.group(2).strip()):
            start, level = i, len(match.group(1))
        elif start is not None and len(match.group(1)) <= level:
            return lines[start + 1:i]
    return lines[start + 1:] if start is not None else None


def collect_files(root):
    files = []
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in IGNORED_NAMES)
        rel_dir = os.path.relpath(dirpath, root)
        if rel_dir.replace(os.sep, "/").startswith("evals/results"):
            dirnames[:] = []
            continue
        for name in sorted(filenames):
            if name in IGNORED_NAMES:
                continue
            rel = os.path.normpath(os.path.join(rel_dir, name)).replace(os.sep, "/")
            files.append(rel)
    return files


def check_frontmatter(name, fm):
    if not fm.get("name"):
        fail("CHK-FM.1", "SKILL.md", "falta `name` en el frontmatter", f"añade `name: {name}`")
    elif fm["name"] != name:
        fail("CHK-FM.1", "SKILL.md", f"`name: {fm['name']}` no coincide con la carpeta `{name}`", "iguala el `name` al nombre de la carpeta")
    else:
        report("PASS", "CHK-FM.1")
    description = fm.get("description", "")
    if not description:
        fail("CHK-FM.2", "SKILL.md", "falta `description` en el frontmatter", "añade qué hace y cuándo usarlo")
    elif len(description) > MAX_DESCRIPTION_CHARS:
        fail("CHK-FM.2", "SKILL.md", f"la `description` tiene {len(description)} caracteres (LIMIT {MAX_DESCRIPTION_CHARS})", "quita el proceso y deja qué hace y cuándo usarlo")
    else:
        report("PASS", "CHK-FM.2")


def check_skill_md_structure(name, body, action):
    h1 = next((line for _, line in outside_code(body) if re.match(r"^#\s", line)), None)
    if h1 is None or h1.strip() != f"# {name}":
        fail("CHK-EST.2", "SKILL.md", f"el H1 es `{(h1 or '').strip()}`", f"el primer H1 debe ser `# {name}`")
    else:
        report("PASS", "CHK-EST.2")

    if not action:
        report("N/A", "CHK-EST.13", "— skill knowledge (`k-*`)")
        report("N/A", "CHK-EST.15", "— skill knowledge (`k-*`)")
        return
    problems = []
    user_input = section(body, r"^User Input$")
    if user_input is None:
        problems.append("falta `## User Input`")
    elif not any(line.strip() == "$ARGUMENTS" for line in user_input):
        problems.append("`## User Input` no tiene el placeholder de argumentos en un bloque `text`")
    if section(body, r"^Outline$") is None:
        problems.append("falta `## Outline`")
    if not any("**STOP conditions**" in line for line in body):
        problems.append("faltan las **STOP conditions**")
    if problems:
        fail("CHK-EST.13", "SKILL.md", ", ".join(problems), "añade las secciones REQUIRED de un action-skill")
    else:
        report("PASS", "CHK-EST.13")

    guidelines = section(body, r"^(?:\d+\.\s*)?Quick Guidelines$")
    if guidelines is None:
        fail("CHK-EST.15", "SKILL.md", "falta `## Quick Guidelines`", "añade la sección al final del cuerpo")
    else:
        bullets = sum(1 for line in guidelines if line.startswith("- "))
        if bullets > MAX_QUICK_GUIDELINES_BULLETS:
            fail("CHK-EST.15", "SKILL.md", f"`Quick Guidelines` tiene {bullets} bullets (LIMIT {MAX_QUICK_GUIDELINES_BULLETS})", "funde o quita bullets")
        else:
            report("PASS", "CHK-EST.15")


def index_table_rows(body):
    """Entradas de la tabla índice si está dentro de la primera sección `##`, que debe ser `## Índice`."""
    first_h2 = None
    for i, line in outside_code(body):
        if line.startswith("## "):
            if first_h2 is None:
                first_h2 = i
                if not INDEX_HEADING_RE.match(line):
                    return None
            else:
                break
        elif first_h2 is not None and TABLE_HEADER_RE.match(line):
            rows = []
            for row in body[i + 2:]:
                if not row.startswith("|"):
                    break
                cell = row.split("|")[1]
                match = re.search(r"`([^`]+)`", cell)
                if match:
                    rows.append(match.group(1).strip())
            return rows
    return None


def check_index_table(root, files, body, sdd):
    others = [f for f in files if f != "SKILL.md"]
    if sdd:
        for check_id in ("CHK-EST.3", "CHK-EST.4"):
            report("N/A", check_id, "— skill `sdd-*`, exento")
        return None
    if not others:
        for check_id in ("CHK-EST.3", "CHK-EST.4"):
            report("N/A", check_id, "— el skill solo tiene `SKILL.md`")
        return None
    rows = index_table_rows(body)
    if rows is None:
        fail("CHK-EST.3", "SKILL.md", "no hay tabla `| Fichero | Qué contiene | Cuándo cargarlo |` en un `## Índice` que sea la primera sección", "añádela tras la frase de entrada con todos los ficheros")
        report("N/A", "CHK-EST.4", "— sin tabla índice (→ CHK-EST.3)")
        return None
    report("PASS", "CHK-EST.3")
    folder_rows = [r for r in rows if r in FOLDER_ROWS_ALLOWED]
    orphans = [f for f in others if f not in rows and not any(f.startswith(folder) for folder in folder_rows)]
    for orphan in orphans:
        fail("CHK-EST.4", orphan, "no aparece en la tabla índice del `SKILL.md`", "añade su fila con qué contiene y cuándo cargarlo, o bórralo si sobra")
    if not orphans:
        report("PASS", "CHK-EST.4")
    return rows


def check_references(root, md_files, rows):
    broken = []
    for row in rows or []:
        if not os.path.exists(os.path.join(root, row)):
            broken.append(("SKILL.md", f"la fila de la tabla índice `{row}` no existe"))
    for rel in md_files:
        if rel.startswith("evals/"):
            continue
        lines = read(os.path.join(root, rel)).split("\n")
        instructive = rel == "SKILL.md" or rel.startswith("agents/")
        for _, line in outside_code(lines):
            for target in MD_LINK_RE.findall(line):
                if re.match(r"^(?:[a-z]+:|#)", target):
                    continue
                path = target.split("#")[0]
                if path and not os.path.exists(os.path.normpath(os.path.join(root, os.path.dirname(rel), path))):
                    broken.append((rel, f"el enlace `{target}` no existe"))
            if instructive and "✅" not in line and "❌" not in line:
                for path in INTERNAL_PATH_RE.findall(line):
                    if not os.path.exists(os.path.join(root, path)):
                        broken.append((rel, f"la ruta `{path}` no existe"))
    for fichero, problema in sorted(set(broken)):
        fail("CHK-EST.5", fichero, problema, "corrige la ruta o crea el fichero")
    if not broken:
        report("PASS", "CHK-EST.5")


def check_names_and_folders(root, files, sdd):
    if sdd:
        for check_id in ("CHK-EST.7", "CHK-EST.8", "CHK-EST.9"):
            report("N/A", check_id, "— skill `sdd-*`, exento")
        return
    top_dirs = sorted({f.split("/")[0] for f in files if "/" in f})
    bad_dirs = [d for d in top_dirs if d not in ALLOWED_DIRS]
    for d in bad_dirs:
        fail("CHK-EST.7", f"{d}/", "carpeta fuera del árbol de k-skill", f"usa una de {', '.join(ALLOWED_DIRS)} o pasa el tema a un `<tema>.md` en la raíz")
    if not bad_dirs:
        report("PASS", "CHK-EST.7")

    components = set()
    for f in files:
        parts = f.split("/")
        if parts[0] == "evals":
            parts = parts[:1] + [p for p in parts[1:] if p != "results"]
        for i in range(len(parts)):
            components.add(("/".join(parts[:i + 1]), parts[i]))
    bad_names = sorted(path for path, part in components if part not in KEBAB_EXEMPT and not KEBAB_RE.match(part))
    for path in bad_names:
        fail("CHK-EST.8", path, "el nombre no está en kebab-case", "renómbralo en minúsculas con guiones y actualiza sus referencias")
    if not bad_names:
        report("PASS", "CHK-EST.8")

    repeated = []
    for f in files:
        top = f.split("/")[0]
        if top in ALLOWED_DIRS and "/" in f:
            stem = os.path.splitext(os.path.basename(f))[0]
            if {top, ALLOWED_DIRS[top]} & set(stem.lower().split("-")):
                repeated.append(f)
    for f in repeated:
        fail("CHK-EST.9", f, "el nombre repite su carpeta", "quita del nombre la palabra de la carpeta")
    if not repeated:
        report("PASS", "CHK-EST.9")


def check_md_files(root, md_files, sdd):
    missing_index, too_long, deep = [], [], []
    for rel in md_files:
        text = read(os.path.join(root, rel))
        _, body = split_frontmatter(text)
        if not sdd and not rel.startswith("evals/") and len(text.rstrip("\n").split("\n")) > INDEX_REQUIRED_FROM_LINES:
            if not any(INDEX_HEADING_RE.match(line) for line in body[:INDEX_WITHIN_LINES]):
                missing_index.append(rel)
        words = len(text.split())
        if words > MAX_WORDS:
            too_long.append((rel, words))
        if any(re.match(r"^#{5,}\s", line) for _, line in outside_code(body)):
            deep.append(rel)
    if sdd:
        report("N/A", "CHK-EST.10", "— skill `sdd-*`, exento")
    else:
        for rel in missing_index:
            fail("CHK-EST.10", rel, f"tiene más de {INDEX_REQUIRED_FROM_LINES} líneas y no tiene `## Índice` en sus primeras {INDEX_WITHIN_LINES}", "añade un `## Índice` con sus secciones tras la frase de entrada")
        if not missing_index:
            report("PASS", "CHK-EST.10")
    for rel, words in too_long:
        fail("CHK-EST.11", rel, f"tiene {words} palabras (LIMIT {MAX_WORDS})", "pásalo por /skill-compact o pártelo por tema")
    if not too_long:
        report("PASS", "CHK-EST.11")
    for rel in deep:
        fail("CHK-EST.19", rel, "tiene encabezados H5 o más profundos", "replantea la estructura hasta H4 como máximo")
    if not deep:
        report("PASS", "CHK-EST.19")


def check_single_skill_md(files):
    extra = [f for f in files if os.path.basename(f) == "SKILL.md" and f != "SKILL.md"]
    for f in extra:
        fail("CHK-EST.1", f, "hay otro `SKILL.md` dentro del skill", "renómbralo o sácalo a su propio skill")
    if not extra:
        report("PASS", "CHK-EST.1")


def check_agents(root, files, skill_md_lines):
    agent_files = [f for f in files if f.startswith("agents/") and f.endswith(".md")]
    if not agent_files:
        for check_id in ("CHK-AG.1", "CHK-AG.2", "CHK-AG.4", "CHK-AG.5", "CHK-AG.6"):
            report("N/A", check_id, "— sin `agents/`")
        return
    failures = {check_id: 0 for check_id in ("CHK-AG.1", "CHK-AG.2", "CHK-AG.4", "CHK-AG.5", "CHK-AG.6")}
    cited_lines = [line for _, line in outside_code(skill_md_lines) if not line.startswith("|")]
    for rel in agent_files:
        lines = read(os.path.join(root, rel)).split("\n")
        found = []
        for _, line in outside_code(lines):
            match = re.match(r"^#{2,3}\s+(\w+)", line)
            if match and match.group(1) in AGENT_SECTIONS and match.group(1) not in found:
                found.append(match.group(1))
        if found != AGENT_SECTIONS:
            failures["CHK-AG.1"] += 1
            fail("CHK-AG.1", rel, f"secciones encontradas {found}", f"usa {AGENT_SECTIONS} en ese orden (plantilla de k-skill/agents.md)")
        if re.search(r"SKILL\.md`?\s*§", "\n".join(lines)):
            failures["CHK-AG.2"] += 1
            fail("CHK-AG.2", rel, "cita secciones del `SKILL.md`", "pásale ese dato como entrada con nombre en `## Entradas`")
        criterios = "\n".join(section(lines, r"^Criterios\b") or []).lower()
        missing = [k for k in ("ok cuando", "fallo cuando", "en la duda") if k not in criterios]
        if missing:
            failures["CHK-AG.4"] += 1
            fail("CHK-AG.4", rel, f"a `## Criterios` le falta {missing}", "di cuándo pasa, cuándo falla y qué hacer en la duda")
        salida = "\n".join(section(lines, r"^Salida\b") or [])
        if "✅" not in salida or "❌" not in salida:
            failures["CHK-AG.5"] += 1
            fail("CHK-AG.5", rel, "`## Salida` no tiene un ✅ y un ❌", "añade un ejemplo correcto y uno incorrecto con su razón")
        if not any(rel in line for line in cited_lines):
            failures["CHK-AG.6"] += 1
            fail("CHK-AG.6", rel, "el `SKILL.md` no lo cita fuera de la tabla índice", "cítalo en la fase que lanza el subagente, con sus entradas")
    for check_id, count in failures.items():
        if count == 0:
            report("PASS", check_id)


def check_scripts(root, files, md_files):
    loose = [f for f in files if f.endswith(SCRIPT_EXTENSIONS) and not f.startswith(SCRIPT_DIRS_ALLOWED)]
    for f in loose:
        fail("CHK-SC.1", f, "script fuera de `scripts/`", "muévelo a `scripts/` y actualiza el comando que lo cita")
    if not loose:
        report("PASS", "CHK-SC.1")
    scripts = [f for f in files if f.startswith("scripts/")]
    if not scripts:
        report("N/A", "CHK-SC.2", "— sin `scripts/`")
        return
    lines = []
    for rel in md_files:
        if not rel.startswith("evals/"):
            lines += [line for _, line in outside_code(read(os.path.join(root, rel)).split("\n")) if not line.startswith("|")]
    uncited = []
    for f in scripts:
        command_re = re.compile(r"`" + COMMAND_PREFIX + r"[^`]*" + re.escape(f) + r"[^`]*`")
        if not any(re.search(r"ejecut", line, re.IGNORECASE) and command_re.search(line) for line in lines):
            uncited.append(f)
    for f in uncited:
        fail("CHK-SC.2", f, "ningún `.md` lo cita con su comando exacto en una línea con «ejecuta»", f"escribe «Ejecuta `python3 .claude/skills/<skill>/{f} <args>`» donde se usa")
    if not uncited:
        report("PASS", "CHK-SC.2")


def check_evals(root, name):
    evals = os.path.join(root, "evals")
    ids = ("CHK-EV.1", "CHK-EV.2", "CHK-EV.3", "CHK-EV.4", "CHK-EV.5", "CHK-EV.6")
    if not os.path.isdir(evals):
        for check_id in ids:
            report("N/A", check_id, "— sin `evals/`")
        return
    cases = sorted(d for d in os.listdir(evals) if os.path.isdir(os.path.join(evals, d)) and d != "results" and d not in IGNORED_NAMES)
    failures = {check_id: 0 for check_id in ids}
    for case in cases:
        case_dir = os.path.join(evals, case)
        graders_dir = os.path.join(case_dir, "graders")
        graders = sorted(g for g in os.listdir(graders_dir) if g.endswith(".md")) if os.path.isdir(graders_dir) else []
        prompt = os.path.join(case_dir, "prompt.md")
        if not os.path.isfile(prompt) or len(graders) < MIN_GRADERS_PER_CASE:
            failures["CHK-EV.1"] += 1
            fail("CHK-EV.1", f"evals/{case}/", f"prompt.md {'existe' if os.path.isfile(prompt) else 'falta'}, {len(graders)} evaluadores", f"necesita `prompt.md` y ≥{MIN_GRADERS_PER_CASE} ficheros en `graders/`")
        for g in graders:
            fm, _ = split_frontmatter(read(os.path.join(graders_dir, g)))
            if fm.get("type") not in GRADER_TYPES:
                failures["CHK-EV.3"] += 1
                fail("CHK-EV.3", f"evals/{case}/graders/{g}", f"`type: {fm.get('type', '')}` no es válido", f"usa uno de {sorted(GRADER_TYPES)}")
        fixture = os.path.join(case_dir, "fixture.sh")
        # Crear el evals/ de otro skill de juguete (`.claude/skills/<otro>/evals/`) sí vale: es la entrada de un skill que prueba skills.
        if os.path.isfile(fixture) and any(m.group(1) in (None, name) for m in re.finditer(r"(?:\.claude/skills/([\w-]+)/)?evals/", read(fixture))):
            failures["CHK-EV.4"] += 1
            fail("CHK-EV.4", f"evals/{case}/fixture.sh", "menciona rutas de `evals/`", "crea los ficheros de partida dentro de la carpeta de trabajo")
        if os.path.isfile(prompt):
            _, prompt_body = split_frontmatter(read(prompt))
            if re.search(r"(?<![\w-])/?" + re.escape(name) + r"(?![\w-])", "\n".join(prompt_body)):
                failures["CHK-EV.6"] += 1
                fail("CHK-EV.6", f"evals/{case}/prompt.md", "el prompt nombra el skill", "escríbelo como lo pediría un usuario, sin nombrar el skill")
    if len(cases) < MIN_EVAL_CASES:
        failures["CHK-EV.2"] += 1
        fail("CHK-EV.2", "evals/", f"tiene {len(cases)} casos", f"necesita ≥{MIN_EVAL_CASES}, sacados de fallos reales del modelo sin el skill")
    try:
        probe = os.path.join(evals, "results", "probe")
        ignored = subprocess.run(["git", "-C", root, "check-ignore", "-q", probe], capture_output=True).returncode
    except OSError:
        ignored = None
    if ignored == 0:
        pass
    elif ignored == 1:
        failures["CHK-EV.5"] += 1
        fail("CHK-EV.5", "evals/results/", "no está ignorado por git", "añade `evals/results/` a un `.gitignore`")
    else:
        failures["CHK-EV.5"] = -1
        report("N/A", "CHK-EV.5", "— no se pudo consultar git")
    for check_id, count in failures.items():
        if count == 0:
            report("PASS", check_id)


def main():
    if len(sys.argv) != 2:
        print("ERROR: uso: python3 .claude/skills/skill-reviewer/scripts/checks.py <carpeta-skill>")
        return 2
    root = os.path.abspath(sys.argv[1].rstrip("/"))
    if os.path.basename(root) == "SKILL.md":
        root = os.path.dirname(root)
    skill_md = os.path.join(root, "SKILL.md")
    if not os.path.isfile(skill_md):
        print(f"ERROR: {root} no es un skill: no tiene SKILL.md. Pasa la carpeta del skill, p. ej. .claude/skills/k-skill")
        return 2

    name = os.path.basename(root)
    sdd = name.startswith("sdd-")
    action = not name.startswith("k-")
    fm, body = split_frontmatter(read(skill_md))
    files = collect_files(root)
    md_files = [f for f in files if f.endswith(".md")]

    check_frontmatter(name, fm)
    check_single_skill_md(files)
    check_skill_md_structure(name, body, action)
    rows = check_index_table(root, files, body, sdd)
    check_references(root, md_files, rows)
    check_names_and_folders(root, files, sdd)
    check_md_files(root, md_files, sdd)
    check_agents(root, files, body)
    check_scripts(root, files, md_files)
    check_evals(root, name)

    def sort_key(result):
        area, number = re.match(r"CHK-(\w+)\.(\d+)", result[1]).groups()
        return (["FM", "EST", "AG", "SC", "EV"].index(area), int(number))

    for status, check_id, detail in sorted(results, key=sort_key):
        print(f"{status:<4} {check_id} {detail}".rstrip())
    counts = {s: sum(1 for r in results if r[0] == s) for s in ("PASS", "FAIL", "N/A")}
    print(f"RESUMEN: {counts['PASS']} PASS, {counts['FAIL']} FAIL, {counts['N/A']} N/A")
    return 1 if counts["FAIL"] else 0


if __name__ == "__main__":
    sys.exit(main())
