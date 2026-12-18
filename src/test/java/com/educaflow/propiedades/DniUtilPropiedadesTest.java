package com.educaflow.propiedades;

import com.educaflow.base.util.DniUtil;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tag;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("jqwik")
class DniUtilPropiedadesTest {

    // La tabla de letras del NIF la fija la norma (módulo 23), no el código.
    private static final String LETRAS_NIF = "TRWAGMYFPDXBNJZSQVHLCKE";

    // Dígitos y letras (A..J) que puede llevar de control un CIF.
    private static final String DIGITOS = "0123456789";
    private static final String LETRAS_CONTROL_CIF = "ABCDEFGHIJ";

    // NIF de prueba que la AEAT admite pero que no pertenecen a nadie (el test no puede generarlos como válidos).
    private static final Set<String> NIFS_DE_PRUEBA = Set.of("00000001R", "00000000T", "99999999R", "X0000000T");

    @Property
    void isValid_conCualquierTexto_nuncaLanzaExcepcion(@ForAll String texto) {
        DniUtil.isValid(texto);
    }

    @Property
    void clean_conCualquierTexto_nuncaLanzaExcepcion(@ForAll String texto) {
        DniUtil.clean(texto);
    }

    @Property
    void isValid_dniConLetraCorrecta_esTrue(@ForAll("dniValido") String dni) {
        assertTrue(DniUtil.isValid(dni), "Debería ser válido: " + dni);
    }

    @Property
    void isValid_dniConLetraIncorrecta_esFalse(@ForAll("dniValido") String dni, @ForAll("letraNif") char otraLetra) {
        char letraCorrecta = dni.charAt(8);
        String conOtraLetra = dni.substring(0, 8) + otraLetra;

        assertEquals(letraCorrecta == otraLetra, DniUtil.isValid(conOtraLetra), "Letra correcta " + letraCorrecta + " en " + dni + ", probada con " + conOtraLetra);
    }

    @Property
    void isValid_nieConLetraCorrecta_esTrue(@ForAll("nieValido") String nie) {
        assertTrue(DniUtil.isValid(nie), "Debería ser válido: " + nie);
    }

    @Property
    void isValid_conLongitudDistintaDeNueve_esFalse(@ForAll("dniValido") String dni, @ForAll("letraNif") char sobrante) {
        assertFalse(DniUtil.isValid(dni + sobrante));
        assertFalse(DniUtil.isValid(dni.substring(1)));
    }

    @Property
    void clean_conCeroDelanteDeUnDni_devuelveElDniValido(@ForAll("dniValido") String dni) {
        String limpio = DniUtil.clean("0" + dni);

        assertEquals(dni, limpio);
        assertTrue(DniUtil.isValid(limpio));
    }

    @Property
    void clean_conCeroDespuesDeLaLetraDeUnNie_devuelveElNieValido(@ForAll("nieValido") String nie) {
        String conCeroInterno = nie.charAt(0) + "0" + nie.substring(1);

        assertEquals(nie, DniUtil.clean(conCeroInterno));
    }

    @Property
    void clean_conMinusculasYEspacios_devuelveElMismoDniEnMayusculas(@ForAll("dniValido") String dni, @ForAll("espacios") String antes, @ForAll("espacios") String despues) {
        String sucio = antes + dni.toLowerCase(Locale.ROOT) + despues;

        assertEquals(dni, DniUtil.clean(sucio));
    }

    @Property
    void clean_aplicadoDosVeces_daLoMismoQueUna(@ForAll("candidatoADni") String texto) {
        String unaVez = DniUtil.clean(texto);

        assertEquals(unaVez, DniUtil.clean(unaVez));
    }

    @Property
    void enmascarar_conNull_devuelveNull() {
        assertNull(DniUtil.enmascarar(null));
    }

    @Property
    void enmascarar_conserva_laLongitud(@ForAll String texto) {
        assertEquals(texto.length(), DniUtil.enmascarar(texto).length());
    }

