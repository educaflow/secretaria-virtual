# Catálogo de calidad de los pasos de un escenario

Comprueba, escenario a escenario, la **granularidad** (un paso = una interacción, → «Qué es un paso») y la **autosuficiencia** de cada `ESC-` → `../README.md` §"Historias de usuario".

## Qué es un paso

Un paso es **una** interacción con la pantalla —abrir o navegar, pulsar, o rellenar— o la respuesta del sistema que se comprueba:

- Rellenar varios campos del **mismo** formulario es **un** paso.
- Aceptar la confirmación (aviso o diálogo) que provoca una pulsación va en el **mismo** paso que esa pulsación.
- Abrir un registro y modificar después uno de sus campos son **dos** pasos.
- Iniciar sesión (usuario, contraseña y entrar) es un paso, y cerrarla, otro.

- ✅ CORRECTO: `4. Rellena el destinatario con el DNI «95591733F», el «para» con «alumno1@mislata.es», el asunto «Aviso» y el cuerpo «texto», y elige el centro «CIPFP Mislata».` (campos del mismo formulario)
- ✅ CORRECTO: `7. Pulsa «Eliminar» y acepta la confirmación.` (la confirmación la provoca esa pulsación)
- ❌ INCORRECTO: `2. Abre la pantalla de administración de correos y pulsa «Nuevo correo».` (navegar y pulsar son dos pasos)
- ❌ INCORRECTO: `6. Abre el correo «Aviso» y cambia el asunto a «Aviso urgente».` (abrir y rellenar son dos pasos)
- ❌ INCORRECTO: `4. Rellena el asunto con «Aviso» y pulsa «Guardar».` (rellenar y pulsar son dos pasos)
- ❌ INCORRECTO: `7. Pulsa «Eliminar».` / `8. Acepta la confirmación.` (la confirmación va en el paso de la pulsación que la provoca)

## Pasos que suelen faltar

| Paso                                                                     | Cuándo hace falta                                        | Ejemplo                                                            |
|-----------------------------------------------------------------------------|-------------------------------------------------------------|-------------------------------------------------------------------------|
| Inicio de sesión con un usuario **concreto de los datos de demo**          | Siempre — todo escenario empieza así                        | "El supervisor «supervisor1@mislata.es» inicia sesión con contraseña «demo1234»" |
| Preparación de los datos que la prueba necesita                            | Si la acción se ejecuta sobre registros que deben existir    | Los pasos 2-5 de «Paso genérico → descomposición» |
| Cierre de sesión y cambio de actor                                         | Si en el escenario intervienen varios actores               | "El administrador cierra sesión" antes de que entre el supervisor        |
| Navegación a la pantalla donde ocurre la acción                            | Antes de interactuar con ella                               | "Abre la pantalla de administración de correos"                          |
| El valor concreto que se introduce en **cada** campo                       | En todo alta o modificación                                 | "Rellena el asunto con «Convocatoria de reunión»"                        |
| La pulsación que dispara la acción                                         | En toda acción                                              | "Pulsa «Guardar»"                                                        |
| La respuesta **literal** del sistema (mensaje exacto, estado resultante)   | Al final de todo escenario                                  | "El sistema muestra el error «El asunto es obligatorio»"                 |
| La comprobación de lo persistido (reabrir el registro o verlo en el listado) | Cuando el resultado debe poder verificarse                | "El correo «Aviso» aparece en el listado en estado PENDIENTE"            |

## Paso genérico → descomposición

Un paso que **agrupa varias interacciones consecutivas** debe descomponerse en un paso por interacción:

- ❌ INCORRECTO: `2. El administrador crea un correo con sus datos y lo envía.` (agrupa navegar, rellenar N campos, guardar y enviar)
- ✅ CORRECTO:
  `2. Abre la pantalla de administración de correos.`
  `3. Pulsa «Nuevo correo».`
  `4. Rellena el destinatario con el DNI «95591733F», el «para» con «alumno1@mislata.es», el asunto «Aviso» y el cuerpo «texto», y elige el centro «CIPFP Mislata».`
  `5. Pulsa «Guardar».`
- ❌ INCORRECTO: `1. Prepara los datos necesarios para la prueba.` (no dice qué datos ni cómo)
- ❌ INCORRECTO: `3. Comprueba que todo ha ido bien.` (no dice qué respuesta literal del sistema se espera)

## Dependencias del estado de la base de datos

El escenario debe poder ejecutarse contra una aplicación **recién arrancada**:

- ❌ INCORRECTO: `2. Abre el correo existente «Aviso Mislata».` (presupone que ese correo ya está en la BD; nadie lo ha creado en el escenario)
- ✅ CORRECTO: un paso previo lo crea dentro del propio escenario (con el actor que corresponda, iniciando sesión si hace falta) y después se abre.
- ❌ INCORRECTO: `1. Inicia sesión el usuario «pepe@test.com».` (usuario inventado; **MUST** ser una cuenta de los datos de demo — ver la guía, «usuarios y centros reales de los datos de demo»)
- ✅ CORRECTO: los únicos datos que no se crean en el escenario son los de «Recursos y datos iniciales» y los de demo (centros, cuentas, DNI).
