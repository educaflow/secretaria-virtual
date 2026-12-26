// =====================================================================
// GENERADO por /developer-create-arch-tests desde agent_docs/architecture-rules.md
// NO EDITAR A MANO. Para cambiar un test, edita architecture-rules.md y
// vuelve a ejecutar /developer-create-arch-tests.
// =====================================================================
package com.educaflow.architecture.estructurainterna;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaMember;
import com.tngtech.archunit.core.domain.ReferencedClassObject;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import kotlin.Metadata;
import kotlin.jvm.JvmClassMappingKt;
import kotlin.reflect.KFunction;
import kotlin.reflect.KVisibility;
import kotlin.reflect.jvm.ReflectJvmMapping;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackages;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.library.freeze.FreezingArchRule;

@AnalyzeClasses(
    packages = "com.educaflow",
    importOptions = {ImportOption.DoNotIncludeTests.class, ImportOption.DoNotIncludeJars.class})
class EstructuraInternaTest {

    private static final String[] PAQUETES_EXENTOS = {
        "..expedientes..", "..tramites.."
    };

    // [C9] Verificación:
    //   - Sujeto: clases de `..controller..`, excluidos los paquetes exentos.
    //   - Condición: ninguna depende de clases de `..db.repo..`.
    //   - Mensaje: «el controlador delega el acceso a datos en el servicio, nunca usa el repositorio directamente».
    // frozen: incumplimiento conocido (ver "Cumplimiento" en architecture-rules.md)
    @ArchTest
    static final ArchRule c9_controladorNoAccedeARepositorio =
        FreezingArchRule.freeze(
            noClasses()
                .that().resideInAPackage("..controller..")
                    .and().resideOutsideOfPackages(PAQUETES_EXENTOS)
                .should().dependOnClassesThat().resideInAPackage("..db.repo..")
                .because("el controlador delega el acceso a datos en el servicio, nunca usa el repositorio directamente"));

    // [C10] Verificación:
    //   - Sujeto: clases de `..controller..`, excluidos los paquetes exentos.
    //   - Condición: ninguna depende de la clase `com.axelor.db.JpaRepository`.
    //   - Mensaje: «cargar entidades es del servicio; el controlador no usa JpaRepository».
    // frozen: incumplimiento conocido (ver "Cumplimiento" en architecture-rules.md)
    @ArchTest
    static final ArchRule c10_controladorNoUsaJpaRepository =
        FreezingArchRule.freeze(
            noClasses()
                .that().resideInAPackage("..controller..")
                    .and().resideOutsideOfPackages(PAQUETES_EXENTOS)
                .should().dependOnClassesThat()
                    .haveFullyQualifiedName("com.axelor.db.JpaRepository")
                .because("cargar entidades es del servicio; el controlador no usa JpaRepository"));

    // [C11] Verificación:
    //   - Sujeto: clases de `..db.repo..`, excluidos los paquetes exentos.
    //   - Condición: ninguna depende de clases de `..service..` ni `..controller..`.
    //   - Mensaje: «el repositorio es capa de datos: no conoce servicios ni controladores».
    @ArchTest
    static final ArchRule c11_repositorioNoDependeDeServicioNiControlador =
        noClasses()
            .that().resideInAPackage("..db.repo..")
                .and().resideOutsideOfPackages(PAQUETES_EXENTOS)
            .should().dependOnClassesThat()
                .resideInAnyPackage("..service..", "..controller..")
            .because("el repositorio es capa de datos: no conoce servicios ni controladores");

    // [C12] Verificación:
    //   - Sujeto: clases de `..service..`, excluidos los paquetes exentos.
    //   - Condición: ninguna depende de clases de `..controller..`.
    //   - Mensaje: «la dependencia es Controller→Service, nunca Service→Controller».
    @ArchTest
    static final ArchRule c12_servicioNoDependeDeControlador =
        noClasses()
            .that().resideInAPackage("..service..")
                .and().resideOutsideOfPackages(PAQUETES_EXENTOS)
            .should().dependOnClassesThat().resideInAPackage("..controller..")
            .because("la dependencia es Controller→Service, nunca Service→Controller");

    // [C13] Verificación:
    //   - Sujeto: clases de `..db..`, excluidas las de `..db.repo..` y los paquetes exentos.
    //   - Condición: ninguna depende de clases de `..service..` ni `..controller..`.
    //   - Mensaje: «las entidades de dominio son POJOs; la lógica de negocio vive en el servicio».
    @ArchTest
    static final ArchRule c13_entidadesDominioSonPojos =
        noClasses()
            .that().resideInAPackage("..db..")
                .and().resideOutsideOfPackages("..db.repo..")
                .and().resideOutsideOfPackages(PAQUETES_EXENTOS)
            .should().dependOnClassesThat()
                .resideInAnyPackage("..service..", "..controller..")
            .because("las entidades de dominio son POJOs; la lógica de negocio vive en el servicio");

