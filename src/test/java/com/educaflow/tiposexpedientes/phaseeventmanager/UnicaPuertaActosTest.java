package com.educaflow.tiposexpedientes.phaseeventmanager;

import com.educaflow.common.buildtools.files.tipoexpediente.Fase;
import com.educaflow.common.buildtools.files.tipoexpediente.TipoExpedienteInstanceFile;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.tiposexpedientes.support.Bytecode;
import com.educaflow.tiposexpedientes.support.TiposExpediente;
import com.educaflow.tiposexpedientes.support.Violacion;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Regla E6, la «única puerta»: un tipo de expediente se escribe con el vocabulario cerrado de
 * {@code tramites/actos} y solo llega a los subsistemas y a {@code base} a través de él.
 *
 * <p>La lista blanca son {@link #PAQUETES_PERMITIDOS} y {@link #CLASES_PERMITIDAS}, a los que se suma
 * el paquete base del propio tipo; la {@code <Code>Util} admite además {@link #CLASES_PERMITIDAS_EN_UTIL}.
 * Se mira el bytecode y no los {@code import}, así que tampoco pasa un nombre totalmente cualificado.
 * Su motivo y lo que queda fuera a propósito están en {@code tramites/actos/CLAUDE.md}.
 *
 * <p>Además fija la dirección entre las capas de {@code tramites}, que ninguna regla de arquitectura
 * mira porque {@code ..tramites..} es un paquete exento.
 *
 * <p><b>Estos tests se escriben A MANO.</b> Este fichero es la fuente de verdad y se edita
 * directamente.
 */
class UnicaPuertaActosTest {

    private static final String RAIZ_TRAMITES = "com.educaflow.tramites";
    private static final String ACTOS = RAIZ_TRAMITES + ".actos";
    private static final String OPERACIONES = RAIZ_TRAMITES + ".operaciones";
    private static final String SHARED = RAIZ_TRAMITES + ".shared";

    private static final Set<String> PAQUETES_PERMITIDOS = Set.of(
            ACTOS,
            "com.educaflow.subsystem.tramitador.tramitacion",
            "com.educaflow.subsystem.expedientes.db",
            "com.educaflow.subsystem.common.db",
            "java",
            "com.google.inject",
            "org.slf4j");

    private static final Set<String> CLASES_PERMITIDAS = Set.of(
            "com.educaflow.subsystem.expedientes.util.ExpedienteNotasUtil",
            "com.educaflow.subsystem.firmas.service.TareaFirmaNotifier",
            "com.educaflow.subsystem.firmas.db.TareaFirma",
            "com.educaflow.base.infrastructure.pdf.DocumentoPdf",
            "com.axelor.meta.db.MetaFile",
            "com.educaflow.base.infrastructure.validation.messages.BusinessException",
            "com.educaflow.base.util.Convert",
            "com.axelor.i18n.I18n",
            "com.educaflow.base.util.TextUtil",
            "com.educaflow.base.util.DniUtil",
            "com.google.common.base.Preconditions");

    private static final Set<String> CLASES_PERMITIDAS_EN_UTIL = Set.of("com.axelor.db.JpaRepository", "com.axelor.db.Query");

    /** {@link EventContext} tiene que estar abierto porque es del motor, pero sus registros solo los hace {@code RegistroActos}, que añade el resguardo y el aviso. */
    private static final Set<String> METODOS_RESERVADOS_DE_EVENT_CONTEXT = Set.of("createRegistroEntrada", "createRegistroSalida");

    @Test
    @DisplayName("E6: un tipo de expediente solo llega a los subsistemas y a base por tramites/actos")
    void e6_unTipoSoloUsaLoPermitido() {
        List<Violacion> violaciones = new ArrayList<>();

        for (TipoExpedienteInstanceFile tipo : TiposExpediente.all()) {
            String paqueteBase = tipo.getBasePackageName();

            comprobarClase(tipo.getFqcnInitialEventManager(), paqueteBase, Set.of(), tipo.getCode(), violaciones);
            comprobarClase(paqueteBase + "." + tipo.getCode() + "Util", paqueteBase, CLASES_PERMITIDAS_EN_UTIL, tipo.getCode(), violaciones);

            for (Fase fase : tipo.getFases()) {
                comprobarClase(fase.getFqcnPhaseEventManager(), paqueteBase, Set.of(), TiposExpediente.nombre(fase), violaciones);
            }
        }

        Violacion.assertNone("[E6] El InitialEventManagerImpl, los PhaseEventManagerImpl y la <Code>Util solo pueden usar la lista blanca"
                + " de tramites/actos/CLAUDE.md: si necesitas algo más, falta un acto.", violaciones);
    }

    @Test
    @DisplayName("E6: las capas de tramites solo dependen hacia abajo: tipo, actos, operaciones")
    void e6_lasCapasSoloDependenHaciaAbajo() {
        List<Violacion> violaciones = new ArrayList<>();

        for (JavaClass clase : Bytecode.all()) {
            for (String destino : destinosDentroDeTramites(clase)) {
                if (violaLaDireccion(clase.getPackageName(), paqueteDe(destino))) {
                    violaciones.add(new Violacion(clase.getPackageName(), clase.getName(), "depende de " + destino));
                }
            }
        }

        Violacion.assertNone("[E6] tramites.operaciones no depende de tramites.actos ni de un tipo; tramites.actos no depende de un tipo;"
                + " tramites.shared no depende de tramites.actos ni de tramites.operaciones.", violaciones);
    }

    private static void comprobarClase(String fqcn, String paqueteBase, Set<String> clasesExtra, String nombreTipo, List<Violacion> violaciones) {
        Optional<JavaClass> clase = Bytecode.clase(fqcn);
        if (clase.isEmpty()) {
            return;
        }

        for (JavaClass declarada : conSusAnidadas(clase.get())) {
            for (Dependency dependencia : declarada.getDirectDependenciesFromSelf()) {
                JavaClass destino = dependencia.getTargetClass().getBaseComponentType();
                if (destino.isPrimitive() || estaPermitida(destino.getName(), paqueteBase, clasesExtra)) {
                    continue;
                }
                violaciones.add(new Violacion(nombreTipo, declarada.getName(), mensajeDe(destino.getName())));
            }
            for (JavaMethodCall llamada : declarada.getMethodCallsFromSelf()) {
                if (llamada.getTargetOwner().isAssignableTo(EventContext.class) && METODOS_RESERVADOS_DE_EVENT_CONTEXT.contains(llamada.getName())) {
                    violaciones.add(new Violacion(nombreTipo, declarada.getName(), "llama a EventContext." + llamada.getName() + ": usa RegistroActos de tramites/actos"));
                }
            }
        }
    }

    /** Las clases que el compilador saca de la clase: lambdas no, porque quedan en ella, pero sí los {@code switch} y las anónimas. */
    private static List<JavaClass> conSusAnidadas(JavaClass clase) {
        return Bytecode.all().stream().filter(c -> c.equals(clase) || c.getName().startsWith(clase.getName() + "$")).toList();
    }

    private static boolean estaPermitida(String fqcn, String paqueteBase, Set<String> clasesExtra) {
        if (estaBajo(fqcn, paqueteBase) || CLASES_PERMITIDAS.contains(fqcn) || clasesExtra.contains(fqcn)) {
            return true;
        }

        return PAQUETES_PERMITIDOS.stream().anyMatch(paquete -> estaBajo(fqcn, paquete));
    }

    private static String mensajeDe(String destino) {
        if (estaBajo(destino, OPERACIONES)) {
            return "usa " + destino + ": las operaciones solo las llaman los actos";
        }

        return "usa " + destino + ": usa un acto de tramites/actos o, si no existe, créalo";
    }

    private static Set<String> destinosDentroDeTramites(JavaClass clase) {
        Set<String> destinos = new TreeSet<>();
        for (Dependency dependencia : clase.getDirectDependenciesFromSelf()) {
            String destino = dependencia.getTargetClass().getBaseComponentType().getName();
            if (estaBajo(destino, RAIZ_TRAMITES)) {
                destinos.add(destino);
            }
        }

        return destinos;
    }

    private static boolean violaLaDireccion(String paqueteOrigen, String paqueteDestino) {
        if (estaBajo(paqueteOrigen, OPERACIONES)) {
            return estaBajo(paqueteDestino, OPERACIONES) == false && estaBajo(paqueteDestino, SHARED) == false;
        }
        if (estaBajo(paqueteOrigen, ACTOS)) {
            return estaBajo(paqueteDestino, ACTOS) == false && estaBajo(paqueteDestino, OPERACIONES) == false && estaBajo(paqueteDestino, SHARED) == false;
        }
        if (estaBajo(paqueteOrigen, SHARED)) {
            return estaBajo(paqueteDestino, ACTOS) || estaBajo(paqueteDestino, OPERACIONES);
        }

        return false;
    }

    private static boolean estaBajo(String nombre, String paquete) {
        return nombre.equals(paquete) || nombre.startsWith(paquete + ".");
    }

    private static String paqueteDe(String fqcn) {
        return fqcn.substring(0, fqcn.lastIndexOf('.'));
    }
}
