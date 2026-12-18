package com.educaflow.propiedades;

import com.educaflow.base.util.TextUtil;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("jqwik")
class TextUtilPropiedadesTest {

    private static final int MAX_NOMBRE_ARCHIVO = 255;

    @Property
    void isNullOrBlank_soloConEspacios_esTrue(@ForAll("soloEspacios") String texto) {
        assertTrue(TextUtil.isNullOrBlank(texto));
    }

    @Property
    void isNullOrBlank_conUnCaracterNoEspacio_esFalse(@ForAll("conCaracterNoEspacio") String texto) {
        assertFalse(TextUtil.isNullOrBlank(texto));
    }

    @Property
    void sanitizeFileName_siempreDevuelveUnNombreSeguro(@ForAll("conCaracterNoEspacio") String texto) {
        String nombre = TextUtil.sanitizeFileName(texto);

        assertFalse(nombre.isBlank());
        assertTrue(nombre.length() <= MAX_NOMBRE_ARCHIVO);
        assertTrue(nombre.matches("[a-zA-Z0-9._-]+"), "Caracteres no permitidos en: " + nombre);
    }

    @Property
    void sanitizeFileName_noCambiaUnNombreYaSeguro(@ForAll("nombreSeguro") String texto) {
        assertEquals(texto, TextUtil.sanitizeFileName(texto));
    }

    @Provide
    Arbitrary<String> soloEspacios() {
        return Arbitraries.of(' ', '\t', '\n', '\r', '\u2003').list().ofMaxSize(20).map(TextUtilPropiedadesTest::unir);
    }

    @Provide
    Arbitrary<String> conCaracterNoEspacio() {
        Arbitrary<String> noEspacio = Arbitraries.strings().all().ofLength(1).filter(c -> !c.isBlank());
        return Combinators.combine(soloEspacios(), noEspacio, Arbitraries.strings().all().ofMaxLength(50)).as((antes, medio, despues) -> antes + medio + despues);
    }

    @Provide
    Arbitrary<String> nombreSeguro() {
        return Arbitraries.strings().withCharRange('a', 'z').withCharRange('A', 'Z').withCharRange('0', '9').withChars('.', '_', '-').ofMinLength(1).ofMaxLength(MAX_NOMBRE_ARCHIVO)
                .filter(s -> !s.matches("(?i)CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]"));
    }

    private static String unir(java.util.List<Character> caracteres) {
        StringBuilder sb = new StringBuilder();
        caracteres.forEach(sb::append);
        return sb.toString();
    }
}
