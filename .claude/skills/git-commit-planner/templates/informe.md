## 1. Resumen del estado actual
<rama y qué trabajos hay mezclados.>

## 2. Cambios detectados
- **<Unidad funcional>** — <intención>. Archivos: <número de ficheros>.
- …

## 3. Plan de commits

| # | Commit | Tipo | Descripción | Confianza |
|---|--------|------|-------------|-----------|
| 1 | `<mensaje>` | <tipo> | <qué hace> | Alta |

<Filas en el orden de la sección 7: `#` es la posición del commit en ella y es el `<n>` de las secciones 4 y 5.>

## 4. Detalle de cada commit

### Commit <n> — <mensaje>

**Objetivo:** <para qué sirve>

**Archivos:**
- `<ruta>`

**Dependencias:** <commits previos requeridos, o «ninguna»>

**Confianza:** <Alta | Media | Baja>

**Motivo:** <solo si la confianza es Media o Baja: la ambigüedad>

## 5. Archivos que participan en varios commits o en un commit y en dudosos

### `<ruta>`
- Commit <n>: `@@ … @@` <descripción>
- Commit <m>: `@@ … @@` <descripción>
- Dudoso (sección 6): `@@ … @@` <por qué>

## 6. Cambios dudosos o posiblemente accidentales

| Archivo | Cambio | Por qué es sospechoso | ¿Conservar? | ¿Commit aparte? | ¿Descartable? |
|---------|--------|-----------------------|-------------|-----------------|---------------|

## 7. Orden final recomendado

```text
1. <mensaje>
2. …
```

<Alternativas de división, si las hay, con su diferencia.>

## 8. Plan para ejecutar los commits

<Pasos de SKILL.md §7 (Fase 4) concretados con las rutas y hunks reales de este worktree.>
