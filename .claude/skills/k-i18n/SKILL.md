---
name: k-i18n
description: Internacionalización (i18n) en la secretaría virtual sobre Axelor — cómo se traducen mensajes, títulos de campos, etiquetas de vistas y enums al idioma del usuario; uso de `I18n.get(...)` en Java, `__!!` para palabras no traducibles, y el patrón estándar para obtener el `title` de un campo desde un servicio. Úsalo al escribir un texto que ve el usuario (mensaje de validación o error en Java, `title`/`help` en vistas o dominios), al corregir una traducción del catalán o cuando el build falla con «Fallo al traducir estos campos».
---

# k-i18n

Cómo se obtiene un texto traducido al idioma del usuario, cómo se referencian los títulos de los campos y qué convenciones siguen los ficheros de traducciones.
Lo cargan `k-tipo-expediente`, `k-tramite`, `k-datainit`, los revisores `developer-view-reviewer`/`developer-model-reviewer` y las plantillas del pipeline SDD al escribir textos visibles para el usuario.

## Índice

Un solo fichero; secciones: Idiomas soportados · Ficheros de traducciones · El sufijo `__!!` · La maquinaria de generación y traducción automática (build) · `I18n.get(...)` — traducir desde Java · Título de un campo de una entidad · Títulos en vistas y dominios.

## Idiomas soportados

- **Español (`es`)** — idioma por defecto.
- **Catalán/valenciano (`ca`)**.

El idioma efectivo lo determina Axelor: el campo `language` del `User` logueado y, en su defecto, la configuración global.

## Ficheros de traducciones

Los pares `i18n_es.csv` / `i18n_ca.csv` viven **junto al fuente, por directorio**: cada carpeta con fuentes traducibles (dominios, vistas, la raíz de cada trámite, cada carpeta de tipo de expediente…) tiene su propio par, mantenido por el build (tarea `managei18nfiles`, ver la sección de la maquinaria).
No los confundas con los `messages_*.csv` de `src/main/resources/i18n/`, que son el catálogo general de la aplicación (los mensajes de `I18n.get(...)`).

**CRITICAL** — qué se puede tocar a mano en los `i18n_*.csv`:

- **MUST NOT** crearlos, añadir o quitar filas ni editar las claves: los mantiene el build.
- Lo **único** editable a mano es la columna `message` de una traducción automática mala (normalmente en `i18n_ca.csv`); la corrección se conserva (→ «Ciclo de vida de los CSV»).
- Los textos en castellano se escriben en su sitio (→ «Títulos en vistas y dominios»).

## El sufijo `__!!` — palabras que no se traducen

Un texto acabado en `__!!` (p. ej. `AutoFirma__!!`, nombre propio, marca, acrónimo) **no se traduce**: el script lo copia tal cual a los CSV **eliminando el sufijo**, y en la UI se ve `AutoFirma`.
Para usar esa palabra en código (p. ej. en `camelCase`), primero **quita el `__!!`** y después transforma:

- ✅ `AutoFirma__!!` → `autoFirma`
- ❌ `autoFirma__!!` (el sufijo no es parte del nombre)

## La maquinaria de generación y traducción automática (build)

La tarea `managei18nfiles` (finalizer de `processResources`) recorre los fuentes y mantiene los CSV.
Ante la duda, lee en tiempo real su código en `../EducaFlowBuildTools/src/main/java/com/educaflow/common/buildtools/i18nprocessor/` (extractores de claves en `generatefile/titlefinder/impl/`).
Reglas que hay que conocer:

### Qué genera claves

- Los atributos `title`/`help` de las vistas y los títulos de los dominios.
- Del `TipoExpedienteInstance.xml`: el `name` del tipo y los títulos de fase y de estado (se registran con prefijo `value:`, que se quita antes de traducir); una fase o un estado **sin** `title` genera clave con su name humanizado (`ENTRADA_DATOS` → "Entrada datos").
- El `<name>` de cada `TramiteInstance.xml` (su CSV queda en la raíz de la carpeta del trámite).
- Los campos de dominio y los `<item>` de los `<enum>` **sin** `title` también generan clave (humanizados con el mismo algoritmo que usa Axelor).
- Las claves `Code`/`Name` se traducen hardcoded a "Código"/"Codi" y "Nombre"/"Nom", sin pasar por el traductor.

### La traducción automática castellano→valenciano

