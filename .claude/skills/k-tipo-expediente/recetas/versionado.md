# Versionado — duplicar un tipo para crear la versión siguiente

Receta para crear `v(N+1)` a partir de `vN`: la versión nueva nace idéntica y se modifica después; la anterior queda intacta para sus expedientes.

**CRITICAL**: la carpeta de versión es la que contiene un `TipoExpedienteInstance.xml`, a **cualquier profundidad** bajo el trámite, con **nombre** único bajo él (`/k-tramite` §4, test T1).
`v(N+1)` **no** tiene por qué ser hermana de `vN` ni compartir segmento intermedio: `mi_tramite/v1` → `mi_tramite/v2` y `agrupacion/mi_tramite/actual/v1` → `agrupacion/mi_tramite/futuro/v2` valen igual.
Por eso la receta parametriza **rutas completas** de origen y destino, nunca `v1`/`v2` sueltos: **MUST** mirar dónde está de verdad la carpeta de `vN` antes de copiarla.
`sed` no da error cuando un patrón no casa: un `cp` corregido a mano más el `sed` original deja la copia con los paquetes de la versión anterior **y compila**; lo caza el `grep` de §2.4.

## 1. Por qué copiar la carpeta sin más NO funciona

El sufijo de versión vive en tres espacios globales: el *entity name* JPA (nombre simple de la clase, una tabla por versión), los enums del paquete `db` (→ `modelo.md` §"3. Enums propios") y los nombres de vista `exp-<Code>-...`.
Consecuencia: la copia exige la sustitución **mecánica** del sufijo de §2.2, 100 % determinista.

## 2. Receta

Con `<Code>` = code del trámite (en los ejemplos, `MiTramite`), desde `vN` hacia `v(N+1)`:

### 2.1 Copiar excluyendo los generados

Se copia el árbol entero (raíz y **una subcarpeta por fase**) salvo lo generado:

```bash
# Rutas de las carpetas de versión, relativas a src/main/java/com/educaflow/tramites,
# tal cual están (o van a estar) en el árbol. Ajusta ambas al caso concreto.
ORIGEN=agrupacion/mi_tramite/actual/v1
DESTINO=agrupacion/mi_tramite/futuro/v2

cd src/main/java/com/educaflow/tramites
mkdir -p "$(dirname "$DESTINO")"
cp -r "$ORIGEN" "$DESTINO"
find "$DESTINO" -name 'i18n_*.csv' -delete   # también los de las carpetas de fase
rm -f "$DESTINO/estados.png"
```

- ✅ Hermanas: `ORIGEN=mi_tramite/v1`, `DESTINO=mi_tramite/v2`.
- ✅ Subcarpetas distintas: `ORIGEN=agrupacion/mi_tramite/actual/v1`, `DESTINO=agrupacion/mi_tramite/futuro/v2`.
- ❌ `cd <tramite> && cp -r v1 v2`: da por hecho que la versión cuelga del trámite y que la nueva es hermana; si no lo es, el `cp` copia otra cosa o falla.

**MUST NOT** dejar copiados: `i18n_es.csv`/`i18n_ca.csv` (los regenera el build en cada carpeta nueva, **incluidas las de fase**; nunca a mano → `SKILL.md` §"1.3 Contenido de la carpeta del tipo"), `estados.png` (lo renderiza el build del `.puml`), locks (`.~lock.*#`) ni cualquier otro resto temporal.
`States.java` no está en la carpeta: es generado y vive en `build/src-gen-states/`.

### 2.2 Sustituciones (en los ficheros copiados)

```bash
PKG_ORIGEN=$(echo "$ORIGEN"  | tr '/' '.')
PKG_DESTINO=$(echo "$DESTINO" | tr '/' '.')

sed -i -e "s/<Code>V1/<Code>V2/g" \
       -e "s|$PKG_ORIGEN|$PKG_DESTINO|g" \
       -e "s|/$ORIGEN/|/$DESTINO/|g" \
       $(find "$DESTINO" -name '*.xml' -o -name '*.java' -o -name '*.kt')
```

| Sustitución | Dónde aparece |
|---|---|
| `<Code>V1` → `<Code>V2` | `domains.xml` (entity + **todos los enums** y sus `ref`), el `InitialEventManagerImpl.java` de la raíz (entidad, en el `implements InitialEventManager<…>` y en el parámetro), el `PhaseEventManagerImpl.java` **de cada fase** (entidad, repositorio, imports de enums), el `StateEventValidatorImpl.kt` **de cada fase** (imports), el `views.xml` de la raíz (form plantilla, `model`, grids/forms de hijos) y los de cada fase (`action-method` y su referencia en el botón), `documentospdf/*.xml` (**expresiones Groovy con FQCN de enum: `nombreCampo`, inline y `visible`**) |
| paquete `$PKG_ORIGEN` → `$PKG_DESTINO` | línea `package` de cada `.java` y `.kt` (incluido el `InitialEventManagerImpl.java` de la raíz), y el **`import <…>.States`** de cada `PhaseEventManagerImpl` |
| ruta `/$ORIGEN/` → `/$DESTINO/` | `<extra-code-model>` de `domains.xml` (se regeneraría igualmente, pero así queda coherente) |

`TipoExpedienteInstance.xml` y `estados.puml` se copian tal cual: los nombres de **fase** y de **estado** no cambian entre versiones; lo que versiona el nombre de la vista es el `<Code>`.

