# Catálogo de tipos de campo calculado

Al rellenar los **Campos calculados** (`CC-`) de un `entity-*.md`, recorre la tabla y comprueba cuáles aplican a la entidad.
Las columnas `momento` y `sobreescribible` orientan esos atributos (criterio de `momento` y qué `CC` no va en `Input AllowProperties` → `../README.md` §«Campos calculados» y §«Input AllowProperties»); el `cálculo` se redacta siempre en lenguaje de negocio.

| Tipo de campo calculado                                                | momento típico | sobreescribible típico | Ejemplo de cálculo                                                        |
|--------------------------------------------------------------------------|-----------------|--------------------------|------------------------------------------------------------------------------|
| Numeración secuencial por ámbito                                        | escritura       | nunca                    | "Secuencial por centro y año, con formato NNNNN/AAAA-<códigoDeCentro>"                       |
| Fecha de un evento de negocio (creación, envío, resolución…)            | escritura       | nunca                    | "La fecha y hora en que se creó el correo"                                  |
| Persona/usuario que realizó la acción                                   | escritura       | nunca                    | "El usuario que registró la entrada"                                        |
| Estado inicial del ciclo de vida                                        | escritura       | nunca                    | "Al crearse queda en PENDIENTE"                                             |
| Contador de intentos, usos o reenvíos                                   | escritura       | nunca                    | "Número de veces que se ha intentado el envío, empezando en 1"              |
| Total / suma / recuento de los registros hijos                          | escritura o lectura | nunca                | "Suma de (cantidad × precio unitario) de todas las líneas"                  |
| Derivado de otros campos del propio registro                            | lectura         | nunca                    | "El nombre completo es nombre + apellidos"; "la edad se deriva de la fecha de nacimiento" |
| Copia (snapshot) de datos de otra entidad en el momento del alta        | escritura       | nunca                    | "Al crear se copian el nombre y apellidos actuales del destinatario"        |
| Valor fijado por el sistema que ciertos roles pueden forzar             | escritura       | [ROL]                    | "0 por defecto; el administrador puede indicar un descuento distinto"       |