    // [C14] Verificación:
    //   - Sujeto: clases de `..controller..` y `..service.impl..`, excluidos los paquetes exentos. `base/util` queda deliberadamente **fuera** del sujeto: allí algún `Beans.get` de infraestructura puede ser legítimo.
    //   - Condición: ninguna depende de la clase `com.axelor.inject.Beans`.
    //   - Mensaje: «Beans.get es service-locator; se usa inyección / ModelServiceFactory».
    // frozen: incumplimiento conocido (ver "Cumplimiento" en architecture-rules.md)
    @ArchTest
    static final ArchRule c14_noBeansGetEnControladorNiServiceImpl =
        FreezingArchRule.freeze(
            noClasses()
                .that().resideInAnyPackage("..controller..", "..service.impl..")
                    .and().resideOutsideOfPackages(PAQUETES_EXENTOS)
                .should().dependOnClassesThat()
                    .haveFullyQualifiedName("com.axelor.inject.Beans")
                .because("Beans.get es service-locator; se usa inyección / ModelServiceFactory"));

    // [C23] Verificación:
    //   - Sujeto: métodos **declarados** (no heredados) en interfaces asignables a `com.axelor.db.modelservice.ModelService`, excluidos los paquetes exentos y excluidos los propios métodos de infraestructura del contrato: los que empiezan por `validate` o por `allowProperties`.
    //   - Condición: para cada método `m` del sujeto existe en la misma interfaz un método llamado `validate` + el nombre de `m` con la inicial en mayúscula, con **la misma lista de tipos de parámetros en el mismo orden** y con tipo de retorno `java.util.Optional`.
    //   - Vacuidad: una interfaz sin acciones propias cumple la regla (no debe fallar por sujeto vacío).
    //   - Nota: el argumento genérico de `Optional<BusinessMessages>` se borra en bytecode, así que la condición de retorno solo puede comprobar `Optional`. Es suficiente: ningún otro método del contrato devuelve `Optional`.
    //   - Mensaje: «cada acción propia de un *Service declara su validador validate<Accion> con la misma firma de parámetros».
    // frozen: incumplimiento conocido (ver "Cumplimiento" en architecture-rules.md)
    @ArchTest
    static final ArchRule c23_accionDeServicioDeclaraSuValidador =
        FreezingArchRule.freeze(
            methods()
                .that().areDeclaredInClassesThat().areInterfaces()
                    .and().areDeclaredInClassesThat()
                        .areAssignableTo("com.axelor.db.modelservice.ModelService")
                    .and().areDeclaredInClassesThat().resideOutsideOfPackages(PAQUETES_EXENTOS)
                    .and().haveNameNotStartingWith("validate")
                    .and().haveNameNotStartingWith("allowProperties")
                .should(declararSuValidador())
                .because("cada acción propia de un *Service declara su validador validate<Accion> con la misma firma de parámetros")
                .allowEmptyShould(true));

    // [C28] Verificación:
    //   - Sujeto: clases de `..controller..`, excluidos los paquetes exentos, que llaman a algún método **acción** de servicio. Un método acción es el sujeto de C23: un método **declarado** (no heredado) en una interfaz de `com.educaflow` asignable a `com.axelor.db.modelservice.ModelService`, cuyo nombre no empieza por `validate` ni por `allowProperties`.
    //   - Condición: por cada acción `m` de una interfaz `S` a la que llama la clase, la misma clase declara un método llamado `validate` + el nombre de `m` con la inicial en mayúscula, y ese método llama a un método de `S` con ese mismo nombre.
    //   - Vacuidad: un controlador que no llama a ninguna acción de servicio cumple la regla.
    //     Si no se encuentra **ningún** controlador la regla sí debe fallar: es que faltan las clases compiladas (p. ej. otro build ha hecho `clean` a la vez), y darla por cumplida vaciaría la violation store.
    //   - Mensaje: «el controlador que expone una acción de un *Service expone también su validate<Accion>, que llama al validador de esa acción».
    // frozen: incumplimiento conocido (ver "Cumplimiento" en architecture-rules.md)
    @ArchTest
    static final ArchRule c28_controladorExponeLaValidacionDeLaAccionQueExpone =
        FreezingArchRule.freeze(
            classes()
                .that().resideInAPackage("..controller..")
                    .and().resideOutsideOfPackages(PAQUETES_EXENTOS)
                .should(exponerLaValidacionDeCadaAccionDeServicioALaQueLlama())
                .because("el controlador que expone una acción de un *Service expone también su validate<Accion>, que llama al validador de esa acción"));

    // [C24] Verificación:
    //   - Sujeto: clases de `com.educaflow.subsystem.tramitador.tramitacion..`.
    //   - Condición: ninguna depende de clases de `com.educaflow.subsystem.tramitador.service..` ni de `com.educaflow.subsystem.tramitador.controller..`.
    //   - Exenciones: no aplican. `tramitador` **no** está entre los paquetes exentos de las Convenciones de verificación, así que esta regla —como el resto— se le aplica sin más.
    //   - Mensaje: «el motor de tramitación no depende de los servicios ni de los controladores del tramitador: la dependencia va de los servicios/controladores al motor, nunca al revés».
    @ArchTest
    static final ArchRule c24_motorDeTramitacionNoDependeDeServiciosNiControladores =
        noClasses()
            .that().resideInAPackage("com.educaflow.subsystem.tramitador.tramitacion..")
            .should().dependOnClassesThat()
                .resideInAnyPackage(
                    "com.educaflow.subsystem.tramitador.service..",
                    "com.educaflow.subsystem.tramitador.controller..")
            .because("el motor de tramitación no depende de los servicios ni de los controladores del tramitador: la dependencia va de los servicios/controladores al motor, nunca al revés");

