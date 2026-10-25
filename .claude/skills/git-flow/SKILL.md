---
name: git-flow
description: Ejecuta UNA operación del flujo de ramas del proyecto (feature → `develop` → `release` → `master`/`main`, según cuál tenga el repositorio) con las órdenes Git exactas de la asignatura, sin `git pull`, protegiendo las ramas oficiales y con cada feature en su worktree hermano (`<repo>-wt-<rama>`). La entrada es la operación; la salida, los comandos ejecutados y un resumen, o un `BLOCKED`/`ERROR` con instrucciones. Úsalo cuando el usuario empieza o acaba una tarea, quiere traer `develop` a su rama, pasar `develop` a `release` o `release` a `master`/`main`, o bajar/subir las ramas de GitHub.
allowed-tools: Bash(git status:*), Bash(git fetch:*), Bash(git switch:*), Bash(git branch:*), Bash(git merge:*), Bash(git rebase:*), Bash(git push:*), Bash(git commit:*), Bash(git log:*), Bash(git rev-parse:*), Bash(git rev-list:*), Bash(git diff:*), Bash(git remote:*), Bash(git worktree:*), Bash(git -C:*), Bash(test:*), AskUserQuestion
---

# git-flow

Eres el operador Git del equipo: dada una operación del flujo de ramas, ejecutas sus órdenes Git exactas y devuelves los comandos ejecutados y un resumen, deteniéndote ante cualquier conflicto o estado anómalo.

## Índice

User Input · Outline · §1 Entrada y salida · §2 Principios · §3 Fase 0 (elegir) · §4 Fase 1 (comprobar) · §5 Fase 2 (recetas) · §6 Conflictos · §7 Fase 3 (informar) · Quick Guidelines

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos esperables:

- Vacío → pregunta la operación (Fase 0).
- Una clave de §1.1, opcionalmente seguida de sus parámetros:
  - ✅ CORRECTO: `finalizar login "feat(#45): pantalla de login"` (sin `login`, se deduce del worktree actual, §1.3)
  - ❌ INCORRECTO: `iniciar y finalizar` (una sola operación, §1.1)

---

## Outline

1. **Elegir** la operación (Fase 0).
2. **Localizar** `MAIN` y `WT` y comprobar que están limpios (Fase 1).
3. **Ejecutar** la receta, paso a paso (Fase 2).
4. **Informar** de los comandos ejecutados y dónde queda el usuario (Fase 3).

**STOP conditions**:

- `git status --porcelain` no está vacío en `MAIN` o en `WT` → `BLOCKED: cambios sin commitear en <MAIN|WT>`; pide commit o `git stash` y relanzar. **MUST NOT** hacer `stash`, `commit` ni `checkout -- .` por tu cuenta.
- `MAIN` no está en `develop` → `BLOCKED: MAIN no está en develop`.
- En `origin` no existe ni `master` ni `main`, o existen las dos → `ERROR: no se puede saber cuál es la rama de producción PROD` (§1.3).
- La rama de feature es protegida (`main`, `master`, `release`, `develop`) → `ERROR: <rama> es una rama protegida`; ya existe o tiene carpeta `WT` (`iniciar`), o su `WT` falta o no está en `F` (lo arregla el usuario a mano) → `ERROR: <motivo>`.
- Una orden `git merge`/`git rebase` devuelve conflicto → `BLOCKED: conflicto en <orden>` con su bloque de §6. **MUST NOT** resolver el conflicto ni abortar el merge por tu cuenta.
- `git merge --ff-only` falla sobre `release` o `PROD` → `BLOCKED: <rama> tiene commits propios` (§6.3).
- Un `git push` es rechazado en una rama distinta de `develop` → `BLOCKED: push rechazado en <rama>` (en `develop`, rebase de §5.7.1).
- Operación fuera de §1.1 → `ERROR: operación desconocida` y lista las válidas.
- Cualquier otra orden de la receta falla → `BLOCKED: <orden> — <salida>` (§2.4).
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente»; las preguntas de la Fase 0 se devuelven como `BLOCKED` con el formato común.

El token va en la primera línea de la respuesta (§7):

- ✅ CORRECTO: `BLOCKED: conflicto en git merge --squash login`
- ❌ INCORRECTO: `Ha habido un conflicto al mergear` (sin token `BLOCKED:` en la primera línea)

---

## 1. Entrada y salida

### 1.1 Operaciones

**LIMIT**: exactamente una operación por invocación.

