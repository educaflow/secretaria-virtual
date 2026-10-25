# Versionado — duplicar un tipo para crear la versión siguiente

Receta para crear `v(N+1)` a partir de `vN`: la versión nueva nace idéntica y se modifica después; la anterior queda intacta para sus expedientes.

**CRITICAL**: la carpeta de versión es la que contiene un `TipoExpedienteInstance.xml`, a **cualquier profundidad** bajo el trámite, con **nombre** único bajo él (`/k-tramite` §4, test T1).
`v(N+1)` **no** tiene por qué ser hermana de `vN` ni compartir segmento intermedio: `mi_tramite/v1` → `mi_tramite/v2` y `agrupacion/mi_tramite/actual/v1` → `agrupacion/mi_tramite/futuro/v2` valen igual.
Por eso la receta parametriza **rutas completas** de origen y destino, nunca `v1`/`v2` sueltos: **MUST** mirar dónde está de verdad la carpeta de `vN` antes de copiarla.

## Índice

§1 Por qué no basta copiar · §2 Receta (§2.1 copiar, §2.2 sustituciones, §2.2.b copiar una fase, §2.3 ficheros externos, §2.4 verificar, §2.5 activar) · §3 Checklist · §4 Anti-patrones (cuándo basta con modificar `vN`).

## 1. Por qué copiar la carpeta sin más NO funciona

El sufijo de versión vive en tres espacios globales (entity name JPA, enums del paquete `db` → `modelo.md` §"3. Enums propios", nombres de vista `exp-<Code>-...`): la copia exige la sustitución **mecánica** del sufijo de §2.2.

## 2. Receta

Con `<Code>` = code del trámite (en los ejemplos, `MiTramite`), desde `vN` hacia `v(N+1)`:

### 2.1 Copiar excluyendo los generados

Se copia el árbol entero (raíz y **una subcarpeta por fase**) salvo lo generado:

```bash
# Rutas de las carpetas de versión, relativas a src/main/java/com/educaflow/tramites,
# tal cual están (o van a estar) en el árbol.
ORIGEN=agrupacion/mi_tramite/actual/v1
DESTINO=agrupacion/mi_tramite/futuro/v2

cd src/main/java/com/educaflow/tramites
mkdir -p "$(dirname "$DESTINO")"
cp -r "$ORIGEN" "$DESTINO"
find "$DESTINO" -name 'i18n_*.csv' -delete
rm -f "$DESTINO/estados.png"
```

- ❌ `cd <tramite> && cp -r v1 v2` (da por hecho que la versión cuelga del trámite y que la nueva es hermana).

**MUST NOT** dejar copiados `i18n_es.csv`/`i18n_ca.csv` (**incluidas las de fase**; → `SKILL.md` §"1.3 Contenido de la carpeta del tipo"), `estados.png`, locks (`.~lock.*#`) ni otro resto temporal.
`States` es generada (→ `SKILL.md`): no está en la carpeta.

### 2.2 Sustituciones (en los ficheros copiados)

```bash
PKG_ORIGEN=$(echo "$ORIGEN"  | tr '/' '.')
PKG_DESTINO=$(echo "$DESTINO" | tr '/' '.')

sed -i -e "s/<Code>V1/<Code>V2/g" \
       -e "s|$PKG_ORIGEN|$PKG_DESTINO|g" \
       -e "s|/$ORIGEN/|/$DESTINO/|g" \
       $(find "$DESTINO" -name '*.xml' -o -name '*.java' -o -name '*.kt')
for f in $(find "$DESTINO" -name '*<Code>V1*'); do mv "$f" "${f//<Code>V1/<Code>V2}"; done
```

