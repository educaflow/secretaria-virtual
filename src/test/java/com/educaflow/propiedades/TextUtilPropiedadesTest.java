package com.educaflow.propiedades;

import com.educaflow.base.util.TextUtil;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tag;
import net.jqwik.api.constraints.IntRange;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @Property
    void isNullOrBlank_conNull_esTrue() {
        assertTrue(TextUtil.isNullOrBlank(null));
    }

    @Property
    void requireNonBlank_conTextoConContenido_devuelveElMismoTexto(@ForAll("conCaracterNoEspacio") String texto) {
        assertEquals(texto, TextUtil.requireNonBlank(texto, "mensaje"));
    }

    @Property
    void requireNonBlank_conTextoEnBlanco_lanzaIllegalArgumentExceptionConElMensaje(@ForAll("soloEspacios") String texto, @ForAll("conCaracterNoEspacio") String mensaje) {
        IllegalArgumentException excepcion = assertThrows(IllegalArgumentException.class, () -> TextUtil.requireNonBlank(texto, mensaje));

        assertEquals(mensaje, excepcion.getMessage());
    }

    @Property
    void requireNonBlank_conNull_lanzaNullPointerExceptionConElMensaje(@ForAll("conCaracterNoEspacio") String mensaje) {
        NullPointerException excepcion = assertThrows(NullPointerException.class, () -> TextUtil.requireNonBlank(null, mensaje));

        assertEquals(mensaje, excepcion.getMessage());
    }

    @Property
    void sanitizeFileName_conTextoMuyLargo_loTruncaAlMaximo(@ForAll("textoLargoSeguro") String texto) {
        assertEquals(MAX_NOMBRE_ARCHIVO, TextUtil.sanitizeFileName(texto).length());
    }

    @Property
    void sanitizeFileName_conNombreReservadoDeWindows_leAnteponeUnGuionBajo(@ForAll("nombreReservado") String nombre) {
        assertEquals("_" + nombre, TextUtil.sanitizeFileName(nombre));
    }

    @Property
    void isIdentifier_conLetraSeguidaDeLetrasDigitosOGuionesBajos_esTrue(@ForAll("identificador") String texto) {
        assertTrue(TextUtil.isIdentifier(texto), texto);
    }

    @Property
    void isIdentifier_conUnCaracterQueNoEsDeIdentificador_esFalse(@ForAll("identificador") String texto, @ForAll("caracterNoIdentificador") char intruso, @ForAll @IntRange(min = 0, max = 100) int posicion) {
        int indice = Math.min(posicion, texto.length());
        String conIntruso = texto.substring(0, indice) + intruso + texto.substring(indice);

        assertFalse(TextUtil.isIdentifier(conIntruso), conIntruso);
    }

    @Property
    void isIdentifier_siEmpiezaPorDigitoOGuionBajo_esFalse(@ForAll("identificador") String texto, @ForAll("inicioNoIdentificador") char inicio) {
        assertFalse(TextUtil.isIdentifier(inicio + texto), inicio + texto);
    }

    @Property
    void isIdentifier_conNullOVacio_esFalse() {
        assertFalse(TextUtil.isIdentifier(null));
        assertFalse(TextUtil.isIdentifier(""));
    }

    @Property
    void toFirstsLetterToUpperCase_conNullOVacio_devuelveLoMismo() {
        assertNull(TextUtil.toFirstsLetterToUpperCase(null));
        assertEquals("", TextUtil.toFirstsLetterToUpperCase(""));
    }

    @Property
    void toFirstsLetterToUpperCase_ponePrimeraEnMayusculaYDejaElResto(@ForAll("soloLetrasMinusculas") String texto) {
        String resultado = TextUtil.toFirstsLetterToUpperCase(texto);

        assertEquals(Character.toUpperCase(texto.charAt(0)), resultado.charAt(0));
        assertEquals(texto.substring(1), resultado.substring(1));
    }

    @Property
    void humanize_conUnaConstanteEnMayusculas_noDejaGuionesBajosNiQuedaVacio(@ForAll("constante") String texto) {
        String resultado = TextUtil.humanize(texto);

        assertFalse(resultado.isBlank(), texto);
        assertFalse(resultado.contains("_"), resultado);
    }

    @Provide
    Arbitrary<String> textoLargoSeguro() {
        return Arbitraries.strings().withCharRange('a', 'z').ofMinLength(MAX_NOMBRE_ARCHIVO + 1).ofMaxLength(MAX_NOMBRE_ARCHIVO * 2);
    }

    @Provide
    Arbitrary<String> nombreReservado() {
        Arbitrary<String> base = Arbitraries.of("CON", "PRN", "AUX", "NUL", "COM1", "COM5", "COM9", "LPT1", "LPT5", "LPT9");
        return Combinators.combine(base, Arbitraries.of(true, false)).as((nombre, minusculas) -> minusculas ? nombre.toLowerCase(Locale.ROOT) : nombre);
    }

    @Provide
    Arbitrary<String> identificador() {
        Arbitrary<Character> primera = Arbitraries.chars().range('a', 'z').range('A', 'Z');
        Arbitrary<String> resto = Arbitraries.strings().withCharRange('a', 'z').withCharRange('A', 'Z').withCharRange('0', '9').withChars('_').ofMaxLength(20);
        return Combinators.combine(primera, resto).as((letra, demas) -> letra + demas);
    }

    @Provide
    Arbitrary<Character> caracterNoIdentificador() {
        return Arbitraries.of('$', '-', ' ', '.', 'ñ', 'é', '\n', '/');
    }

    @Provide
    Arbitrary<Character> inicioNoIdentificador() {
        return Arbitraries.of('_', '0', '5', '9');
    }

    @Provide
    Arbitrary<String> soloLetrasMinusculas() {
        return Arbitraries.strings().withCharRange('a', 'z').ofMinLength(1).ofMaxLength(20);
    }

    @Provide
    Arbitrary<String> constante() {
        Arbitrary<Character> primera = Arbitraries.chars().range('A', 'Z');
        Arbitrary<String> resto = Arbitraries.strings().withCharRange('A', 'Z').withChars('_').ofMaxLength(20);
        return Combinators.combine(primera, resto).as((letra, demas) -> letra + demas);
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