    // [C25] Verificación:
    //   - Sujeto: clases de `com.educaflow.subsystem.expedientes..`, **incluidas** las entidades generadas de `..db..` — que son justamente el punto por el que el ciclo entra.
    //     **CRITICAL**: esta regla declara expresamente que **NO** se le aplica la exención global de `..expedientes..` de las Convenciones de verificación; su sujeto es precisamente ese paquete exento, y excluirlo dejaría la regla vacía.
    //   - Condición: ninguna depende de clases de `com.educaflow.subsystem.tramitador..`.
    //   - Exenciones: no aplican.
    //   - Mensaje: «el dominio de expedientes no depende del tramitador: la dependencia va del tramitador al dominio, nunca al revés».
    @ArchTest
    static final ArchRule c25_dominioDeExpedientesNoDependeDelTramitador =
        noClasses()
            .that().resideInAPackage("com.educaflow.subsystem.expedientes..")
            .should().dependOnClassesThat()
                .resideInAPackage("com.educaflow.subsystem.tramitador..")
            .because("el dominio de expedientes no depende del tramitador: la dependencia va del tramitador al dominio, nunca al revés");

    // [C26] Verificación:
    //   - Sujeto: clases de `com.educaflow..` que residen en `..db.repo..` y cuyo nombre simple termina en `Repository`.
    //     Los `*Listener` de `db.repo` (C18) quedan fuera: los referencia la propia entidad por diseño.
    //   - Dueño de cada repositorio del sujeto: el definido en «Unidades y dueños».
    //   - Condición: toda clase que dependa de un repositorio del sujeto cumple una de estas:
    //     - es un repositorio del sujeto con el **mismo** dueño;
    //     - el dueño es un sistema/subsistema `com.educaflow.<subsystem|system>.<X>` y la clase reside en `com.educaflow.<subsystem|system>.<X>.service..`;
    //     - el dueño es un trámite y la clase reside en el paquete de ese trámite (o en sus subpaquetes).
    //   - Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que **NO** se le aplican las exenciones globales de `..expedientes..` ni de `..tramites..`, ni como origen ni como destino: los repositorios de `subsystem/expedientes` y los de las entidades de los trámites (que se generan en `com.educaflow.subsystem.expedientes.db.repo`) también son privados.
    //   - Mensaje: «un repositorio es privado de la unidad dueña de su entidad: solo lo usan sus servicios (o, en un trámite, sus clases); las demás unidades piden los datos a uno de sus servicios».
    @ArchTest
    static final ArchRule c26_repositorioSoloLoUsaSuDueno =
        classes()
            .that().resideInAPackage("com.educaflow..")
                .and().resideInAPackage("..db.repo..")
                .and().haveSimpleNameEndingWith("Repository")
            .should(serUsadoSoloPorSuDueno())
            .because("un repositorio es privado de la unidad dueña de su entidad: solo lo usan sus servicios (o, en un trámite, sus clases); las demás unidades piden los datos a uno de sus servicios");

    // [C27] Verificación:
    //   - Sujeto: las llamadas a `com.axelor.db.JpaRepository.of(Class)` y al constructor de `com.axelor.db.JpaRepository` (el `super(Entidad.class)` de un repositorio que hereda de él) hechas desde clases de `com.educaflow..`.
    //   - Entidad de cada llamada: el literal de clase (`Entidad.class`) que aparece en la **misma línea** que la llamada y que es una entidad con dueño según «Unidades y dueños».
    //     Una llamada sin literal (la clase llega en una variable, como en los helpers genéricos de `base/infrastructure`) o cuyo literal no es una entidad con dueño queda fuera: no se puede atribuir.
    //   - Condición: la clase que hace la llamada reside en el paquete de la unidad dueña de la entidad (o en sus subpaquetes), **o** es un repositorio de `..db.repo..` con ese mismo dueño según C26 (los `Abstract<Entidad>Repository` generados).
    //   - Exenciones: no aplican. **CRITICAL**: igual que C26, **NO** se le aplican las exenciones globales de `..expedientes..` ni de `..tramites..`.
    //   - Mensaje: «JpaRepository solo lee entidades de su propia unidad: las de otra unidad se piden a uno de sus servicios».
    // frozen: incumplimiento conocido (ver "Cumplimiento" en architecture-rules.md)
    @ArchTest
    static final ArchRule c27_jpaRepositorySoloLeeEntidadesDeSuUnidad =
        FreezingArchRule.freeze(
            classes()
                .that().resideInAPackage("com.educaflow..")
                .should(crearJpaRepositorySoloSobreEntidadesDeSuUnidad())
                .because("JpaRepository solo lee entidades de su propia unidad: las de otra unidad se piden a uno de sus servicios"));