| Sustitución | Dónde aparece |
|---|---|
| `<Code>V1` → `<Code>V2` | `domains.xml` (entity + **todos los enums** y sus `ref`) |
| `<Code>V1` → `<Code>V2` | el `InitialEventManagerImpl.java` de la raíz (entidad, en el `implements InitialEventManager<…>` y en el parámetro) |
| `<Code>V1` → `<Code>V2` | el `PhaseEventManagerImpl.java` **de cada fase** (entidad, repositorio, imports de enums) |
| `<Code>V1` → `<Code>V2` | el `StateEventValidatorImpl.kt` **de cada fase** (imports) |
| `<Code>V1` → `<Code>V2` | el `views.xml` de la raíz (form plantilla, `model`, grids/forms de hijos) y los de cada fase (`action-method` y su referencia en el botón) |
| `<Code>V1` → `<Code>V2` | `documentospdf/*.xml` (**expresiones Groovy con FQCN de enum: `nombreCampo`, inline y `visible`**; **CRITICAL** también dentro de los fragmentos `_*.xml`) |
| `<Code>V1` → `<Code>V2` | el `<Code>Util.java` de la raíz, si existe: la clase **y el nombre del fichero** (el `mv` del bloque; sin él no compila) |
| paquete `$PKG_ORIGEN` → `$PKG_DESTINO` | línea `package` de cada `.java` y `.kt` (incluido el `InitialEventManagerImpl.java` de la raíz), y el **`import <…>.States`** de cada `PhaseEventManagerImpl` |
| ruta `/$ORIGEN/` → `/$DESTINO/` | `<extra-code-model>` de `domains.xml` |

`TipoExpedienteInstance.xml` y `estados.puml` se copian tal cual: los nombres de **fase** y de **estado** no cambian entre versiones.

**MUST NOT** dejar el `import <…>.v1.States` sin actualizar en un `PhaseEventManagerImpl` de la versión nueva: **compila** pero `updateState` revienta en runtime con "no es del tipo de expediente …".

### 2.2.b Copiar una fase suelta a otro tipo de expediente

→ `recetas/copiar-fase.md` (cárgalo cuando copies una fase a otro tipo o crees las fases comunes de un tipo nuevo, no al versionar).

### 2.3 Ficheros EXTERNOS a la carpeta — fáciles de olvidar

1. **`TareaFirma` pendientes** guardan el FQCN del notifier (`fqcnFirmaNotifier`): crear una versión nueva no rompe nada; **mover o renombrar** la carpeta de una versión con firmas en marcha sí: compruébalo antes → `recetas/firma-tarea-firma.md` §"3.4 El callback y los eventos de sistema".
2. **`archunit_store`** (`src/test/resources/archunit_store/`): si el código copiado tiene violaciones congeladas (buscar el paquete `.v1`), añade la línea homóloga con `.v2` (mismo número de línea si la copia es línea a línea) o, mejor, elimina el código problemático en ambas versiones.

### 2.4 Verificar y compilar

```bash
grep -rn "V1\|\.v1\|/v1/" "$DESTINO"   # MUST devolver 0 resultados
./gradlew clean build                   # o ./run.sh
```

**MUST** conservarse `V1` en el patrón del `grep`: caza el `<Code>` sin actualizar, que **pisaría** las vistas de la versión vieja.
El build solo lo detecta si alguna fase tiene formularios de estado (→ `vistas.md` §"10. Comprobaciones del build y trampas"); el `grep` cubre también los demás.

El build regenera (raíz y **cada fase**) `i18n_*.csv`, `estados.png`, `<extra-code-model>`, el XML resuelto de los documentos y los data-init del tipo; las correcciones manuales de la columna `message` de `vN` NO se propagan: cópialas a mano.

### 2.5 Activar la versión nueva (cuando toque)

`<defaultTipoExpediente>v2</defaultTipoExpediente>` en el `TramiteInstance.xml` del trámite y recompilar.

## 3. Checklist

- [ ] ¿`ORIGEN`/`DESTINO` con ruta completa (CRITICAL del principio)?
- [ ] ¿Sin `i18n_*.csv`, `estados.png` ni locks (§2.1)?
- [ ] ¿Está la subcarpeta de **todas** las fases, con sus tres ficheros?
- [ ] ¿`grep` de §2.4 a 0 y `./gradlew clean build` en verde?
- [ ] ¿Revisado `archunit_store` (§2.3)?
- [ ] ¿`defaultTipoExpediente`: decidido conscientemente si se activa ya o no (§2.5)?

## 4. Anti-patrones

- **MUST NOT** "reutilizar" el sufijo: la versión nueva **MUST** tener carpeta y sufijo propios.
  Cambiar `vN` en su sitio es legítimo **solo** si es **compatible con los expedientes ya abiertos** de esa versión: no elimina ni renombra fases, estados ni datos por los que un expediente pueda estar pasando, y no reinterpreta datos ya guardados.
  Si no lo es, **MUST** crearse `v(N+1)` con esta receta.
- **MUST NOT** borrar la versión anterior mientras existan expedientes suyos en BD.