**MUST NOT** dejar el `import <…>.v1.States` sin actualizar en un `PhaseEventManagerImpl` de la versión nueva: **compila** (las dos versiones tienen una clase `States`) pero `updateState` revienta en runtime con "no es del tipo de expediente …" (barrera de `ExpedienteUtil.updateState`); lo caza el `grep` de §2.4.

### 2.2.b Copiar una fase suelta a otro tipo de expediente

La subcarpeta de una fase es autocontenida salvo por dos cosas, que hay que llevarse a mano al destino:

1. Los **paneles** que sus `<include-panels>` referencian (form plantilla del `views.xml` de la raíz).
2. Los **campos** del `domains.xml` que usan sus validaciones y sus vistas.

Después: añadir la `<fase>` con sus `<state>` al `TipoExpedienteInstance.xml` del destino, y sustituir el `<Code>` y el paquete igual que en §2.2.

Es lo que hace **todo tipo nuevo** con las dos fases comunes `ENTRADA` y `VERIFICACION` (`SKILL.md` §1.2): copia de un tipo existente las carpetas `entrada/` y `verificacion/`. En ese caso:

- Los paneles comunes **no** hay que llevárselos: ya están en los `common-template-views.xml` de `tramites/shared` (`vistas.md` §3.2). Sí los propios del tipo origen que los forms incluyan (sus datos, su anexo), que se sustituyen por los del destino.
- Los campos son los cinco comunes, heredados de `ExpedienteResoluble`, de la que el destino **MUST** extender para usar el código común (`modelo.md` §4.1, `recetas/presentacion.md` §1.1).
- De cada `trigger*` y de cada `rules { }` se queda lo común y se cambia lo propio del tipo origen (sus campos de datos, sus guardas, sus anexos, el destino de `VERIFICAR`).

### 2.3 Ficheros EXTERNOS a la carpeta — fáciles de olvidar

1. **`TareaFirma` pendientes**: sus filas guardan el **FQCN** del notifier (`fqcnFirmaNotifier`), que apunta a una clase de la carpeta y **no** se autocorrige. Crear una versión nueva no rompe nada (la clase vieja sigue existiendo); **mover o renombrar** la carpeta de una versión con firmas en marcha sí: compruébalo antes → `recetas/firma.md` §"3.4 El callback y los eventos de sistema".
2. **`archunit_store`** (`src/test/resources/archunit_store/`): si el código copiado tiene violaciones congeladas (buscar el paquete `.v1` en el store), la copia las repite con el paquete `.v2`: añade la línea homóloga (mismo número de línea si la copia es línea a línea) o, mejor, elimina el código problemático en ambas versiones.

### 2.4 Verificar y compilar

```bash
grep -rn "V1\|\.v1\|/v1/" "$DESTINO"   # MUST devolver 0 resultados
./gradlew clean build                   # o ./run.sh
```

**MUST** conservarse `V1` en el patrón del `grep`: caza el `<Code>` sin actualizar, que generaría las vistas de la versión nueva con el nombre de las viejas y las **pisaría** (espacio global).
El build solo lo detecta si alguna fase tiene formularios de estado (→ `vistas.md` §"10. Comprobaciones del build y trampas"); el `grep` cubre también los tipos que no los tienen.

El build regenera para las carpetas nuevas (la raíz y **cada fase**): `i18n_*.csv` (mismas traducciones automáticas; las correcciones manuales de la columna `message` de `vN` NO se propagan: cópialas a mano si las había), `estados.png`, `<extra-code-model>`, el XML resuelto de los documentos y los data-init del tipo.
El tipo nuevo aparece como "<name del trámite> V2".

### 2.5 Activar la versión nueva (cuando toque)

`<defaultTipoExpediente>v2</defaultTipoExpediente>` en el `TramiteInstance.xml` del trámite y recompilar.
Hasta entonces la app sigue usando `vN` y `v(N+1)` existe inactiva.
Los expedientes ya creados siguen siendo de su versión original.

## 3. Checklist

- [ ] ¿`ORIGEN` y `DESTINO` con la ruta completa, sin dar por hecho que son hermanas (§intro)?
- [ ] ¿Copiados solo los fuentes: sin `i18n_*.csv` (tampoco en las fases), `estados.png` ni locks (§2.1)?
- [ ] ¿Está la subcarpeta de **todas** las fases, con sus tres ficheros?
- [ ] ¿`grep` de `V1`/`.v1`/`/v1/` en la carpeta nueva devuelve 0 resultados (§2.4)?
- [ ] ¿Revisado `archunit_store` si el código copiado tenía violaciones congeladas (§2.3)?
- [ ] ¿`./gradlew clean build` en verde?
- [ ] ¿`defaultTipoExpediente`: decidido conscientemente si se activa ya o no (§2.5)?

## 4. Anti-patrones

- **MUST NOT** "reutilizar" el sufijo: la versión nueva **MUST** tener carpeta y sufijo propios.
  Cambiar `vN` en su sitio **no** es hacer una versión nueva, y es legítimo **solo** si el cambio es **compatible con los expedientes ya abiertos** de esa versión: no elimina ni renombra fases, estados ni datos por los que un expediente pueda estar pasando, y no reinterpreta datos ya guardados.
  Si no lo es, romperá esos expedientes y **MUST** crearse `v(N+1)` con esta receta.
- **MUST NOT** borrar la versión anterior mientras existan expedientes suyos en BD.