    // [C30] Verificación:
    //   - Sujeto: clases de `com.educaflow.tramites.marco..`, incluidas las anidadas, las sintéticas y las de fichero (`XxxKt`).
    //   - Carpeta de una clase: su paquete exacto, escrito aquí sin el prefijo `com.educaflow.tramites.marco.`; la **raíz** es el propio paquete `com.educaflow.tramites.marco`, sin sus subpaquetes.
    //   - Condición: toda dependencia hacia una clase de **otra** carpeta del Marco es una de las permitidas; lo que no está en esta lista, incluida una carpeta nueva, incumple la regla:
    //     - `vocabulario` → ninguna;
    //     - `guion` → `vocabulario`;
    //     - `comprobacion` → `guion` y `vocabulario`;
    //     - `ejecucion` → `guion`, `vocabulario` y, de `comprobacion`, solo la clase `ComprobacionDelGuion`;
    //     - `bloques` → `guion`, `vocabulario` y, de `ejecucion`, solo la clase `HistorialDelExpediente`;
    //     - `comprobacion.alcompilar` → `comprobacion`, `guion` y `vocabulario`;
    //     - `generacion` → `comprobacion`, `comprobacion.alcompilar`, `guion` y `vocabulario`;
    //     - raíz → `bloques`, `ejecucion`, `comprobacion`, `guion` y `vocabulario`; y además `comprobacion.alcompilar` y `generacion`, pero solo desde la clase `GeneradorDeTramites`, que es la única de la raíz que no corre en la aplicación;
    //     - `X.internal`, sea cual sea `X` → la propia `X` y lo mismo que tiene permitido `X`;
    //     - `X` → su propia `X.internal`, y nadie más: ni la raíz, ni la carpeta que contiene a `X`.
    //   - Nombrar una carpeta en la lista no incluye sus subcarpetas: `comprobacion` no permite `comprobacion.internal` ni `comprobacion.alcompilar`.
    //   - Nombrar una clase incluye sus clases anidadas, pero no la de su fichero: `ComprobacionDelGuion` no permite `ComprobacionDelGuionKt`.
    //   - Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que **NO** se le aplica la exención global de `..tramites..`: su sujeto es justamente parte de ese paquete.
    //   - Vacuidad: si no se encuentra ninguna clase del sujeto, la regla **MUST** fallar (sin `allowEmptyShould(true)`).
    //   - Lo que no ve: el uso de una constante `const val`, porque el compilador copia su valor y no deja rastro en el bytecode.
    //   - Mensaje: «las carpetas del Marco solo se usan en un sentido, a una carpeta internal solo entra la que la contiene, y nada de lo que corre en la aplicación llega a comprobacion.alcompilar ni a generacion».
    @ArchTest
    static final ArchRule c30_carpetasDelMarcoSoloSeUsanEnUnSentido =
        classes()
            .that().resideInAPackage("com.educaflow.tramites.marco..")
            .should(usarSoloLasCarpetasDelMarcoPermitidas())
            .because("las carpetas del Marco solo se usan en un sentido, a una carpeta internal solo entra la que la contiene, y nada de lo que corre en la aplicación llega a comprobacion.alcompilar ni a generacion");

    // [C31] Verificación:
    //   - Sujeto: clases de `com.educaflow.tramites..`, excluidas las de `com.educaflow.tramites.marco..` y las de `com.educaflow.tramites.shared..`.
    //     Entran las escritas a mano y las generadas.
    //   - Condición: se cumplen las dos:
    //     - **Dónde está.** Toda clase del Marco (`com.educaflow.tramites.marco..`) de la que depende reside en uno de estos paquetes exactos, sin subpaquetes: `com.educaflow.tramites.marco`, `com.educaflow.tramites.marco.bloques` o `com.educaflow.tramites.marco.vocabulario`; o es exactamente `com.educaflow.tramites.marco.guion.Documento` o `com.educaflow.tramites.marco.guion.Destino`, sin sus clases anidadas.
    //     - **Que no sea `internal`.** Por cada acceso de la clase (llamada, referencia a función o constructor, y lectura o escritura de un campo) se busca el miembro donde está **declarado** (`resolveMember()` de ArchUnit), porque un miembro heredado, como `Tramite.guion`, se llama a través de la clase del trámite.
    //       Si lo declara una clase del Marco, no se da **ninguna** de estas tres señales, que hacen falta las tres porque ninguna lo ve todo:
    //       1. el nombre del miembro contiene `$secretaria_virtual`, la marca que deja Kotlin en los miembros `internal` de una clase (`getGuion$secretaria_virtual`);
    //       2. el miembro es un método o un constructor y su función de Kotlin (`ReflectJvmMapping.getKotlinFunction`, de `kotlin-reflect`) tiene visibilidad `INTERNAL`; es la que ve las funciones sueltas (`alReves`) y los constructores, que no llevan la marca;
    //       3. la clase que declara el miembro, o una de las que la contienen, tiene en Kotlin visibilidad `INTERNAL`; es la que ve las clases `internal` enteras (`GeneradorDeTramites`, `Quien.DeUnCargo`), cuyos miembros son públicos y sin marca.
    //   - Qué se da por bueno en las señales:
    //     - en la 2, que `getKotlinFunction` conteste `null`: es lo que contesta a los getters y a las llamadas con parámetros por defecto, que usan todos los trámites;
    //     - en la 3, una clase que no es una clase de Kotlin (sin `kotlin.Metadata`, o con su `k` distinto de 1, como las de fichero `XxxKt`): no hay una clase escrita a la que preguntarle la visibilidad.
    //   - Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que **NO** se le aplica la exención global de `..tramites..`: su sujeto es justamente parte de ese paquete.
    //   - Vacuidad: si no se encuentra ninguna clase del sujeto, la regla **MUST** fallar (sin `allowEmptyShould(true)`).
    //     Una clase que no usa el Marco, como las de un trámite escrito a mano, la cumple.
    //   - Lo que no ve:
    //     - una propiedad `internal` suelta (`CargoCodigo.enFrase`), porque se usa por su getter;
    //     - un constructor o una función suelta `internal` llamados con parámetros por defecto;
    //     - una clase `internal` de la que solo se nombra el tipo, sin acceder a ningún miembro suyo (`GeneradorDeTramites::class`);
    //     - una constante `const val`, porque el compilador copia su valor.
    //   - Mensaje: «un trámite solo usa del Marco la raíz, bloques, vocabulario, guion.Documento y guion.Destino, y nada que en Kotlin sea internal».
    @ArchTest
    static final ArchRule c31_tramiteSoloUsaDelMarcoLoQueEsSuyo =
        classes()
            .that().resideInAPackage("com.educaflow.tramites..")
                .and().resideOutsideOfPackages("com.educaflow.tramites.marco..", "com.educaflow.tramites.shared..")
            .should(usarSoloLoPublicoDelMarco())
            .because("un trámite solo usa del Marco la raíz, bloques, vocabulario, guion.Documento y guion.Destino, y nada que en Kotlin sea internal");

