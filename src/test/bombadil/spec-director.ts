// Especificación de Bombadil del DIRECTOR (director@mislata.es) para `ROLES=director VUELTAS=1 MINUTOS=1 just test-online-long-running`.
// Objetivo: firmar la resolución de un expediente de «Anulación de matrícula en ciclo formativo»: FIRMA/PENDIENTE_FIRMA_DIRECTOR → CIERRE/ACEPTADA (el servidor tiene el certificado del director y no pide clave; el cierre se comprueba además en la BD).
// Dirigida por la pantalla (`pantalla` de comun.ts y `firmas` de aquí): «Firmas → Pendientes», abrir una tarea de resolución, «Firmar todos los documentos» y «Firmar todos los documentos y finalizar».
// Aleatorio: qué tarea pendiente se abre (una acción por cada tarea de resolución de la bandeja) y la exploración del visor del documento (abrirlo, ampliarlo y cerrarlo, varias veces) antes de firmar.
import { eventually } from "@antithesishq/bombadil";
import { actions, extract } from "@antithesishq/bombadil/browser";
import { abrirEntradaMenu, abrirFilaBandeja, abrirPrimeraFila, loginComo, pantalla, pulsarBoton, pulsarTestid } from "./comun.ts";

export { noConsoleErrors, noHttpErrorCodes, noUncaughtExceptions, noUnhandledPromiseRejections, waitOnce, waitWhileEmpty } from "./comun.ts";

const USUARIO = "director@mislata.es";
const CONTRASENA = "demo1234";

const GRUPO_MENU = "firmas-menuitem";
const ENTRADA_MENU = "firmas-pendientes-menuitem";
const MOTIVO_RESOLUCION = "Resolución de la solicitud de anulación de matrícula del expediente";
const FIRMAR = "Firmar todos los documentos";
const FIRMAR_Y_FINALIZAR = "Firmar todos los documentos y finalizar";

export type FilaTarea = { id: string; motivo: string; estado: string };

// Lo que se ve de las firmas: la bandeja de tareas pendientes (sin contar los grids de documentos de dentro de una tarea), el formulario de una tarea (su motivo y los botones de firma) y si hay abierto el visor de un documento.
const firmas = extract((state) => {
    const { document } = state;
    const visible = (element: Element | null) => {
        if (!element) return false;
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0;
    };
    const texto = (fila: Element, columna: string) => (fila.querySelector(`[data-testid='column:${columna}']`)?.textContent ?? "").trim();
    const filas = Array.from(document.querySelectorAll("[data-testid^='row:']"))
        .filter((fila) => visible(fila) && !fila.closest("[data-testid='field:documentosFirma']"))
        .map((fila) => ({ id: (fila.getAttribute("data-testid") ?? "").replace("row:", ""), motivo: texto(fila, "motivoFirma"), estado: texto(fila, "estadoTareaFirma") }));
    const campoMotivo = document.querySelector("[data-testid='field:motivoFirma']");
    const motivoFormulario = visible(campoMotivo) ? (campoMotivo?.querySelector<HTMLInputElement>("input, textarea")?.value ?? campoMotivo?.textContent ?? "").trim() : "";
    return {
        cabecera: Array.from(document.querySelectorAll("[data-testid='column:motivoFirma']")).some(visible),
        filas,
        formulario: visible(document.querySelector("[data-testid='field:documentosFirma']")),
        motivoFormulario,
        botones: Array.from(document.querySelectorAll("[data-testid='panel:buttons-panel'] button")).filter(visible).map((boton) => (boton.textContent ?? "").trim()),
        visorDocumento: Array.from(document.querySelectorAll("[role=dialog]")).some((dialogo) => visible(dialogo) && visible(dialogo.querySelector("[data-testid='btn-toggle-fullscreen']"))),
        botonesDialogo: Array.from(document.querySelectorAll("[role=dialog] button")).filter(visible).map((boton) => (boton.textContent ?? "").trim()),
    };
});

