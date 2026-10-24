# La carpeta `agents/`

Un fichero de `agents/` describe el rol entero de un subagente que el skill lanza.
El modelo es `skill-creator/agents/` de Anthropic (`grader.md`, `comparator.md`, `analyzer.md`).

---

## 1. Cómo se usa

- El `SKILL.md` dice «lanza un subagente que lea `agents/juez.md`» y le pasa los valores de sus entradas.
- El fichero describe el rol entero; no es un texto para pegar en el prompt.
- **Roles hermanos** pueden compartir fichero con una sección por rol, si el `SKILL.md` dice cuál lee cada uno.
- **Modelo del subagente.** Por defecto hereda el modelo principal.
  Si el rol es mecánico (verificar, contar, comprobar formato o que un fichero existe), la cita del `SKILL.md` **MUST** indicar el modelo con que se lanza, porque uno más barato basta y el principal no lo baja solo.
  - ✅ CORRECTO: `Lanza un subagente con model: haiku que lea agents/verificador.md y pásale ruta_salida.`
  - ❌ INCORRECTO: `Lanza un subagente que lea agents/verificador.md.` (rol mecánico sin modelo: gasta el principal)
  - Los roles que juzgan, comparan, diseñan o corrigen se quedan con el modelo principal salvo que el skill necesite otro (p. ej. un juez distinto del modelo evaluado, → `evals.md`).
- **Nunca como `fork`.** Los subagentes de `agents/` **MUST NOT** lanzarse con `subagent_type: "fork"`, porque el fork hereda toda la conversación: rompe el rasgo autocontenido, arrastra el sesgo del principal (un verificador que vio razonar al implementador le da la razón) e ignora el `model`.

---

## 2. Plantilla interna

**REQUIRED**: todos los ficheros de `agents/` siguen esta plantilla, con estos encabezados y en este orden:

```markdown
# <Rol>

<Una línea: qué hace.>

## Rol
<Quién es, qué juzga y qué sesgo debe evitar.>

## Entradas
Te llegan en el prompt:
- `ruta_salida`: <qué es>
- `ficheros_a_revisar`: <qué es>

## Proceso
1. <verbo + objeto>
2. ...

## Criterios
- OK cuando: ...
- Fallo cuando: ...
- En la duda: ...

## Salida
<Formato exacto: token en la primera línea, o un fichero con su esquema.>
✅ <ejemplo correcto>
❌ <ejemplo incorrecto> (<por qué>)

## Pautas
- **MUST NOT** <…>
```

---

## 3. Rasgos obligatorios

- **Autocontenido.** **MUST NOT** citar secciones del `SKILL.md` («SKILL.md §2.3»): el subagente no lo tiene cargado. Todo lo que necesita le llega como entrada con nombre en `## Entradas`.
- **Criterios explícitos.** Dice cuándo algo pasa y cuándo falla, y en la duda falla. Si compara, tiene criterio principal, secundario y desempate.
- **Antisesgo dentro del rol.** Si juzga, el `## Rol` dice qué sesgo evita (p. ej. el comparador trabaja a ciegas, sin saber qué versión produjo cada salida).
- **Salida cerrada.** Tokens literales o un fichero con esquema fijo; si la consume un script, el subagente escribe un fichero (p. ej. JSON) con ese esquema.