    // [C32] Verificación:
    //   Dos comprobaciones (a/b), una por cada sentido prohibido:
    //   - **C32a** — Sujeto: clases de `com.educaflow.tramites.marco..`. Condición: ninguna depende de clases de `com.educaflow.tramites..` que estén fuera de `com.educaflow.tramites.marco..` y de `com.educaflow.tramites.shared..`.
    //   - **C32b** — Sujeto: clases de `com.educaflow.tramites.shared..`. Condición: ninguna depende de clases de `com.educaflow.tramites.marco..`.
    //   - Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que **NO** se le aplica la exención global de `..tramites..`, ni como origen ni como destino.
    //   - Vacuidad: si una de las dos no encuentra ninguna clase de su sujeto, **MUST** fallar (sin `allowEmptyShould(true)`).
    //   - Lo que no ve:
    //     - lo que se nombra en un XML, que no es una dependencia entre clases: `system-template-views.xml`, de `tramites/shared`, nombra `BotonesDisponiblesController`, y es correcto;
    //     - la entidad de un trámite, que se genera en `com.educaflow.subsystem.expedientes.db`.
    //   - Mensaje: «la dependencia va de cada trámite al Marco y del Marco a tramites/shared, nunca al revés».
    @ArchTest
    static final ArchRule c32a_marcoNoConoceNingunTramite =
        noClasses()
            .that().resideInAPackage("com.educaflow.tramites.marco..")
            .should().dependOnClassesThat(
                resideInAPackage("com.educaflow.tramites..")
                    .and(resideOutsideOfPackages("com.educaflow.tramites.marco..", "com.educaflow.tramites.shared..")))
            .because("la dependencia va de cada trámite al Marco y del Marco a tramites/shared, nunca al revés");

    // [C32] (continuación)
    @ArchTest
    static final ArchRule c32b_tramitesSharedNoConoceElMarco =
        noClasses()
            .that().resideInAPackage("com.educaflow.tramites.shared..")
            .should().dependOnClassesThat().resideInAPackage("com.educaflow.tramites.marco..")
            .because("la dependencia va de cada trámite al Marco y del Marco a tramites/shared, nunca al revés");

    private static ArchCondition<JavaClass> serUsadoSoloPorSuDueno() {
        return new ArchCondition<JavaClass>("ser usado solo por su unidad dueña") {
            @Override
            public void check(JavaClass repositorio, ConditionEvents events) {
                Unidad dueno = Duenos.INSTANCE.duenoDeRepositorio(repositorio);
                for (Dependency dependencia : repositorio.getDirectDependenciesToSelf()) {
                    JavaClass origen = dependencia.getOriginClass();
                    if (!Duenos.INSTANCE.puedeUsarRepositorio(origen, dueno)) {
                        events.add(SimpleConditionEvent.violated(dependencia, dependencia.getDescription()));
                    }
                }
            }
        };
    }

    private static ArchCondition<JavaClass> crearJpaRepositorySoloSobreEntidadesDeSuUnidad() {
        return new ArchCondition<JavaClass>("crear JpaRepository solo sobre entidades de su propia unidad") {
            @Override
            public void check(JavaClass clase, ConditionEvents events) {
                for (JavaCodeUnit codeUnit : clase.getCodeUnits()) {
                    for (JavaCall<?> llamada : codeUnit.getCallsFromSelf()) {
                        if (!esCreacionDeJpaRepository(llamada)) {
                            continue;
                        }
                        for (ReferencedClassObject literal : codeUnit.getReferencedClassObjects()) {
                            if (literal.getLineNumber() != llamada.getLineNumber()) {
                                continue;
                            }
                            Unidad dueno = Duenos.INSTANCE.duenoDeEntidad(literal.getRawType().getName());
                            if (dueno != null && !Duenos.INSTANCE.puedeLeerEntidad(clase, dueno)) {
                                events.add(SimpleConditionEvent.violated(llamada,
                                    llamada.getDescription() + " crea un JpaRepository sobre "
                                        + literal.getRawType().getName() + ", que es de " + dueno.paquete()));
                            }
                        }
                    }
                }
            }
        };
    }