    @Property
    void enmascarar_dejaVisiblesComoMucho_tresCaracteres_yNingunoDeEllosRaro(@ForAll String texto) {
        String enmascarado = DniUtil.enmascarar(texto);

        int visibles = 0;
        for (int i = 0; i < texto.length(); i++) {
            char original = texto.charAt(i);
            char resultado = enmascarado.charAt(i);
            if (resultado != '*') {
                visibles++;
                assertEquals(original, resultado, "Un carácter enmascarado debe ser '*' o el original");
                assertTrue(Character.isLetterOrDigit(resultado), "Solo pueden quedar visibles letras o dígitos, no: " + (int) resultado);
            }
        }
        assertTrue(visibles <= 3, "Visibles de más (" + visibles + ") en: " + enmascarado);
    }

    @Property
    void enmascarar_conTresCaracteresOMenos_loEnmascaraEntero(@ForAll("textoCorto") String texto) {
        assertEquals("*".repeat(texto.length()), DniUtil.enmascarar(texto));
    }

    @Property
    void enmascarar_nuncaDejaSaltosDeLineaNiCaracteresDeControl(@ForAll String texto) {
        String enmascarado = DniUtil.enmascarar(texto);

        assertTrue(enmascarado.chars().noneMatch(Character::isISOControl), "Caracter de control en el resultado");
    }

    @Property
    void isValid_conNull_esFalse() {
        assertFalse(DniUtil.isValid(null));
    }

    @Property
    void isValid_cifConDigitoDeControl_tieneExactamenteUnDigitoValido(@ForAll("inicioCifConDigito") String inicio) {
        long validos = DIGITOS.chars().filter(digito -> DniUtil.isValid(inicio + (char) digito)).count();

        assertEquals(1, validos, "Debe haber un único dígito de control válido para " + inicio);
    }

    @Property
    void isValid_cifConLetraDeControl_tieneExactamenteUnaLetraValida(@ForAll("inicioCifConLetra") String inicio) {
        long validas = LETRAS_CONTROL_CIF.chars().filter(letra -> DniUtil.isValid(inicio + (char) letra)).count();

        assertEquals(1, validas, "Debe haber una única letra de control válida para " + inicio);
    }

    @Property
    void isValid_nifEspecialKLM_soloEsValidoSiLosDosPrimerosDigitosEstanEntreUnoYCincuentaYSeis(@ForAll("inicioNifEspecial") String inicio) {
        // El rango 01..56 lo fija la norma de la AEAT para los NIF K, L y M.
        int dosPrimeros = Integer.parseInt(inicio.substring(1, 3));
        long validas = LETRAS_NIF.chars().filter(letra -> DniUtil.isValid(inicio + (char) letra)).count();

        assertEquals(dosPrimeros >= 1 && dosPrimeros <= 56 ? 1 : 0, validas, "NIF especial " + inicio);
    }

    @Property
    void isValid_nieConLetraIncorrecta_esFalse(@ForAll("nieValido") String nie, @ForAll("letraNif") char otraLetra) {
        char letraCorrecta = nie.charAt(8);
        String conOtraLetra = nie.substring(0, 8) + otraLetra;

        assertEquals(letraCorrecta == otraLetra, DniUtil.isValid(conOtraLetra), "Letra correcta " + letraCorrecta + " en " + nie + ", probada con " + conOtraLetra);
    }

    // CIF reales calculados a mano con el algoritmo oficial (suma de pares + dígitos de los impares duplicados, control = 10 - suma % 10, y 10 es 0 o J).
    @Example
    void isValid_cifsConocidos_sonTrue() {
        for (String cif : List.of("A58818501", "Q2826000H", "A00000000", "N0000000J")) {
            assertTrue(DniUtil.isValid(cif), cif);
        }
    }

    @Example
    void isValid_cifsConocidosConElControlCambiado_sonFalse() {
        for (String cif : List.of("A58818502", "A58818500", "Q2826000G", "Q2826000J", "A00000001", "N0000000A")) {
            assertFalse(DniUtil.isValid(cif), cif);
        }
    }

    @Example
    void isValid_nifsDePruebaDeLaAeat_sonFalse() {
        for (String nifDePrueba : NIFS_DE_PRUEBA) {
            assertFalse(DniUtil.isValid(nifDePrueba), nifDePrueba);
        }
    }

