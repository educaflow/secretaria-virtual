# Formato de código

## Una unidad sintáctica por línea

En todo el código que se escriba o edite —XML (`domains.xml`, `views.xml`, `menus.xml`, `TipoExpedienteInstance.xml`, etc.) o Java/Kotlin— **cada unidad sintáctica va completa en una sola línea, aunque la línea quede muy larga**:

- XML: cada etiqueta completa en una sola línea, con **todos sus atributos en esa misma línea**; **MUST NOT** partir los atributos en líneas separadas.
- Java/Kotlin: cada sentencia o declaración en una sola línea; **MUST NOT** partir los parámetros o argumentos en líneas separadas.

Motivo: se trabaja con un monitor de 27" y una etiqueta/sentencia por línea permite ver de un vistazo la estructura del fichero completo.

**MUST NOT** reescribir ni reformatear ficheros existentes solo para aplicar esta regla: se aplica al código nuevo o a la etiqueta/sentencia que de verdad se toca, no de forma retrospectiva.

XML:

❌ (atributos partidos en dos líneas):
```xml
<string name="name" title="Motivo" required="true"
        help="Texto interno que explica de qué va la notificación; no lo ve el destinatario" />
```
✅:
```xml
<string name="name" title="Motivo" required="true" help="Texto interno que explica de qué va la notificación; no lo ve el destinatario" />
```

Java:

❌ (constructor partido en una línea por argumento):
```java
DatosRegistroEntradaPdf datosRegistroEntradaPdf = new DatosRegistroEntradaPdf(
        registroEntradaInsertDTO.centro(),
        registroEntradaInsertDTO.asunto(),
        ahora,
        Idioma.deCodigo(registroEntradaInsertDTO.idioma())
);
```
✅:
```java
DatosRegistroEntradaPdf datosRegistroEntradaPdf = new DatosRegistroEntradaPdf(registroEntradaInsertDTO.centro(), registroEntradaInsertDTO.asunto(), ahora, Idioma.deCodigo(registroEntradaInsertDTO.idioma()));
```
