package com.educaflow.propiedades;

import com.educaflow.base.util.TokenUtil;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.GenerationMode;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tag;
import net.jqwik.api.constraints.IntRange;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("jqwik")
class TokenUtilPropiedadesTest {

    // Alfabeto Crockford base32, que fija la norma: dígitos y letras salvo I, L, O y U.
    private static final String ALFABETO_CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
    private static final int INTENTOS = 5000;
    // Con 26 caracteres por código, la probabilidad de que falte alguno de los 32 del alfabeto es despreciable.
    private static final int CODIGOS_PARA_CUBRIR_EL_ALFABETO = 2000;

    @Property(tries = INTENTOS, generation = GenerationMode.RANDOMIZED)
    void generateCodigoSeguroVerificacion_siempreEsReconocidoComoCodigoSeguro() {
        String codigo = TokenUtil.generateCodigoSeguroVerificacion();

        assertTrue(TokenUtil.isCodigoSeguroVerificacion(codigo), "No reconocido: " + codigo);
    }

    @Property(tries = INTENTOS, generation = GenerationMode.RANDOMIZED)
    void generateCodigoSeguroVerificacion_soloUsaElAlfabetoCrockford() {
        String codigo = TokenUtil.generateCodigoSeguroVerificacion();

        assertTrue(codigo.chars().allMatch(c -> ALFABETO_CROCKFORD.indexOf(c) >= 0), "Carácter fuera del alfabeto en: " + codigo);
    }

    @Property(tries = INTENTOS, generation = GenerationMode.RANDOMIZED)
    void generateCodigoVerificacionCorto_soloUsaElAlfabetoCrockford_yEsMasCortoQueElSeguro() {
        String corto = TokenUtil.generateCodigoVerificacionCorto();

        assertTrue(corto.chars().allMatch(c -> ALFABETO_CROCKFORD.indexOf(c) >= 0), "Carácter fuera del alfabeto en: " + corto);
        assertFalse(corto.isEmpty());
        assertTrue(corto.length() < TokenUtil.generateCodigoSeguroVerificacion().length());
    }

    @Property(tries = INTENTOS, generation = GenerationMode.RANDOMIZED)
    void generateCodigoVerificacionCorto_noEsUnCodigoSeguro() {
        assertFalse(TokenUtil.isCodigoSeguroVerificacion(TokenUtil.generateCodigoVerificacionCorto()));
    }

    @Property(tries = INTENTOS, generation = GenerationMode.RANDOMIZED)
    void generateCodigoSeguroVerificacion_dosLlamadasDanCodigosDistintos() {
        assertNotEquals(TokenUtil.generateCodigoSeguroVerificacion(), TokenUtil.generateCodigoSeguroVerificacion());
    }

    @Property(tries = 1)
    void generateCodigoSeguroVerificacion_aprovechaTodoElAlfabeto() {
        Set<Character> vistos = new HashSet<>();
        for (int i = 0; i < CODIGOS_PARA_CUBRIR_EL_ALFABETO; i++) {
            TokenUtil.generateCodigoSeguroVerificacion().chars().forEach(c -> vistos.add((char) c));
        }

        assertEquals(ALFABETO_CROCKFORD.length(), vistos.size(), "Caracteres que nunca salen: " + ALFABETO_CROCKFORD.chars().filter(c -> !vistos.contains((char) c)).collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append));
    }

    @Property(tries = INTENTOS, generation = GenerationMode.RANDOMIZED)
    void generateGUID_esUnUuidValido_yDistintoEnCadaLlamada() {
        String guid = TokenUtil.generateGUID();

        assertEquals(guid, UUID.fromString(guid).toString());
        assertNotEquals(guid, TokenUtil.generateGUID());
    }

    @Property
    void isCodigoSeguroVerificacion_conNull_esFalse() {
        assertFalse(TokenUtil.isCodigoSeguroVerificacion(null));
    }

    @Property
    void isCodigoSeguroVerificacion_conCualquierTexto_soloEsTrueSiEsDelAlfabetoYLaLongitudDeUnCodigoReal(@ForAll String texto) {
        boolean esperado = texto.length() == TokenUtil.generateCodigoSeguroVerificacion().length() && texto.chars().allMatch(c -> ALFABETO_CROCKFORD.indexOf(c) >= 0);

        assertEquals(esperado, TokenUtil.isCodigoSeguroVerificacion(texto));
    }

    @Property
    void isCodigoSeguroVerificacion_conUnCaracterProhibidoEnLaPosicion_esFalse(@ForAll @IntRange(min = 0, max = 25) int posicion, @ForAll("caracterProhibido") char prohibido) {
        String codigo = TokenUtil.generateCodigoSeguroVerificacion();
        String estropeado = codigo.substring(0, posicion) + prohibido + codigo.substring(posicion + 1);

        assertFalse(TokenUtil.isCodigoSeguroVerificacion(estropeado), "Debería rechazar: " + estropeado);
    }

    @Provide
    Arbitrary<Character> caracterProhibido() {
        return Arbitraries.of('I', 'L', 'O', 'U', 'a', 'z', '-', ' ', '*');
    }
}
