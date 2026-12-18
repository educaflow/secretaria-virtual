package com.educaflow.propiedades;

import com.educaflow.base.util.MensajeSmsUtil;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tag;
import net.jqwik.api.constraints.IntRange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("jqwik")
class MensajeSmsUtilPropiedadesTest {

    // Los límites los fija el estándar 3GPP TS 23.038: 160 unidades en GSM-7 y 70 caracteres en UCS-2.
    private static final int MAXIMO_GSM7 = 160;
    private static final int MAXIMO_UCS2 = 70;

    // Caracteres de la tabla de extensión del GSM-7: cada uno ocupa dos unidades.
    private static final char CARACTER_EXTENDIDO = '€';
    // Ideograma que no está en el alfabeto GSM-7: obliga a codificar en UCS-2.
    private static final char CARACTER_UCS2 = '漢';

    @Property
    void cabeEnUnSms_textoGsm7Basico_cabeSiTieneComoMuchoElMaximoDeUnidades(@ForAll("textoBasico") String mensaje) {
        assertEquals(mensaje.length() <= MAXIMO_GSM7, MensajeSmsUtil.cabeEnUnSms(mensaje), "Longitud " + mensaje.length());
    }

    @Property
    void cabeEnUnSms_loExtendidoCuentaDoble(@ForAll @IntRange(min = 1, max = 200) int cantidad) {
        String mensaje = String.valueOf(CARACTER_EXTENDIDO).repeat(cantidad);

        assertEquals(cantidad * 2 <= MAXIMO_GSM7, MensajeSmsUtil.cabeEnUnSms(mensaje), "Cantidad de €: " + cantidad);
    }

    @Property
    void cabeEnUnSms_unSoloCaracterUcs2_bajaElLimiteAlDeUcs2(@ForAll("textoBasico") String basico, @ForAll @IntRange(min = 0, max = 200) int posicion) {
        int indice = Math.min(posicion, basico.length());
        String mensaje = basico.substring(0, indice) + CARACTER_UCS2 + basico.substring(indice);

        assertEquals(mensaje.length() <= MAXIMO_UCS2, MensajeSmsUtil.cabeEnUnSms(mensaje), "Longitud " + mensaje.length());
    }

    @Property
    void cabeEnUnSms_laArrobaEsUnCaracterGsm7NormalDeUnaUnidad(@ForAll @IntRange(min = 1, max = 200) int cantidad) {
        String mensaje = "@".repeat(cantidad);

        assertEquals(cantidad <= MAXIMO_GSM7, MensajeSmsUtil.cabeEnUnSms(mensaje), "Cantidad de @: " + cantidad);
    }

    @Property
    void cabeEnUnSms_elSaltoDePaginaEsUnCaracterExtendidoDeDosUnidades(@ForAll @IntRange(min = 1, max = 100) int cantidad) {
        // Se antepone una letra porque un mensaje solo de saltos de página sería en blanco.
        String mensaje = "a" + "\f".repeat(cantidad);

        assertEquals(1 + cantidad * 2 <= MAXIMO_GSM7, MensajeSmsUtil.cabeEnUnSms(mensaje), "Cantidad de saltos de página: " + cantidad);
    }

    @Property
    void cabeEnUnSms_soloUcs2_cabeSiTieneComoMuchoElMaximoDeCaracteres(@ForAll @IntRange(min = 1, max = 120) int cantidad) {
        String mensaje = String.valueOf(CARACTER_UCS2).repeat(cantidad);

        assertEquals(cantidad <= MAXIMO_UCS2, MensajeSmsUtil.cabeEnUnSms(mensaje), "Cantidad de caracteres UCS-2: " + cantidad);
    }

    @Property
    void cabeEnUnSms_quitarCaracteres_nuncaHaceQueDejeDeCaber(@ForAll("textoBasico") String mensaje, @ForAll @IntRange(min = 1, max = 50) int aQuitar) {
        Boolean cabiaAntes = MensajeSmsUtil.cabeEnUnSms(mensaje);
        String recortado = mensaje.substring(0, Math.max(1, mensaje.length() - aQuitar));

        assertTrue(!cabiaAntes || MensajeSmsUtil.cabeEnUnSms(recortado), "Si " + mensaje.length() + " cabe, " + recortado.length() + " también");
    }

    @Property
    void cabeEnUnSms_conMensajeEnBlanco_lanzaIllegalArgumentException(@ForAll("soloBlancos") String mensaje) {
        assertThrows(IllegalArgumentException.class, () -> MensajeSmsUtil.cabeEnUnSms(mensaje));
    }

    @Property
    void cabeEnUnSms_conNull_lanzaNullPointerException() {
        assertThrows(NullPointerException.class, () -> MensajeSmsUtil.cabeEnUnSms(null));
    }

    @Property
    void cabeEnUnSms_conCualquierTextoNoBlanco_nuncaLanzaExcepcion(@ForAll String mensaje) {
        if (!mensaje.isBlank()) {
            MensajeSmsUtil.cabeEnUnSms(mensaje);
        }
    }

    @Provide
    Arbitrary<String> textoBasico() {
        return Arbitraries.strings().withCharRange('a', 'z').withCharRange('A', 'Z').withCharRange('0', '9').ofMinLength(1).ofMaxLength(MAXIMO_GSM7 + 40);
    }

    @Provide
    Arbitrary<String> soloBlancos() {
        return Arbitraries.of(' ', '\t', '\n').list().ofMinSize(1).ofMaxSize(10).map(caracteres -> caracteres.stream().map(String::valueOf).reduce("", String::concat));
    }
}
