## 3. La tarea de `CreateFilesTask`

No escribe ficheros a mano: ejecuta la tarea Gradle que genera los esqueletos.

```bash
./gradlew -q CreateFilesTask -Ptipo=<carpeta de versión>
```

- **MUST** ejecutarse con `Bash` desde la raíz del proyecto, con la ruta **resuelta** que la tarea trae escrita.
- **MUST** haberse copiado antes el `TipoExpedienteInstance.xml` **completo**: de él saca las subcarpetas de fase.
- **Verificación:** por cada fichero esperado, o aparece una línea `CREADO <ruta>` o el fichero ya existía:
  - raíz de la versión: `domains.xml`, `views.xml`, `InitialEventManagerImpl.java`;
  - **cada** subcarpeta `<fase>/`: `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt`, `views.xml`.
- Falta una subcarpeta de fase esperada → `DESIGN-ERROR` si el diseño la declara en otras secciones, `BLOCKED` si el fallo es del entorno.
- **MUST NOT** usarse `-Pfase` ni engancharse la tarea al build; las demás prohibiciones de Gradle → `build.md` §1.
- **MUST NOT** darse por hecho que sobrescribe: si un fichero no aparece como `CREADO` y tampoco existe, repórtalo.
- Relanzarla más adelante es seguro: solo crea lo que falte.
