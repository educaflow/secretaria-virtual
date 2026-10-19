# CLAUDE.md — `base.util`

Clases de utilidad de **bajo nivel** del proyecto. Su objetivo es no repetir pequeños trozos de lógica (conversiones, hashing, validaciones de DNI/email, manipulación de XML, acceso al usuario autenticado, etc.).

**DEBES usar estas clases** en lugar de reimplementar la misma lógica. Antes de escribir cualquier conversión, hashing, validación o manipulación de XML/JSON/MetaFile, comprueba si ya existe el helper aquí.

## Convenciones

- Paquete: `com.educaflow.base.util`.
- Son helpers **stateless**: métodos `static` y sin estado mutable. **Excepción**: una clase de instancia solo cuando encapsula un parseo caro que todas sus consultas reutilizan y cuyo estado es **inmutable** tras el constructor (`NumeroTelefono`). No son servicios Guice ni entidades JPA.
- No dependen del dominio de negocio (expedientes, firmas, etc.); solo de Java, librerías de terceros y, como mucho, del framework Axelor (`AxelorUtil`, `MetaFileUtil`, `SecurityUtil`).
- Si necesitas un helper nuevo de carácter genérico y reutilizable, añádelo aquí (y actualiza este fichero); si la lógica es específica de un subsistema, va en ese subsistema, no aquí.

## Clases disponibles

### `AllowProperties` — whitelist de propiedades aceptadas desde el cliente (ver `k-secure-coding`)
- `createAllowProperties` — construye la whitelist a partir de un `Map` anidado.
- `createAllowAllProperties` — whitelist que admite todas las propiedades (`*`).
- `allowProperty` — indica si una propiedad concreta está permitida.
- `innerAllowProperties` — devuelve la whitelist anidada para una propiedad (sub-objeto).

### `AsciiTableUtil` — tablas ASCII para logs/consola
- `renderTable(name, exception)` — renderiza el stack trace completo de una excepción como tabla.
- `renderTable(name, heads, rows)` — renderiza una tabla genérica con cabeceras y filas.

### `AxelorUtil` — helpers sobre el framework Axelor
- `existsView` — comprueba si una vista Axelor existe por nombre/tipo/modelo.

### `Convert` — conversión y formateo de valores
- `objectToLong` / `objectToInt` / `objectToBoolean` — convierte un `Object` numérico/booleano al tipo destino o lanza si no es compatible.
- `coerceToLong` / `coerceToInt` — versión laxa que también acepta `String` y trata `null`/vacío como `0`.
- `objectToUserString` — formatea cualquier valor (número, fecha, enum con `@EnumWidget`, booleano Sí/No…) al string visible para el usuario.
- Constantes `defaultLocale` (leída de `application.locale` en `axelor-config.properties`, la misma propiedad que usa Axelor; `es-ES` si falta) y `defaultZoneId` (Europe/Madrid).

### `CryptoUtil` — hashing
- `sha256` — calcula el SHA-256 de un `byte[]` y lo devuelve como hex.

### `DniUtil` — validación de documentos de identidad españoles
- `clean` — normaliza un DNI/NIE quitando ceros de relleno (`0XXXXXXXXL`, `0YXXXXXXXL`, `Y0XXXXXXXL`).
- `isValid` — valida DNI, NIE, NIF especial (K/L/M) y CIF (con DC numérico o letra).
- `enmascarar` — deja visibles solo los 3 últimos caracteres alfanuméricos y sustituye el resto por `*`. Úsalo **siempre** que un DNI vaya a un log o a un mensaje de error: además de no volcar el dato personal completo, sustituir lo no alfanumérico evita *log injection* desde un campo editable. Enmascara entera cualquier cadena de 3 caracteres o menos, y devuelve `null` si recibe `null`.

### `EMailUtil` — validación de email
- `isValid` — valida una dirección de email con el validador de Hibernate.

### `ExceptionUtil` — excepciones
- `getTraceAsString` — devuelve el stack trace completo de un `Throwable` como `String`; úsalo siempre que haya que guardar o mostrar el detalle de un error, en vez de reimplementar el `StringWriter`.

### `IbanUtil` — validación de IBAN español
- `isValid` — valida un IBAN español (`ES` + 22 dígitos) comprobando el checksum estándar mod-97.

### `JsonUtil` — JSON con Jackson
- `toJson` — serializa un objeto a JSON.
- `fromJson` — deserializa JSON a una clase concreta.

### `MensajeSmsUtil` — longitud de mensajes SMS
- `cabeEnUnSms` — `true` si el texto cabe en un único SMS: 160 unidades si es codificable en GSM-7 (los caracteres de la tabla de extensión cuentan doble) o 70 caracteres en UCS-2; rechaza `null` y blancos con `IllegalArgumentException`.

