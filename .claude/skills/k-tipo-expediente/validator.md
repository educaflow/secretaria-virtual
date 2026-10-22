# El `StateEventValidator` — validación por estado+evento (Kotlin)

Clase Kotlin (interfaz marcadora `StateEventValidator`) con un método por cada pareja (estado, evento) que declara sus reglas de validación.
Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); uno de verdad: el `StateEventValidatorImpl.kt` de cualquier fase bajo `src/main/java/com/educaflow/tramites/`.

**Hay uno por fase**, en `<vN>/<fase en minúsculas>/StateEventValidatorImpl.kt`, y cubre **solo las parejas (estado, evento) de los estados de su propia fase**: las reglas de un evento son las del estado **desde el que** se dispara.

## 1. CRITICAL: doble función — validar Y whitelist de campos

Los campos con reglas definen **qué propiedades puede enviar el cliente en ese evento**: lo que no aparece en el `rules { }` no se copia del request (defensa de mass-assignment, `k-secure-coding`).

- Un evento sin datos **MUST** tener igualmente su método con `rules { }` vacío.
- En un evento de sistema (`SKILL.md` §2.1) el `requestData` lo monta el servidor (`eventos-sistema.md`): sus campos **MUST** llevar `+Required()`; si no trae ninguno, `rules { }` vacío.
- Un campo sin restricciones que debe llegar del cliente necesita igualmente su `field` (aunque sea sin reglas); si no, se ignora en silencio.
- **MUST NOT** dar reglas a campos que rellena el servidor (PDFs generados, resguardos, año…): el cliente podría dictarlos.

## 2. Anatomía y convención de nombres

```kotlin
package com.educaflow.tramites.mi_tramite.v1.entrada

import com.educaflow.subsystem.expedientes.db.MiTramiteV1 as model
// Recomendado: alias también para los enums — minimiza el diff entre versiones (recetas/versionado.md)
import com.educaflow.subsystem.expedientes.db.TipoPeriodoMiTramiteV1 as TipoPeriodo

class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventGuardarDatos(): BeanValidationRules = rules {
        field(model::getDias) {
            +Required()
            +Pattern("^...$")
        }
        field(model::getHoraFin) {
            +ifValueIn(model::getTipoPeriodo, listOf(TipoPeriodo.PERIODO_PARCIAL)) {
                +Required()
                +GreaterThan(model::getHoraInicio)
            }
        }
        field(model::getJustificante) {
            +Required()
            +FileType(listOf("image/png", "image/jpeg", "application/pdf"))
            +FileMaxSize(5, SizeUnit.MB)
        }
    }
}
```

- Nombre del método: `getForState<Estado>InEvent<Evento>` en UpperCamel (`ENTRADA_DATOS`+`GUARDAR_DATOS` → `getForStateEntradaDatosInEventGuardarDatos`), anotado `@BeanValidationRulesForStateAndEvent`; `<Estado>` sin la fase → `SKILL.md` §1.5.
- El alias `as model` del import es lo que hace funcionar `model::getX`; el esqueleto ya lo trae.
- El alias de los enums es opcional; lo que **MUST** cumplirse es que cada enum del cuerpo esté importado con **ese mismo nombre**.

## 3. Catálogo de reglas del DSL

Reglas (`ValidationRule`) en `com.educaflow.base.infrastructure.validation.rules`; constructores del DSL (`rules`, `field`, `ifValueIn`, `ifValueNotIn`, `ifLambda`) en `...validation.dsl`.
El esqueleto ya trae ambos imports.

**CRITICAL**: leyendo el `StateEventValidatorImpl` se tiene que saber **exactamente** qué se valida en cada evento, sin abrir otros ficheros.

- **MUST** escribir cada comprobación con las reglas que ya existen, combinándolas (varias en el mismo `field`, `ifValueIn`/`ifValueNotIn` para condicionarlas).
- **MUST NOT** crear una validación nueva —una `ValidationRule`, una función que agrupe reglas (`fun x(...): FieldValidationRules`) o una `Lambda`/`ifLambda` (§3.1)— para lo que se consiga combinando las existentes, salvo que esté **muy** justificado.
  No lo justifican: un mensaje distinto (el fijo de la genérica es el que ve el usuario), que varios tipos repitan el mismo bloque, ni que el validador quede más corto.

Tentaciones de predicado y la genérica que ya lo hace:

| Tentación | Genérica |
|---|---|
| «no puede estar vacío» (`tieneX`) | `Required()` |
| «no posterior a hoy» / «no anterior a hoy» | `PastOrToday()` / `FutureOrToday()` |
| «fin posterior a inicio» (fechas, horas, importes…) | `GreaterThan(model::getInicio)` |
| «dentro de un rango», también de fechas | `MinValue(...)` / `MaxValue(...)` |
| «solo si el enum vale X» (`necesitaX`) | `ifValueIn(model::getEnum, listOf(...))`, salvo que la función ya exista porque la usa también un `trigger*` (`SKILL.md` §1.7) |

- Las reglas de comparación (`GreaterThan`…), de fecha (`Past*`/`Future*`) y de rango (`MinValue`/`MaxValue`) dan por válido un valor nulo y un «otro campo» nulo (la obligatoriedad la pone `Required`): **MUST NOT** anidar `ifLambda(util::tieneX)` como guarda delante de ellas.

| Regla | Uso |
|---|---|
| `Required()` | Campo obligatorio |
| `Pattern("^...$")` | Regex sobre el valor |
| `MinValue(v)` / `MaxValue(v)` | Rango sobre cualquier `Comparable` (enteros, decimales, fechas, horas); admite expresiones: `MaxValue(LocalDate.now(Convert.defaultZoneId).year)`, `MinValue(LocalDate.now(Convert.defaultZoneId).minusYears(1))` |
| `MinLength(n)` / `MaxLength(n)` | Longitud de texto |
| `GreaterThan(model::getOtroCampo)` / `GreaterThanOrEqual` / `LessThan` / `LessThanOrEqual` | Comparación con otro campo `Comparable` del modelo |
| `EqualTo(model::getOtroCampo)` / `NotEqualTo(model::getOtroCampo)` | Igualdad con otro campo del modelo |
| `Past()` / `PastOrToday()` / `Future()` / `FutureOrToday()` | Fecha respecto de hoy |
| `NoAllUpperCase()` | Rechaza texto todo en mayúsculas |
| `ListIntNumbers()` | El texto es una lista de números enteros |
| `MinListSize(n)` / `MaxListSize(n)` | Tamaño de una colección |
| `FileType(listOf("application/pdf", ...))` | MIME types admitidos de un `MetaFile` |
| `FileMaxSize(n, SizeUnit.MB)` | Tamaño máximo de un `MetaFile` |
| `FileName("^...$")` | Regex sobre el nombre de fichero de un `MetaFile` |
| `Dni()` / `Nia()` / `Nuss()` / `Phone()` / `PostalCode()` / `Iban()` | Formato de identificadores españoles, teléfono (válido y de España, fijo o móvil, vía `NumeroTelefono`), código postal e IBAN |
| `AlwaysFail("mensaje")` / `AlwaysPass()` | Dentro de una rama condicional: rechazar siempre con ese mensaje / aceptar siempre |
| `ifValueIn(model::getCampo, listOf(...)) { +... }` *(DSL, paquete `...validation.dsl`)* | Reglas condicionales según el valor de otro campo; su negación es `ifValueNotIn` |
| `Lambda(util::funcion, "mensaje")` | §3.1 |
| `ifLambda(util::funcion) { +... }` *(DSL)* | §3.1 |
| `ifSituacionFirma(...) { +... }`, `ClaveCertificadoValida()`, `FirmaPdf(model::getOriginal)` | Firma de un documento por el usuario; §4 → `recetas/firma-usuario.md` §1.4 |

La **fuente de verdad** es el paquete `...validation.rules` (un `*Rules.kt` por familia): antes de inventarte una regla, mira si ya existe ahí.

### 3.1 Comprobaciones propias del tipo: `Lambda` e `ifLambda`

Una comprobación propia del tipo que **ninguna regla del catálogo cubre** (consulta a BD, cálculo, cruce de campos no simple) **no es una regla nueva**: es una función estática `boolean` de `<Code>Util` (`SKILL.md` §1.7) declarada con:

| | Qué hace | Cuándo |
|---|---|---|
| `+Lambda(util::funcion, "mensaje")` | Regla terminal: si la función devuelve `false`, rechaza el campo con el mensaje | La función **es** la comprobación |
| `+ifLambda(util::funcion) { +... }` | Condicional: si devuelve `true`, aplica las reglas anidadas; si `false`, el campo se da por válido | La función decide **si** se aplican otras reglas |