| Clave | Operación | Parámetros |
|-------|-----------|------------|
| `iniciar` | Crear rama de feature desde `develop`, su worktree `WT` y subirla | nombre de la rama |
| `actualizar` | Mergear `develop` en la rama de feature (en `WT`) | rama (deducible) |
| `finalizar` | `--squash` en `develop`, push, borrar worktree y rama | rama (deducible), mensaje de commit |
| `release` | Mergear `develop` en `release` (`--ff-only`) y push | — |
| `master` (alias `main`) | Mergear `release` en `PROD` (`--ff-only`) y push | — |
| `bajar` | Bajar de GitHub `develop`, `release` y `PROD` | — |
| `subir` | Subir a GitHub `PROD`, `release`, `develop` y la feature actual, si la hay | — |

### 1.2 Salida

- Los comandos Git ejecutados, en el orden de la receta.
- Un resumen (Fase 3). **MUST NOT** escribir ficheros del proyecto (solo `git worktree` crea/borra el directorio del worktree).

### 1.3 Repositorio principal y worktrees

- **`MAIN`**: el worktree principal, primera línea de `git worktree list`. Ahí viven `develop`, `release` y `PROD`; **MUST** estar en `develop` siempre que no se esté ejecutando una receta.
- **`PROD`**: la rama de producción, `master` **o** `main` (nunca las dos), la que exista en `origin` (Fase 1); en §5 sustituye `PROD` por el nombre real.
- **`WT`** de una feature `F`: carpeta hermana de `MAIN` llamada `<basename MAIN>-wt-<F>`, donde vive la rama `F`.
  - ✅ CORRECTO: `MAIN=/home/u/dev/secretaria-virtual`, `F=login` → `WT=/home/u/dev/secretaria-virtual-wt-login`
  - ❌ INCORRECTO: `/home/u/dev/secretaria-virtual/wt-login` (dentro del repo, no hermano)
- `F` sin argumento: si `git rev-parse --show-toplevel` es un worktree `…-wt-<F>` → `F` es `git branch --show-current`; si es `MAIN` → pregunta `F` (§3 paso 3).
- **MUST** ejecutar todas las órdenes con `git -C <MAIN>` o `git -C <WT>` según la rama que tocan, para que el skill funcione igual desde cualquiera de los dos directorios.

### 1.4 Ramas protegidas

`main`, `master`, `release` y `develop` son **ramas oficiales** (`main` y `master` lo son las dos, sea cual sea `PROD`):

- **MUST NOT** crearlas, borrarlas, crearles worktree ni commitear en ellas (salvo el commit del `--squash` de `finalizar` en `develop`).
- **MUST NOT** aceptarlas como nombre de rama de feature.
- **MUST** actualizarlas desde `origin` (§2.2) antes de cualquier operación que las toque, salvo `subir` (§5.7).

---

## 2. Principios

### 2.1 Nunca `git pull`

- **MUST NOT** ejecutar `git pull` en ninguna forma (tampoco `--ff-only`).
- Para actualizar desde el remoto, **siempre** `git fetch --prune` + `git merge --ff-only origin/<rama>` (§2.2), para no depender de la configuración `pull.*` de la máquina.

### 2.2 Receta "actualizar rama oficial desde GitHub"

Para una rama `R` ∈ {`develop`, `release`, `PROD`}, en `MAIN`:

```bash
git -C MAIN fetch --prune
git -C MAIN switch R
git -C MAIN merge --ff-only origin/R
```

- `--ff-only` falla en `develop` → `BLOCKED` y recomienda `subir` primero, que lo resuelve con `rebase` (§5.7.1).

### 2.3 Qué merge para qué salto

| Salto | Orden |
|-------|-------|
| feature → `develop` | `git merge --squash F` + `git commit` (un solo commit) |
| `develop` → feature | `git merge develop` (los conflictos se resuelven en la feature) |
| `develop` → `release`, `release` → `PROD`, `origin/R` → `R` | `git merge --ff-only` (nunca un commit nuevo) |
| `origin/develop` → `develop` con commits locales | `git rebase origin/develop` |

### 2.4 Ejecución literal y visible

- **MUST** ejecutar los comandos uno a uno, en el orden de la receta, y parar con `BLOCKED` en el primero que falle.
- **MUST NOT** encadenar toda la receta con `&&` en una sola llamada.
- **MUST NOT** añadir opciones no listadas (`--force`, `--no-verify`, `-X theirs`, `worktree remove --force`, …).
- Antes de informar de un `BLOCKED` sin conflicto en la Fase 2, ejecuta `git -C MAIN switch develop`.

