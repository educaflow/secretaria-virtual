# Modelo: <Nombre>

<!-- SOLO si el modelo ya existe en el código (iniciativa con línea `**Modifica:**`), añadir la línea siguiente; qué se declara entonces → `modificacion.md`. -->
**Modelo existente:** sí

<Descripción en lenguaje de negocio: qué representa este modelo, qué papel juega, su ciclo de vida resumido y si extiende o reutiliza algo existente. Si es un modelo existente: qué cambia y por qué.>

## Campos

<!-- Qué campos van y cuáles no → `README.md` «Campos». -->

- **<nombre_campo>** — <qué representa>
- **<nombre_campo>** — <…>

## Estados y transiciones

<!-- Solo si el modelo tiene ciclo de vida. Si no lo tiene, elimina esta sección entera. -->

- Estado inicial: <ESTADO>
- <ESTADO_A> → <ESTADO_B>: <qué acción o circunstancia provoca la transición>
- <ESTADO terminal>: <por qué es terminal>

## Restricciones

<!-- Qué va aquí → README.md «Restricciones». Si no hay, elimina esta sección. -->

- RES-<Entidad>-NNN — <condición que siempre debe cumplirse>

## Campos calculados

<!-- → README.md «Campos calculados». Si no hay, elimina esta sección. -->

- CC-<Entidad>-NNN — <nombre_campo>
  - momento: lectura | escritura
  - sobreescribible: nunca | [ROL1, ROL2]
  - cálculo: <descripción>

## Acción: <NombreAcción>

<!-- Cuándo existe cada acción y el orden de sus etiquetas → `README.md` «Acción: `<NombreAcción>`». -->

**Input AllowProperties:** <propiedades que el UI puede enviar> | (ninguna — <motivo, p.ej. la entidad es inmutable tras crearse>)

<!-- Reglas de redacción de esta línea → `README.md` «Input AllowProperties». -->

**Validaciones:**

- VAL-<Entidad>-NNN — <aserción que debe cumplirse; si no se da, bloquea la acción>
  - condición: <opcional: cuándo aplica la validación (estado u otra circunstancia)>
  - actor: <opcional>
  - mensaje: <opcional>

**Reglas de negocio:**

- RN-<Entidad>-NNN — <operación automática que el sistema ejecuta tras confirmarse la acción>
  - fase: antes_de_commit | después_de_commit
  - estado: <opcional: el estado de la entidad para que la regla aplique>
  - condición: <opcional>