    private static boolean esCreacionDeJpaRepository(JavaCall<?> llamada) {
        boolean deJpaRepository = llamada.getTarget().getOwner().getName().equals("com.axelor.db.JpaRepository");
        boolean esOf = llamada.getName().equals("of");
        boolean esConstructor = llamada.getName().equals(JavaConstructor.CONSTRUCTOR_NAME);
        return deJpaRepository && (esOf || esConstructor);
    }

    /** Un sistema/subsistema o un trámite (ver «Unidades y dueños» en architecture-rules.md). */
    private record Unidad(String paquete, boolean esTramite) {

        boolean contiene(String paqueteClase) {
            return paqueteClase.equals(paquete) || paqueteClase.startsWith(paquete + ".");
        }
    }

    /** Dueños de entidades y repositorios, leídos de los XML de dominio y de los TramiteInstance.xml de src/main/java. */
    private static final class Duenos {

        private static final Pattern SISTEMA = Pattern.compile("^(com\\.educaflow\\.(?:subsystem|system)\\.[^.]+)(\\..*)?$");

        static final Duenos INSTANCE = new Duenos();

        private final Path raiz = raizDelCodigo();
        private final List<Unidad> tramites = new ArrayList<>();
        private final Map<String, Unidad> duenoPorEntidad = new HashMap<>();

        private Duenos() {
            try (Stream<Path> ficheros = Files.walk(raiz.resolve("com/educaflow"))) {
                List<Path> xmls = ficheros.filter(f -> f.toString().endsWith(".xml")).toList();
                xmls.stream()
                    .filter(f -> f.getFileName().toString().equals("TramiteInstance.xml"))
                    .forEach(f -> tramites.add(new Unidad(paqueteDe(f.getParent()), true)));
                for (Path xml : xmls) {
                    registrarEntidades(xml);
                }
            } catch (Exception e) {
                throw new IllegalStateException("No se pudieron leer los XML de dominio de " + raiz, e);
            }
        }

        Unidad duenoDeEntidad(String fqn) {
            return duenoPorEntidad.get(fqn);
        }

        Unidad duenoDeRepositorio(JavaClass repositorio) {
            String nombre = repositorio.getSimpleName().replaceFirst("^Abstract", "").replaceFirst("Repository$", "");
            String paqueteEntidad = repositorio.getPackageName().replaceFirst("\\.repo$", "");
            Unidad dueno = duenoPorEntidad.get(paqueteEntidad + "." + nombre);
            return dueno != null ? dueno : unidadDe(repositorio.getPackageName());
        }

        boolean puedeUsarRepositorio(JavaClass origen, Unidad dueno) {
            if (dueno == null) {
                return true;
            }
            if (esRepositorio(origen) && dueno.equals(duenoDeRepositorio(origen))) {
                return true;
            }
            String paquete = origen.getPackageName();
            return dueno.esTramite()
                ? dueno.contiene(paquete)
                : new Unidad(dueno.paquete() + ".service", false).contiene(paquete);
        }

        boolean puedeLeerEntidad(JavaClass clase, Unidad dueno) {
            if (dueno.contiene(clase.getPackageName())) {
                return true;
            }
            return esRepositorio(clase) && dueno.equals(duenoDeRepositorio(clase));
        }

        private static boolean esRepositorio(JavaClass clase) {
            String paquete = clase.getPackageName();
            return (paquete.endsWith(".db.repo") || paquete.contains(".db.repo."))
                && clase.getSimpleName().endsWith("Repository");
        }

        private Unidad unidadDe(String paquete) {
            for (Unidad tramite : tramites) {
                if (tramite.contiene(paquete)) {
                    return tramite;
                }
            }
            Matcher sistema = SISTEMA.matcher(paquete);
            return sistema.matches() ? new Unidad(sistema.group(1), false) : null;
        }

        private void registrarEntidades(Path xml) throws Exception {
            if (!Files.readString(xml).contains("<domain-models")) {
                return;
            }
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            Document documento = factory.newDocumentBuilder().parse(xml.toFile());
            NodeList modulos = documento.getElementsByTagName("module");
            if (modulos.getLength() == 0) {
                return;
            }
            String paqueteEntidades = ((Element) modulos.item(0)).getAttribute("package");
            Unidad dueno = unidadDe(paqueteDe(xml.getParent()));
            if (dueno == null) {
                return;
            }
            NodeList entidades = documento.getElementsByTagName("entity");
            for (int i = 0; i < entidades.getLength(); i++) {
                String nombre = ((Element) entidades.item(i)).getAttribute("name");
                duenoPorEntidad.put(paqueteEntidades + "." + nombre, dueno);
            }
        }

        private String paqueteDe(Path carpeta) {
            return raiz.relativize(carpeta).toString().replace(java.io.File.separatorChar, '.');
        }

