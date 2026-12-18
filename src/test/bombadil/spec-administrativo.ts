// Especificación de Bombadil del ADMINISTRATIVO (administrativo1@mislata.es) para `ROLES=administrativo VUELTAS=1 MINUTOS=1 just test-online-long-running`.
// Objetivo: tramitar un expediente de «Anulación de matrícula en ciclo formativo» del alumno: VERIFICACION/PENDIENTE_VERIFICACION (solicitud correcta) → RESOLUCION/PENDIENTE_RESOLUCION (aceptar la anulación) → FIRMA/PENDIENTE_FIRMA_SECRETARIO.
// Dirigida por la pantalla (`pantalla`, `bandeja` y `radios` de comun.ts): cada acción solo se ofrece cuando tiene sentido. Aleatorio: qué expediente pendiente de la bandeja se abre (Bombadil elige entre uno por fila), la exploración de «Rechazar la anulación» (con un motivo aleatorio) antes de volver a «Aceptar» y qué pasa si se vuelve a la bandeja.
import { eventually } from "@antithesishq/bombadil";
import { actions } from "@antithesishq/bombadil/browser";
import { abrirEntradaMenu, abrirFilaBandeja, bandeja, elegirRadio, loginComo, pantalla, pulsarBoton, radios, rellenarTexto } from "./comun.ts";

export { noConsoleErrors, noHttpErrorCodes, noUncaughtExceptions, noUnhandledPromiseRejections, waitOnce, waitWhileEmpty } from "./comun.ts";

const USUARIO = "administrativo1@mislata.es";
const CONTRASENA = "demo1234";

const GRUPO_MENU = "tramitacion-menuitem";
const ENTRADA_MENU = "tramitacion-pendientesDeMi-menuitem";
const TIPO_EXPEDIENTE = "Anulación de matrícula en ciclo formativo";
const PIE = "panel:subsysExpedientes-template-footer-panel";

const ESTADO_VERIFICACION = "Pendiente de verificación";
const ESTADO_RESOLUCION = "Pendiente de resolución";
const ESTADO_OBJETIVO = "Pendiente de la firma del secretario";

const MOTIVOS = ["La solicitud no cumple los plazos de anulación", "Falta documentación acreditativa de la matrícula", "El alumno ya tiene una resolución previa", "Motivo de rechazo de prueba generado por la exploración"];

// Generador pseudoaleatorio con semilla: el valor depende solo de la semilla que elige Bombadil, así la traza es reproducible.
const azar = (semilla: number, campo: string) => {
    let h = 2166136261;
    for (const c of `${campo}${semilla}`) h = Math.imul(h ^ c.charCodeAt(0), 16777619);
    return (h >>> 0) % 1_000_000_007;
};
const SEMILLAS = [1, 2, 3, 5, 8, 13];

// Al llegar al objetivo la pantalla sigue en el expediente: se recuerda para no tramitar más (cada expediente solo avanza una vez). Se actualiza al evaluar las condiciones de las acciones, que se evalúan en cada paso.
let objetivoLogrado = false;
const sinObjetivo = () => {
    if (pantalla.current.estado === ESTADO_OBJETIVO) objetivoLogrado = true;
    return !objetivoLogrado;
};

const sinDialogo = () => !pantalla.current.login && pantalla.current.dialogos.length === 0;
const enExpediente = (estado: string) => sinObjetivo() && sinDialogo() && pantalla.current.estado === estado;

export const iniciarSesion = loginComo(USUARIO, CONTRASENA);

// Sin expediente abierto ni bandeja en pantalla: «Tramitación → Pendientes de mí».
export const abrirBandeja = actions(() => [abrirEntradaMenu(GRUPO_MENU, ENTRADA_MENU)]).when(() => sinObjetivo() && sinDialogo() && pantalla.current.estado === "" && !bandeja.current.cabecera);

// En la bandeja: una acción por cada expediente del trámite que espera la verificación o la resolución; Bombadil elige uno al azar.
export const elegirExpediente = actions(() => bandeja.current.filas.filter((fila) => fila.tipo.includes(TIPO_EXPEDIENTE) && [ESTADO_VERIFICACION, ESTADO_RESOLUCION].includes(fila.estado)).map((fila) => abrirFilaBandeja(fila.id))).when(() => sinObjetivo() && sinDialogo() && pantalla.current.estado === "" && bandeja.current.cabecera);

// PENDIENTE_VERIFICACION: marca «La solicitud es correcta» y pulsa «Siguiente».
export const verificar = actions(() => (radios.current["field:resultadoVerificacion"] === "CORRECTO" ? [pulsarBoton("Siguiente", PIE)] : [elegirRadio("field:resultadoVerificacion", "CORRECTO")])).when(() => enExpediente(ESTADO_VERIFICACION) && "field:resultadoVerificacion" in radios.current);

// PENDIENTE_RESOLUCION: se acepta la anulación y se pulsa «Enviar a la firma»; antes, con cierta probabilidad, se explora «Rechazar la anulación» (con motivo aleatorio) y se vuelve a aceptar. Solo se envía con «Aceptar» marcado.
export const resolver = actions(() => {
    const elegida = radios.current["field:tipoResolucion"] ?? "";
    if (elegida === "ACEPTAR") return [pulsarBoton("Enviar a la firma", PIE), pulsarBoton("Enviar a la firma", PIE), pulsarBoton("Enviar a la firma", PIE), elegirRadio("field:tipoResolucion", "RECHAZAR")];
    if (elegida === "RECHAZAR") {
        const motivoVacio = (pantalla.current.campos["field:motivoRechazo"] ?? "").trim() === "";
        return [elegirRadio("field:tipoResolucion", "ACEPTAR"), elegirRadio("field:tipoResolucion", "ACEPTAR"), ...(motivoVacio ? SEMILLAS.map((semilla) => rellenarTexto("field:motivoRechazo", MOTIVOS[azar(semilla, "motivo") % MOTIVOS.length])) : [])];
    }
    return [elegirRadio("field:tipoResolucion", "ACEPTAR"), elegirRadio("field:tipoResolucion", "ACEPTAR"), elegirRadio("field:tipoResolucion", "ACEPTAR"), elegirRadio("field:tipoResolucion", "RECHAZAR")];
}).when(() => enExpediente(ESTADO_RESOLUCION) && "field:tipoResolucion" in radios.current);

// El diálogo de confirmación («Va a generar la resolución y a enviarla a la firma…»).
export const aceptarDialogo = actions(() => [pulsarBoton("Aceptar", "")]).when(() => sinObjetivo() && !pantalla.current.login && pantalla.current.dialogos.length > 0);

// Objetivo: el expediente queda en FIRMA/PENDIENTE_FIRMA_SECRETARIO. Si la ejecución acaba sin llegar, Bombadil lo da como violación.
export const expedienteEnFirma = eventually(() => pantalla.current.estado === ESTADO_OBJETIVO);

// Logrado el objetivo no hay nada más que hacer: se espera (para no tramitar más expedientes). Va la última porque `sinObjetivo` es la que activa la marca.
export const objetivoAlcanzado = actions(() => ["Wait" as const]).when(() => !sinObjetivo());
