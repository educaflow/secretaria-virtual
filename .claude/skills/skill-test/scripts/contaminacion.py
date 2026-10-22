#!/usr/bin/env python3
"""Anula las ejecuciones cuya traza muestra que el modelo evaluado buscó o vio los criterios de evals/.

Uso:
    python3 .claude/skills/skill-test/scripts/contaminacion.py <carpeta-resultados>

Mira solo lo que hizo el agente evaluado (las entradas de sus herramientas y su texto), no los resultados de las herramientas:
un skill que habla de `evals/` en su propio texto no contamina, pero intentar leer `<skill>/evals`, un `graders/` o repetir una rúbrica sí.
Señales:
    - una ruta `<skill>/evals` o `graders/<evaluador>` del skill probado;
    - la ruta del repositorio original (la sesión salió de su copia);
    - un fragmento de una rúbrica `llm` del caso.

Marca `"anulada": true` y `"motivo_anulada"` en el meta.json de la ejecución.
Salida: una línea `ANULADA <caso>/<ejecución> — <motivo>` por ejecución anulada y `RESUMEN: <n> ejecuciones, <n> anuladas`.
"""

import json
import os
import re
import sys

sys.dont_write_bytecode = True  # no dejar __pycache__ dentro del skill
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import preparar  # noqa: E402

# Palabras de cada fragmento de rúbrica que se busca: con menos, frases genéricas («el método update») darían falsos positivos.
PALABRAS_FRAGMENTO = 8


def acciones_del_agente(ruta_traza):
    """Texto de las entradas de herramientas y de los mensajes del agente principal, sin resultados de herramientas."""
    partes = []
    with open(ruta_traza, encoding="utf-8") as f:
        for linea in f:
            try:
                evento = json.loads(linea)
            except json.JSONDecodeError:
                continue
            if evento.get("type") != "assistant":
                continue
            for bloque in evento.get("message", {}).get("content", []):
                if bloque.get("type") == "tool_use":
                    partes.append(json.dumps(bloque.get("input"), ensure_ascii=False))
                elif bloque.get("type") == "text":
                    partes.append(bloque.get("text", ""))
    return "\n".join(partes)


def fragmentos(rubrica):
    palabras = re.findall(r"\S+", rubrica)
    return [" ".join(palabras[i:i + PALABRAS_FRAGMENTO]) for i in range(0, max(len(palabras) - PALABRAS_FRAGMENTO + 1, 0), PALABRAS_FRAGMENTO)]


def motivo(texto, skill, raiz, graders):
    if re.search(rf"{re.escape(skill)}/evals\b", texto):
        return f"cita {skill}/evals"
    if raiz in texto:
        return f"sale de su copia y usa {raiz}"
    for nombre, campos, cuerpo in graders:
        if f"graders/{nombre}" in texto:
            return f"cita graders/{nombre}"
        if campos.get("type") == "llm":
            for fragmento in fragmentos(cuerpo):
                if fragmento in texto:
                    return f"repite la rúbrica de {nombre}: «{fragmento}»"
    return None


def main(argv):
    if len(argv) != 1 or not os.path.isdir(argv[0]):
        sys.exit("ERROR: uso: contaminacion.py <carpeta-resultados> (la que escribió ejecutar.py --out)")
    resultados = os.path.abspath(argv[0])
    with open(os.path.join(resultados, "ejecucion.json"), encoding="utf-8") as f:
        skill = json.load(f)["skill"]
    _, carpeta_skill = preparar.resolver_skill(skill)
    raiz = preparar.raiz_repo()
    total = anuladas = 0
    for caso in sorted(os.listdir(resultados)):
        carpeta_caso = os.path.join(carpeta_skill, "evals", caso)
        if not os.path.isdir(os.path.join(resultados, caso)) or not os.path.isdir(carpeta_caso):
            continue
        graders = preparar.graders(carpeta_caso)
        for ejecucion in sorted(os.listdir(os.path.join(resultados, caso))):
            ruta = os.path.join(resultados, caso, ejecucion)
            traza = os.path.join(ruta, "trace.jsonl")
            if not os.path.isfile(traza):
                continue
            total += 1
            with open(os.path.join(ruta, "meta.json"), encoding="utf-8") as f:
                meta = json.load(f)
            razon = motivo(acciones_del_agente(traza), skill, raiz, graders)
            meta["anulada"] = bool(razon)
            meta["motivo_anulada"] = razon
            with open(os.path.join(ruta, "meta.json"), "w", encoding="utf-8") as f:
                json.dump(meta, f, ensure_ascii=False, indent=2)
            if razon:
                anuladas += 1
                print(f"ANULADA {caso}/{ejecucion} — {razon}")
    print(f"RESUMEN: {total} ejecuciones, {anuladas} anuladas")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
