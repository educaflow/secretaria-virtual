# Principios de la reducción de CRAP

Reglas de `developer-reduce-crap` que aplican tanto el orquestador como el subagente reductor: cómo se calcula, cómo se mide, qué no se puede hacer y qué skills se cargan.

## 1. Cómo se calcula

- Fórmula y origen de la CC y la cobertura → `CLAUDE.md` (tarea `crapCheck`).
- Con cobertura 100 % CRAP = CC: el **CRAP mínimo alcanzable es la CC**.
- **MUST** decidir la estrategia con esta cuenta antes de escribir nada:
  - CC ≤ `crapUmbral` → bastan tests (calcula la cobertura necesaria).
  - CC > `crapUmbral` → **MUST** bajar la CC; los tests solos nunca bastan.
- **Cada** método resultante de un troceo, incluidas las lambdas sintéticas (`lambda$<metodo>$N`, o `<metodo>$lambda$N[$M…]` en Kotlin), **MUST** quedar ≤ `crapUmbral`.

## 2. Cómo se mide

- **MUST** leer el umbral del `build.gradle`, nunca asumir un valor:
  ```bash
  grep -oP 'def crapUmbral = \K[0-9.]+' build.gradle
  ```
- **MUST** hacer `rm -f build/reports/crap/crap.csv` antes de cada `./gradlew -q crapCheck`. Si tras la tarea no existe, ha fallado la compilación o algún test: **MUST NOT** leerse ninguna cifra.
- **MUST** leer el CSV **aunque `crapCheck` termine con error**: falla mientras quede algún método del proyecto sobre el umbral.
- **MUST** identificar y comparar las filas por `<clase>#<metodo><descriptor>` (sin espacios), nunca por `linea`.
  - ✅ CORRECTO: `com.educaflow.base.util.DniUtil#isValid(Ljava/lang/String;)Z`
  - ❌ INCORRECTO: `DniUtil.java:89` (la línea se mueve al editar)
- Las lambdas se comparan sin sufijos numéricos (el compilador las renumera):
  - Java: `<clase>#lambda$<metodo>$` + descriptor.
  - Kotlin: `<clase>#<metodo>$lambda$` + descriptor, quitando todos los `$N` finales.
- Leer un método y sus lambdas:
  ```bash
  grep -F ',<clase>,' build/reports/crap/crap.csv | grep -E ',(<metodo>|lambda\$<metodo>\$[0-9]+|<metodo>\$lambda(\$[0-9]+)+),'
  ```
- **CRITICAL**: **MUST NOT** lanzar dos Gradle a la vez (se pisan `build/`): todo es secuencial.

## 3. Qué no se puede hacer

Trampas que bajan la métrica sin bajar el riesgo; **MUST NOT**:

- Subir `crapUmbral`, excluir clases de JaCoCo o de `crapCheck`, ni añadir `// CPD-OFF`.
- Escribir tests sin asserts reales, solo para sumar cobertura.
- Mover a lambdas o métodos privados un trozo sin sentido propio solo para esconder la CC.
- Cambiar la firma de un método público o protegido, sus constructores ni el comportamiento observable.
- Convertir una validación de usuario en un assert, ni al revés (→ `estrategias-cc.md` §1).
- Tocar código generado (`*.db.*`, `States`) ni ficheros de `build/`.
- Borrar campos, loggers o servicios "sin usar": son idiomas del proyecto.

## 4. Skills que se cargan

- `/k-code-quality` (y el hermano `k-code-quality-*` que toque) → **siempre** que se refactorice.
- `/k-secure-coding` → si el método está en una entidad, un servicio o un controlador.
- `/k-tipo-expediente` → si el fichero está bajo una carpeta de versión de un trámite (`tramites/<tramite>/<vN>/`).
