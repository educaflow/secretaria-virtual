---
name: <nombre-skill>
description: <Qué hace, en tercera persona, con el caso principal primero. Úsalo cuando <situaciones y palabras con las que lo pediría el usuario>. Sin explicar el proceso; LIMIT 1.024 caracteres.>
handoffs:
  - label: <Acción siguiente legible>
    agent: <nombre del skill siguiente>
    prompt: <prompt sugerido, con la ruta del artefacto o {carpeta-iniciativa}>
---

# <nombre-skill>

<Frase de entrada: rol que asume el modelo + qué transforma en qué + posición en el pipeline.>

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `<tema>.md` | <qué contiene> | <cuándo> |
| `agents/<rol>.md` | <rol del subagente> | Al lanzar <el rol> |
| `scripts/<script>.py` | <qué calcula> | Se ejecuta en la Fase <N> |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). <Explicación de qué argumentos espera.>

---

## Outline

1. **<Verbo>** … (Fase 0)
2. **<Verbo>** … (Fase 1)
3. **<Verbo>** … (Fase 2)

**STOP conditions**:

- <Caso bloqueante 1> → **ERROR** y detente.
- <Caso bloqueante 2> → **STOP** y pregunta al usuario.
- <Caso bloqueante 3> → **MUST NOT** continuar sin aprobación.

---

## 1. Entrada y salida

- **Entrada**: <fichero(s) que lee>.
- **Salida**: <fichero(s) que escribe>.
- **Dependencias**: <intérpretes o herramientas que necesitan los scripts>.

---

## 2. Principios

### 2.1 <Principio 1>
### 2.2 <Principio 2>

---

## 3. Fase 0 — <Nombre>

1. Ejecuta `python3 .claude/skills/<nombre-skill>/scripts/<script>.py <args>`.
2. <Paso.>

## 4. Fase 1 — <Nombre>

1. Lanza un subagente que lea `agents/<rol>.md` y pásale `<entrada_1>` y `<entrada_2>`.
2. <Paso.>

## 5. Fase N — <Nombre>

### 5.1 Checklist

- [ ] ¿<verificación>?

**MUST NOT** devolver el artefacto con ítems pendientes.
**LIMIT**: máximo 3 iteraciones de corrección; si siguen fallando, documenta lo residual y avisa al usuario.

---

## Quick Guidelines

- <Principio 1 condensado.>
- <Principio 2 condensado.>

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — …
- `--out=<ruta>` — …
- `--root=<ruta>` — …

En uso normal no se especifican.