---

## 3. Fase 0 — Elegir la operación

1. Si `$ARGUMENTS` trae una clave de §1.1 → úsala y salta a la Fase 1.
2. Si no, pregunta con `AskUserQuestion`, **LIMIT**: 2 preguntas:
   - Pregunta 1 — "¿Qué quieres hacer?":
     - **Tarea** (iniciar / actualizar mi rama / finalizar)
     - **Promocionar** (`develop`→`release` / `release`→`PROD` con su nombre real)
     - **Sincronizar con GitHub** (bajar / subir)
   - Pregunta 2 — las operaciones del grupo elegido, con la descripción de §1.1.
3. Pide los parámetros que falten, **LIMIT**: 1 pregunta por parámetro:
   - `iniciar` sin nombre → pregunta el nombre sugiriendo `<usuario>_<nº issue>` (p.ej. `lorenzo_45`).
   - `actualizar`/`finalizar` sin rama y no deducible (§1.3) → pregunta cuál, listando `git worktree list`.
   - `finalizar` sin mensaje → pregúntalo; si la rama acaba en `_<número>`, propón `feat(#<número>): <descripción>`.

---

## 4. Fase 1 — Localizar y comprobar

```bash
git worktree list                 # 1ª línea = MAIN
git -C MAIN branch --show-current # MUST ser develop
git -C MAIN status --porcelain    # MUST estar vacío
git -C MAIN remote get-url origin # MUST existir
git -C MAIN fetch --prune
git -C MAIN branch -r --list origin/master origin/main   # MUST devolver exactamente una línea → PROD
```

1. Calcula `MAIN` y, si hay rama de feature `F`, `WT = $(dirname MAIN)/$(basename MAIN)-wt-F`.
2. `MAIN` fuera de `develop` o sucio → `BLOCKED`.
3. Resuelve `PROD` (§1.3): `origin/master` → `PROD=master`; `origin/main` → `PROD=main`; ninguna o las dos → `ERROR`. Este `fetch --prune` sustituye al primero de la receta de §5.
4. Si hay `WT` (`actualizar`, `finalizar`, `subir` desde un worktree):
   - `test -d WT` **MUST** existir y `git -C WT branch --show-current` **MUST** ser `F`; si no → `ERROR`.
   - `git -C WT status --porcelain` **MUST** estar vacío; si no → `BLOCKED`.
5. En `iniciar`, valida el nombre: **MUST NOT** ser una rama protegida, ni existir la rama (`git -C MAIN branch --list F` y `git -C MAIN branch -r --list origin/F` vacíos), ni la carpeta `WT` (`test -e WT` falso); si no → `ERROR`.

---

## 5. Fase 2 — Ejecutar la receta

### 5.1 `iniciar F`

```bash
git -C MAIN fetch --prune
git -C MAIN switch develop
git -C MAIN merge --ff-only origin/develop
git -C MAIN worktree add -b F WT develop
git -C WT push --set-upstream origin F
```

En el informe, pide `cd WT`.

### 5.2 `actualizar [F]` (develop → feature)

```bash
git -C MAIN fetch --prune
git -C MAIN merge --ff-only origin/develop
git -C WT merge develop
```

- Conflicto en `git merge develop` → `BLOCKED` con §6.4.

### 5.3 `finalizar [F] "<mensaje>"`

```bash
git -C MAIN fetch --prune
git -C MAIN merge --ff-only origin/develop
git -C WT merge develop
git -C MAIN merge --squash F
git -C MAIN commit -am "<mensaje>"
git -C MAIN push
git -C MAIN push origin --delete F
git -C MAIN worktree remove WT              # antes que borrar la rama
git -C MAIN branch --delete --force F       # --force porque tras un --squash git no considera la rama mergeada
```

- Conflicto en `git merge develop` → `BLOCKED` con §6.4; al resolverlo se relanza `finalizar`.
- Conflicto en `git merge --squash` → `BLOCKED` con §6.2 (su bloque cierra la receta).
- `git push` rechazado → §5.7.1 y sigue con `git push origin --delete F` y los pasos siguientes.
- Si el conflicto de §6.1 viene de `finalizar`, tras su bloque ejecuta además `git push origin --delete F`, `git worktree remove WT` y `git branch --delete --force F`.
- **MUST NOT** borrar el worktree ni la rama antes de que el `git push` de `develop` acabe bien.
- `worktree remove` falla por ficheros sin seguimiento → `BLOCKED` y lista los ficheros (§2.4).
- Si el directorio actual era `WT`, pide en el informe `cd MAIN`.

