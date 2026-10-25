# Lo que hace fallar el build, los tests y lo que no comprueba nada

## 3.2 Lo que hace fallar el build

- `TipoExpedienteInstance.xml` mal formado o que incumple `tipo-expediente-instance.md` §2.1 (nombres, perfiles inexistentes, `<states>` antiguo…).
- `domains.xml` sin `<entity name="<code>">` (`modelo.md` §1).
- Vistas (`vistas.md` §2, §3 y §10):
  - un panel de `<include-panels>` que no existe;
  - un form de estado en una carpeta que no es de una fase o con un estado de otra fase;
  - sin form plantilla `exp-<Code>-Templates` (o con el `<Code>` de otro tipo);
  - un `profile` que no usa ningún estado del tipo.
- i18n: un texto nuevo que apertium no traduce de forma fiable (se arregla con `__!!` o escribiendo el valenciano a mano) → `k-i18n`.
- Documentos de `documentospdf/` que no validan contra su XSD (`documentos.md`).

## 3.3 Lo que hace fallar los tests (`./gradlew test`, y por tanto `./run.sh`)

→ `tests.md` (cárgalo cuando falle un test de `src/test/java/com/educaflow/tiposexpedientes` o haya que saber qué exige uno).

## 3.4 Lo que NO comprueba nada (falla en runtime)

- Que el `triggerInitialEvent` fije el estado inicial (`phaseeventmanager.md` §2.1) y rellene los campos propios del tipo (el fallo aparece donde se usan).
- Que el validador pida los datos del interesado cuando el trámite admite representación o papel → `modelo.md` §2.1.
- Lo que en una expresión Groovy depende de los **datos** → `documentos-test-p1.md` (cárgalo cuando falle P1 o una expresión dependa de datos opcionales).
- Que el nombre de campo de firma del `trigger*` y de la `<action-method>` de AutoFirma sea un `campoFirma` del documento → `documentos-campo-firma.md` (cárgalo cuando un documento lleve un hueco de firma).
- Que el tipo empiece por las dos fases comunes (`SKILL.md` §1.2).
- Que las claves del `requestData` de un evento de sistema sean campos de la entidad con reglas en su validador (`tipo-expediente-instance.md` §2.1): la que no lo es se ignora en silencio.
- Que lo que pinta cada form tenga sentido: hay que navegar por todos los estados con los usuarios de cada perfil.
