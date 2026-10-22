# 3.2 Reglas de las fases comunes

Los campos comunes de `ENTRADA` y `VERIFICACION` (`SKILL.md` §1.2) llevan las mismas reglas en todos los tipos, escritas con el catálogo de `validator.md` §3 **dentro del propio validador**:

| Evento | Campo | Reglas |
|---|---|---|
| `CONTINUAR` de `PENDIENTE_DOCUMENTO_ESCANEADO` | `pdfSolicitudFirmada` | `Required()` + `FileType(listOf("application/pdf"))` + `FileMaxSize(10, SizeUnit.MB)` |
| `VERIFICAR` de `PENDIENTE_VERIFICACION` | `resultadoVerificacion` | `Required()` |
| `VERIFICAR` de `PENDIENTE_VERIFICACION` | `textoSubsanacion` | Solo si `resultadoVerificacion` es `SUBSANAR`: `Required()` + `MinLength(10)` + `MaxLength(1000)` |

```kotlin
import com.educaflow.subsystem.expedientes.db.ResultadoVerificacionMiTramiteV1 as ResultadoVerificacion  // enum → modelo.md §4.1
...
// entrada/StateEventValidatorImpl.kt
@BeanValidationRulesForStateAndEvent
fun getForStatePendienteDocumentoEscaneadoInEventContinuar(): BeanValidationRules = rules {
    field(model::getPdfSolicitudFirmada) {
        +Required()
        +FileType(listOf("application/pdf"))
        +FileMaxSize(10, SizeUnit.MB)
    }
}

// verificacion/StateEventValidatorImpl.kt
@BeanValidationRulesForStateAndEvent
fun getForStatePendienteVerificacionInEventVerificar(): BeanValidationRules = rules {
    field(model::getResultadoVerificacion) {
        +Required()
    }
    field(model::getTextoSubsanacion) {
        +ifValueIn(model::getResultadoVerificacion, listOf(ResultadoVerificacion.SUBSANAR)) {
            +Required()
            +MinLength(10)
            +MaxLength(1000)
        }
    }
}
```

- **MUST NOT** agrupar estos bloques en una función común aunque todos los tipos los repitan (`validator.md` §3).
- ✅ CORRECTO: `field(model::getResultadoVerificacion) { +Required() }`
- ❌ INCORRECTO: `+resultadoVerificacion(model::getResultadoVerificacion)` (esconde el `Required()`: la regla no se ve en el validador)
