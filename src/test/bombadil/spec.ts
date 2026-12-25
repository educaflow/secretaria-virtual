// Especificación de Bombadil para `scripts/bombadil-usuario.sh` (la spec por defecto, sin usuario fijo): las propiedades y acciones por defecto, con cinco ajustes para Axelor:
//  - los clics no cierran la sesión («Cerrar sesión» se filtra), para explorar siempre con el usuario indicado; si aun así se cierra, en la pantalla de login `loginAleatorio` entra con un usuario de demo al azar (usuarios-demo.xml);
//  - se añaden clics en los elementos que Axelor hace clicables sin ser HTML semántico (DIV/SPAN con `cursor: pointer`);
//  - noConsoleErrors propio: además del mensaje, da la pantalla (URL, título, diálogos abiertos), la última acción y el stack;
//  - no se exportan `back`, `forward` ni `reload`: con el mismo peso que los clics deshacían el recorrido y la exploración no pasaba del inicio;
//  - la acción `crearExpediente` recorre entera, dentro de la página y esperando a cada elemento, «Mis trámites → Nuevo trámite» hasta elegir un trámite: con clics sueltos a ~30 ms (menú animándose, asistente cargando del servidor) casi nunca se llegaba a crear un expediente;
//  - mientras la SPA no ha pintado nada se espera (el `Wait` por defecto es de ~1 s y la app tarda más: «no actions available»).
// Al tener una spec propia hay que reexportar TODO lo que se quiera usar: Bombadil solo usa lo que exporta este módulo.
import { always } from "@antithesishq/bombadil";
import { actions, extract, getFingerprint, registerCustomAction } from "@antithesishq/bombadil/browser";
import { inputs, scroll, waitOnce, clicks } from "@antithesishq/bombadil/browser/defaults/actions";
// Bombadil permite importar ficheros como texto: los usuarios se leen directamente de los datos de demo, sin ficheros generados.
import usuariosDemoXml from "../../main/resources/data-demo/input/usuarios-demo.xml" with { type: "text" };
import { parsearUsuarios } from "./usuarios-demo.mjs";

export { noHttpErrorCodes, noUncaughtExceptions, noUnhandledPromiseRejections } from "@antithesishq/bombadil/browser/defaults/properties";
export { inputs, scroll, waitOnce };

// Los clics por defecto, sin el de «Cerrar sesión».
export const clicksSinCerrarSesion = clicks.filter((accion) => !(typeof accion === "object" && "Click" in accion && accion.Click.fingerprint.testId === "item:logout"));

const MAX_CLICKABLES = 60;

const USUARIOS = parsearUsuarios(String(usuariosDemoXml));

const pointerClickables = extract((state) => {
    const { document, window } = state;
    const found: { fingerprint: ReturnType<typeof getFingerprint>; point: { x: number; y: number } }[] = [];
    for (const element of Array.from(document.querySelectorAll("div, span, li, td, tr"))) {
        if (found.length >= MAX_CLICKABLES) break;
        if (window.getComputedStyle(element).cursor !== "pointer") continue;
        if ((element.textContent ?? "").trim() === "Cerrar sesión") continue;
        const { left, top, width, height } = element.getBoundingClientRect();
        if (width < 4 || height < 4) continue;
        const x = left + width / 2;
        const y = top + height / 2;
        if (x < 0 || y < 0 || x > window.innerWidth || y > window.innerHeight) continue;
        found.push({ fingerprint: getFingerprint(element), point: { x, y } });
    }
    return found;
});

export const axelorClicks = actions(() => pointerClickables.current.map((target) => ({ Click: target })));

export const waitWhileEmpty = actions(() => (pointerClickables.current.length === 0 ? ["Wait" as const] : []));

const loginVisible = extract((state) => state.document.querySelector("input[type=password]") !== null);

// Rellena el formulario de login (React no se entera si solo se cambia `value`: hay que usar el setter nativo y lanzar `input`) y lo envía.
const entrar = registerCustomAction("entrar", async (document, window, usuario: string, contrasena: string) => {
    const password = document.querySelector<HTMLInputElement>("input[type=password]");
    const campoUsuario = password?.form?.querySelector<HTMLInputElement>("input:not([type=password]):not([type=checkbox]):not([type=hidden])");
    if (!password || !campoUsuario) return;
    const poner = (input: HTMLInputElement, valor: string) => {
        Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, "value")?.set?.call(input, valor);
        input.dispatchEvent(new window.Event("input", { bubbles: true }));
    };
    poner(campoUsuario, usuario);
    poner(password, contrasena);
    await new Promise((resolve) => setTimeout(resolve, 200));
    password.form?.querySelector<HTMLButtonElement>("button[type=submit]")?.click();
});

