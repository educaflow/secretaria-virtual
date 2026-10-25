# Plantilla de clase de test generada

Plantilla literal de cada clase de categoría de `com.educaflow.architecture`; las reglas que la acompañan están en `SKILL.md` §6.1.

````
// =====================================================================
// GENERADO por /developer-create-arch-tests desde agent_docs/architecture-rules.md
// NO EDITAR A MANO. Para cambiar un test, edita architecture-rules.md y
// vuelve a ejecutar /developer-create-arch-tests.
// =====================================================================
package <root-package>.<subpaquete>;

<imports que necesite el código generado de esta clase>

@AnalyzeClasses(<ámbito de análisis de las Convenciones de verificación>)
class <Titulo>Test {

    <si algún campo la usa:> private static final String[] PAQUETES_EXENTOS = {<paquetes exentos (`SKILL.md` §4)>};

    <campos @ArchTest de las reglas de esta categoría>

    <helpers privados que usen esos campos (p.ej. Duenos en EstructuraInternaTest)>
}
````
