---
name: k-datainit
description: Explica cómo se cargan los datos iniciales (datos maestros / semilla) de la secretaría virtual sobre Axelor mediante carpetas `data-init` (un `input-config.xml` que describe el binding + una carpeta `input/` con los ficheros de datos y de permisos `auth-<sistema>.xml`). Define el formato exacto de cada fichero, dónde va la carpeta (en la raíz del sistema/subsistema **dueño** de la tabla que usa esos datos) y la regla de que cada sistema/subsistema que necesite datos iniciales obligatorios **MUST** crear su propia carpeta `data-init`. Lo consultan `/k-sistemas` y el pipeline SDD al diseñar o implementar datos iniciales. Úsalo cuando haya que añadir datos maestros o semilla a un sistema/subsistema, crear o editar un `input-config.xml` o un `auth-<sistema>.xml`, o dar los permisos iniciales de las entidades de un sistema.
---

# k-datainit

Describe cómo se declaran y dónde viven los **datos iniciales** (registros que deben existir en la BD al arrancar: tipos maestros, cargos, permisos, roles, semilla).
Lo usan `/k-sistemas` y el pipeline SDD.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `input-config.md` | Formato completo del manifiesto `input-config.xml`: plantilla, `<xml-inputs>`/`<input>`/`<bind>`, `priority`, upsert, XPath, Groovy, adaptadores, permisos y anti-patrones | Al escribir o revisar un `input-config.xml` |

---

## 1. Conceptos clave

- **`data-init`** es una carpeta que carga datos en la BD vía el **data-import de Axelor** al arrancar.
  La escanea `DataLoader` en cada módulo y sus datos se cargan **siempre** que se cargan datos —son datos iniciales/obligatorios—, **NO** dependen de la propiedad `data.import.demo-data`.
- **No confundir con `data-demo`** (carpeta hermana que escanea `DemoLoader`): esos sí son **datos de demo** y solo se cargan si `data.import.demo-data = true` (valor por entorno: ver `CLAUDE.md` §Configuración y `agent_docs/deploy.md`).
  En `ModuleManager.installOne()`: `dataLoader.load(...)` corre incondicionalmente y `demoLoader.load(...)` solo `if (withDemo)`.
  Este skill cubre **solo `data-init`** (datos obligatorios), no `data-demo`.
- Una carpeta `data-init` contiene **siempre** dos cosas, con **nombres fijos**:
  - `input-config.xml` — el **manifiesto de binding** (`<xml-inputs>`): por cada fichero de datos declara a qué entidad/atributo se mapea cada nodo XML.
  - `input/` — la subcarpeta con los **ficheros de datos** reales (`*.xml`) y, si aplica, los `i18n_*.csv`.
- **Nombres obligatorios**: son constantes hardcodeadas en `DataLoader` (`DATA_DIR_NAME`, `INPUT_CONFIG_NAME`, `INPUT_DIR_NAME`), **no** configurables.
  - La carpeta **MUST** llamarse `data-init`, el manifiesto **MUST** llamarse `input-config.xml` y los datos **MUST** colgar de `input/`.
  - Si `data-init/input-config.xml` no existe, esa carpeta se ignora por completo.
  - El tipo (XML vs CSV) se detecta por el **contenido** de la línea que empieza por `<xml-inputs` o `<csv-inputs`, no por el nombre.
- **Ubicación — junto al código Java, NUNCA en resources**:
  - Las carpetas `data-init` van **junto al código** bajo `src/main/java` (p.ej. `src/main/java/com/educaflow/<layer>/<nombre>/data-init/`), a **cualquier profundidad**: el build (`copyDataInit` en `build.gradle`) recorre `src/main/java` buscando directorios `data-init` con `input-config.xml` y los copia a `build/resources/main/java-data-init` — basta con crearlas.
  - **MUST NOT** crear carpetas `data-init` bajo `src/main/resources`. Única excepción ya existente (no ampliar): la global `src/main/resources/data-init/` con el `auth.xml` transversal (roles, grupos y usuarios), que no pertenece a ningún sistema concreto.
- **Orden de carga entre los `input-config.xml`**: lo fija el atributo `priority` de `<xml-inputs>` → `input-config.md` §2.

---

## 2. Convenciones del proyecto

