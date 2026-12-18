// Especificación de Bombadil del ALUMNO (alumno1@mislata.es) para `ROLES=alumno VUELTAS=1 MINUTOS=1 just test-online-long-running`.
// Objetivo: crear un expediente de «Anulación de matrícula en ciclo formativo» y presentarlo (ENTRADA/ENTRADA_DATOS → ENTRADA/PENDIENTE_PRESENTACION → VERIFICACION/PENDIENTE_VERIFICACION).
// Las acciones están dirigidas por el estado de la pantalla (`pantalla` de comun.ts): cada una solo se ofrece cuando tiene sentido en ese estado, pero los valores (NIA, teléfono, dirección, CP, municipio, ciclo) son aleatorios y el orden en que se rellenan los campos también.
import { eventually } from "@antithesishq/bombadil";
import { actions } from "@antithesishq/bombadil/browser";
import { abrirNuevoTramite, elegirOpcion, pantalla, pulsarBoton, rellenarTexto, loginComo } from "./comun.ts";

export { noConsoleErrors, noHttpErrorCodes, noUncaughtExceptions, noUnhandledPromiseRejections, waitOnce, waitWhileEmpty } from "./comun.ts";

const USUARIO = "alumno1@mislata.es";
const CONTRASENA = "demo1234";

const GRUPO_MENU = "misTramites-menuitem";
const ENTRADA_MENU = "misTramites-nuevoTramite-menuitem";
const TIPO_TRAMITE = "Trámites para el alumno";
const TRAMITE = "Anulación de matrícula en ciclo formativo";
const PIE = "panel:subsysExpedientes-template-footer-panel";

const ESTADO_ENTRADA = "Entrada de datos";
const ESTADO_PRESENTACION = "Pendiente de presentación";
const ESTADO_OBJETIVO = "Pendiente de verificación";

const SEMILLAS = [1, 2, 3, 5, 8, 13, 21, 34];
const SEMILLAS_DESPLEGABLE = Array.from({ length: 16 }, (_, indice) => indice);

// Generador pseudoaleatorio con semilla: el valor depende solo de la semilla que elige Bombadil, así la traza es reproducible.
const azar = (semilla: number, campo: string) => {
    let h = 2166136261;
    for (const c of `${campo}${semilla}`) h = Math.imul(h ^ c.charCodeAt(0), 16777619);
    return (h >>> 0) % 1_000_000_007;
};

const CALLES = ["Mayor", "del Mar", "Valencia", "Colón", "San Vicente", "de la Paz", "Blasco Ibáñez"];

const valores: Record<string, (semilla: number) => string> = {
    "field:nia": (s) => String(10_000_000 + (azar(s, "nia") % 90_000_000)),
    "field:telefono": (s) => String(600_000_000 + (azar(s, "tel") % 99_999_999)),
    "field:direccion": (s) => `Calle ${CALLES[azar(s, "calle") % CALLES.length]}, ${1 + (azar(s, "num") % 120)}`,
    "field:cp": (s) => String(46_000 + (azar(s, "cp") % 999)),
};
const CAMPOS_TEXTO = Object.keys(valores);
const CAMPOS_DESPLEGABLE = ["field:municipio", "field:ciclo"];

// Al llegar al objetivo la pantalla vuelve a otro sitio (sin expediente abierto): se recuerda que ya se presentó uno para no crear más. Se actualiza al evaluar las condiciones de las acciones, que se evalúan en cada paso.
let objetivoLogrado = false;
const sinObjetivo = () => {
    if (pantalla.current.estado === ESTADO_OBJETIVO) objetivoLogrado = true;
    return !objetivoLogrado;
};

const enEntradaDeDatos = () => pantalla.current.estado === ESTADO_ENTRADA && pantalla.current.dialogos.length === 0;
const vacios = (campos: string[]) => campos.filter((campo) => (pantalla.current.campos[campo] ?? "").trim() === "");

export const iniciarSesion = loginComo(USUARIO, CONTRASENA);

// Sin expediente en pantalla ni asistente abierto: «Mis trámites → Nuevo trámite → Trámites para el alumno → Anulación de matrícula…».
export const elegirTramite = actions(() => [abrirNuevoTramite(GRUPO_MENU, ENTRADA_MENU, TIPO_TRAMITE, TRAMITE)]).when(() => sinObjetivo() && !pantalla.current.login && pantalla.current.estado === "" && !pantalla.current.asistenteCrear && pantalla.current.dialogos.length === 0);

export const crearElExpediente = actions(() => [pulsarBoton("Crear expediente", "")]).when(() => !pantalla.current.login && pantalla.current.asistenteCrear && pantalla.current.estado === "");

// ENTRADA_DATOS: rellena cada campo vacío con valores aleatorios, en el orden que salga; con todo relleno, pulsa «Siguiente» (o, con menos probabilidad, vuelve a cambiar un valor).
export const rellenarEntrada = actions(() => {
    const pendientesTexto = vacios(CAMPOS_TEXTO);
    const pendientesDesplegable = vacios(CAMPOS_DESPLEGABLE);
    if (pendientesTexto.length + pendientesDesplegable.length > 0) {
        return [
            ...pendientesTexto.flatMap((campo) => SEMILLAS.map((semilla) => rellenarTexto(campo, valores[campo](semilla)))),
            ...pendientesDesplegable.flatMap((campo) => SEMILLAS_DESPLEGABLE.map((semilla) => elegirOpcion(campo, semilla))),
        ];
    }
    // «Ya tiene una solicitud de anulación en curso para este ciclo»: el alumno ya presentó una (p. ej. en una ejecución anterior) y tiene que elegir otro ciclo.
    const cicloRepetido = pantalla.current.errores.includes("Ciclo formativo");
    return [
        ...(cicloRepetido ? SEMILLAS_DESPLEGABLE.flatMap((semilla) => [elegirOpcion("field:ciclo", semilla), elegirOpcion("field:ciclo", semilla)]) : []),
        ...Array.from({ length: SEMILLAS.length * 2 }, () => pulsarBoton("Siguiente", PIE)),
        ...CAMPOS_TEXTO.flatMap((campo) => SEMILLAS.slice(0, 2).map((semilla) => rellenarTexto(campo, valores[campo](semilla + 100)))),
    ];
}).when(enEntradaDeDatos);

// PENDIENTE_PRESENTACION: el servidor tiene el certificado del alumno, así que firma él sin AutoFirma.
export const firmarYPresentar = actions(() => [pulsarBoton("Firmar y presentar la solicitud", PIE)]).when(() => pantalla.current.estado === ESTADO_PRESENTACION && pantalla.current.dialogos.length === 0);

// El diálogo de confirmación de la firma.
export const aceptarDialogo = actions(() => [pulsarBoton("Aceptar", "")]).when(() => !pantalla.current.login && pantalla.current.dialogos.length > 0);

// Objetivo: el expediente presentado queda en PENDIENTE_VERIFICACION. Si la ejecución acaba sin llegar, Bombadil lo da como violación.
export const expedientePresentado = eventually(() => pantalla.current.estado === ESTADO_OBJETIVO);

// Una vez presentado no hay nada más que hacer: se espera (para no crear más expedientes). Va la última porque `sinObjetivo` es la que activa la marca.
export const objetivoAlcanzado = actions(() => ["Wait" as const]).when(() => !sinObjetivo());

