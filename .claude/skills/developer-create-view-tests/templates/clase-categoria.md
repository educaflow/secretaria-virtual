# Plantilla — clase de categoría generada

Cópiala al crear una clase de categoría nueva (`SKILL.md` §6 paso 4); sus reglas están en `SKILL.md` §6.1.

````
// =====================================================================
// GENERADO por /developer-create-view-tests desde agent_docs/view-rules.md
// NO EDITAR A MANO. Para cambiar un test, edita view-rules.md (o corrige
// la traducción en el skill /developer-create-view-tests) y vuelve a ejecutarlo.
// =====================================================================
package <root-package>.<subpaquete>;

import <root-package>.support.*;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import java.util.ArrayList;
import java.util.List;
<otros imports que necesite el código de esta clase>

/**
 * Categoría N — <título> (agent_docs/view-rules.md).
 * Reglas verificadas: VAR-N.1, VAR-N.2, …
 */
class Categoria<N><Sustantivo>Test {

    // [VAR-N.1] Verificación:
    //   <líneas del bloque Verificación de VAR-N.1, copiadas literales del catálogo>
    @Test
    void varN_1_<resumen>() {
        List<Violacion> v = new ArrayList<>();
        for (ViewFile vf : ViewFiles.all()) {
            // Sujeto + Condición de la Verificación de VAR-N.1, ESTRICTOS.
            // Solo las Exenciones que la regla declara.
        }
        Violacion.assertNone("VAR-N.1 — <resumen de la norma>", v);
    }

    // … un @Test por regla (o varios si la regla tiene sub-condiciones) …
}
````

