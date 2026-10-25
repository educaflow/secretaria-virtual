# 2.3 `estados.puml`

Dibuja la máquina antes de escribir el XML.
**MUST** existir en la raíz de la versión y nombrar exactamente los estados del XML (tests D1–D3): es el único sitio donde se ve la máquina entera.

- Los estados de cada fase van **anidados en un estado compuesto** que representa la fase.
- **MUST** declarar cada estado con el alias `<FASE>_<ESTADO>` y usar el alias en las transiciones: el identificador es global y dos estados homónimos de fases distintas se fundirían.
- Inicial: `[*] --> <FASE>_<INICIAL>` (**LIMIT**: 1 transición inicial por estado en que pueda nacer el expediente), con guarda si depende de algo (`: [presentadoEnPapel=true]`).
- Transición: `A --> B : EVENTO`, con guarda si es condicional (`RESOLVER[tipoResolucion=ACEPTAR]`). Los eventos de sistema, igual, con una `note` que diga que los dispara el servidor.
- **MUST NOT** marcar los terminales con `--> [*]`: se anotan `<alias> : closed`. `[*]` como destino significa borrado (`DELETE`).

```plantuml
state ENTRADA {
    state "PENDIENTE_DOCUMENTO_ESCANEADO" as ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO
    state "ENTRADA_DATOS" as ENTRADA_ENTRADA_DATOS
    state "PENDIENTE_PRESENTACION" as ENTRADA_PENDIENTE_PRESENTACION
}
state VERIFICACION {
    state "PENDIENTE_VERIFICACION" as VERIFICACION_PENDIENTE_VERIFICACION
}
state RESOLUCION {
    state "PENDIENTE_RESOLUCION" as RESOLUCION_PENDIENTE_RESOLUCION
    state "ACEPTADO" as RESOLUCION_ACEPTADO
    state "RECHAZADO" as RESOLUCION_RECHAZADO
}
' Las dos fases comunes: este bloque es igual en todos los tipos
[*] --> ENTRADA_ENTRADA_DATOS : [presentadoEnPapel=false]
[*] --> ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO : [presentadoEnPapel=true]
ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO -> [*] : DELETE
ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO --> ENTRADA_ENTRADA_DATOS : CONTINUAR
ENTRADA_ENTRADA_DATOS -> [*] : DELETE
ENTRADA_ENTRADA_DATOS --> ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO : BACK[presentadoEnPapel=true]
ENTRADA_ENTRADA_DATOS --> ENTRADA_PENDIENTE_PRESENTACION : GUARDAR_DATOS[presentadoEnPapel=false]
ENTRADA_ENTRADA_DATOS --> VERIFICACION_PENDIENTE_VERIFICACION : GUARDAR_DATOS[presentadoEnPapel=true]
ENTRADA_PENDIENTE_PRESENTACION --> ENTRADA_ENTRADA_DATOS : BACK
ENTRADA_PENDIENTE_PRESENTACION --> VERIFICACION_PENDIENTE_VERIFICACION : PRESENTAR
VERIFICACION_PENDIENTE_VERIFICACION --> RESOLUCION_PENDIENTE_RESOLUCION : VERIFICAR[resultadoVerificacion=CORRECTO]
VERIFICACION_PENDIENTE_VERIFICACION --> ENTRADA_ENTRADA_DATOS : VERIFICAR[resultadoVerificacion=SUBSANAR, presentadoEnPapel=false]
VERIFICACION_PENDIENTE_VERIFICACION --> ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO : VERIFICAR[resultadoVerificacion=SUBSANAR, presentadoEnPapel=true]
' Lo propio del tipo
RESOLUCION_PENDIENTE_RESOLUCION --> RESOLUCION_ACEPTADO : RESOLVER[tipoResolucion=ACEPTAR]
RESOLUCION_PENDIENTE_RESOLUCION --> RESOLUCION_RECHAZADO : RESOLVER[tipoResolucion=RECHAZAR]
RESOLUCION_ACEPTADO : closed
RESOLUCION_RECHAZADO : closed
```

- ❌ INCORRECTO: `state ENTRADA_DATOS` y `[*] --> ENTRADA_DATOS` (sin alias: colisiona con el mismo estado de otra fase)
- ❌ INCORRECTO: `RESOLUCION_ACEPTADO --> [*]` (un terminal no es un borrado; se anota `: closed`)