Las dos pasan a la función el **bean sobre el que se declara el `field`**, no el valor: el expediente, o la `Persona` si el `field` va anidado (`modelo.md` §2.1).
Import `com.educaflow.tramites.mi_tramite.v1.MiTramiteV1Util as util` y `util::funcion`.

```kotlin
field(model::getCiclo) {
    +Required()
    +Lambda(util::sinOtraSolicitudEnCurso, "Ya tiene una solicitud en curso para este ciclo")
}
field(model::getMotivoRechazo) {
    +ifLambda(util::esRechazo) {
        +Required()
        +MaxLength(500)
    }
}
```

- El validador se queda **declarativo**: **MUST NOT** contener JPQL, `JpaRepository`, `Beans.get` ni lambdas con cuerpo; solo referencias `util::funcion`.
- ✅ CORRECTO: `+Lambda(util::sinOtraSolicitudEnCurso, "...")` (consulta a BD).
- ❌ INCORRECTO: `+Lambda(util::tieneFechaInicio, "Debe indicar la fecha")` (es `Required()`).
- ❌ INCORRECTO: `+ifLambda(util::tieneFechaFin) { +ifLambda(util::tieneFechaInicio) { +Lambda(util::fechaFinPosteriorAFechaInicio, "...") } }` (es `+GreaterThan(model::getFechaInicio)`).
- El mensaje va en el validador, no en la función: la función devuelve `boolean`.
- Si a la función le falta un dato que fija el servidor, `IllegalStateException`, no `true` en silencio → `SKILL.md` §1.7.

### 3.2 Reglas de las fases comunes

→ `validator-fases-comunes.md` (cárgalo cuando escribas el `StateEventValidatorImpl` de `entrada/` o de `verificacion/`).

## 4. Firma de un documento por el usuario

Las reglas del evento que presenta un documento firmado por el usuario (`ifSituacionFirma`, `ClaveCertificadoValida`, `FirmaPdf`) → `recetas/firma-usuario.md` §1.4; **MUST** seguirla entera: dos `field(...)` con dos ramas complementarias.

## 5. Los tests que comprueban el validator

Tests de `tests.md`, **fase a fase**; el mensaje de fallo trae el código del método que falta.

1. **V0**: existe `<paquete de la fase>.StateEventValidatorImpl` e implementa `StateEventValidator`.
2. **V1**: por cada pareja (estado, evento) **de la fase** —eventos de sistema incluidos—, **salvo las de `DELETE`**, exactamente un `@BeanValidationRulesForStateAndEvent getForState<Estado>InEvent<Evento>(): BeanValidationRules` sin parámetros.
3. **V2**: no sobra ningún método cuya pareja no sea de la propia fase.

- Se cuenta por **pareja**, no por evento: un evento declarado en tres estados son **tres** métodos, aunque en el `PhaseEventManagerImpl` sea un único `trigger`.
- **MUST NOT** escribir el método de `DELETE` (no valida ni copia campos).
- Al añadir, quitar o renombrar estados o eventos en el XML, actualiza los métodos según digan los tests; si **mueves un estado de fase**, sus métodos se mudan de fichero con el mismo nombre.
- Solo cuentan los métodos declarados en la propia clase de la fase → `tests.md`.

## 6. Anti-patrones

- **MUST NOT** poner lógica de negocio (transiciones, generación de PDF…): es del PhaseEventManager; aquí solo restricciones sobre los datos de entrada.
- **MUST NOT** dar reglas a campos que rellena el servidor (§1).
- **MUST NOT** confiar en `readonly`/`showIf`/`hidden` de la vista como defensa: la única frontera real es esta whitelist (`k-secure-coding`).
- **MUST NOT** factorizar los `getForState<Estado>InEvent<Evento>` comunes a una superclase compartida entre fases o versiones → `tests.md`.
- **MUST NOT** crear una `ValidationRule` en la carpeta de la versión: función `boolean` en `<Code>Util` + `Lambda`/`ifLambda` (§3.1); solo es regla nueva si ninguna combinación lo consigue (§3) y la comparten varios tipos, y entonces vive en `tramites/shared/` (`tramites/shared/CLAUDE.md`) o en el catálogo base.
- **MUST NOT** usar `Lambda` para lo que ya hace una genérica (tentaciones de §3).
