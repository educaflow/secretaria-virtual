# Plantilla de `test-e2e-desc.md` (`tests-e2e.md` §2)

Las §N y rutas citadas sin fichero son de `../tests-e2e.md`, salvo las de los apartados que este fichero contiene.

El subagente devuelve un fichero con esta estructura exacta:

```markdown
# Tests E2E

Tests concretos end-to-end materializados a partir de los escenarios (`ESC-NNN`) de las historias de usuario del `specification.md` y de las V/R/U del diseño.

Cada test es **independiente** (no depende del estado dejado por otro) y **trazable** (declara qué `ESC-NNN` materializa y qué V/R/U verifica). `/sdd-debug-with-test-e2e-desc` lo ejecuta contra la aplicación real tras la implementación (bucle de auto-corrección).

---

## Estado inicial de la base de datos

Estado previo (datos maestros gestionados por otros subsistemas) del que parten **todos** los tests. Ningún test puede presuponer más estado que este; cada test lo referencia en sus `Precondiciones`.

- <Dato maestro 1 materializado del spec, p.ej. centros «…» y «…»>
- <Dato maestro 2, p.ej. cursos y módulos del catálogo educativo>
- …

**Usuarios de acceso** (login y contraseña que `/sdd-debug-with-test-e2e-desc` usará para iniciar sesión):

| Login | Contraseña | Rol / Tipo | Centro |
|---|---|---|---|
| <login> | <contraseña> | <rol/tipo de usuario> | <centro o —> |
| … | … | … | … |

---

## T-001 — <Nombre corto descriptivo del escenario>

**Origen ESC:** ESC-001
**Verifica:** V-SolicitudCertificado-005, U-mis-solicitudes-002
**Pantalla principal:** screen-mis-solicitudes.md
**Tipo:** happy | error | UI

### Precondiciones
- El usuario `<rol>` ha iniciado sesión.
- (Si aplica) Existe una `<Entidad>` "X1" en estado `<ESTADO>` con `<campo>` = "<valor>".

### Pasos
1. **Dado** que el usuario está en la pantalla "Mis solicitudes".
2. **Cuando** abre el detalle de "X1".
3. **Y** pulsa el botón "<Botón tal cual aparece en screen-*.md>".
4. **Y** deja el campo "<Campo tal cual aparece en screen-*.md>" vacío.
5. **Y** pulsa "Confirmar".

### Resultado esperado
- El sistema muestra el mensaje "<Mensaje exacto definido en la VAL-/RES- del spec>".
- "X1" sigue en estado `<ESTADO>` (no se ha modificado).

---

## T-002 — <Otro escenario>

**Origen ESC:** ESC-002, ESC-003
**Verifica:** —
**Pantalla principal:** screen-solicitudes-centro.md
**Tipo:** happy

### Precondiciones
- (vacío si no se asume nada más allá del "Estado inicial de la base de datos")

### Pasos
1. **Dado** …
2. **Cuando** …
3. **Entonces** …

### Resultado esperado
- …
```
