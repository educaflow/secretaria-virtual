# Frontmatter del `SKILL.md`

## Índice

1. Campos obligatorios
2. La `description`
3. Campos opcionales
4. Ejemplos ✅/❌

---

## 1. Campos obligatorios

| Campo | Para qué sirve |
|-------|----------------|
| `name` | Identificador del skill. **MUST** coincidir con el nombre de la carpeta contenedora. |
| `description` | Lo único del skill que el modelo ve siempre: con ella decide si lo carga. Reglas en §2. |

Falta `name` o `description` → **ERROR**.

---

## 2. La `description`

Dice **qué hace y cuándo usarlo**, no cómo lo hace.

- **En tercera persona.** «Revisa…», «Genera…». Nunca «Puedo…», «Te ayuda a…» ni «Usa esto para…».
- **Con el cuándo.** Incluye las situaciones y las palabras con las que el usuario lo pediría: «Úsalo cuando…».
- **Sin explicar el proceso.** Fases, subagentes, bucles y límites van en el cuerpo del `SKILL.md`, que solo se lee al cargarlo.
- **El caso principal primero.** La primera frase es el uso más frecuente; los secundarios, después.
- **LIMIT**: 1.024 caracteres.

✅ CORRECTO:

```yaml
description: Prueba un skill ejecutando los casos de su carpeta evals/ con el skill y sin él, y da una nota por caso. Úsalo cuando quieras comprobar si un skill funciona, después de editarlo o al cambiar de modelo. También valida que la carpeta evals/ tenga el formato correcto.
```

❌ INCORRECTO (segunda persona, sin el cuándo, explica el proceso y no dice cuál es el caso principal):

```yaml
description: Este skill te ayuda con los tests. Primero valida la carpeta, luego lanza un subagente ejecutor por caso con LIMIT 3, después un juez que vota tres veces y por último un script que calcula Δ.
```

---

## 3. Campos opcionales

| Campo | Cuándo se usa |
|-------|---------------|
| `allowed-tools` | Action-skills que restringen las herramientas. Lista **separada por comas**, con scoping opcional: `Bash(xmllint:*)`, `Write(.sdd/**)`, `Edit(tests/**)`, `Read`, `Skill`, `Agent`. **MUST** incluir toda herramienta que el cuerpo ordena usar (si manda editar, `Edit(...)`; si manda ejecutar un script, `Bash(python3:*)` o el intérprete que toque). |
| `handoffs` | Action-skills con siguiente paso en el pipeline: lista de `label`/`agent`/`prompt` (sintaxis en `templates/action-skill.md`); cada `prompt` **MUST** incluir la ruta del artefacto (o el placeholder `{carpeta-iniciativa}`). |

---

## 4. Ejemplos ✅/❌

- ❌ INCORRECTO:
  ```yaml
  ---
  name: SDD Analyst
  description: Analyzes specs.
  ---
  ```
  (`name` con espacios y mayúsculas, no coincide con la carpeta; `description` sin el cuándo)
- ❌ INCORRECTO: un frontmatter con solo `description` (falta `name` → **ERROR**)
- ✅ CORRECTO (`handoffs`): `prompt: Implementar el diseño recién generado en .sdd/drafts/{carpeta-iniciativa}/design/design.md`
- ❌ INCORRECTO (`handoffs`): `prompt: Implementar el diseño` (sin ruta: el siguiente skill no sabe qué artefacto procesar)
- ✅ CORRECTO (`allowed-tools`): `allowed-tools: Bash(ls:*), Bash(grep:*), Bash(find:*), Read, Skill, AskUserQuestion, Agent`
- ❌ INCORRECTO (`allowed-tools`): `allowed-tools: Read, Skill` en un skill cuyo cuerpo ordena editar ficheros (falta `Edit(...)`: la herramienta queda bloqueada)