        private static Path raizDelCodigo() {
            for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
                if (Files.isDirectory(dir.resolve("src/main/java/com/educaflow"))) {
                    return dir.resolve("src/main/java");
                }
            }
            throw new IllegalStateException("No se encuentra src/main/java/com/educaflow subiendo desde " + Path.of("").toAbsolutePath());
        }
    }

    private static ArchCondition<JavaClass> exponerLaValidacionDeCadaAccionDeServicioALaQueLlama() {
        return new ArchCondition<JavaClass>(
                "exponer el validate<Accion> de cada acción de servicio a la que llama") {
            @Override
            public void check(JavaClass controlador, ConditionEvents events) {
                Map<String, JavaMethod> acciones = new HashMap<>();
                for (JavaCall<?> llamada : controlador.getMethodCallsFromSelf()) {
                    accionDeServicio(llamada).ifPresent(accion -> acciones.putIfAbsent(accion.getFullName(), accion));
                }

                for (JavaMethod accion : acciones.values()) {
                    JavaClass servicio = accion.getOwner();
                    String nombreValidador = "validate"
                        + Character.toUpperCase(accion.getName().charAt(0))
                        + accion.getName().substring(1);

                    boolean expuesto = controlador.getMethods().stream()
                        .filter(metodo -> metodo.getName().equals(nombreValidador))
                        .anyMatch(metodo -> metodo.getMethodCallsFromSelf().stream()
                            .anyMatch(llamada -> llamada.getTargetOwner().equals(servicio)
                                && llamada.getName().equals(nombreValidador)));

                    events.add(new SimpleConditionEvent(controlador, expuesto,
                        expuesto
                            ? controlador.getName() + " expone " + nombreValidador
                            : controlador.getName() + " llama a la acción " + accion.getFullName()
                                + " y no tiene un método " + nombreValidador + " que llame a su validador"));
                }
            }

            /** El método acción de servicio al que va la llamada, si lo es (el sujeto de C23). */
            private java.util.Optional<JavaMethod> accionDeServicio(JavaCall<?> llamada) {
                JavaClass servicio = llamada.getTargetOwner();
                String nombre = llamada.getName();

                if (servicio.isInterface() == false
                        || servicio.getPackageName().startsWith("com.educaflow") == false
                        || servicio.isAssignableTo("com.axelor.db.modelservice.ModelService") == false
                        || nombre.startsWith("validate")
                        || nombre.startsWith("allowProperties")) {
                    return java.util.Optional.empty();
                }

                return llamada.getTarget().resolveMember()
                    .filter(miembro -> miembro instanceof JavaMethod)
                    .map(miembro -> (JavaMethod) miembro)
                    .filter(metodo -> metodo.getOwner().equals(servicio));
            }
        };
    }

    private static ArchCondition<JavaMethod> declararSuValidador() {
        return new ArchCondition<JavaMethod>(
                "declarar su validador validate<Accion> con la misma firma de parámetros") {
            @Override
            public void check(JavaMethod accion, ConditionEvents events) {
                String nombreValidador = "validate"
                    + Character.toUpperCase(accion.getName().charAt(0))
                    + accion.getName().substring(1);
                List<String> parametrosAccion = tiposDe(accion);

                boolean declarado = accion.getOwner().getMethods().stream()
                    .anyMatch(candidato ->
                        candidato.getName().equals(nombreValidador)
                            && tiposDe(candidato).equals(parametrosAccion)
                            && candidato.getRawReturnType().getName().equals("java.util.Optional"));

                events.add(new SimpleConditionEvent(accion, declarado,
                    declarado
                        ? accion.getFullName() + " declara " + nombreValidador
                        : "falta " + nombreValidador + " para la acción " + accion.getFullName()));
            }

            private List<String> tiposDe(JavaMethod metodo) {
                return metodo.getRawParameterTypes().stream().map(JavaClass::getName).toList();
            }
        };
    }

    private static ArchCondition<JavaClass> usarSoloLasCarpetasDelMarcoPermitidas() {
        return new ArchCondition<JavaClass>("usar solo las carpetas del Marco que tiene permitidas la suya") {
            @Override
            public void check(JavaClass clase, ConditionEvents events) {
                for (Dependency dependencia : clase.getDirectDependenciesFromSelf()) {
                    if (!CarpetasDelMarco.permite(clase, dependencia.getTargetClass().getBaseComponentType())) {
                        events.add(SimpleConditionEvent.violated(dependencia, dependencia.getDescription()));
                    }
                }
            }
        };
    }

    /** Qué carpetas del Marco puede usar cada una (la lista de la condición de C30). Una carpeta es su paquete exacto; la raíz es el del Marco. */
    private static final class CarpetasDelMarco {

        private static final String RAIZ = "com.educaflow.tramites.marco";
        private static final String VOCABULARIO = RAIZ + ".vocabulario";
        private static final String GUION = RAIZ + ".guion";
        private static final String COMPROBACION = RAIZ + ".comprobacion";
        private static final String AL_COMPILAR = COMPROBACION + ".alcompilar";
        private static final String EJECUCION = RAIZ + ".ejecucion";
        private static final String BLOQUES = RAIZ + ".bloques";
        private static final String GENERACION = RAIZ + ".generacion";
        private static final String INTERNAL = ".internal";

        private static final Map<String, Set<String>> CARPETAS_PERMITIDAS = Map.of(
            VOCABULARIO, Set.of(),
            GUION, Set.of(VOCABULARIO),
            COMPROBACION, Set.of(GUION, VOCABULARIO),
            EJECUCION, Set.of(GUION, VOCABULARIO),
            BLOQUES, Set.of(GUION, VOCABULARIO),
            AL_COMPILAR, Set.of(COMPROBACION, GUION, VOCABULARIO),
            GENERACION, Set.of(COMPROBACION, AL_COMPILAR, GUION, VOCABULARIO),
            RAIZ, Set.of(BLOQUES, EJECUCION, COMPROBACION, GUION, VOCABULARIO));

        /** De una carpeta que no tiene permitida, la única clase que sí puede usar. */
        private static final Map<String, String> UNICA_CLASE_PERMITIDA = Map.of(
            EJECUCION, COMPROBACION + ".ComprobacionDelGuion",
            BLOQUES, EJECUCION + ".HistorialDelExpediente");

        private static final String GENERADOR = RAIZ + ".GeneradorDeTramites";
        private static final Set<String> SOLO_DESDE_EL_GENERADOR = Set.of(AL_COMPILAR, GENERACION);

        static boolean permite(JavaClass origen, JavaClass destino) {
            String carpetaOrigen = origen.getPackageName();
            String carpetaDestino = destino.getPackageName();
            if (!esDelMarco(destino) || carpetaDestino.equals(carpetaOrigen)) {
                return true;
            }
            String carpeta = carpetaOrigen.endsWith(INTERNAL) ? carpetaOrigen.substring(0, carpetaOrigen.length() - INTERNAL.length()) : carpetaOrigen;
            return carpetaDestino.equals(carpeta)
                || carpetaDestino.equals(carpeta + INTERNAL)
                || CARPETAS_PERMITIDAS.getOrDefault(carpeta, Set.of()).contains(carpetaDestino)
                || esLaClase(destino, UNICA_CLASE_PERMITIDA.get(carpeta))
                || (esLaClase(origen, GENERADOR) && SOLO_DESDE_EL_GENERADOR.contains(carpetaDestino));
        }

        static boolean esDelMarco(JavaClass clase) {
            return clase.getPackageName().equals(RAIZ) || clase.getPackageName().startsWith(RAIZ + ".");
        }

        /** Si es esa clase o una de sus anidadas; la de su fichero (XxxKt) no lo es. */
        private static boolean esLaClase(JavaClass clase, String nombre) {
            return nombre != null && (clase.getName().equals(nombre) || clase.getName().startsWith(nombre + "$"));
        }
    }

    private static ArchCondition<JavaClass> usarSoloLoPublicoDelMarco() {
        return new ArchCondition<JavaClass>("usar del Marco solo lo que es para los trámites") {

            private static final Set<String> PAQUETES_PUBLICOS = Set.of("com.educaflow.tramites.marco", "com.educaflow.tramites.marco.bloques", "com.educaflow.tramites.marco.vocabulario");
            private static final Set<String> CLASES_PUBLICAS = Set.of("com.educaflow.tramites.marco.guion.Documento", "com.educaflow.tramites.marco.guion.Destino");

            @Override
            public void check(JavaClass clase, ConditionEvents events) {
                for (Dependency dependencia : clase.getDirectDependenciesFromSelf()) {
                    JavaClass destino = dependencia.getTargetClass().getBaseComponentType();
                    if (CarpetasDelMarco.esDelMarco(destino) && !PAQUETES_PUBLICOS.contains(destino.getPackageName()) && !CLASES_PUBLICAS.contains(destino.getName())) {
                        events.add(SimpleConditionEvent.violated(dependencia, dependencia.getDescription() + " [no está en un sitio del Marco permitido a los trámites]"));
                    }
                }
                for (JavaAccess<?> acceso : clase.getAccessesFromSelf()) {
                    acceso.getTarget().resolveMember()
                        .filter(miembro -> CarpetasDelMarco.esDelMarco(miembro.getOwner()))
                        .map(miembro -> InternalDeKotlin.senales(miembro))
                        .filter(senales -> !senales.isEmpty())
                        .ifPresent(senales -> events.add(SimpleConditionEvent.violated(acceso, acceso.getDescription() + " [es internal en Kotlin: " + String.join("; ", senales) + "]")));
                }
            }
        };
    }

    /** Las tres señales de C31 de que un miembro es internal en Kotlin. */
    private static final class InternalDeKotlin {

        private static final String MARCA = "$secretaria_virtual";
        private static final int CLASE_DE_KOTLIN = 1;

        static List<String> senales(JavaMember miembro) {
            List<String> senales = new ArrayList<>();
            if (miembro.getName().contains(MARCA)) {
                senales.add("señal 1, el nombre lleva la marca " + MARCA);
            }
            if (esFuncionInternal(miembro)) {
                senales.add("señal 2, la función o el constructor " + miembro.getFullName() + " es internal");
            }
            for (Class<?> clase = miembro.getOwner().reflect(); clase != null; clase = clase.getEnclosingClass()) {
                if (esClaseInternal(clase)) {
                    senales.add("señal 3, la clase " + clase.getName() + " es internal");
                }
            }
            return senales;
        }

        private static boolean esFuncionInternal(JavaMember miembro) {
            KFunction<?> funcion = null;
            if (miembro instanceof JavaMethod metodo) {
                funcion = ReflectJvmMapping.getKotlinFunction(metodo.reflect());
            } else if (miembro instanceof JavaConstructor constructor) {
                funcion = ReflectJvmMapping.getKotlinFunction(constructor.reflect());
            }
            return funcion != null && funcion.getVisibility() == KVisibility.INTERNAL;
        }

        private static boolean esClaseInternal(Class<?> clase) {
            Metadata metadata = clase.getAnnotation(Metadata.class);
            return metadata != null && metadata.k() == CLASE_DE_KOTLIN && JvmClassMappingKt.getKotlinClass(clase).getVisibility() == KVisibility.INTERNAL;
        }
    }
}
