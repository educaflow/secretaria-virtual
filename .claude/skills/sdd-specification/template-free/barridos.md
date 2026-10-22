# Barridos de completitud (subagentes)

Barridos que el skill lanza tras (re)generar el borrador, cada uno con su catálogo, buscando **candidatas que falten**; cómo los lanza el motor → `../SKILL.md` §6.4.

- **Etapa A — cobertura**: primero, porque una HU o un ESC aceptados dan material nuevo al resto.
- **Etapa B — calidad y requisitos**: sobre la spec ya completada con lo aceptado en A.

| Etapa | Barrido | Una instancia por cada… | Sobre qué piensa (iteración interna del subagente) | Catálogo | Contrato de salida |
|---|---|---|---|---|---|
| A | **historias-escenarios** | toda la spec (**instancia única**) | - Cruza Actores, «Contexto y alcance» (cada parte afectada), Requisitos y Seguridad contra las HU/ESC existentes: qué declarado no lo ejercita ningún escenario.<br>- **MUST** proponer al menos un `ESC-` de **no-regresión** por cada parte existente que la feature roce.<br>- Propone la HU o el ESC que falta **con sus pasos redactados** (numerados, concretos, autosuficientes, con usuarios/centros de demo). | `catalogos/catalogo-historias-escenarios.md` | historias-escenarios |
| B | **pasos-escenarios** | historia de usuario (`HU-NNN`) del índice | ESC a ESC de su historia y, dentro de cada uno, paso a paso:<br>1. **granularidad**;<br>2. **pasos que faltan** (inicio de sesión, preparación, valores concretos, pulsación, respuesta literal);<br>3. **autosuficiencia**.<br>Propone los pasos concretos que sustituyen o se insertan. | `catalogos/catalogo-pasos-escenario.md` | pasos-escenarios |
| B | **requisitos** | toda la spec (**instancia única**) | - Recorre el catálogo apartado a apartado (seguridad y alcance, datos existentes y despliegue, fallo y degradación, resto de la aplicación, límites y comportamiento).<br>- Lo cruza con «Contexto y alcance» y las HU/ESC: qué condición necesaria para que la feature funcione no está escrita. | `catalogos/catalogo-requisitos.md` | reglas |

Reglas de los barridos:

- Leer toda la spec, no duplicar, catálogo no exhaustivo (`(fuera de catálogo)`), lenguaje de negocio y no inventar funcionalidad → `../prompts/barrido-completitud.md`.
- Proponer también las candidatas obvias → `README.md` «Lo obvio pesa tanto como lo complicado».
- **Perfil del rol** de los subagentes: analista funcional experto en funcionalidades transversales que tocan varias partes de una aplicación existente.
- **Contrato `reglas` del barrido `requisitos`:**
  - `tipo`: siempre `REQ` (al incorporarla toma el siguiente `REQ-NNN`; no hay otras familias → `README.md` «Identificadores numerados»).
  - `elemento`: `apartado: <apartado del catálogo> — parte: <parte afectada de «Contexto y alcance»>`.
  - `atributos`: `etiqueta`, `condición`, `mensaje`, `actor` (→ `README.md` «Requisitos»).
- **Datos de prueba** de los pasos: solo los usuarios y centros de demo y `admin` / `admin` → `README.md` «Historias de usuario».

Ejemplos de candidatas:

- ✅ CORRECTO (requisito, contrato `reglas`): `{"id":"C-001","tipo":"REQ","elemento":"apartado: Resto de la aplicación — parte: Administración","regla":"Los rótulos de la pantalla «Avisos globales» se muestran en el idioma del usuario; el texto del aviso se muestra tal como lo escribió el administrador","atributos":{"etiqueta":"textos"},"origen_catalogo":"¿Afecta a los dos idiomas?","motivo":"La pantalla nueva tiene rótulos y ningún requisito dice en qué idioma se muestran"}`
- ✅ CORRECTO (escenario que falta, contrato `historias-escenarios`): `{"id":"C-001","tipo":"ESC","pertenece_a":"HU-001","titulo":"Con dos avisos activos se muestran los dos, el más reciente primero","pasos":["El administrador inicia sesión con usuario «admin» y contraseña «admin».","Abre la pantalla «Avisos globales».","Pulsa «Nuevo».","Rellena el texto con «Aviso uno» y marca «Activo».","Pulsa «Guardar».","Pulsa «Nuevo».","Rellena el texto con «Aviso dos» y marca «Activo».","Pulsa «Guardar».","Cierra sesión.","El supervisor «supervisor1@mislata.es» inicia sesión con contraseña «demo1234».","El sistema muestra dos banners, primero «Aviso dos» y después «Aviso uno».","El supervisor cierra sesión.","El administrador inicia sesión con usuario «admin» y contraseña «admin».","Abre la pantalla «Avisos globales».","Abre el aviso «Aviso uno».","Desmarca «Activo».","Pulsa «Guardar».","Abre el aviso «Aviso dos».","Desmarca «Activo».","Pulsa «Guardar»."],"origen_catalogo":"(fuera de catálogo)","motivo":"REQ-005 fija el orden de varios avisos activos y ningún escenario lo prueba"}`
- ✅ CORRECTO (pasos de un escenario hipotético, contrato `pasos-escenarios`): `{"id":"C-001","escenario":"ESC-007","problema":"paso_generico","ubicacion":"paso 3","propuesta":["Rellena el texto con «Corte de luz el lunes» y marca «Activo».","Pulsa «Guardar»."],"origen_catalogo":"(fuera de catálogo)","motivo":"El paso 3 «Rellena el texto con «Corte de luz el lunes», marca «Activo» y pulsa «Guardar»» junta el relleno y la pulsación"}`
- ❌ INCORRECTO: `{"tipo":"RN","regla":"el servicio filtra los avisos activos…"}` (familia de otra plantilla y vocabulario técnico)
