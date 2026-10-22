# Catálogo de calidad de los pasos de un escenario

Comprueba, escenario a escenario, la **granularidad** (cada paso es UNA interacción, → «Qué es un paso») y la **autosuficiencia** (el escenario crea el expediente y lo lleva al estado que prueba) de cada `ESC-`: reglas y único estado previo admisible → `../README.md` §4.1.

## Qué es un paso

Un paso es **una** interacción con la pantalla —abrir o navegar, pulsar, o rellenar— o la respuesta del sistema que se comprueba:

- Rellenar varios datos del **mismo** formulario es **un** paso.
- Aceptar la confirmación (aviso o diálogo) que provoca una pulsación va en el **mismo** paso que esa pulsación.
- Abrir un expediente y modificar después uno de sus datos son **dos** pasos.
- Iniciar sesión (cuenta, contraseña y entrar) es un paso, y cerrarla, otro.

- ✅ CORRECTO: `5. Elige el equipo solicitado «Portátil», el motivo «No dispongo de equipo en casa» y adjunta el fichero «informe-tutor.pdf».` (datos del mismo formulario)
- ✅ CORRECTO: `8. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».` (la confirmación la provoca esa pulsación)
- ❌ INCORRECTO: `2. Abre la lista de trámites disponibles y elige «Préstamo de equipo informático».` (navegar y pulsar son dos pasos)
- ❌ INCORRECTO: `11. Abre el expediente y cambia el equipo solicitado a «Tableta».` (abrir y rellenar son dos pasos)
- ❌ INCORRECTO: `5. Rellena el motivo con «Avería de mi equipo» y pulsa «Siguiente».` (rellenar y pulsar son dos pasos)
- ❌ INCORRECTO: `8. Pulsa «Firmar y presentar».` / `9. Confirma el aviso.` (la confirmación va en el paso de la pulsación que la provoca)

## Pasos que suelen faltar

| Comprobación | De dónde se deduce | Ejemplo de hueco |
|---|---|---|
| Inicio de sesión con una cuenta **concreta de los datos de demo** | Todo escenario empieza así | «El interesado inicia sesión con «alumno1@mislata.es» y contraseña «demo1234»» |
| Elegir el trámite en la lista y crear el expediente | El expediente no existe hasta que alguien lo crea | «Abre la lista de trámites disponibles» / «Elige «<nombre del trámite>»» / «Pulsa crear un expediente nuevo» |
| Recorrer, uno a uno, los estados intermedios hasta el que se quiere probar | La tabla de transiciones | «El escenario empieza con el expediente ya presentado, sin que nadie lo haya presentado dentro del escenario» |
| Cierre de sesión y cambio de actor entre fases | Cada estado tiene su perfil | «Falta que el interesado cierre sesión antes de que entre quien tramita» |
| El valor concreto que se introduce en **cada** dato de la acción | «Datos que el usuario envía al lanzarla» | «Rellena el motivo con «Avería del equipo anterior»» en vez de «rellena los datos» |
| La pulsación literal del botón que dispara la acción | «Botones» de la pantalla | «Pulsa «Presentar»» |
| El paso de firma en el equipo del interesado, cuando lo hay | «Quién lo firma y dónde» de `documentos.md` | «Falta el paso en que el interesado firma el documento con su certificado» |
| La respuesta **literal** del sistema: el mensaje de error o el estado resultante | «Comprobaciones» y «A qué estado lleva» | «El sistema muestra «El motivo es obligatorio»» / «El expediente queda en el estado de pendiente de valoración» |
| La comprobación de lo producido: el documento generado, el registro, el aviso | «Qué produce la acción» | «Falta comprobar que tras presentar aparece el justificante de presentación» |

## Paso genérico → descomposición

Un paso que **agrupa varias interacciones consecutivas** debe descomponerse en un paso por interacción:

- ❌ INCORRECTO: `2. El interesado rellena la solicitud y la presenta.` (agrupa crear el expediente, rellenar N datos, avanzar de estado, firmar y presentar)
- ✅ CORRECTO:
  `2. Abre la lista de trámites disponibles.`
  `3. Elige «<nombre del trámite>».`
  `4. Pulsa crear un expediente nuevo.`
  `5. Rellena <dato> con «<valor>» y <dato> con «<valor>», y adjunta el fichero «<nombre>.pdf».`
  `6. Pulsa «<texto del botón>».`
  `7. El sistema muestra el documento generado y el expediente queda en <FASE> / <ESTADO>.`
- ❌ INCORRECTO: `1. Prepara un expediente en el estado de valoración.` (no dice quién ni cómo)
- ❌ INCORRECTO: `4. Comprueba que todo ha ido bien.` (no dice qué respuesta literal se espera)

## Dependencias del estado de la base de datos

El escenario debe poder ejecutarse contra una aplicación **recién arrancada**:

- ❌ INCORRECTO: `1. Inicia sesión el usuario «pepe@test.com».` (cuenta inventada; **MUST** ser una de los datos de demo)
- ✅ CORRECTO: los únicos datos que no se crean dentro del escenario son los de «Datos iniciales» y los de demo (centros, cuentas, documentos de identidad).