### 5.4 `release` (develop → release)

```bash
git -C MAIN fetch --prune
git -C MAIN merge --ff-only origin/develop
git -C MAIN switch release
git -C MAIN merge --ff-only origin/release
git -C MAIN merge --ff-only develop
git -C MAIN push
git -C MAIN switch develop
```

### 5.5 `master` (release → PROD)

```bash
git -C MAIN fetch --prune
git -C MAIN switch release
git -C MAIN merge --ff-only origin/release
git -C MAIN switch PROD
git -C MAIN merge --ff-only origin/PROD
git -C MAIN merge --ff-only release
git -C MAIN push
git -C MAIN switch develop
```

### 5.6 `bajar`

```bash
git -C MAIN fetch --prune
git -C MAIN merge --ff-only origin/develop
git -C MAIN switch release && git -C MAIN merge --ff-only origin/release
git -C MAIN switch PROD    && git -C MAIN merge --ff-only origin/PROD
git -C MAIN switch develop
```

(Un `&&` por rama sí vale.)

### 5.7 `subir`

1. Para cada rama `R` de `PROD`, `release`, `develop`, en ese orden (así `MAIN` acaba en `develop`):

   ```bash
   git -C MAIN switch R
   git -C MAIN push
   ```
2. Si el directorio actual es un worktree `WT` de una feature `F`: `git -C WT push`.

#### 5.7.1 Push rechazado en `develop`

```bash
git -C MAIN fetch --prune
git -C MAIN rebase origin/develop
git -C MAIN push
```

- Conflicto en el `rebase` → `BLOCKED` con §6.1.

#### 5.7.2 Push rechazado en `release`, `PROD` o `F`

- `release`/`PROD` → `BLOCKED` y recomienda `bajar`.
- `F` → `BLOCKED`.

---

## 6. Instrucciones ante conflicto (para el usuario, en el `BLOCKED`)

**MUST** mostrar `git status` del directorio afectado y, si la orden que falló tiene bloque, ese bloque, sustituidos `F`/`WT`/`<mensaje>`:

### 6.1 Conflicto en `git rebase origin/develop` (en `MAIN`)

```bash
# edita cada fichero marcado con <<<<<<< ======= >>>>>>>
git add <fichero>
git rebase --continue      # repetir si hay más commits en conflicto
git push
# para dejarlo como estaba: git rebase --abort
```

### 6.2 Conflicto en `git merge --squash F` (en `MAIN`)

```bash
# edita cada fichero en conflicto
git commit -am "<mensaje>"
git push
git push origin --delete F
git worktree remove WT
git branch --delete --force F
```

### 6.3 `git merge --ff-only` falla en `release`/`PROD`

No es un conflicto (aplica §2.4): la rama destino tiene commits propios → `BLOCKED` y muéstralos (`git -C MAIN log <origen>..<destino> --oneline`, p.ej. `develop..release`).

### 6.4 Conflicto en `git merge develop` (en `WT`)

```bash
# edita cada fichero en conflicto
git add <fichero>
git merge --continue
# para dejarlo como estaba: git merge --abort
```

---

## 7. Fase 3 — Informar

Responde con:

1. La operación y los comandos ejecutados.
2. Dónde queda el usuario: `MAIN` en `develop`, y el `WT` creado (tras `iniciar`) o borrado (tras `finalizar`).
3. Si hubo parada (`BLOCKED`/`ERROR` en la primera línea): el paso exacto, el directorio (`MAIN`/`WT`), el bloque de §6 si aplica y qué operación relanzar después.

---

## Quick Guidelines

- **Una** operación por invocación; sin argumento, se pregunta (**LIMIT**: 2 preguntas).
- `PROD` es `master` o `main`, la que exista en `origin` (ninguna o las dos → `ERROR`).
- `MAIN` vive en `develop`; cada feature `F`, en el worktree hermano `<repo>-wt-F`; toda orden con `git -C`.
- Nunca `git pull`: siempre `git fetch --prune` + `git merge --ff-only origin/<rama>`.
- Ramas protegidas: solo por las recetas de §5 y, salvo en `subir`, tras actualizarlas desde `origin`.
- Cada salto con su merge de §2.3 (`--squash`, `merge`, `--ff-only` o `rebase`).
- Worktree sucio, `MAIN` fuera de `develop`, conflicto o push rechazado fuera de `develop` → `BLOCKED` (conflicto: con su bloque de §6).
- Comandos uno a uno, en orden, parando en el primero que falla (§2.4).