- **CRITICAL — cada sistema/subsistema es dueño de sus datos iniciales.**
  Si un sistema/subsistema necesita datos iniciales obligatorios, **MUST** crear su **propia** carpeta `data-init` en su raíz (junto a `domains/`, `service/`, …).
  Los datos viven con el sistema/subsistema que **define la tabla principal** que los usa, no en la carpeta global.
- **Si no es un sistema/subsistema**, la carpeta `data-init` va donde tenga sentido: junto al código que define o consume esos datos.
- **CRITICAL — permisos por sistema/subsistema.**
  La seguridad (permisos de los objetos de un sistema/subsistema) va en un fichero `input/auth-<sistema>.xml` **dentro del `data-init` de ese sistema/subsistema**, no en la carpeta global.
  El nombre **MUST** seguir el patrón `auth-<sistema>.xml`.
- **Cada fichero de `input/` MUST tener su `<input>`** en el `input-config.xml` de su carpeta (con el `root`, el `type` de entidad y los `bind` de cada nodo/atributo).
- **Identidad y referencias** (upsert por clave natural, `create="false"` en referencias): → `input-config.md` §4.2.
- **i18n**: los `input/i18n_*.csv` los genera el build → regla i18n de `CLAUDE.md` y `k-i18n`.

---

## 3. Patrones recomendados

### 3.1 Estructura de la carpeta

```
src/main/java/com/educaflow/<layer>/<nombre>/      ← raíz del sistema/subsistema
└── data-init/
    ├── input-config.xml                           ← manifiesto de binding (nombre fijo)
    └── input/                                      ← datos (nombre fijo)
        ├── <Datos>.xml                             ← datos de negocio del sistema
        └── auth-<sistema>.xml                      ← permisos del sistema/subsistema
```

### 3.2 `input-config.xml`

Al escribir o revisar un `input-config.xml`, carga `input-config.md`: plantilla de cabecera y datos en §2, y de permisos en §8.

### 3.3 Fichero de datos (`input/Cosas.xml`)

El elemento raíz es el `root` de su `<input>` (→ `input-config.md` §3):

```xml
<?xml version="1.0"?>
<datos>
    <cosas>
        <cosa code="X" name="Equis"/>
        <cosa code="Y" name="Igriega"/>
    </cosas>
</datos>
```

### 3.4 Fichero de permisos (`input/auth-<sistema>.xml`)

Un `<permission>` por objeto del sistema/subsistema, con nombre `<Entidad>.all`:

- ✅ CORRECTO: `name="Cosa.all"`
- ❌ INCORRECTO: `name="com.educaflow.system.gruposnotas.db.Cosa.all"` o `name="cosa-all"` (no siguen la convención `<Entidad>.all`)

```xml
<?xml version="1.0"?>
<auth>
  <permission name="Cosa.all" object="com.educaflow.system.gruposnotas.db.Cosa">
    <can create="true" read="true" write="true" remove="true" export="true"/>
  </permission>
</auth>
```

---

## 4. Ejemplos ✅/❌

- ✅ CORRECTO: `Cargo` y `TipoUsuario` (entidades de `subsystem.common.db`) tienen sus `cargos.xml` / `tiposUsuario.xml` en `subsystem/common/data-init/input/`, porque `common` es el subsistema dueño de esas tablas.
- ❌ INCORRECTO: esos mismos `cargos.xml` / `tiposUsuario.xml` en la carpeta global `src/main/resources/data-init/input/` (los datos no viven con su dueño).
- ✅ CORRECTO: los permisos de `common` en `subsystem/common/data-init/input/auth-common.xml`.
- ❌ INCORRECTO: `subsystem/common/data-init/input/permisos-common.xml` o `.../input/auth.xml` (no siguen el patrón `auth-<sistema>.xml`).
- ❌ INCORRECTO: `auth-common.xml` en `src/main/resources/data-init/input/` (la seguridad de un sistema no va en la global).
- ❌ INCORRECTO: `datainit/`, `data_init/` o `config.xml` (el data-import no los reconoce).

---

## 5. Anti-patrones

- Ubicación y nombres: las reglas de §1 (nada bajo `src/main/resources` salvo la global, nombres fijos).
- Formato del manifiesto: `input-config.md` §10.