### `MetaFileUtil` — operaciones sobre `MetaFile` de Axelor
- `downloadContent` — lee el contenido del fichero como `byte[]`.
- `uploadContent` — sube/actualiza el contenido de un `MetaFile` existente.
- `cloneMetaFile` — crea una copia nueva del fichero (con `filePath` correcto).
- `sha256` — SHA-256 del contenido del fichero.
- `createMetaFileInstance` — crea una instancia vacía de `MetaFile`.
- `getMetaFile` — recupera el `MetaFile` cuando Axelor entrega un `Map` con el `id` (en contextos de acción).
- `delete` — borra el `MetaFile` de forma segura (resolviendo el proxy de Hibernate).

### `NumeroTelefono` — número de teléfono parseado (clase de instancia inmutable, con libphonenumber)
- `esValidoDeEspana` — `true` si el número es válido y tiene el prefijo de España (+34), sea fijo o móvil; un texto no parseable (incluidos `null` y blancos) da `false`. Es lo que comprueba la regla `Phone`.
- `esMovilDeEspana` — `true` si además es móvil; un texto no parseable da `false`. Es lo que se exige para enviar un SMS.
- `enFormatoE164` — devuelve el número en formato E.164 (`+34XXXXXXXXX`); lanza `IllegalStateException` si no es un móvil de España.

### `ReflectionUtil` — reflexión
- `hasMethod` — indica si existe un método que cumpla una combinación de nombre/retorno/anotación/parámetros.
- `getMethod` — devuelve ese método como `Optional` buscándolo en la clase y, si no lo declara, en sus superclases (sin llegar a `Object`), parando en la primera que lo declare; lanza si hay ambigüedad.
- `getEnumConstant` — resuelve una constante enum por nombre.
- `getFieldValue` — lee un campo de un objeto por nombre (saltándose el `private`).

### `SecurityUtil` — usuario autenticado
- `getUser` — devuelve el `User` autenticado actual.
- `isAdmin` — indica si un usuario es administrador.

### `TextUtil` — strings
- `humanize` — convierte `SCREAMING_SNAKE_CASE` a texto humano.
- `toFirstsLetterToUpperCase` — capitaliza la primera letra.
- `sanitizeFileName` — sanea un nombre de fichero (quita acentos, caracteres peligrosos, reservados de Windows, trunca a 255).
- `isIdentifier` — `true` si el `String` empieza por letra y solo lleva letras sin acentos, dígitos y `_` (más estricta que `Character.isJavaIdentifierStart/Part`). Para los nombres que llegan del cliente y se resuelven como constante de enum o se concatenan en un nombre de vista.
- `isNullOrBlank` — `true` si el `String` es `null` o solo espacios.
- `requireNonBlank` — como `Objects.requireNonNull` pero además rechaza `""` y solo espacios (`IllegalArgumentException`); devuelve el propio `String`. Para los parámetros `String` obligatorios.

### `QrUtil` — códigos QR (con ZXing)
- `generarPng` — devuelve el PNG del código QR de un texto (una URL, normalmente), con su margen en blanco.

### `TokenUtil` — tokens
- `generateGUID` — devuelve un UUID completo como `String`.
- `generateCodigoSeguroVerificacion` — devuelve un código aleatorio de 26 caracteres (130 bits, `SecureRandom`), para lo que se protege solo con que no se pueda adivinar (p. ej. el CSV de un documento).
- `isCodigoSeguroVerificacion` — `true` si el `String` tiene la forma de esos códigos. Para descartar, antes de buscarlo, el que llega del cliente.
- `generateCodigoVerificacionCorto` — devuelve un código aleatorio de 8 caracteres (40 bits, mismo `SecureRandom` y alfabeto) para que lo teclee el usuario (p. ej. el que se manda por email). Solo es seguro si además caduca y se limitan los intentos.

### `XMLUtil` — DOM XML
- `getDocument(Path)` / `getDocument(byte[])` — parsea un XML desde fichero o bytes.
- `validarConSchema` — valida un XML contra un XSD y devuelve el error como `Optional<String>`.
- `getChilds` — devuelve todos los elementos hijo directos.
- `getChildsFilterByTagName` / `getChildFilterByTagName` — hijos directos cuyo tag coincide (lista / único).
- `getChildsFilterByTagNameAndAttributeName` / `getChildFilterByTagNameAndAttributeName` — además filtra por el atributo `name`.
- `getChildsFilterByPrefixTagName` / `getChildFilterByPrefixTagName` — hijos cuyo tag empieza por un prefijo.
- `getChildsFilterByPrefixTagNameAndAttributeName` / `getChildFilterByPrefixTagNameAndAttributeName` — prefijo de tag + atributo `name`.
- `getElementsFromEvaluateXPath` / `getElementFromEvaluateXPath` — evalúa una expresión XPath (lista / único).
- `getBooleanAttribute` / `getIntegerAttribute` / `getStringAttribute` — lee un atributo con valor por defecto si falta o está vacío.
- `importElement` / `importElements` — importa elementos a otro `Document`.
- `cloneDocument` — clona un `Document` completo.
- `printNode` — imprime un nodo en stdout con indentación.
- `getNodeFromString` — parsea un fragmento XML como `String` e importa el nodo a un `Document`.