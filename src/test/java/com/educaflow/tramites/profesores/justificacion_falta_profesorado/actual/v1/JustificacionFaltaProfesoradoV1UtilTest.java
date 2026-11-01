package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1;

import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1;
import com.educaflow.subsystem.expedientes.db.MotivoFaltaJustificacionFaltaProfesoradoV1;
import com.educaflow.subsystem.expedientes.db.TipoJornadaFaltaJustificacionFaltaProfesoradoV1;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JustificacionFaltaProfesoradoV1UtilTest {

    /* ------------------------------------------------------------------ */
    /* Helpers                                                            */
    /* ------------------------------------------------------------------ */

    private static JustificacionFaltaProfesoradoV1 conTipoJornada(
            TipoJornadaFaltaJustificacionFaltaProfesoradoV1 tipoJornadaFalta) {
        JustificacionFaltaProfesoradoV1 expediente = new JustificacionFaltaProfesoradoV1();
        expediente.setTipoJornadaFalta(tipoJornadaFalta);
        return expediente;
    }

    private static JustificacionFaltaProfesoradoV1 conMotivoYTipoJornada(
            MotivoFaltaJustificacionFaltaProfesoradoV1 motivoFalta,
            TipoJornadaFaltaJustificacionFaltaProfesoradoV1 tipoJornadaFalta) {
        JustificacionFaltaProfesoradoV1 expediente = conTipoJornada(tipoJornadaFalta);
        expediente.setMotivoFalta(motivoFalta);
        return expediente;
    }

    /* ------------------------------------------------------------------ */
    /* necesitaFechaFin                                                   */
    /* ------------------------------------------------------------------ */

    @Test
    void necesitaFechaFin_clasificaCadaTipoDeJornada() {
        assertAll(
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaFechaFin(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UN_DIA_COMPLETO))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaFechaFin(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_COMPLETOS))),
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaFechaFin(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UNAS_HORAS_UN_DIA))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaFechaFin(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_PRIMERO_PARCIAL))));
    }

    @Test
    void necesitaFechaFin_sinTipoDeJornada_devuelveFalse() {
        JustificacionFaltaProfesoradoV1 expediente = conTipoJornada(null);

        assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaFechaFin(expediente));
    }

    /* ------------------------------------------------------------------ */
    /* necesitaHoraInicio                                                 */
    /* ------------------------------------------------------------------ */

    @Test
    void necesitaHoraInicio_clasificaCadaTipoDeJornada() {
        assertAll(
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaHoraInicio(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UN_DIA_COMPLETO))),
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaHoraInicio(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_COMPLETOS))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaHoraInicio(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UNAS_HORAS_UN_DIA))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaHoraInicio(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_PRIMERO_PARCIAL))));
    }

    @Test
    void necesitaHoraInicio_sinTipoDeJornada_devuelveFalse() {
        JustificacionFaltaProfesoradoV1 expediente = conTipoJornada(null);

        assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaHoraInicio(expediente));
    }

    /* ------------------------------------------------------------------ */
    /* necesitaHoraFin                                                    */
    /* ------------------------------------------------------------------ */

    @Test
    void necesitaHoraFin_clasificaCadaTipoDeJornada() {
        assertAll(
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaHoraFin(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UN_DIA_COMPLETO))),
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaHoraFin(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_COMPLETOS))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaHoraFin(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UNAS_HORAS_UN_DIA))),
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaHoraFin(
                        conTipoJornada(TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_PRIMERO_PARCIAL))));
    }

    @Test
    void necesitaHoraFin_sinTipoDeJornada_devuelveFalse() {
        JustificacionFaltaProfesoradoV1 expediente = conTipoJornada(null);

        assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaHoraFin(expediente));
    }

    /* ------------------------------------------------------------------ */
    /* necesitaJustificante                                               */
    /* ------------------------------------------------------------------ */

    @Test
    void necesitaJustificante_enfermedadComun_soloLoNecesitaSiLaFaltaEsDeVariosDias() {
        MotivoFaltaJustificacionFaltaProfesoradoV1 enfermedadComun = MotivoFaltaJustificacionFaltaProfesoradoV1.ENFERMEDAD_COMUN;

        assertAll(
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                        conMotivoYTipoJornada(enfermedadComun, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UN_DIA_COMPLETO))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                        conMotivoYTipoJornada(enfermedadComun, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_COMPLETOS))),
                () -> assertFalse(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                        conMotivoYTipoJornada(enfermedadComun, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UNAS_HORAS_UN_DIA))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                        conMotivoYTipoJornada(enfermedadComun, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_PRIMERO_PARCIAL))));
    }

    @Test
    void necesitaJustificante_otroMotivoDeUnDia_loNecesita() {
        for (MotivoFaltaJustificacionFaltaProfesoradoV1 motivo : MotivoFaltaJustificacionFaltaProfesoradoV1.values()) {
            if (motivo == MotivoFaltaJustificacionFaltaProfesoradoV1.ENFERMEDAD_COMUN) {
                continue;
            }
            assertAll(
                    () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                            conMotivoYTipoJornada(motivo, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UN_DIA_COMPLETO)), motivo.name()),
                    () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                            conMotivoYTipoJornada(motivo, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UNAS_HORAS_UN_DIA)), motivo.name()));
        }
    }

    @Test
    void necesitaJustificante_enfermedadComunDeVariosDias_loNecesitaYCualquierOtroMotivoSiempre() {
        for (MotivoFaltaJustificacionFaltaProfesoradoV1 motivo : MotivoFaltaJustificacionFaltaProfesoradoV1.values()) {
            assertAll(
                    () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                            conMotivoYTipoJornada(motivo, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_COMPLETOS)), motivo.name()),
                    () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                            conMotivoYTipoJornada(motivo, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.VARIOS_DIAS_PRIMERO_PARCIAL)), motivo.name()));
        }
    }

    @Test
    void necesitaJustificante_sinMotivoOSinTipoDeJornada_loNecesita() {
        assertAll(
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                        conMotivoYTipoJornada(null, TipoJornadaFaltaJustificacionFaltaProfesoradoV1.UN_DIA_COMPLETO))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                        conMotivoYTipoJornada(MotivoFaltaJustificacionFaltaProfesoradoV1.ENFERMEDAD_COMUN, null))),
                () -> assertTrue(JustificacionFaltaProfesoradoV1Util.necesitaJustificante(
                        conMotivoYTipoJornada(null, null))));
    }

}
