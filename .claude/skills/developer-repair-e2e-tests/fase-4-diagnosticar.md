# Fase 4 — Diagnosticar cada test fallido

Las § son de `SKILL.md`, salvo §5–§6.3 (este fichero) y §6.4–§6.8 (`fase-4-reparar.md`).

## 5. Flujo de la Fase 4

```
por cada test FALLA, en secuencia (salvo el que la reparación de otro ya dejó en [x]):
  ¿manual (tag @manual o nota `manual:`)? → [ ] «manual: necesita a una persona»
  diagnóstico (subagente claude)
    ├─ PASA  → [x] «pasa en solitario»
    ├─ MANUAL → [ ] «manual: necesita a una persona»
    ├─ TEST  → sanador (playwright-test-healer), o borrador (claude) si el diagnóstico trae BORRAR ──┐
    ├─ APP   → implementador (claude) ──────────────────────────────────────────────────────────────┤
    │                                              ▼
    │                         verificar el diff ANTES→DESPUES (orquestador; en TEST, + subagente verificador y resincronizar el estado)
    │                           ├─ rechazada → deshacer → [ ] «no reparado»
    │                           └─ conforme → (APP: reiniciar app) → reejecutar el fichero del test (orquestador)
    │                                 ├─ falla un test que pasaba (cualquier reparación) → deshacer → [ ] «no reparado»
    │                                 ├─ pasa → [x] con la causa
    │                                 ├─ falla → 2.º y último intento (mismo subagente): verificar y comprobar; si vuelve a fallar → deshacer → [ ] «no reparado»
    │                                 └─ BORRADO (o ya no hay fichero) → sin línea; va al informe
    │   (UNRESOLVED en cualquier intento, o APP cuyo arreglo no compila o no arranca → deshacer → [ ] «no reparado»)
    └─ DUDA  → modo preguntar: AskUserQuestion → TEST | APP | dejarlo
               modo no preguntar: [ ] «sin determinar»
```

---

## 6. Fase 4 — Reparar cada test fallido

**CRITICAL**: cada test en **sus propios subagentes**, en secuencia (§2.4): **MUST NOT** lanzar un único subagente para varios fallos ni diagnosticar tú leyendo trazas.

Un test que §6.7 (pasos 3 y 5) ya marcó `[x]` al reparar otro se salta: **MUST NOT** diagnosticarlo ni cambiar su nota.

**CRITICAL — guarda de test manual, antes de §6.1**: si el test es manual (→ §2.1), `$E marcar ko "<test>" "manual: necesita a una persona"` (si no lo estaba) y siguiente test.

### 6.1 Diagnosticar

Lanza un subagente (`subagent_type: claude`) que lea `agents/diagnostico.md` y pásale `test`, `fichero` (`src/test/e2e/<fichero .spec.ts>`) y `APP_PORT`.
Su respuesta empieza por `PASA`, `MANUAL:`, `TEST`, `APP` o `DUDA`; sin token literal → `DUDA`.

### 6.2 Actuar según el diagnóstico

1. `PASA` → `$E marcar ok "<test>" "pasa en solitario: falló en la ejecución conjunta"` y siguiente test.
2. `MANUAL` → `$E marcar ko "<test>" "manual: necesita a una persona"` y siguiente test (→ §2.1).
3. `TEST` → sanar o borrar (§6.5), verificar (§6.6) y comprobar (§6.7).
4. `APP` → arreglar el código (§6.4), verificar (§6.6) y comprobar (§6.7).
5. `DUDA` → §6.3.

### 6.3 Dudas

- Modo `no preguntar` → no toques nada: `$E marcar ko "<test>" "sin determinar: <síntoma en una frase>"` y siguiente test.
- Modo `preguntar` → para en ese test, muestra al usuario el síntoma y las dos evidencias y pregunta con `AskUserQuestion`:
  - `Es el test` → sigue como `TEST`.
  - `Es la app` → sigue como `APP`.
  - En ambos casos, como entrada `diagnostico` de los subagentes siguientes pasa el bloque `DUDA` entero precedido de la línea `Decidido por el usuario: es el test; el cambio intencionado es el de «A favor de test desactualizado».` o `Decidido por el usuario: es la app; la regresión es la de «A favor de bug de app».`
  - `Dejarlo` → márcalo `sin determinar` y siguiente test.