// Con la pantalla de login a la vista, entra con cualquiera de los usuarios de demo; Bombadil elige uno al azar (y reproducible con la traza).
export const loginAleatorio = actions(() => USUARIOS.map(({ usuario, contrasena }) => entrar(usuario, contrasena))).when(() => loginVisible.current);

// Sustituye al `noConsoleErrors` por defecto, que solo da el mensaje. Las celdas que lee la propiedad son las que Bombadil imprime al violarse.
const consoleErrors = extract((state) =>
    state.console
        .filter((entry) => entry.level === "error")
        .map((entry) => ({
            mensaje: entry.args.map((arg) => (typeof arg === "string" ? arg : JSON.stringify(arg))).join(" "),
            stack: (entry.stackTrace ?? []).slice(0, 6).map((frame) => `${frame.name || "(anónima)"} ${frame.url}:${frame.line + 1}:${frame.column + 1}`),
        })),
);

const contexto = extract((state) => ({
    url: state.navigationHistory.current.url,
    titulo: state.navigationHistory.current.title,
    diálogosAbiertos: Array.from(state.document.querySelectorAll("[role=dialog]")).map((dialog) => (dialog.textContent ?? "").trim().slice(0, 100)),
    últimaAcción: JSON.stringify(state.lastAction),
}));

export const noConsoleErrors = always(() => {
    contexto.current;
    return consoleErrors.current.length === 0;
});

const hayDialogo = extract((state) => state.document.querySelector("[role=dialog]") !== null);

// Todo el recorrido va en una sola acción dentro de la página porque cada paso depende de que el anterior haya terminado (menú desplegado, asistente cargado, rejilla pintada).
// El asistente es una pestaña «Nuevo expediente: elija …»: se desplegan los grupos «Trámites para …» y se pulsa la fila `indice` (módulo las que haya), lo que crea el expediente; con varios centros el primer paso es elegir centro.
// Los manejadores de clic están en los hijos (`title`, `gridcell`), no en el contenedor: `click()` sobre el contenedor no hace nada.
// La función se serializa para ejecutarse en la página: tiene que ser autocontenida.
const crearExpedienteEnPagina = registerCustomAction("crearExpediente", async (document, window, indice: number) => {
    const esperar = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));
    const esperarHasta = async (condicion: () => boolean, ms: number) => {
        const fin = Date.now() + ms;
        while (Date.now() < fin) {
            if (condicion()) return true;
            await esperar(100);
        }
        return false;
    };
    const visible = (element: Element | null) => {
        if (!element) return null;
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0 ? (element as HTMLElement) : null;
    };
    const entrada = () => visible(document.querySelector("[data-testid='item:misTramites-nuevoTramite-menuitem']"));
    const asistenteAbierto = () => Array.from(document.querySelectorAll("[role=tab]")).some((tab) => (tab.textContent ?? "").includes("Nuevo expediente: elija"));

    if (!entrada()) visible(document.querySelector("[data-testid='item:misTramites-menuitem'] [data-testid='title']"))?.click();
    if (!(await esperarHasta(() => entrada() !== null, 3000))) return;
    (entrada()?.querySelector<HTMLElement>("[data-testid=title]") ?? entrada())?.click();

    for (let paso = 0; paso < 8 && (await esperarHasta(asistenteAbierto, 3000)); paso++) {
        const filas = Array.from(document.querySelectorAll<HTMLElement>("[role=row]")).filter((fila) => visible(fila) && window.getComputedStyle(fila).cursor === "pointer");
        const plegada = filas.find((fila) => (fila.textContent ?? "").startsWith("arrow_right"));
        const hojas = filas.filter((fila) => !(fila.textContent ?? "").startsWith("arrow_"));
        const elegida = plegada ?? hojas[indice % hojas.length];
        (elegida?.querySelector<HTMLElement>("[role=gridcell]") ?? elegida)?.click();
        await esperar(700);
    }
});

const PESO_CREAR_EXPEDIENTE = 10;
const TRAMITES_A_PROBAR = [0, 1, 2, 3];

export const crearExpediente = actions(() => TRAMITES_A_PROBAR.flatMap((indice) => Array.from({ length: PESO_CREAR_EXPEDIENTE }, () => crearExpedienteEnPagina(indice)))).when(() => !loginVisible.current && !hayDialogo.current);