- La hace el proceso externo `apertium`, que **MUST** estar instalado en el PATH con el par `spa-cat_valencia` (el ejecutable es un argumento de la tarea en `build.gradle`); sin él, el build falla.
- Heurística de "traducción fiable": apertium marca con `*` las palabras que no conoce; una palabra marcada se acepta igualmente si va seguida de punto, si contiene `__!!` (aunque lleve puntuación pegada detrás) o si está toda en mayúsculas (siglas). Después se eliminan los `*` y los sufijos `__!!` del resultado.
- Si la traducción de un texto nuevo **no** es fiable, el build falla con "Fallo al traducir estos campos (debe modificar o añadir el atributo title correspondiente)". Arreglos: marca la palabra con `__!!` o reformula el texto en castellano.

### Ciclo de vida de los CSV

- La tarea **añade** claves nuevas y **rellena** los mensajes vacíos, pero **nunca borra una clave obsoleta** (persiste hasta que se limpie a mano) y **nunca retraduce un mensaje ya relleno** — por eso las correcciones manuales de la columna `message` se conservan.
- Los CSV se reescriben siempre con las 4 columnas `key,message,comment,context`; los comentarios añadidos a mano se pierden.
- Se procesan **sin recursión**: cada par solo recoge los fuentes de su propia carpeta, no los de sus subcarpetas.
- Si las listas es/ca descuadran (p.ej. una fila añadida a mano en solo uno) → el build falla con "El tamaño de las listas no coincide".
- En la copia al build solo se aceptan los nombres exactos `i18n_es.csv`/`i18n_ca.csv` (se copian renombrados a `custom_es.csv`/`custom_ca.csv`); otro nombre → "El nombre del fichero no es válido".

## `I18n.get(...)` — traducir desde Java

Todo literal que vea el usuario final y no venga de una vista XML (mensajes de validación/error, `BusinessMessage`, excepciones, asuntos de correos) se escribe **en castellano dentro de `I18n.get(...)`** (`com.axelor.i18n.I18n`):

- ✅ `I18n.get("Mensaje a traducir")`
- ❌ `"Mensaje a traducir"` (no se traduce al catalán)

Motivo: `I18n.get(...)` busca la clave en los CSV del idioma activo y, si no la encuentra, devuelve la clave original (el castellano); el build **no** extrae los literales Java, así que su entrada catalana va en `src/main/resources/i18n/messages_ca.csv`.

## Título de un campo de una entidad

Para mostrar el **nombre de un campo** (p. ej. el `label` de un `BusinessMessage`, o *"El campo 'Nombre' es obligatorio"*), **no escribas el literal a mano**: el `title` ya está declarado en el XML del dominio y traducido en los CSV, así que se obtiene de la metainformación:

- ✅ `String label = I18n.get(Mapper.of(LeyEducativa.class).getProperty("name").getTitle());`
- ❌ `String label = I18n.get("Nombre");` (duplica el `title` del dominio y deja de coincidir con la etiqueta del formulario si cambia)

`Mapper.of(...)` (`com.axelor.db.mapper.Mapper`) da la metainformación cacheada de la entidad, `getProperty("name").getTitle()` el `title` del dominio (o `null` o vacío si no lo tiene) e `I18n.get(...)` lo traduce.

Ejemplo de uso real en un `validate*` de un `*ServiceImpl`:

```java
import com.axelor.db.mapper.Mapper;
import com.axelor.db.modelservice.BusinessMessage;
import com.axelor.db.modelservice.BusinessMessages;
import com.axelor.i18n.I18n;

@Override
public Optional<BusinessMessages> validateInsert(LeyEducativa leyEducativa) {
    BusinessMessages messages = new BusinessMessages();

    if (leyEducativa.getName() != null && leyEducativa.getName().trim().equalsIgnoreCase("aa")) {
        messages.add(new BusinessMessage("name", I18n.get("No puede ser 'aa'"), I18n.get(Mapper.of(LeyEducativa.class).getProperty("name").getTitle())));
    }

    return messages.isValid() ? Optional.empty() : Optional.of(messages);
}
```

Reglas para el `label` de un `BusinessMessage`:

- Si el mensaje hace referencia a un campo concreto (`fieldName` != null), **usa el `title` del campo** con el patrón de arriba, no un literal en castellano.
- Si el `title` del campo no está definido en el XML del dominio (`getTitle()` devuelve `null` o vacío), añade el `title` al dominio en lugar de poner un literal en el servicio — el `title` es información del modelo, no del servicio.

## Títulos en vistas y dominios

Los atributos `title=""` y `help=""` de dominios, vistas y menús se escriben **directamente en castellano**, sin envolverlos en nada: el script los extrae como claves y Axelor los traduce al renderizar.
- ✅ `<string name="name" title="Nombre"/>` en el dominio; en la vista, `title` solo si debe ser distinto del declarado en el dominio.
- ❌ `title="Name"` o `title="Nom"` (la clave es el castellano; el catalán lo pone el build)
