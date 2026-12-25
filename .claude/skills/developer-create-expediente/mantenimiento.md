# Mantener un trámite

## Versión nueva

Los expedientes abiertos siguen con su versión; los nuevos usan la `defaultTipoExpediente` de la ficha.
1. Copia `v1` a `v2` y borra de la copia todo lo generado: los `InitialEventManagerImpl.java`, `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt`, `estados.*`, `recorrido.txt`, los `views.xml` de las fases (el de la raíz no) y los `i18n_*.csv`.
2. En la copia, cambia `<Code>V1` por `<Code>V2` (también en los nombres de los enums), el paquete `.v1` por `.v2` y las rutas `/v1/` por `/v2/`.
3. Genera, y solo cuando esté probada cambia `defaultTipoExpediente`.

Un cambio en `v1` afecta a los expedientes que ya están abiertos: no quites estados ni campos.

## Conflicto de git en lo generado

No lo resuelvas: arregla `Tramite.kt`, borra los generados con conflicto y vuelve a generar. Con marcas de conflicto en un `.kt` o un `.java` no compila, y sin compilar no se genera.

## Traducciones

El valenciano de los `title` y de los `help="…"` de las pantallas lo escribe el build en los `i18n_*.csv` con un traductor automático, y no avisa si traduce mal: para «salir solo» escribió «eixir només». Después del primer build, lee la columna `message` de los `i18n_ca.csv` del trámite (en su carpeta, en la de la versión y en la de cada fase), corrige ahí solo esa columna y vuelve a lanzar `just build`, que respeta lo corregido.
Los textos `<help>` y los `prompt` no los recoge: no se traducen solos. Si no sabe traducir una palabra, el build falla: cámbiala o acábala en `__!!`. Los mensajes que solo están en `Tramite.kt` (`.cumple`, `rechaza`, `Aviso`) no los recoge: su valenciano se añade a mano en `src/main/resources/i18n/messages_ca.csv`, y mientras tanto salen en castellano.

## Tests

Un trámite no necesita tests propios de su flujo: `TramitesTest` repasa y ensaya todos. Escribe uno para una función tuya con cálculo de verdad (días hábiles, un baremo). Los e2e buscan los botones y los recuadros por su título: si cambias uno, busca el viejo en `src/test/e2e`.
