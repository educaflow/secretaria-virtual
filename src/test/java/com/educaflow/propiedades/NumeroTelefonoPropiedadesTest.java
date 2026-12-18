package com.educaflow.propiedades;

import com.educaflow.base.util.NumeroTelefono;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Assume;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("jqwik")
class NumeroTelefonoPropiedadesTest {

    // Prefijo internacional de España (E.164).
    private static final String PREFIJO_ESPANA_E164 = "+34";

    @Property
    void constructor_conCualquierTexto_nuncaLanzaExcepcion(@ForAll String texto) {
        NumeroTelefono telefono = new NumeroTelefono(texto);

        telefono.esValidoDeEspana();
        telefono.esMovilDeEspana();
    }

    @Property
    void esMovilDeEspana_implicaEsValidoDeEspana(@ForAll String texto) {
        NumeroTelefono telefono = new NumeroTelefono(texto);

        assertTrue(!telefono.esMovilDeEspana() || telefono.esValidoDeEspana());
    }

    @Property
    void enFormatoE164_conCualquierTexto_soloLanzaExcepcionSiNoEsMovilDeEspana(@ForAll String texto) {
        NumeroTelefono telefono = new NumeroTelefono(texto);

        if (telefono.esMovilDeEspana()) {
            telefono.enFormatoE164();
        } else {
            assertThrows(IllegalStateException.class, telefono::enFormatoE164);
        }
    }

    @Property
    void esMovilDeEspana_nueveDigitosQueEmpiezanPorSeis_esTrue(@ForAll("movilNacional") String digitos, @ForAll("prefijoYSeparadores") String prefijo) {
        assertTrue(new NumeroTelefono(prefijo + digitos).esMovilDeEspana(), "Debería ser móvil: " + prefijo + digitos);
    }

    @Property
    void enFormatoE164_seaCualSeaLaFormaDeEscribirlo_normalizaAMasTreintaYCuatro(@ForAll("movilNacional") String digitos, @ForAll("prefijoYSeparadores") String prefijo) {
        String e164 = new NumeroTelefono(prefijo + digitos).enFormatoE164();

        assertEquals(PREFIJO_ESPANA_E164 + digitos, e164);
    }

    @Property
    void enFormatoE164_aplicadoSobreSuPropioResultado_daLoMismo(@ForAll("movilNacional") String digitos) {
        String e164 = new NumeroTelefono(digitos).enFormatoE164();

        assertEquals(e164, new NumeroTelefono(e164).enFormatoE164());
    }

    @Property
    void esMovilDeEspana_conPrefijoDeOtroPais_esFalse(@ForAll("movilNacional") String digitos, @ForAll("prefijoDeOtroPais") String prefijo) {
        assertFalse(new NumeroTelefono(prefijo + digitos).esValidoDeEspana(), "No debería ser de España: " + prefijo + digitos);
    }

    @Property
    void fijoDeEspana_esValidoPeroNoEsMovil_yNoTieneFormatoE164(@ForAll("fijoNacional") String digitos) {
        NumeroTelefono telefono = new NumeroTelefono(digitos);
        Assume.that(telefono.esValidoDeEspana());

        assertFalse(telefono.esMovilDeEspana(), "Un fijo no es móvil: " + digitos);
        assertThrows(IllegalStateException.class, telefono::enFormatoE164);
    }

    @Property
    void esValidoDeEspana_conLongitudIncorrecta_esFalse(@ForAll("digitosDeLongitudIncorrecta") String digitos) {
        assertFalse(new NumeroTelefono(digitos).esValidoDeEspana(), "No debería ser válido: " + digitos);
    }

    @Property
    void esValidoDeEspana_conNullOBlancos_esFalse(@ForAll("soloBlancos") String blancos) {
        assertFalse(new NumeroTelefono(blancos).esValidoDeEspana());
        assertFalse(new NumeroTelefono(null).esValidoDeEspana());
    }

    // Móviles de España: los nueve dígitos empiezan por 6 (rango 6XX XXX XXX).
    @Provide
    Arbitrary<String> movilNacional() {
        return Arbitraries.strings().withCharRange('0', '9').ofLength(8).map(resto -> "6" + resto);
    }

    // Fijos de España: los prefijos provinciales de Madrid (91), Barcelona (93) y Valencia (96) y siete dígitos.
    // No vale cualquier 9XX: algún rango que empieza por 9 (p. ej. 973 9XX XXX) es de móvil.
    @Provide
    Arbitrary<String> fijoNacional() {
        return Combinators.combine(Arbitraries.of("91", "93", "96"), Arbitraries.strings().withCharRange('0', '9').ofLength(7)).as((prefijo, resto) -> prefijo + resto);
    }

    // Un 6 seguido de menos de ocho o más de ocho dígitos: no tiene los nueve que lleva un número español.
    @Provide
    Arbitrary<String> digitosDeLongitudIncorrecta() {
        Arbitrary<Integer> cantidadDeDigitos = Arbitraries.integers().between(1, 20).filter(cantidad -> cantidad != 8);
        return cantidadDeDigitos.flatMap(cantidad -> Arbitraries.strings().withCharRange('0', '9').ofLength(cantidad)).map(resto -> "6" + resto);
    }

    @Provide
    Arbitrary<String> prefijoYSeparadores() {
        return Arbitraries.of("", PREFIJO_ESPANA_E164, "0034", PREFIJO_ESPANA_E164 + " ", " ", "+34-");
    }

    // Prefijos de otros países que, junto a nueve dígitos que empiezan por 6, no forman un número de España.
    @Provide
    Arbitrary<String> prefijoDeOtroPais() {
        return Arbitraries.of("+33", "+44", "+49", "+351", "+1");
    }

    @Provide
    Arbitrary<String> soloBlancos() {
        return Arbitraries.of(' ', '\t', '\n').list().ofMaxSize(10).map(caracteres -> caracteres.stream().map(String::valueOf).reduce("", String::concat));
    }
}
