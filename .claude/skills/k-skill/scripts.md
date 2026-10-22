# La carpeta `scripts/`

Guarda el código que hace operaciones deterministas: validar un fichero, leer o escribir un estado, calcular una tabla.
Un script es más fiable que pedirle al modelo que lo haga a mano, y no gasta contexto porque solo se lee su salida.

---

## Reglas

- **MUST** ir en `scripts/`, nunca suelto en la raíz del skill ni en otra carpeta. Excepción: los `fixture.sh` de `evals/` y lo que haya dentro de `templates/`.
- El `SKILL.md` lo cita con el **comando exacto** entre backticks y la palabra «ejecuta». Nunca «lee el script».
  - ✅ CORRECTO: ``Ejecuta `python3 .claude/skills/<skill>/scripts/estado.py marcar <test>`.``
  - ❌ INCORRECTO: `Lee scripts/estado.py y haz lo que dice.` (el script se ejecuta, no se lee)
  - ❌ INCORRECTO: `Usa el script de estado.` (sin comando exacto: el modelo inventa argumentos)
- Errores con mensaje claro que diga qué falta y cómo arreglarlo, porque el modelo corrige a partir de ese texto.
- Dependencias (intérprete, librerías, herramientas externas) declaradas en el `SKILL.md`.
- Sin constantes mágicas: cada valor fijo lleva un comentario con el porqué o la regla de la que sale.