// Al terminar la firma se vuelve a la bandeja y la tarea ya no sale: se recuerda para no firmar más (cada tarea solo se firma una vez). Se actualiza al evaluar las condiciones de las acciones, que se evalúan en cada paso.
let motivoFirmando = "";
let objetivoLogrado = false;
let visorVisto = false;
const sinObjetivo = () => {
    if (firmas.current.visorDocumento) visorVisto = true;
    const { formulario, motivoFormulario, botones, cabecera, filas } = firmas.current;
    if (formulario && motivoFormulario.startsWith(MOTIVO_RESOLUCION) && botones.includes(FIRMAR_Y_FINALIZAR)) motivoFirmando = motivoFormulario;
    if (motivoFirmando !== "" && !formulario && cabecera && !filas.some((fila) => fila.motivo === motivoFirmando)) objetivoLogrado = true;
    return !objetivoLogrado;
};

const sinDialogo = () => !pantalla.current.login && pantalla.current.dialogos.length === 0;
const enBandeja = () => sinObjetivo() && sinDialogo() && !firmas.current.formulario && firmas.current.cabecera;
const enTarea = () => sinObjetivo() && sinDialogo() && firmas.current.formulario && firmas.current.motivoFormulario.startsWith(MOTIVO_RESOLUCION);

export const iniciarSesion = loginComo(USUARIO, CONTRASENA);

// Sin la bandeja ni una tarea en pantalla: «Firmas → Pendientes».
export const abrirPendientes = actions(() => [abrirEntradaMenu(GRUPO_MENU, ENTRADA_MENU)]).when(() => sinObjetivo() && sinDialogo() && !firmas.current.formulario && !firmas.current.cabecera);

// En la bandeja: una acción por cada tarea de resolución pendiente; Bombadil elige una al azar. Con menos probabilidad vuelve a abrir la entrada de menú (recarga la bandeja).
// Una tarea que se acaba de firmar puede seguir unos instantes en la bandeja (aún sin refrescar): no se vuelve a abrir, solo se recarga la bandeja hasta que sale.
export const elegirTarea = actions(() => {
    const recargar = abrirEntradaMenu(GRUPO_MENU, ENTRADA_MENU);
    if (motivoFirmando !== "") return [recargar];
    return [...firmas.current.filas.filter((fila) => fila.motivo.startsWith(MOTIVO_RESOLUCION)).map((fila) => abrirFilaBandeja(fila.id)), recargar];
}).when(enBandeja);

// En la tarea: se explora el visor del documento (abrirlo) con menos probabilidad que firmar; la firma tiene dos pasos («Firmar todos los documentos» y luego «… y finalizar»).
// Mientras no se haya visto el visor se ofrece abrirlo con más peso que firmar, para explorarlo antes de firmar (sin forzarlo: si no se pudiera abrir, la firma sigue siendo posible).
export const firmar = actions(() => {
    const segundoPaso = firmas.current.botones.includes(FIRMAR_Y_FINALIZAR);
    const boton = segundoPaso ? FIRMAR_Y_FINALIZAR : FIRMAR;
    const abrirDocumento = segundoPaso ? [] : [abrirPrimeraFila("field:documentosFirma")];
    const pesoVisor = visorVisto ? 1 : 4;
    return [pulsarBoton(boton, ""), ...Array.from({ length: pesoVisor }, () => abrirDocumento).flat()];
}).when(enTarea);

// Con el visor del documento abierto: se amplía y se cierra (siempre se acaba cerrando).
export const explorarVisor = actions(() => [pulsarTestid("btn-close"), pulsarTestid("btn-close"), pulsarTestid("btn-toggle-fullscreen"), pulsarTestid("btn-toggle-content")]).when(() => sinObjetivo() && !pantalla.current.login && firmas.current.visorDocumento);

// Un diálogo de confirmación con su botón «Aceptar» (el visor del documento no lo es).
export const aceptarDialogo = actions(() => [pulsarBoton("Aceptar", "")]).when(() => sinObjetivo() && !pantalla.current.login && !firmas.current.visorDocumento && firmas.current.botonesDialogo.includes("Aceptar"));

// Objetivo: firmada la tarea, se vuelve a la bandeja y la tarea ya no está pendiente. Si la ejecución acaba sin llegar, Bombadil lo da como violación.
export const tareaFirmada = eventually(() => {
    sinObjetivo();
    return objetivoLogrado;
});

// Logrado el objetivo no hay nada más que hacer: se espera (para no firmar más). Va la última porque `sinObjetivo` es la que activa la marca.
export const objetivoAlcanzado = actions(() => ["Wait" as const]).when(() => !sinObjetivo());
