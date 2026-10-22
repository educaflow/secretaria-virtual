# Plantilla de `test-e2e-desc.md` (`tests-e2e.md` §2)

Las §N y rutas citadas sin fichero son de `../tests-e2e.md`, salvo las de los apartados que este fichero contiene.

```markdown
# Tests E2E

Tests concretos end-to-end materializados a partir de los escenarios (`ESC-NNN`) de las historias de usuario del `specification.md` y de los requisitos (`REQ-NNN`) de la especificación.

Cada test es **independiente** (no depende del estado dejado por otro) y **trazable** (declara qué `ESC-NNN` materializa y qué `REQ-NNN` verifica). `/sdd-debug-with-test-e2e-desc` lo ejecuta contra la aplicación real tras la implementación; los `Manual: sí` los salta y los entrega a una persona.

---

## Estado inicial de la base de datos

Estado previo del que parten **todos** los tests. Ningún test puede presuponer más estado que este; cada test lo referencia en sus `Precondiciones`.

- <Dato de «Recursos y datos iniciales» de la spec, o «Solo los datos de demo»>

**Usuarios de acceso** (login y contraseña que `/sdd-debug-with-test-e2e-desc` usará para iniciar sesión):

| Login | Contraseña | Rol / Tipo | Centro |
|---|---|---|---|
| admin | admin | Administrador | — |
| <login de demo> | demo1234 | <rol> | <centro> |

---

## T-001 — <Nombre corto descriptivo del escenario>

**Origen ESC:** ESC-001
**Verifica:** REQ-002, REQ-005
**Pantalla principal:** <nombre de la pantalla o parte de la aplicación>
**Tipo:** happy | error | UI | no-regresion
**Manual:** no

### Precondiciones
- El usuario `<login>` ha iniciado sesión.
- (Si aplica) Existe <lo que el propio test crea antes, o nada más allá del estado inicial>.

### Pasos
1. **Dado** que el usuario está en la pantalla "<Pantalla>".
2. **Cuando** pulsa "<Botón>".
3. **Y** rellena "<Campo>" con "<valor>".
4. **Entonces** …

### Resultado esperado
- El sistema muestra el mensaje "<Mensaje exacto del REQ- de la spec>".
- <Estado resultante concreto>.
- (Si cambió algo global) El test lo deja como estaba: <qué deshace>.

---

## T-002 — <Otro escenario>

**Origen ESC:** ESC-005
**Verifica:** —
**Pantalla principal:** <…>
**Tipo:** happy
**Manual:** sí — <motivo verbatim del escenario de la spec>

### Precondiciones
- …

### Pasos
1. …
2. **Y** (paso manual) <lo que hace la persona, en una frase>.
3. …

### Resultado esperado
- …
```