    @Property
    void isValid_conNueveCaracteresQueNoSonUnDocumento_esFalse(@ForAll("nueveCaracteresSinForma") String texto) {
        assertFalse(DniUtil.isValid(texto));
    }

    @Property
    void clean_conCeroDelanteDeUnNie_devuelveElNieValido(@ForAll("nieValido") String nie) {
        assertEquals(nie, DniUtil.clean("0" + nie));
    }

    @Property
    void enmascarar_dejaVisiblesSoloLosTresUltimosCaracteresAlfanumericos(@ForAll String texto) {
        // Los tres últimos caracteres (los que dice la documentación de enmascarar) y solo si el texto es más largo que eso.
        String esperado = IntStream.range(0, texto.length()).mapToObj(i -> esVisible(texto, i) ? String.valueOf(texto.charAt(i)) : "*").collect(Collectors.joining());

        assertEquals(esperado, DniUtil.enmascarar(texto));
    }

    private static boolean esVisible(String texto, int posicion) {
        return texto.length() > 3 && posicion >= texto.length() - 3 && Character.isLetterOrDigit(texto.charAt(posicion));
    }

    @Provide
    Arbitrary<String> inicioCifConDigito() {
        return Combinators.combine(Arbitraries.of('A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'J', 'U', 'V'), sieteDigitos()).as((letra, digitos) -> letra + digitos);
    }

    @Provide
    Arbitrary<String> inicioCifConLetra() {
        return Combinators.combine(Arbitraries.of('A', 'B', 'C', 'D', 'E', 'F', 'G', 'P', 'Q', 'S', 'N', 'W', 'R'), sieteDigitos()).as((letra, digitos) -> letra + digitos);
    }

    @Provide
    Arbitrary<String> inicioNifEspecial() {
        return Combinators.combine(Arbitraries.of('K', 'L', 'M'), Arbitraries.integers().between(0, 99), Arbitraries.strings().withCharRange('0', '9').ofLength(5)).as((letra, dosPrimeros, resto) -> letra + String.format("%02d", dosPrimeros) + resto);
    }

    @Provide
    Arbitrary<String> nueveCaracteresSinForma() {
        return Arbitraries.strings().withCharRange('a', 'z').withChars('-', ' ', '.').ofLength(9);
    }

    private static Arbitrary<String> sieteDigitos() {
        return Arbitraries.strings().withCharRange('0', '9').ofLength(7);
    }

    @Provide
    Arbitrary<String> dniValido() {
        return Arbitraries.integers().between(0, 99_999_999).map(numero -> String.format("%08d", numero) + LETRAS_NIF.charAt(numero % 23)).filter(dni -> !NIFS_DE_PRUEBA.contains(dni));
    }

    @Provide
    Arbitrary<String> nieValido() {
        Arbitrary<Integer> prefijo = Arbitraries.integers().between(0, 2);
        Arbitrary<Integer> resto = Arbitraries.integers().between(0, 9_999_999);
        return Combinators.combine(prefijo, resto).as((p, r) -> "XYZ".charAt(p) + String.format("%07d", r) + LETRAS_NIF.charAt((p * 10_000_000 + r) % 23)).filter(nie -> !NIFS_DE_PRUEBA.contains(nie));
    }

    @Provide
    Arbitrary<Character> letraNif() {
        return Arbitraries.of(LETRAS_NIF.chars().mapToObj(c -> (char) c).toList());
    }

    @Provide
    Arbitrary<String> espacios() {
        return Arbitraries.of(' ', '\t').list().ofMaxSize(3).map(caracteres -> caracteres.stream().map(String::valueOf).reduce("", String::concat));
    }

    @Provide
    Arbitrary<String> textoCorto() {
        return Arbitraries.strings().all().ofMaxLength(3);
    }

    // Cadenas con la forma de un documento (letras y dígitos, con ceros) para que clean() pase por sus tres casos.
    @Provide
    Arbitrary<String> candidatoADni() {
        return Arbitraries.strings().withCharRange('0', '9').withCharRange('A', 'Z').withCharRange('a', 'z').withChars(' ').ofMinLength(0).ofMaxLength(12);
    }
}
