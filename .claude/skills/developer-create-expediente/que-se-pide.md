# Qué pide un botón

| | Reglas que ya pone |
|---|---|
| `campo(getter, reglas…)` | obligatorio, si no se dice otra cosa |
| `texto(getter, minimo = 10, maximo = 1000)` | esas longitudes |
| `adjunto(getter, PDF_O_FOTO, maximoMB = 5)` | si no se dice nada, PDF y 10 MB |
| `elige(persona)` | del centro y con su tipo o cargo; le da acceso y se lo quita a la anterior, salvo que tenga otro papel en el expediente. Lo que solo escribía la anterior **se vacía**, y su documento sin firmar se descarta |
| `interesadoConSuContacto()` | apellidos, nombre, DNI, teléfono, dirección, municipio y código postal obligatorios; correo optativo |
| `interesado { campo(Persona::getNia, Nia()); opcional(…) }` | apellidos, nombre, DNI y lo que digas |
| `soloSi(condición) { … }` | lo de dentro no se pide y se vacía si no se cumple; se mira con lo que se acaba de teclear |

- Una casilla (`<boolean>`) se pide con `campo(getter)` y nada más: sin marcar es que no. Si hay que marcarla, `.cumple("Tiene que aceptarlo") { it }`.
- `campo`, `texto` y `adjunto` admiten `obligatorio = siempre | nunca | cuando(…)`.
- Condiciones: `cuando(Expediente::getTipo, A, B)`, `cuando(Expediente::getEsAutonomo)` (casilla marcada), `cuandoNo(…)` y `cuando("en palabras") { … }` para lo demás. `cuando(casilla, true)` es lo mismo que `cuando(casilla)`. La escrita con palabras la comprueba el servidor pero la pantalla no la entiende: si de ella depende que un campo se pida o sea obligatorio, ponlo en un panel de `views.xml` con la condición en `showIf` y en `requiredIf` (`pantallas.md`). El generador para si falta.
- Un `<decimal precision="10" scale="2"/>` admite hasta 99.999.999,99 y un importe mayor fallaría al guardarse: ponle siempre un `MaxValue`.
- Reglas: `MinLength`, `MaxLength`, `Pattern`, `NoAllUpperCase`, `MinValue`, `MaxValue`, `EqualTo`, `NotEqualTo`, `GreaterThan`, `GreaterThanOrEqual`, `LessThan`, `LessThanOrEqual`, `Past`, `PastOrToday`, `Dni`, `Nia`, `Nuss`, `Iban`, `Phone`, `PostalCode`. Las que comparan con otro campo reciben su getter: `LessThanOrEqual(Expediente::getImporteTotal)`; con un valor fijo, `MinValue` y `MaxValue`, que en un `<decimal>` es `BigDecimal("0.01")`.
- Lo que no diga ninguna regla se añade detrás del campo con `.cumple`, y solo se mira si está relleno. Si la función tiene dos parámetros, el segundo es el expediente:

```kotlin
campo(Expediente::getImporte, MinValue(BigDecimal("0.01"))).cumple("Solo puede tener dos decimales") { it.scale() <= 2 }
campo(Expediente::getFechaFin).cumple("No puede durar más de un mes") { fin, expediente -> fin <= expediente.fechaInicio.plusMonths(1) }
campo(Expediente::getPorOtros).cumple("Marque al menos una causa") { otros, expediente -> otros || expediente.porEnfermedad == true || expediente.porTrabajo == true }
```

- `Lambda` e `IfLambda` no se admiten: compilan aunque la función espere otra cosa, y fallan al usarlas.
- **Los plazos de lo que se pide** son `NoHaceMasDe(dias)` y `DentroDeAlMenos(dias)` (con 0, hoy o después; con 1, después de hoy). Cuentan desde hoy, también en un paso de la oficina; solo cuando se corrige algo devuelto cuentan desde la primera presentación, y así lo que se presentó a tiempo se puede corregir. En un `.cumple` propio, lo mismo es `fechaDePresentacion(expediente)`, y `hoy()` ahí no se admite. En lo demás (`prepara`, el `soloSi` de un botón) «hoy» es `hoy()`. En días hábiles hay que calcularlo.
- Esos dos son para un `<date>`: con un `<datetime>` fallan. Pide la fecha y la hora en dos campos (`<date>` y `<time>`), y la hora se compara en un `.cumple` solo si las dos fechas son la misma. Si tiene que ser un `<datetime>`, `.cumple("mensaje") { cuando, expediente -> cuando.toLocalDate() >= fechaDePresentacion(expediente).plusDays(10) }`.
- Otro campo vacío es `null` dentro de unas llaves: `it.importe != null && …`.
