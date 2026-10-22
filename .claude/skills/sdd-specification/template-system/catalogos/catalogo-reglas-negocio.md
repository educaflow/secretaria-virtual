# Catálogo de tipos de regla de negocio

Se usa al rellenar las **Reglas de negocio** (`RN-`) de un `entity-*.md`: recorre las tablas acción a acción y transición a transición y comprueba cuáles aplican.
La columna "fase típica" orienta el atributo `fase` (`antes_de_commit` / `después_de_commit`); la decisión final es del negocio.

Frontera RN / `VAL-` / `RUI-` / `CC-` → `../README.md` «Reglas de UI» (**Criterio:**).

## Sobre el propio registro

Valores que el sistema fija en un campo del propio registro (numeración, fecha o usuario del evento, estado inicial, recálculo, snapshot, contador) → `catalogo-campos-calculados.md`; el cambio de estado que provoca una acción va en «Estados y transiciones» del `entity-*.md`.

## Sobre otros registros

| Descripción de la regla                                                    | Cuándo se dispara            | fase típica       | Ejemplo                                                            |
|-----------------------------------------------------------------------------|-------------------------------|--------------------|----------------------------------------------------------------------|
| Crear automáticamente un registro relacionado                              | Al confirmarse la acción      | después_de_commit  | "Al emitir el certificado se crea su asiento en el registro de salida" |
| Actualizar o cancelar registros relacionados                               | Al confirmarse la acción      | después_de_commit  | "Al anular la matrícula se cancelan sus recibos pendientes"         |
| Propagar un cambio a los registros que dependen de este                    | Al modificar un dato compartido | después_de_commit | "Al cambiar el NIF de la persona se actualiza en sus expedientes abiertos" |
| Registrar la operación en un histórico o traza                             | Al confirmarse la acción      | después_de_commit  | "Cada reenvío queda anotado en el historial del correo"             |

## Con el exterior

| Descripción de la regla                                                    | Cuándo se dispara            | fase típica       | Ejemplo                                                            |
|-----------------------------------------------------------------------------|-------------------------------|--------------------|----------------------------------------------------------------------|
| Enviar una notificación o correo a una persona                             | Al confirmarse la acción      | después_de_commit  | "Al rechazar la solicitud se envía al alumno un correo con el motivo" |
| Generar un documento y asociarlo al registro                               | Al confirmarse la acción      | después_de_commit  | "Al emitir se genera el certificado en PDF y se asocia a la solicitud" |
| Poner un documento a la firma de una persona                               | Al confirmarse la acción      | después_de_commit  | "Al emitir el acta se pone a la firma del secretario"               |
| Reintentar una operación externa que falló, dejando constancia del resultado | Al pedir el reintento        | después_de_commit  | "Al pulsar Reenviar se vuelve a intentar el envío y se guarda el resultado" |

## Por transición de estado

| Descripción de la regla                                                    | Cuándo se dispara            | fase típica       | Ejemplo                                                            |
|-----------------------------------------------------------------------------|-------------------------------|--------------------|----------------------------------------------------------------------|
| Al entrar el registro en el estado X, ejecutar la operación O              | Al cambiar a X                | según la operación | "Al pasar a ANULADA se cancelan las citas pendientes de la solicitud"             |
| Si la operación externa tiene éxito el registro pasa a X; si falla pasa a Y guardando el motivo | Al terminar la operación | después_de_commit | "Si el envío funciona el correo pasa a SUCCESS; si falla pasa a FAIL y se guarda la descripción del fallo" |
