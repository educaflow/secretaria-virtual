package com.educaflow.propiedades;

import com.educaflow.base.util.IbanUtil;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tag;
import net.jqwik.api.constraints.IntRange;

import java.math.BigInteger;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("jqwik")
class IbanUtilPropiedadesTest {

    // ISO 13616: "ES" como números (E=14, S=28) y "00" de dígitos de control provisionales.
    private static final String PAIS_ES_CON_CONTROL_A_CERO = "142800";
    private static final BigInteger MODULO = BigInteger.valueOf(97);
    private static final int LONGITUD_BBAN_ES = 20;

    @Property
    void isValid_conCualquierTexto_nuncaLanzaExcepcion(@ForAll String texto) {
        IbanUtil.isValid(texto);
    }

    @Property
    void isValid_conNull_esFalse() {
        assertFalse(IbanUtil.isValid(null));
    }

    @Property
    void isValid_conIbanBienFormado_esTrue(@ForAll("bbanEs") String bban) {
        String iban = ibanEs(bban);

        assertTrue(IbanUtil.isValid(iban), "Debería ser válido: " + iban);
    }

    @Property
    void isValid_ignoraMinusculasYEspacios(@ForAll("bbanEs") String bban) {
        String iban = ibanEs(bban);

        assertTrue(IbanUtil.isValid(iban.toLowerCase(Locale.ROOT)));
        assertTrue(IbanUtil.isValid(enGruposDeCuatro(iban)));
        assertTrue(IbanUtil.isValid(" " + enGruposDeCuatro(iban).toLowerCase(Locale.ROOT) + " "));
    }

    @Property
    void isValid_cambiandoUnSoloDigito_esFalse(@ForAll("bbanEs") String bban, @ForAll @IntRange(min = 0, max = 21) int posicion, @ForAll @IntRange(min = 1, max = 9) int desplazamiento) {
        String iban = ibanEs(bban);
        // Se empieza en el índice 2 para no tocar "ES": solo se alteran los dígitos de control y la cuenta.
        int indice = 2 + posicion;
        int digitoOriginal = iban.charAt(indice) - '0';
        char otroDigito = (char) ('0' + (digitoOriginal + desplazamiento) % 10);
        String alterado = iban.substring(0, indice) + otroDigito + iban.substring(indice + 1);

        assertFalse(IbanUtil.isValid(alterado), "El módulo 97 detecta cualquier error de un dígito: " + alterado);
    }

    @Property
    void isValid_conOtroPais_esFalse(@ForAll("bbanEs") String bban, @ForAll("paisQueNoEsEs") String pais) {
        String iban = ibanEs(bban);

        assertFalse(IbanUtil.isValid(pais + iban.substring(2)));
    }

    @Property
    void isValid_conLongitudIncorrecta_esFalse(@ForAll("bbanEs") String bban, @ForAll @IntRange(min = 0, max = 9) int digitoExtra) {
        String iban = ibanEs(bban);

        assertFalse(IbanUtil.isValid(iban + digitoExtra));
        assertFalse(IbanUtil.isValid(iban.substring(0, iban.length() - 1)));
    }

    @Provide
    Arbitrary<String> bbanEs() {
        return Arbitraries.strings().withCharRange('0', '9').ofLength(LONGITUD_BBAN_ES);
    }

    @Provide
    Arbitrary<String> paisQueNoEsEs() {
        return Arbitraries.strings().withCharRange('A', 'Z').ofLength(2).filter(pais -> !pais.equals("ES"));
    }

    private static String ibanEs(String bban) {
        BigInteger resto = new BigInteger(bban + PAIS_ES_CON_CONTROL_A_CERO).mod(MODULO);
        int control = 98 - resto.intValue();
        return "ES" + String.format("%02d", control) + bban;
    }

    private static String enGruposDeCuatro(String iban) {
        return iban.replaceAll("(.{4})", "$1 ").trim();
    }
}
